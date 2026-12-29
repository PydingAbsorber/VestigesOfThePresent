package com.pyding.vp.item;

import com.pyding.vp.util.FreezeMechanics;
import com.pyding.vp.item.vestiges.Vestige;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;


public class FrozenItem extends Item implements ICurioItem {
    private static final String ORIGINAL = "VPFrozenOriginal";

    public FrozenItem() {
        super(com.pyding.vp.item.ModItems.properties("frozen_item").stacksTo(1));
    }

    public static boolean isFrozen(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof FrozenItem;
    }

    public static boolean canFreeze(ItemStack stack) {
        return !stack.isEmpty() && !isFrozen(stack) && !(stack.getItem() instanceof com.pyding.vp.item.vestiges.Snowflake)
                && (!(stack.getItem() instanceof Vestige) || !Vestige.isTripleStellar(stack));
    }

    public static ItemStack freeze(ItemStack original, Level level) {
        if (!canFreeze(original)) return ItemStack.EMPTY;
        Tag saved = ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), original).result().orElseThrow(() -> new IllegalStateException("Cannot serialize frozen item"));
        ItemStack ice = new ItemStack(ModItems.FROZEN_ITEM.get());
        CustomData.update(DataComponents.CUSTOM_DATA, ice, tag -> {
            tag.put(ORIGINAL, saved);
            tag.putInt("VPFrozenCount", original.getCount());
        });
        ice.set(DataComponents.CUSTOM_NAME, original.getHoverName().copy());
        return ice;
    }

    public static ItemStack original(ItemStack frozen, Level level) {
        if (!isFrozen(frozen) || frozen.getCount() != 1) return ItemStack.EMPTY;
        CustomData data = frozen.get(DataComponents.CUSTOM_DATA);
        if (data == null) return ItemStack.EMPTY;
        CompoundTag tag = data.copyTag();
        if (!(tag.get(ORIGINAL) instanceof CompoundTag saved)) return ItemStack.EMPTY;
        ItemStack original = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), saved).result().orElse(ItemStack.EMPTY);
        return isFrozen(original) ? ItemStack.EMPTY : original;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return InteractionResult.FAIL;
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel level, Entity entity, net.minecraft.world.entity.EquipmentSlot slot) {
        if (entity instanceof LivingEntity living) FreezeMechanics.noticeFrozenItem(living);
    }

    @Override
    public void curioTick(SlotContext context, ItemStack stack) {
        if (!context.entity().level().isClientSide()) FreezeMechanics.noticeFrozenItem(context.entity());
    }

    @Override
    public boolean canUnequip(SlotContext context, ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("vp.freeze.item.tooltip").withStyle(ChatFormatting.BLUE));
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null) {
            int count = data.copyTag().getIntOr("VPFrozenCount", 0);
            if (count > 1) tooltip.accept(Component.translatable("vp.freeze.item.count", count).withStyle(ChatFormatting.GRAY));
        }
    }
}
