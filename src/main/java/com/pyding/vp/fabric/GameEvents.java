package com.pyding.vp.fabric;

import com.pyding.vp.commands.WinterDebugCommands;
import com.pyding.vp.events.EventHandler;
import com.pyding.vp.events.FreezeEvents;
import com.pyding.vp.events.WinterEvents;
import com.pyding.vp.fabric.Hooks.*;
import com.pyding.vp.item.vestiges.CatEars;
import com.pyding.vp.item.vestiges.NightmareDevourer;
import com.pyding.vp.mixin.LivingEntityVzlom;
import com.pyding.vp.util.VPUtil;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class GameEvents {
    private GameEvents() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> {
            var event = new RegisterCommandsEvent(dispatcher);
            EventHandler.registerCommands(event);
            WinterDebugCommands.register(event);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> EventHandler.serverTick(new ServerTickEvent(server)));
        ServerPlayConnectionEvents.JOIN.register((listener, sender, server) -> {
            var event = new PlayerLoggedInEvent(listener.player);
            EventHandler.loginIn(event);
            WinterEvents.login(event);
            FreezeEvents.login(event);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> EventHandler.loginOut(new PlayerLoggedOutEvent(listener.player)));
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> EventHandler.onPlayerCloned(new Clone(newPlayer, oldPlayer, !alive)));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            var event = new PlayerRespawnEvent(newPlayer);
            EventHandler.onPlayerRespawned(event);
            FreezeEvents.respawn(event);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> EventHandler.resendPlayerData(player));
        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            var event = new StartTracking(player, entity);
            EventHandler.bossTracking(event);
            WinterEvents.track(event);
            FreezeEvents.tracking(event);
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            var event = new EntityJoinLevelEvent(entity, level, EntityData.wasLoaded(entity));
            WinterEvents.join(event);
            if (event.isCanceled()) entity.discard();
            else EventHandler.onMobSpawn(event);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> EventHandler.guardianLeave(new EntityLeaveLevelEvent(entity, level)));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            var event = new Damage(entity, source, amount);
            EventHandler.guardianAttack(event);
            if (!event.isCanceled()) EventHandler.guardianRetaliation(event);
            return !event.isCanceled();
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> processDeath(entity, source, amount, false));
        UseItemCallback.EVENT.register((player, level, hand) -> {
            var stack = player.getItemInHand(hand);
            if (player.isSpectator()) return InteractionResultHolder.pass(stack);
            var event = new RightClickItem(player, stack, hand);
            FreezeEvents.rightClickItem(event);
            if (!event.isCanceled()) EventHandler.useEvent(event);
            return event.isCanceled() ? InteractionResultHolder.fail(stack) : InteractionResultHolder.pass(stack);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            var event = new RightClickBlock(player, player.getItemInHand(hand), hit);
            FreezeEvents.rightClickBlock(event);
            if (!event.isCanceled()) EventHandler.useBlock(event);
            return event.isCanceled() ? InteractionResult.FAIL : InteractionResult.PASS;
        });
        UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            var stack = player.getItemInHand(hand);
            if (hit != null) {
                var event = new EntityInteractSpecific(player, stack);
                FreezeEvents.interactSpecific(event);
                return event.isCanceled() ? InteractionResult.FAIL : InteractionResult.PASS;
            }
            var event = new EntityInteract(player, stack, target);
            FreezeEvents.interactEntity(event);
            if (!event.isCanceled()) EventHandler.interactEvent(event);
            return event.isCanceled() ? InteractionResult.FAIL : InteractionResult.PASS;
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, direction) -> {
            var event = new LeftClickBlock(player, player.getItemInHand(hand));
            FreezeEvents.leftClickBlock(event);
            return event.isCanceled() ? InteractionResult.FAIL : InteractionResult.PASS;
        });
        AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
            var event = new AttackEntityEvent(player);
            FreezeEvents.attack(event);
            return event.isCanceled() ? InteractionResult.FAIL : InteractionResult.PASS;
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) ->
                EventHandler.onBreak(new BreakEvent(player, pos, state)));
    }

    public static boolean processDeath(LivingEntity entity, DamageSource source, float amount, boolean absolute) {
        var event = new Damage(entity, source, amount);
        if (!absolute && entity instanceof Player && VPUtil.isRoflanEbalo(entity)) event.setCanceled(true);
        if (!event.isCanceled() && !absolute && entity instanceof ServerPlayer player && CatEars.nineLives(player, source)) event.setCanceled(true);
        if (!event.isCanceled()) EventHandler.deathEventLowest(event, absolute);
        if (source.getEntity() instanceof ServerPlayer player && !entity.isRemoved()
                && (VPUtil.isRoflanEbalo(entity) || !event.isCanceled() && !((LivingEntityVzlom) entity).isDead())) {
            NightmareDevourer.rewardNightmareKill(entity, player);
        }
        if (!event.isCanceled()) {
            EventHandler.guardianKill(event);
            WinterEvents.death(event);
        }
        return !event.isCanceled();
    }

    public static float beforeArmor(LivingEntity entity, DamageSource damage, float amount) {
        var event = new Damage(entity, damage, amount);
        FreezeEvents.incomingDamage(event);
        if (!event.isCanceled()) EventHandler.attackEvent(event);
        EventHandler.attackEventLowest(event);
        return event.isCanceled() ? 0 : event.getAmount();
    }

    public static float afterAbsorption(LivingEntity entity, DamageSource damage, float amount) {
        var event = new Damage(entity, damage, amount);
        FreezeEvents.damageApplied(event);
        EventHandler.damageEventLowest(event);
        EventHandler.guardianCombat(event);
        if (!event.isCanceled() && damage.getEntity() instanceof ServerPlayer player)
            CatEars.onDamageDealt(player, entity, event.getAmount());
        return event.isCanceled() ? 0 : event.getAmount();
    }

    public static boolean allowsGrief(Entity entity) {
        var event = new EntityMobGriefingEvent(entity);
        EventHandler.guardianGrief(event);
        if (!event.isCanceled()) WinterEvents.grief(event);
        return !event.isCanceled();
    }

    public static boolean allowsDimensionChange(Entity entity) {
        var event = new EntityTravelToDimensionEvent(entity);
        EventHandler.playerChangeDimension(event);
        EventHandler.entityChangeDimension(event);
        return !event.isCanceled();
    }
}
