package com.pyding.vp.client;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRangeSelectItemModelPropertyEvent;

@EventBusSubscriber(modid = "vp", value = Dist.CLIENT)
public final class VPModelProperties {
    @SubscribeEvent public static void register(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(Identifier.fromNamespaceAndPath("vp", "belt"), PropertyBelt.CODEC);
        event.register(Identifier.fromNamespaceAndPath("vp", "earring"), PropertyEarring.CODEC);
        event.register(Identifier.fromNamespaceAndPath("vp", "ring"), PropertyRing.CODEC);
        event.register(Identifier.fromNamespaceAndPath("vp", "necklace"), PropertyNecklace.CODEC);
        event.register(Identifier.fromNamespaceAndPath("vp", "open"), PropertyOpen.CODEC);
        event.register(Identifier.fromNamespaceAndPath("vp", "shell"), PropertyShell.CODEC);
    }
    public record PropertyBelt() implements RangeSelectItemModelProperty {
        public static final MapCodec<PropertyBelt> CODEC = MapCodec.unit(new PropertyBelt());
        @Override public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) { return (float) (com.pyding.vp.item.accessories.BeltOfBrokenMemories.getType(stack)); }
        @Override public MapCodec<PropertyBelt> type() { return CODEC; }
    }

    public record PropertyEarring() implements RangeSelectItemModelProperty {
        public static final MapCodec<PropertyEarring> CODEC = MapCodec.unit(new PropertyEarring());
        @Override public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) { return (float) (com.pyding.vp.item.accessories.EarringOfDeadHopes.getType(stack)); }
        @Override public MapCodec<PropertyEarring> type() { return CODEC; }
    }

    public record PropertyRing() implements RangeSelectItemModelProperty {
        public static final MapCodec<PropertyRing> CODEC = MapCodec.unit(new PropertyRing());
        @Override public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) { return (float) (com.pyding.vp.item.accessories.RingOfFallenStar.getType(stack)); }
        @Override public MapCodec<PropertyRing> type() { return CODEC; }
    }

    public record PropertyNecklace() implements RangeSelectItemModelProperty {
        public static final MapCodec<PropertyNecklace> CODEC = MapCodec.unit(new PropertyNecklace());
        @Override public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) { return (float) (com.pyding.vp.item.accessories.NecklaceOfTorturedDreams.getType(stack)); }
        @Override public MapCodec<PropertyNecklace> type() { return CODEC; }
    }

    public record PropertyOpen() implements RangeSelectItemModelProperty {
        public static final MapCodec<PropertyOpen> CODEC = MapCodec.unit(new PropertyOpen());
        @Override public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) { return (float) (com.pyding.vp.util.VPUtil.getNbtI(stack, "VPOpen")); }
        @Override public MapCodec<PropertyOpen> type() { return CODEC; }
    }

    public record PropertyShell() implements RangeSelectItemModelProperty {
        public static final MapCodec<PropertyShell> CODEC = MapCodec.unit(new PropertyShell());
        @Override public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) { return (float) (com.pyding.vp.util.VPUtil.getNbtI(stack, "VPSType")); }
        @Override public MapCodec<PropertyShell> type() { return CODEC; }
    }
}
