package com.pyding.vp.client.render;

import com.pyding.vp.entity.castle.CastleGeometry.Side;

import java.util.ArrayList;
import java.util.List;

final class IceBoxGeometry {
    record Box(float x, float y, float z, float X, float Y, float Z, double phase) {}
    private static final Side[] SIDES = {Side.NORTH, Side.SOUTH, Side.WEST, Side.EAST, Side.UP};

    private IceBoxGeometry() {}

    static List<Box> frozenBoxes(float width, float height, int seed) {
        float shortest = Math.max(0.04F, Math.min(width, height));
        float padding = Math.max(0.025F, shortest * 0.12F);
        float half = width * 0.5F + padding;
        float bottom = -padding;
        float top = height + padding;
        List<Box> boxes = new ArrayList<>(31);
        boxes.add(new Box(-half, bottom, -half, half, top, half, seed * 0.00001));
        for (Side side : SIDES) {
            float spanU = half * 2;
            float spanV = side.y == 0 ? top - bottom : half * 2;
            int rows = Math.max(1, Math.min(3, Math.round(spanV / spanU * 1.5F)));
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < 2; column++) {
                    int key = seed + side.ordinal() * 193 + row * 31 + column * 17;
                    float size = Math.min(shortest * (0.19F + 0.19F * unit(key)),
                            Math.min(spanU * 0.42F, spanV / rows * 0.8F));
                    float u = ((column + 0.5F + (unit(key + 1) - 0.5F) * 0.45F) * 0.5F - 0.5F) * spanU;
                    float v = (row + 0.5F + (unit(key + 2) - 0.5F) * 0.35F) / rows * spanV;
                    float x = side.x != 0 ? side.x * (half + size * 0.18F) : u;
                    float y = side.y != 0 ? top + size * 0.18F : bottom + v;
                    float z = side.z != 0 ? side.z * (half + size * 0.18F) : side.y != 0 ? v - half : u;
                    float h = size * 0.5F;
                    boxes.add(new Box(x - h, y - h, z - h, x + h, y + h, z + h, unit(key + 3) * 30));
                }
            }
        }
        return List.copyOf(boxes);
    }

    private static float unit(int value) {
        value ^= value >>> 16;
        value *= 0x7feb352d;
        value ^= value >>> 15;
        value *= 0x846ca68b;
        value ^= value >>> 16;
        return (value >>> 8) * 0x1.0p-24F;
    }
}
