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
    private static final int NO_SLOT = -1;
    /** Tooltip source without a container slot: JEI/EMI lists, recipe screens and so on. */
    private static final int TOOLTIP = -2;
    /** A tooltip that was not drawn for this long is no longer under the cursor. */
    private static final long TOOLTIP_TIMEOUT_NANOS = 250_000_000L;

    private static Item hoveredItem;
    private static int hoveredSlot = NO_SLOT;
    private static int ticks;
    private static Screen previousScreen;
    public static final int HOLD_TICKS = 10;

    private static ItemStack tooltipStack = ItemStack.EMPTY;
    private static Screen tooltipScreen;
    private static long tooltipTime;
    private static boolean tooltipDrawn;

    private VestigeHoverHandler() {}

    /** Called while the tooltip of a vestige is being built with Shift held. */
    public static int progress(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        // recipe viewers may also build tooltips on worker threads for their search index
        if (!mc.isSameThread()) return 0;
        Screen screen = mc.screen;
        if (screen == null || isOwnScreen(screen) || !Screen.hasShiftDown()) return 0;
        Slot slot = slotUnderMouse(screen);
        int source = slot == null ? TOOLTIP : slot.index;
        if (slot == null) {
            tooltipStack = stack;
            tooltipScreen = screen;
            tooltipTime = System.nanoTime();
            tooltipDrawn = true;
        } else if (slot.getItem().getItem() != stack.getItem()) return 0;
        return screen == previousScreen && source == hoveredSlot && stack.getItem() == hoveredItem ? ticks : 0;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.screen;
        if (mc.player == null || screen == null || isOwnScreen(screen) || !Screen.hasShiftDown()) {
            reset(screen);
            return;
        }
        Slot slot = slotUnderMouse(screen);
        int source = slot == null ? TOOLTIP : slot.index;
        ItemStack stack = slot == null ? tooltipStack(screen) : slot.getItem();
        if (stack.isEmpty() || !(stack.getItem() instanceof Vestige)) {
            reset(screen);
            return;
        }
        if (slot == null) {
            // no frame since the last tick: wait instead of counting
            if (!tooltipDrawn) return;
            tooltipDrawn = false;
        }
        if (screen != previousScreen || source != hoveredSlot || stack.getItem() != hoveredItem) {
            previousScreen = screen;
            hoveredSlot = source;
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
            // a stack from a recipe viewer is shared with its list, so the screen gets a copy
            mc.setScreen(new VestigeScreen(slot == null ? stack.copy() : stack, mc.player));
        }
    }

    private static Slot slotUnderMouse(Screen screen) {
        if (!(screen instanceof AbstractContainerScreen<?> container)) return null;
        Slot slot = container.getSlotUnderMouse();
        return slot == null || slot.getItem().isEmpty() ? null : slot;
    }

    private static ItemStack tooltipStack(Screen screen) {
        return screen == tooltipScreen && System.nanoTime() - tooltipTime < TOOLTIP_TIMEOUT_NANOS
                ? tooltipStack : ItemStack.EMPTY;
    }

    private static boolean isOwnScreen(Screen screen) {
        return screen.getClass().getPackageName().equals(VestigeHoverHandler.class.getPackageName());
    }

    private static void reset(Screen screen) {
        previousScreen = screen;
        hoveredItem = null;
        hoveredSlot = NO_SLOT;
        ticks = 0;
        tooltipStack = ItemStack.EMPTY;
        tooltipScreen = null;
        tooltipDrawn = false;
    }
}
