package com.pyding.vp.client.render;

import com.pyding.vp.item.FrozenItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

public final class FrozenItemVisuals {
    private record Entry(CustomData data, ItemStack original) {}

    private static final WeakHashMap<ItemStack, Entry> CACHE = new WeakHashMap<>();
    private static WeakReference<Level> cachedLevel = new WeakReference<>(null);

    private FrozenItemVisuals() {}

    public static ItemStack original(ItemStack stack) {
        if (!FrozenItem.isFrozen(stack)) return stack;
        Level level = Minecraft.getInstance().level;
        if (level == null) return stack;
        if (cachedLevel.get() != level) {
            CACHE.clear();
            cachedLevel = new WeakReference<>(level);
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        Entry entry = CACHE.get(stack);
        if (entry == null || entry.data() != data) {
            ItemStack original;
            try {
                original = FrozenItem.original(stack, level);
            } catch (RuntimeException ex) {
                original = ItemStack.EMPTY;
            }
            entry = new Entry(data, original);
            CACHE.put(stack, entry);
        }
        return entry.original().isEmpty() ? stack : entry.original();
    }
}
