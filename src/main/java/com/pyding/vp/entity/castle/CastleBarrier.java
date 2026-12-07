package com.pyding.vp.entity.castle;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.List;

public final class CastleBarrier {
    private CastleBarrier() {}

    public static List<IceCastleEntity> nearby(Level level, AABB box) {
        return level.getEntitiesOfClass(IceCastleEntity.class, box.inflate(CastleGeometry.RADIUS + 2, CastleGeometry.MAX_FOUNDATION_DEPTH + CastleGeometry.HEIGHT + 2, CastleGeometry.RADIUS + 2),
                castle -> !castle.isRemoved() && castle.getExpiresAt() > level.getGameTime());
    }

    public static boolean inside(List<IceCastleEntity> castles, Vec3 point) {
        for (IceCastleEntity castle : castles) {
            var pos = castle.origin();
            double x = point.x - pos.getX(), y = point.y - pos.getY(), z = point.z - pos.getZ();
            if (x >= 1 - CastleGeometry.WALL && x < CastleGeometry.WALL && z >= 1 - CastleGeometry.WALL && z < CastleGeometry.WALL && y >= -2 && y < CastleGeometry.HEIGHT) return true;
        }
        return false;
    }

    public static boolean blocks(List<IceCastleEntity> castles, AABB bounds) {
        AABB box = bounds.deflate(0.0001);
        for (IceCastleEntity castle : castles) {
            var origin = castle.origin();
            var blueprint = castle.getBlueprint();
            int minX = Math.max(-CastleGeometry.RADIUS, (int)Math.floor(box.minX - origin.getX()));
            int maxX = Math.min(CastleGeometry.RADIUS, (int)Math.floor(box.maxX - origin.getX()));
            int minY = Math.max(-blueprint.depth(), (int)Math.floor(box.minY - origin.getY()));
            int maxY = Math.min(CastleGeometry.HEIGHT - 1, (int)Math.floor(box.maxY - origin.getY()));
            int minZ = Math.max(-CastleGeometry.RADIUS, (int)Math.floor(box.minZ - origin.getZ()));
            int maxZ = Math.min(CastleGeometry.RADIUS, (int)Math.floor(box.maxZ - origin.getZ()));
            long age = castle.getAgeInTicks();
            for (int x = minX; x <= maxX; x++) for (int y = minY; y <= maxY; y++) for (int z = minZ; z <= maxZ; z++) {
                var cell = new CastleGeometry.Cell(x, y, z);
                if (blueprint.cells().contains(cell) && CastleGeometry.landed(cell, age)) return true;
            }
        }
        return false;
    }
}
