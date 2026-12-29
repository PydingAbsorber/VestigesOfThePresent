package com.pyding.vp.util;

import net.minecraft.util.datafix.fixes.References;

import net.minecraft.util.datafix.DataFixers;

import net.minecraft.nbt.Tag;

import net.minecraft.nbt.NbtOps;

import net.minecraft.SharedConstants;

import com.mojang.serialization.Dynamic;

import com.mojang.datafixers.DSL;

import net.minecraft.world.item.component.CustomData;

import net.minecraft.core.component.DataComponents;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
public final class ForgeCompat {
    private ForgeCompat() {}
    public static AttributeModifier modifier(ResourceLocation id, double amount, AttributeModifier.Operation operation) {
        return new AttributeModifier(id, amount, operation);
    }
    public static AttributeModifier modifier(UUID id, String name, double amount, AttributeModifier.Operation operation) {
        return modifier(ResourceLocation.withDefaultNamespace(id.toString()), amount, operation);
    }
    public static AttributeModifier modifier(String name, double amount, AttributeModifier.Operation operation) {
        return modifier(ResourceLocation.fromNamespaceAndPath("vp", name), amount, operation);
    }
    public static ItemStack parseSavedStack(net.minecraft.core.HolderLookup.Provider registries, Tag saved) {
        if (saved instanceof CompoundTag tag && tag.contains("Count")) {
            saved = upgradeLegacyTag(References.ITEM_STACK, tag);
        }
        return saved == null ? ItemStack.EMPTY : ItemStack.parse(registries, saved).orElse(ItemStack.EMPTY);
    }

    public static CompoundTag upgradeLegacyTag(DSL.TypeReference type, CompoundTag tag) {
        return (CompoundTag) DataFixers.getDataFixer().update(type, new Dynamic<>(NbtOps.INSTANCE, tag), 3465,
                SharedConstants.getCurrentVersion().getDataVersion().getVersion()).getValue();
    }

    public static CompoundTag readTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag();
    }
    public static void updateTag(ItemStack stack, Consumer<CompoundTag> update) { if (!stack.isEmpty()) CustomData.update(DataComponents.CUSTOM_DATA, stack, update); }
}
