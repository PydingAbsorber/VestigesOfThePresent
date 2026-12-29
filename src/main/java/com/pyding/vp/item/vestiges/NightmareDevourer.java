package com.pyding.vp.item.vestiges;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import com.pyding.vp.network.packets.SendEntityNbtToClient;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;

public class NightmareDevourer extends Vestige{
    private static final long BASE_ULTIMATE_DURATION = 7500L;

    public NightmareDevourer(){
        super(com.pyding.vp.item.ModItems.properties("nightmare_devourer").stacksTo(1));
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(666, ChatFormatting.DARK_RED, 4, 99999, 2, 1, 60, 7, hasDamage, stack);
        this.ultimateDurationBase = BASE_ULTIMATE_DURATION;
        setUltimateDurationBase(BASE_ULTIMATE_DURATION, stack);
        setUltimateMaxTime(BASE_ULTIMATE_DURATION, stack);
    }

    @Override
    public void applyBonus(ItemStack stack, Player player) {
        if (ultimateDurationBase(stack) != BASE_ULTIMATE_DURATION) setUltimateDurationBase(BASE_ULTIMATE_DURATION, stack);
        super.applyBonus(stack, player);
    }

    @Override
    public void refreshUltimateDuration(ItemStack stack, Player player) {
        if (ultimateDurationBase(stack) != BASE_ULTIMATE_DURATION) applyBonus(stack, player);
        super.refreshUltimateDuration(stack, player);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        Player player = (Player) slotContext.entity();
        if (player instanceof ServerPlayer && !VPUtil.getNbtB(stack, "VPDevourerRadianceRestricted")) {
            super.setRadiance(0, stack);
            VPUtil.setNbt(stack, "VPDevourerRadianceRestricted", true);
        }
        super.curioTick(slotContext, stack);
        if (player instanceof ServerPlayer && player.tickCount % 20 == 0) restoreFromShards(player, stack);
        if (player instanceof ServerPlayer && player.tickCount % 10 == 0 && isUltimateActive(stack)) syncBeam(player, stack, true);
    }

    private static final long SHARD_RESTORE_TIME = 10 * 60 * 1000L;

