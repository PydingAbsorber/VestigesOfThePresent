package com.pyding.vp.client;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.item.vestiges.Vestige;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = "vp", value = Dist.CLIENT)
public final class VestigeHoverHandler {
    private static Item hoveredItem;
    private static int hoveredSlot = -1;
    private static int ticks;
    private static Screen previousScreen;
    public static final int HOLD_TICKS = 10;

    private VestigeHoverHandler() {}

    public static int progress(ItemStack stack) {
        Screen screen = Minecraft.getInstance().screen;
        if (!Screen.hasShiftDown() || screen != previousScreen || !(screen instanceof AbstractContainerScreen<?> container)) return 0;
        Slot slot = container.getSlotUnderMouse();
        return slot != null && slot.index == hoveredSlot && stack.getItem() == hoveredItem
                && slot.getItem().getItem() == hoveredItem ? ticks : 0;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.screen;
        if (mc.player == null || !(screen instanceof AbstractContainerScreen<?> container)
                || !Screen.hasShiftDown()) {
            reset(screen);
            return;
        }
        Slot slot = container.getSlotUnderMouse();
        ItemStack stack = slot == null ? ItemStack.EMPTY : slot.getItem();
        if (slot == null || stack.isEmpty() || !(stack.getItem() instanceof Vestige)) {
            reset(screen);
            return;
        }
        if (screen != previousScreen || slot.index != hoveredSlot || stack.getItem() != hoveredItem) {
            previousScreen = screen;
            hoveredSlot = slot.index;
            hoveredItem = stack.getItem();
            ticks = 0;
            return;
        }
        if (ticks < HOLD_TICKS) ticks++;
        if (ticks == HOLD_TICKS / 2) {
            mc.player.level().playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                    SoundRegistry.VESTIGE_GUI_OPEN_1.get(), SoundSource.NEUTRAL, 0.6F, 1.0F, false);
        }
        if (ticks >= HOLD_TICKS) {
            reset(null);
            mc.setScreen(new VestigeScreen(stack, mc.player));
        }
    }

    private static void reset(Screen screen) {
        previousScreen = screen;
        hoveredItem = null;
        hoveredSlot = -1;
        ticks = 0;
    }
}
