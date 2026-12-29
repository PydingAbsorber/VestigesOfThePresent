package com.pyding.vp.events;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.fabric.Hooks.*;

import com.pyding.vp.entity.winter.WinterAttackGoal;
import com.pyding.vp.entity.winter.WinterEvent;
import com.pyding.vp.entity.winter.WinterSnowman;
import com.pyding.vp.entity.winter.WinterAstral;
import com.pyding.vp.entity.winter.WinterRole;
import com.pyding.vp.network.packets.SendEntityNbtToClient;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

public final class WinterEvents {
    private WinterEvents() {}

    public static void login(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) WinterEvent.announce(player);
    }

    public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (event.getEntity() instanceof WinterSnowman snowman && !event.loadedFromDisk()) {
            WinterEvent.notifySpawn(snowman, level);
            return;
        }
        if (!(event.getEntity() instanceof Mob mob) || !EntityData.of(mob).hasUUID(WinterEvent.OWNER)) return;
        if (level.getGameTime() >= EntityData.of(mob).getLong(WinterEvent.EXPIRY)) { event.setCanceled(true); return; }
        if (level.getEntity(EntityData.of(mob).getUUID(WinterEvent.OWNER)) instanceof WinterSnowman snowman && !snowman.owns(mob.getUUID())) { event.setCanceled(true); return; }
        EntityData.of(mob).remove(WinterAttackGoal.DIGGING);
        mob.targetSelector.removeAllGoals(goal -> true);
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.goalSelector.addGoal(0, new WinterAttackGoal(mob, EntityData.of(mob).getUUID(WinterEvent.OWNER)));
        mob.setNoAi(false);
    }

    public static void track(StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof Mob mob && WinterAstral.active(mob)) {
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.putBoolean(WinterAstral.ACTIVE, true);
            com.pyding.vp.network.PacketHandler.sendToClient(new SendEntityNbtToClient(tag, mob.getId()), player);
        }
    }

    public static void death(Damage event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        if (event.getEntity() instanceof WinterSnowman snowman) snowman.explodeOnDeath();
        var data = EntityData.of(event.getEntity());
        if (data.hasUUID(WinterEvent.OWNER) && level.getEntity(data.getUUID(WinterEvent.OWNER)) instanceof WinterSnowman snowman)
            snowman.monsterDied(event.getEntity().getUUID());
    }

    public static void grief(EntityMobGriefingEvent event) {
        if (event.getEntity() instanceof WinterSnowman) event.setCanceled(true);
        else if (event.getEntity() instanceof Mob mob && EntityData.of(mob).hasUUID(WinterEvent.OWNER)
                && !(WinterRole.get(mob) == WinterRole.BURROWER && EntityData.of(mob).getBoolean(WinterAttackGoal.DIGGING))) event.setCanceled(true);
    }
}
