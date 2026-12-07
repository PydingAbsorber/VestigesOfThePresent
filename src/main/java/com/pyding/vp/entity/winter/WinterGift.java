package com.pyding.vp.entity.winter;

import com.pyding.vp.capability.VestigeCapProvider;

import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.FrozenItem;
import com.pyding.vp.item.vestiges.Vestige;
import com.pyding.vp.util.ServerConfig;
import com.pyding.vp.util.VPUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class WinterGift extends Entity {
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(WinterGift.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RIBBON = SynchedEntityData.defineId(WinterGift.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> OPENED = SynchedEntityData.defineId(WinterGift.class, EntityDataSerializers.BOOLEAN);
    private static final int[] COLORS = {0xC63E35, 0x2EB036, 0x8C52CC, 0xED9121, 0x4F8CFF, 0x3BC8C8};
    private static final int[] RIBBONS = {0xE8DB79, 0xE37DB7, 0xC5A1F0, 0x7FD6E8, 0xF2F7FF, 0xD66464};
    private static final String WINTER_LOOT_KEYWORDS = "ice,icy,freeze,freezing,frozen,snow,blizzard,frost,glacial,glacier,icicle,winter,cold,chill,cryo";
    private int openingTicks;

    private static final class WinterLoot {
        private static final List<Item> ITEMS = buildPool();

        private static boolean matchesWinterPath(String path, String[] keywords) {
            for (String part : path.split("[^a-z0-9]+")) {
                for (String keyword : keywords) {
                    if (part.equals(keyword) || (keyword.length() >= 4 && part.startsWith(keyword))) return true;
                }
                if (part.equals("iceberg") || part.equals("icebound") || part.equals("icestone") || part.equals("icecream")) return true;
            }
            return false;
        }

        private static List<Item> buildPool() {
            String[] keywords = WINTER_LOOT_KEYWORDS.split(",");
            List<Item> pool = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (item instanceof Vestige || item instanceof FrozenItem || item instanceof SpawnEggItem
                        || item instanceof net.minecraft.world.item.RecordItem || item == Items.GLISTERING_MELON_SLICE || item == Items.POWDER_SNOW_BUCKET
                        || item == ModItems.WINTER_BOOK.get() || item == Items.AIR) continue;
                String path = BuiltInRegistries.ITEM.getKey(item).getPath();
                if (path.contains("spawn_egg") || path.contains("music_disc") || path.contains("glister")
                        || path.contains("glitter") || path.contains("sparkle")) continue;
                if (matchesWinterPath(path, keywords)) pool.add(item);
            }
            return List.copyOf(pool);
        }
    }

    private void giveWinterLoot(ServerPlayer target) {
        List<Item> pool = WinterLoot.ITEMS;
        int count = Math.min(3, pool.size());
        int[] chosen = new int[count];
        for (int i = 0; i < count; i++) {
            int index = random.nextInt(pool.size() - i);
            for (int j = 0; j < i; j++) if (index >= chosen[j]) index++;
            int at = i;
            while (at > 0 && chosen[at - 1] > index) {
                chosen[at] = chosen[at - 1];
                at--;
            }
            chosen[at] = index;
            VPUtil.giveStack(new ItemStack(pool.get(index)), target);
        }
    }

    public WinterGift(EntityType<? extends WinterGift> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override protected void defineSynchedData() {
        this.entityData.define(COLOR, COLORS[0]);
        this.entityData.define(RIBBON, RIBBONS[0]);
        this.entityData.define(OPENED, false);
    }

    public void randomize() {
        int idx = random.nextInt(COLORS.length);
        entityData.set(COLOR, COLORS[idx]);
        entityData.set(RIBBON, RIBBONS[idx]);
    }

    public int color() { return entityData.get(COLOR); }
    public int ribbon() { return entityData.get(RIBBON); }
    public boolean opened() { return entityData.get(OPENED); }
    public float opening(float partial) { return opened() ? Math.min(1, (openingTicks + partial) / 16F) : 0; }

    @Override public boolean isPickable() { return !opened(); }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPushedByFluid() { return false; }
    @Override public net.minecraft.world.level.material.PushReaction getPistonPushReaction() { return net.minecraft.world.level.material.PushReaction.IGNORE; }
    @Override public boolean canBeHitByProjectile() { return false; }
    @Override public void move(net.minecraft.world.entity.MoverType type, Vec3 movement) {}
    @Override public boolean isAttackable() { return false; }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public boolean canChangeDimensions() { return false; }
    @Override protected boolean canRide(Entity entity) { return false; }

    @Override public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (opened() && ++openingTicks >= 35 && !level().isClientSide) discard();
    }

    @Override public InteractionResult interact(Player player, InteractionHand hand) {
        if (opened() || player.isSpectator()) return InteractionResult.PASS;
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (!(level() instanceof ServerLevel level) || player.distanceToSqr(this) > 36) return InteractionResult.PASS;
        entityData.set(OPENED, true);
        openingTicks = 0;
        boolean cruel = ServerConfig.cruelMode.get();
        for (ServerPlayer target : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(WinterEvent.RADIUS), p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) <= WinterEvent.RADIUS * WinterEvent.RADIUS)) {
            VPUtil.giveStack(new ItemStack(ModItems.STELLAR.get(), cruel ? 8 : 4), target);
            ItemStack chest = new ItemStack(ModItems.MYSTERY_CHEST.get(), cruel ? 2 : 1);
            VPUtil.setNbt(chest, "VPOpen", 0);
            VPUtil.giveStack(chest, target);
            giveWinterLoot(target);
            target.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.addWinterGift(target));
            target.displayClientMessage(net.minecraft.network.chat.Component.translatable("vp.winter.reward"), false);
        }
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.8, getZ(), 35, 0.8, 0.7, 0.8, 0.1);
        level.playSound(null, this, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1, 1.3F);
        return InteractionResult.CONSUME;
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Color", color());
        tag.putInt("Ribbon", ribbon());
        tag.putBoolean("Opened", opened());
        tag.putInt("OpeningTicks", openingTicks);
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Color")) entityData.set(COLOR, tag.getInt("Color") & 0xFFFFFF);
        if (tag.contains("Ribbon")) entityData.set(RIBBON, tag.getInt("Ribbon") & 0xFFFFFF);
        entityData.set(OPENED, tag.getBoolean("Opened"));
        openingTicks = tag.getInt("OpeningTicks");
    }
    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return net.minecraftforge.network.NetworkHooks.getEntitySpawningPacket(this);
    }
}
