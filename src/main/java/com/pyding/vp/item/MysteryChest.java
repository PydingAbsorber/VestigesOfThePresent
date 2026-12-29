package com.pyding.vp.item;

import net.minecraft.core.Holder;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.capability.VestigeCapProvider;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.client.MysteryChestScreen;
import com.pyding.vp.client.MysteryDropScreen;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MysteryChest extends Item {
    public MysteryChest(Properties p_41383_) {
        super(p_41383_);
    }

    public MysteryChest() {
        super(new Properties().stacksTo(64));
    }

    public static List<ItemStack> commonItems = new ArrayList<>();
    public static List<ItemStack> rareItems = new ArrayList<>();
    public static List<ItemStack> mythicItems = new ArrayList<>();
    public static List<ItemStack> legendaryItems = new ArrayList<>();
    public static double commonChance = 0;
    public static double rareChance = 0;
    public static double mythicChance = 0;
    public static double legendaryChance = 0;

    private static final Pattern COUNT_SUFFIX = Pattern.compile("(\\d+)$");
    private static volatile String cachedLootConfig;
    private static volatile int cachedItemRegistrySize = -1;

    public static synchronized void init() {
        // Parse the config once, not once per item in the registry.
        String config = ConfigHandler.lootDrops.get();
        cachedLootConfig = config;
        cachedItemRegistrySize = VPUtil.getItems().size();
        String[] segments = config.split(">", -1);
        if (segments.length < 4) return; // A malformed config must not crash a chest opening.
        List<Map<String, Integer>> entries = new ArrayList<>();
        double[] chances = new double[4];
        for (int i = 0; i < 4; ++i) {
            String[] pieces = segments[i].split("<", 2);
            if (pieces.length != 2) return;
            try {
                chances[i] = Double.parseDouble(pieces[0]);
            } catch (NumberFormatException ignored) {
                return;
            }
            Map<String, Integer> group = new HashMap<>();
            for (String id : pieces[1].split(",")) {
                List<String> part = processString(id.trim());
                if (part.get(0).isBlank()) continue;
                try {
                    group.putIfAbsent(part.get(0), Math.max(1, Integer.parseInt(part.get(1))));
                } catch (NumberFormatException ignored) {
                    // Ignore invalid entries without breaking other loot.
                }
            }
            entries.add(group);
        }
        List<ItemStack> common = new ArrayList<>();
        List<ItemStack> rare = new ArrayList<>();
        List<ItemStack> mythic = new ArrayList<>();
        List<ItemStack> legendary = new ArrayList<>();
        List<List<ItemStack>> results = List.of(common, rare, mythic, legendary);
        boolean strict = VPUtil.strictOptimization();
        for (Item item : VPUtil.getItems()) {
            String id = item.getDescriptionId();
            for (int i = 0; i < entries.size(); i++) {
                Integer amount = entries.get(i).get(id);
                if (amount != null) {
                    results.get(i).add(new ItemStack(item, amount));
                    if (strict) break;
                }
            }
        }
        commonItems = common;
        rareItems = rare;
        mythicItems = mythic;
        legendaryItems = legendary;
        commonChance = chances[0];
        rareChance = chances[1];
        mythicChance = chances[2];
        legendaryChance = chances[3];
    }

    public static void ensureInitialized() {
        if (!Objects.equals(cachedLootConfig, ConfigHandler.lootDrops.get())
                || cachedItemRegistrySize != VPUtil.getItems().size()) init();
    }

    public static List<String> processString(String input) {
        List<String> list = new ArrayList<>();
        Matcher matcher = COUNT_SUFFIX.matcher(input);
        if (matcher.find()) {
            list.add(input.substring(0, matcher.start(1)));
            list.add(matcher.group(1));
        } else {
            list.add(input);
            list.add("1");
        }
        return list;
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand p_41434_) {
        if(p_41434_ != InteractionHand.MAIN_HAND || !level.isClientSide)
            return super.use(level, player, p_41434_);
        com.pyding.vp.client.ItemScreens.mysteryChest();
        player.getCommandSenderWorld().playLocalSound(player.getX(), player.getY(), player.getZ(), SoundRegistry.CHEST_FALL.get(), SoundSource.MASTER, 1, 1, false);
        return super.use(level, player, p_41434_);
    }

    public static Map<ItemStack,String> getRandomDrop() {
        ensureInitialized();
        Random random = java.util.concurrent.ThreadLocalRandom.current();
        double roll = random.nextDouble();
        List<ItemStack> items;
        String rarity;
        if (roll <= legendaryChance) {
            items = legendaryItems;
            rarity = "legendary";
        } else if (roll <= mythicChance) {
            items = mythicItems;
            rarity = "mythic";
        } else if (roll <= rareChance) {
            items = rareItems;
            rarity = "rare";
        } else {
            items = commonItems;
            rarity = "common";
        }
        // Optional mods may not be installed, leaving a loot tier empty.
        if (items.isEmpty()) {
            items = !commonItems.isEmpty() ? commonItems
                    : !rareItems.isEmpty() ? rareItems
                    : !mythicItems.isEmpty() ? mythicItems : legendaryItems;
            if (items == commonItems) rarity = "common";
            else if (items == rareItems) rarity = "rare";
            else if (items == mythicItems) rarity = "mythic";
            else rarity = "legendary";
        }
        if (items.isEmpty()) return Map.of(new ItemStack(Items.AIR), "common");
        return Map.of(items.get(random.nextInt(items.size())).copy(), rarity);
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> components, TooltipFlag flag) {
        if(com.pyding.vp.util.ForgeCompat.readTag(stack) == null)
            VPUtil.setNbt(stack,"VPOpen",0);
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        if (Screen.hasShiftDown()){
            ensureInitialized();
            int hold = EntityData.of(player).getInt("VPHold");
            hold += 2;
            components.add(Component.literal(hold/10 + "/" + 10).withStyle(ChatFormatting.GRAY));
            if(hold >= 100) {
                Minecraft.getInstance().execute(() -> com.pyding.vp.client.ItemScreens.mysteryDrops());
                hold = 0;
            }
            EntityData.of(player).putInt("VPHold",hold);
        } else if (Screen.hasControlDown()) {
            components.add(Component.translatable("vp.mystery.desc3",(ConfigHandler.mysteryChestAdvancementChance.get()+ConfigHandler.mysteryChestAdvancementBoost.get()*VestigeCapProvider.get(player).map(cap -> cap.getAdvancements()).orElse(0))*100+"%",ConfigHandler.mysteryChestAdvancementBoost.get()*100+"%",ConfigHandler.mysteryChestChallengeChance.get()*100+"%").withStyle(ChatFormatting.GRAY));
        } else {
            components.add(Component.translatable("vp.mystery.desc").withStyle(ChatFormatting.GRAY));
            components.add(Component.translatable("vp.mystery.desc2").withStyle(ChatFormatting.GRAY));
        }
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    public void registerChick() {
        ItemProperties.register(this, ResourceLocation.fromNamespaceAndPath(VestigesOfThePresent.MODID, "open"),
                (stack, world, entity, number) -> VPUtil.getNbtI(stack,"VPOpen"));
    }
}
