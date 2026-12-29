package com.pyding.vp.util;

import com.pyding.vp.fabric.EntityData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SmithingTemplateItem;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Vanilla challenge mode: only things registered by Minecraft itself count, both in maximums and in progress. */
public class VanillaChallenges {
    private static final String FLAG = "VPVanillaChallenges";
    private static final Set<String> CATS = Set.of("tabby", "black", "red", "siamese", "british_shorthair",
            "calico", "persian", "ragdoll", "white", "jellie", "all_black");
    /** Registered by Minecraft, but a survival player can't get them, so they would make a challenge impossible. */
    private static final Set<String> UNOBTAINABLE = Set.of(
            "entity.minecraft.giant", "entity.minecraft.illusioner", "entity.minecraft.zombie_horse",
            "effect.minecraft.luck", "effect.minecraft.unluck", "effect.minecraft.health_boost",
            "generic", "dragonBreath", "player");
    private static Set<String> ids;

    /** The server reads its config, the client reads the flag the server keeps in the synced player data. */
    public static boolean enabled(Player player) {
        return player.level().isClientSide ? EntityData.of(player).getBoolean(FLAG) : ServerConfig.vanillaChallenges.get();
    }

    /** True until {@link #update} is called after the mode was switched. */
    public static boolean changed(Player player) {
        return !EntityData.of(player).contains(FLAG)
                || EntityData.of(player).getBoolean(FLAG) != ServerConfig.vanillaChallenges.get();
    }

    /** Remembers the current mode for this player and returns true if it has changed since the last call. */
    public static boolean update(Player player) {
        if (!changed(player)) return false;
        EntityData.of(player).putBoolean(FLAG, ServerConfig.vanillaChallenges.get());
        return true;
    }

    private static Set<String> ids() {
        if (ids == null) {
            Set<String> set = new HashSet<>();
            BuiltInRegistries.ITEM.forEach(item -> {
                if (!isVanilla(BuiltInRegistries.ITEM.getKey(item))) return;
                set.add(item.getDescriptionId());
                if (item instanceof SmithingTemplateItem template
                        && VPUtil.getSmithingDescription(template).getContents() instanceof TranslatableContents contents)
                    set.add(contents.getKey());
            });
            BuiltInRegistries.BLOCK.forEach(block -> {
                if (isVanilla(BuiltInRegistries.BLOCK.getKey(block))) set.add(block.getDescriptionId());
            });
            BuiltInRegistries.ENTITY_TYPE.forEach(type -> {
                if (isVanilla(BuiltInRegistries.ENTITY_TYPE.getKey(type))) set.add(type.getDescriptionId());
            });
            BuiltInRegistries.MOB_EFFECT.forEach(effect -> {
                if (isVanilla(BuiltInRegistries.MOB_EFFECT.getKey(effect))) set.add(effect.getDescriptionId());
            });
            set.removeAll(UNOBTAINABLE);
            ids = set;
        }
        return ids;
    }

    private static boolean isVanilla(ResourceLocation key) {
        return key != null && key.getNamespace().equals("minecraft");
    }

    public static boolean isVanillaBiome(ResourceLocation key) {
        return isVanilla(key) && !key.getPath().equals("the_void");
    }

    /** Whether the element belongs to the vanilla version of the challenge. */
    public static boolean isVanilla(int challenge, String element) {
        return switch (challenge) {
            case 2 -> ids().contains(element) && contains(VPUtil.monsterList, element);
            case 15 -> ids().contains(element) && contains(VPUtil.bossList, element);
            case 3 -> VPUtil.biomeNames.stream().anyMatch(key -> key.location().getPath().equals(element) && isVanillaBiome(key.location()));
            case 8 -> CATS.contains(element);
            case 11 -> VPUtil.getDamageKinds().contains(element) && !UNOBTAINABLE.contains(element);
            // Axolotl and tropical fish variants are plain names, everything else is a translation key.
            case 24 -> element.indexOf('.') < 0 || ids().contains(element);
            default -> ids().contains(element);
        };
    }

    private static boolean contains(List<EntityType<?>> types, String id) {
        return types.stream().anyMatch(type -> type.getDescriptionId().equals(id));
    }

    public static boolean counts(int challenge, String element, Player player) {
        return !enabled(player) || isVanilla(challenge, element);
    }

    /** Removes everything that doesn't count right now from a list of challenge elements. */
    public static <T extends Collection<String>> T filter(int challenge, T elements, Player player) {
        if (enabled(player)) elements.removeIf(element -> !isVanilla(challenge, element));
        return elements;
    }

    /** How many of the elements count towards the maximum. Server only. */
    public static int count(int challenge, Collection<String> elements) {
        if (!ServerConfig.vanillaChallenges.get()) return elements.size();
        Predicate<String> vanilla = element -> isVanilla(challenge, element);
        return (int) elements.stream().filter(vanilla).distinct().count();
    }

    /** Collected progress without the elements that don't count, in the same comma separated form. */
    public static String prune(int challenge, String collected) {
        List<String> kept = new ArrayList<>();
        for (String element : collected.split(","))
            if (!element.isEmpty() && isVanilla(challenge, element)) kept.add(element);
        return kept.isEmpty() ? "" : String.join(",", kept) + ",";
    }
}
