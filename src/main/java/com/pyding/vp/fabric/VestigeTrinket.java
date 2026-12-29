package com.pyding.vp.fabric;

import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketEnums.DropRule;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public interface VestigeTrinket extends Trinket {
    record EquipSound(SoundEvent sound, float volume, float pitch) {}

    default boolean canEquip(SlotContext context, ItemStack stack) { return true; }
    default boolean canUnequip(SlotContext context, ItemStack stack) { return true; }
    default void curioTick(SlotContext context, ItemStack stack) {}
    default void onEquip(SlotContext context, ItemStack previous, ItemStack stack) {
        EquipSound sound = getEquipSound(context, stack);
        if (sound != null && !context.entity().level().isClientSide) {
            context.entity().playSound(sound.sound(), sound.volume(), sound.pitch());
        }
    }
    default void onUnequip(SlotContext context, ItemStack replacement, ItemStack stack) {}
    default DropRule getDropRule(SlotContext context, ItemStack stack) { return DropRule.DEFAULT; }
    default EquipSound getEquipSound(SlotContext context, ItemStack stack) { return null; }

    @Override
    default boolean canEquip(ItemStack stack, SlotReference slot, LivingEntity entity) {
        return !com.pyding.vp.util.VPUtil.isRoflanEbalo(entity) && canEquip(new SlotContext(entity, slot), stack);
    }

    @Override
    default boolean canUnequip(ItemStack stack, SlotReference slot, LivingEntity entity) {
        return canUnequip(new SlotContext(entity, slot), stack);
    }

    @Override
    default void tick(ItemStack stack, SlotReference slot, LivingEntity entity) {
        curioTick(new SlotContext(entity, slot), stack);
    }

    @Override
    default void onEquip(ItemStack stack, SlotReference slot, LivingEntity entity) {
        onEquip(new SlotContext(entity, slot), ItemStack.EMPTY, stack);
    }

    @Override
    default void onUnequip(ItemStack stack, SlotReference slot, LivingEntity entity) {
        onUnequip(new SlotContext(entity, slot), slot.inventory().getItem(slot.index()), stack);
    }

    @Override
    default DropRule getDropRule(ItemStack stack, SlotReference slot, LivingEntity entity) {
        return getDropRule(new SlotContext(entity, slot), stack);
    }
}
