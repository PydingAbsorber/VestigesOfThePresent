package com.pyding.vp.events;

import com.pyding.vp.entity.winter.WinterAttackGoal;
import com.pyding.vp.entity.winter.WinterEvent;
import com.pyding.vp.entity.winter.WinterSnowman;
import com.pyding.vp.entity.winter.WinterAstral;
import com.pyding.vp.entity.winter.WinterRole;
import com.pyding.vp.network.packets.SendEntityNbtToClient;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = "vp")
public final class WinterEvents {
    private WinterEvents() {}

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) WinterEvent.announce(player);
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (event.getEntity() instanceof WinterSnowman snowman && !event.loadedFromDisk()) {
            WinterEvent.notifySpawn(snowman, level);
            return;
        }
        if (!(event.getEntity() instanceof Mob mob) || !mob.getPersistentData().read(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).isPresent()) return;
        if (level.getGameTime() >= mob.getPersistentData().getLongOr(WinterEvent.EXPIRY, 0L)) { event.setCanceled(true); return; }
        if (level.getEntity(mob.getPersistentData().read(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).orElseThrow()) instanceof WinterSnowman snowman && !snowman.owns(mob.getUUID())) { event.setCanceled(true); return; }
        mob.getPersistentData().remove(WinterAttackGoal.DIGGING);
        mob.targetSelector.removeAllGoals(goal -> true);
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.goalSelector.addGoal(0, new WinterAttackGoal(mob, mob.getPersistentData().read(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).orElseThrow()));
        mob.setNoAi(false);
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof Mob mob && WinterAstral.active(mob)) {
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.putBoolean(WinterAstral.ACTIVE, true);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new SendEntityNbtToClient(tag, mob.getId()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        if (event.getEntity() instanceof WinterSnowman snowman) snowman.explodeOnDeath();
        var data = event.getEntity().getPersistentData();
        if (data.read(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).isPresent() && level.getEntity(data.read(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).orElseThrow()) instanceof WinterSnowman snowman)
            snowman.monsterDied(event.getEntity().getUUID());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void grief(EntityMobGriefingEvent event) {
        if (event.getEntity() instanceof WinterSnowman) event.setCanGrief(false);
        else if (event.getEntity() instanceof Mob mob && mob.getPersistentData().read(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).isPresent()
                && !(WinterRole.get(mob) == WinterRole.BURROWER && mob.getPersistentData().getBooleanOr(WinterAttackGoal.DIGGING, false))) event.setCanGrief(false);
    }
}
