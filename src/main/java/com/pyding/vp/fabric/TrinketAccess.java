package com.pyding.vp.fabric;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.item.FrozenItem;
import com.pyding.vp.util.VPUtil;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.TrinketComponent;
import dev.emi.trinkets.api.TrinketsApi;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public record TrinketAccess(TrinketComponent component) {
    public record SlotResult(SlotReference slot, ItemStack stack) {}

    public static void register() {
        BuiltInRegistries.ITEM.forEach(item -> {
            if (item instanceof VestigeTrinket trinket) TrinketsApi.registerTrinket(item, trinket);
        });
        TrinketsApi.registerTrinketPredicate(ResourceLocation.fromNamespaceAndPath(VestigesOfThePresent.MODID, "valid_slot"),
                (stack, slot, entity) -> {
                    var type = slot.inventory().getSlotType();
                    var tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("trinkets", type.getGroup() + "/" + type.getName()));
                    return TriState.of(FrozenItem.isFrozen(stack) || stack.is(tag));
                });
    }

    public static Optional<TrinketAccess> equipped(LivingEntity entity) {
        if (entity == null || VPUtil.isRoflanEbalo(entity)) return Optional.empty();
        return TrinketsApi.getTrinketComponent(entity).map(TrinketAccess::new);
    }

    public List<SlotResult> findCurios(Predicate<ItemStack> filter) {
        return component.getEquipped(filter).stream().map(pair -> new SlotResult(pair.getA(), pair.getB())).toList();
    }

    public List<SlotResult> findCurios(Item item) {
        return findCurios(stack -> stack.is(item));
    }

    public Optional<SlotResult> findFirstCurio(Predicate<ItemStack> filter) {
        return findCurios(filter).stream().findFirst();
    }

    public Optional<SlotResult> findFirstCurio(Item item) {
        return findFirstCurio(stack -> stack.is(item));
    }
}