    /** Three stars: with 16 Crystallized Horrors carried, 1 special charge and 10 Radiance every 10 minutes. */
    private void restoreFromShards(Player player, ItemStack stack) {
        int shards = 0;
        if (isTripleStellar(stack) && currentChargeSpecial(stack) < specialCharges(stack)) {
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++)
                if (inventory.getItem(i).is(com.pyding.vp.item.ModItems.NIGHTMARESHARD.get())) shards += inventory.getItem(i).getCount();
        }
        long time = VPUtil.getNbtL(stack, "VPShardRestore");
        if (shards < 16) {
            if (time != 0) VPUtil.setNbt(stack, "VPShardRestore", 0L);
            return;
        }
        long now = System.currentTimeMillis();
        if (time == 0 || time > now + SHARD_RESTORE_TIME) VPUtil.setNbt(stack, "VPShardRestore", now + SHARD_RESTORE_TIME);
        else if (time <= now) {
            VPUtil.setNbt(stack, "VPShardRestore", 0L);
            setCurrentChargeSpecial(currentChargeSpecial(stack) + 1, stack);
            if (currentChargeUltimate(stack) < ultimateCharges(stack)) super.setRadiance(getRadiance(stack) + 10, stack);
        }
    }

    @Override
    public void addRadiance(float number, ItemStack stack, Player player) {}

    @Override
    public void setRadiance(float number, ItemStack stack) {
        if (Float.isFinite(number)) super.setRadiance(Math.max(0F, Math.min(number, getRadiance(stack))), stack);
    }

    public static void rewardNightmareKill(LivingEntity entity, Player killer) {
        if (!(killer instanceof ServerPlayer player) || entity.level().isClientSide() || !VPUtil.isNightmareBoss(entity)) return;
        CompoundTag tag = entity.getPersistentData();
        if (tag.getBooleanOr("VPSummoned", false) || tag.getBooleanOr("VPWaved", false) || tag.getBooleanOr("VPDevourerKillReward", false)) return;
        ItemStack stack = VPUtil.getVestigeStack(NightmareDevourer.class, player);
        if (stack != null && stack.getItem() instanceof NightmareDevourer devourer) {
            tag.putBoolean("VPDevourerKillReward", true);
            devourer.restoreFromNightmareKill(stack, player);
        }
    }

    public void refreshFromItem(Player player, ItemStack stack) {
        if (player instanceof ServerPlayer serverPlayer) restoreFromNightmareKill(stack, serverPlayer);
    }

    public void restoreFromNightmareKill(ItemStack stack, ServerPlayer player) {
        if (stack.getItem() != this) return;
        if (getMaxRadiance(stack) <= 0 || specialCharges(stack) <= 0 || ultimateCharges(stack) <= 0) {
            init(stack);
            applyBonus(stack, player);
        }
        VPUtil.setNbt(stack, "VPDevourerRadianceRestricted", true);
        setCurrentChargeSpecial(specialCharges(stack), stack);
        setCdSpecialActive(0, stack);
        if (currentChargeUltimate(stack) < ultimateCharges(stack)) {
            int nextCharge = currentChargeUltimate(stack) + 1;
            VPUtil.setNbt(stack, "VPUltimatePaid" + nextCharge, getMaxRadiance(stack));
            super.setRadiance(0F, stack);
            setCurrentChargeUltimate(nextCharge, stack);
            ultimateRecharges(player, stack);
        } else super.setRadiance(0F, stack);
        specialRecharges(player, stack);
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.DEVOURER_BIND.get());
        int souls = 0;
        for (LivingEntity entity : VPUtil.getAbilityEntities(player,20,20,20,true,2,stack)) {
            if(!VPUtil.isProtectedFromHit(player,entity)) {
                int soulDevour = (int) (VPUtil.getMaxSoulIntegrity(entity)*0.05);
                VPUtil.modifySoulIntegrity(entity,player,-soulDevour);
                souls += soulDevour;
                VPUtil.spawnSphere(entity,ParticleTypes.SOUL,32,2,0.1f);
            }
        }
        player.getPersistentData().putInt("VPNDevour",player.getPersistentData().getIntOr("VPNDevour", 0) + souls/10);
        player.getPersistentData().putLong("VPNDevourTime",System.currentTimeMillis()+specialMaxTime(stack)*10);
        super.doSpecial(seconds, player, level, stack);
    }

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.SOUL2.get());
        super.doUltimate(seconds, player, level, stack);
        syncBeam(player, stack, true);
    }

    @Override
    public void whileUltimate(Player player, ItemStack stack) {
        double soul = 1D;
        if (isStellar(stack)) soul += VPUtil.damagePercentBonus(player, 3) / 100D;
        soul = Math.max(0D, soul * VPUtil.getPower(666, player) / 100D);
        if (!Double.isFinite(soul)) return;
        for(LivingEntity entity: VPUtil.abilityRay(player,3,30,false,3,stack)){
            CompoundTag tag = entity.getPersistentData();
            double remainder = tag.getDoubleOr("VPDevourerSoulFraction", 0D);
            if (!Double.isFinite(remainder) || remainder < 0D || remainder >= 1D) remainder = 0D;
            double total = Math.min(Integer.MAX_VALUE, soul + remainder);
            int damage = (int) Math.floor(total + 1E-9D);
            double nextRemainder = Math.max(0D, total - damage);
            if (nextRemainder > 0D) tag.putDouble("VPDevourerSoulFraction", nextRemainder);
            else tag.remove("VPDevourerSoulFraction");
            if (damage > 0) VPUtil.modifySoulIntegrity(entity,player,-damage);
            VPUtil.spawnCircleParticles(entity,8,ParticleTypes.SOUL,1,0.1f);
        }
        super.whileUltimate(player, stack);
    }

    private static void syncBeam(Player player, ItemStack stack, boolean active) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        CompoundTag tag = new CompoundTag();
        long remaining = active && stack.getItem() instanceof NightmareDevourer devourer && devourer.isUltimateActive(stack)
                ? Math.max(0L, devourer.timeUlt(stack) - System.currentTimeMillis()) : 0L;
        tag.putLong("VPDevourerBeamRemaining", remaining);
        tag.putFloat("VPDevourerBeamRange", remaining > 0 ? Math.max(1, (int)(30 * VPUtil.abilityAreaMultiplier(player, 3, stack))) : 0F);
        tag.putBoolean("VPDevourerAstral", remaining > 0 && Vestige.isTripleStellar(stack));
        SendEntityNbtToClient packet = new SendEntityNbtToClient(tag, player.getId());
        PacketDistributor.sendToPlayer(serverPlayer, packet);
        PacketDistributor.sendToPlayersTrackingEntity(serverPlayer, packet);
    }

    @Override
    public void ultimateEnds(Player player, ItemStack stack) {
        syncBeam(player, stack, isUltimateActive(stack));
        super.ultimateEnds(player, stack);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        if (slotContext.entity() instanceof ServerPlayer player && (newStack == null || !(newStack.getItem() instanceof NightmareDevourer))) syncBeam(player, stack, false);
        super.onUnequip(slotContext, newStack, stack);
    }

    @Override
    public int setUltimateActive(long seconds, Player player, ItemStack stack) {
        if(isDoubleStellar(stack))
            seconds += 1000L *(VPUtil.getMaxSoulIntegrity(player)/200);
        return super.setUltimateActive(seconds, player, stack);
    }
}
