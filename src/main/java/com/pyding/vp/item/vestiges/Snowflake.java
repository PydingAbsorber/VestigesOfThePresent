package com.pyding.vp.item.vestiges;

import com.pyding.vp.entity.RollingSnowball;
import com.pyding.vp.entity.castle.IceCastleEntity;
import net.minecraft.network.chat.Component;
import com.pyding.vp.util.FreezeMechanics;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerPlayer;
import top.theillusivec4.curios.api.SlotContext;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import static com.pyding.vp.util.FreezeMechanics.BASE_FULL_FROST_TICKS;

public class Snowflake extends Vestige {
    public Snowflake() {
        super(com.pyding.vp.item.ModItems.properties("snowflake").stacksTo(1));
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int radiance, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        boolean upgrade = specialChargesBase(stack) == 1;
        int previousCharges = upgrade ? specialCharges(stack) : 0;
        int previousCurrent = upgrade ? currentChargeSpecial(stack) : 0;
        super.dataInit(27, ChatFormatting.AQUA, 3, 20, 1, 160, 10, 20, true, stack);
        if (upgrade) {
            setSpecialCharges(Math.max(2, previousCharges + 2), stack);
            setCurrentChargeSpecial(Math.min(specialCharges(stack), Math.max(0, previousCurrent) + 2), stack);
        }
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (slotContext.entity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
            if (specialChargesBase(stack) == 1) {
                init(stack);
                applyBonus(stack, player);
            } else if (specialChargesBase(stack) > 0 && specialDurationBase(stack) != 10000L) {
                applyBonus(stack, player);
            }
        }
        super.curioTick(slotContext, stack);
    }

    @Override
    public void applyBonus(ItemStack stack, Player player) {
        if (specialChargesBase(stack) > 0 && specialDurationBase(stack) != 10000L) setSpecialDurationBase(10000L, stack);
        super.applyBonus(stack, player);
    }

    @Override
    public int setSpecialActive(long seconds, Player player, ItemStack stack) {
        if (!player.level().isClientSide() && specialChargesBase(stack) > 0 && specialDurationBase(stack) != 10000L) {
            applyBonus(stack, player);
            seconds = specialMaxTime(stack);
        }
        return super.setSpecialActive(seconds, player, stack);
    }

    @Override
    public int setUltimateActive(long seconds, Player player, ItemStack stack) {
        if (player instanceof ServerPlayer serverPlayer && currentChargeUltimate(stack) > 0 && !IceCastleEntity.canSummon(serverPlayer)) {
            serverPlayer.sendOverlayMessage(Component.translatable("vp.castle.bounds"));
            return 0;
        }
        return super.setUltimateActive(seconds, player, stack);
    }

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        if (player instanceof ServerPlayer serverPlayer && !level.isClientSide()) {
            Component failure = IceCastleEntity.summon(serverPlayer, seconds, VPUtil.abilityAreaMultiplier(player, 3, stack));
            if (failure != null) serverPlayer.sendOverlayMessage(failure);
        }
        super.doUltimate(seconds, player, level, stack);
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        if (!level.isClientSide()) {
            Vec3 look = player.getLookAngle();
            Vec3 horizontal = new Vec3(look.x, 0, look.z);
            if (horizontal.lengthSqr() < 0.0001) horizontal = Vec3.directionFromRotation(0, player.getYRot());
            horizontal = horizontal.normalize();
            if (specialDurationBase(stack) != 10000L) applyBonus(stack, player);
            long duration = specialMaxTime(stack);
            int frostTicks = duration > 0 ? (int) Math.min(Integer.MAX_VALUE, 1L + (duration - 1L) / 50L) : BASE_FULL_FROST_TICKS;
            RollingSnowball snowball = new RollingSnowball(level, player, horizontal, frostTicks, isStellar(stack));
            double x = player.getX() + horizontal.x * 2.5;
            double z = player.getZ() + horizontal.z * 2.5;
            snowball.setPos(x, player.getEyeY() + 1.4, z);
            boolean blocked = level.getBlockCollisions(snowball, snowball.getBoundingBox()
                    .expandTowards(-horizontal.x * 1.25, -1.4, -horizontal.z * 1.25)).iterator().hasNext();
            if (blocked) {
                snowball.setPos(player.getX() + horizontal.x * 3.5, player.getY(), player.getZ() + horizontal.z * 3.5);
                blocked = level.getBlockCollisions(snowball, snowball.getBoundingBox()
                        .expandTowards(-horizontal.x * 2.25, 0, -horizontal.z * 2.25)).iterator().hasNext();
            }
            if (blocked) {
                snowball.setPos(player.getX(), player.getY(), player.getZ());
            }
            if (blocked || level.addFreshEntity(snowball)) {
                if (isStellar(stack) && (FreezeMechanics.thawRandomItem(player) || FreezeMechanics.reduceFrost(player, 1))) {
                    snowball.empower();
                }
                level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 1F, 0.7F);
                if (blocked) snowball.explode(player);
            }
        }
        super.doSpecial(seconds, player, level, stack);
    }
}
