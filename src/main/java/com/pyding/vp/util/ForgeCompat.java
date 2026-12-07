package com.pyding.vp.util;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
public final class ForgeCompat {
    private ForgeCompat() {}
    public static UUID modifierId(ResourceLocation id) { return UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8)); }
    public static AttributeModifier modifier(ResourceLocation id, double amount, AttributeModifier.Operation operation) { return new AttributeModifier(modifierId(id), id.toString(), amount, operation); }
    public static AttributeModifier modifier(UUID id, String name, double amount, AttributeModifier.Operation operation) { return new AttributeModifier(id, name, amount, operation); }
    public static AttributeModifier modifier(String name, double amount, AttributeModifier.Operation operation) { return new AttributeModifier(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name, amount, operation); }
    public static void updateTag(ItemStack stack, Consumer<CompoundTag> update) { if (!stack.isEmpty()) update.accept(stack.getOrCreateTag()); }
}
