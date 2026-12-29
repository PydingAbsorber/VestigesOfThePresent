package com.pyding.vp.compat;

import com.pyding.ng.core.Guard;
import com.pyding.ng.mc.Hooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Vestiges respect the zones of NoGrief. The mod is optional: its classes are touched only inside of Zones. */
public class NoGriefCompat {
    private static final boolean LOADED = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("ng");

    /** Whether the zones let the player harm this target. Zones exist on the server only, the client always gets true. */
    public static boolean canHurt(Entity target, Player player) {
        return !LOADED || player.level().isClientSide || Zones.canHurt(target, player);
    }

    private static class Zones {
        private static boolean canHurt(Entity target, Player player) {
            Level level = player.level();
            if (!Guard.hasZones(level))
                return true;
            BlockPos from = player.blockPosition(), to = target.blockPosition();
            // nobody fights in a strict zone, strangers do not fight while they stand in a zone,
            // and animals, villagers and other property of a zone are safe from strangers behind its border too
            return !isStrict(level, from) && !isStrict(level, to)
                    && Hooks.canBuild(player, from, level) && Hooks.canAffect(player, target);
        }

        private static boolean isStrict(Level level, BlockPos pos) {
            return Guard.isStrict(level, pos.getX(), pos.getY(), pos.getZ());
        }
    }
}
