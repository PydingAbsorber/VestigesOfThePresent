package com.pyding.vp.item.accessories;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.item.vestiges.Vestige;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.util.List;
import java.util.UUID;

public class Accessory extends Item implements ICurioItem {

    public Accessory(Properties properties) {
        super(properties);
    }

    public void init(ItemStack stack,Player player){
        RandomSource random = player.level().getRandom();
        int roll = random.nextInt(11);
        int type = roll == 10 ? 6 : roll / 2 + 1;
        VPUtil.setNbt(stack,"VPLvl",0);
        VPUtil.setNbt(stack,"VPType",type);
        switch (type) {
            case 1 -> VPUtil.setNbt(stack,"VPStat", (float) (VPUtil.getChance(random.nextDouble(),player)*3 + 1));
            case 2 -> VPUtil.setNbt(stack,"VPStat", (float) (VPUtil.getChance(random.nextDouble(),player)*6 + 2));
            case 3 -> VPUtil.setNbt(stack,"VPStat", (float) (VPUtil.getChance(random.nextDouble(),player)*15 + 5));
            case 4 -> VPUtil.setNbt(stack,"VPStat", (float) (VPUtil.getChance(random.nextDouble(),player)*9 + 3));
            case 5 -> VPUtil.setNbt(stack,"VPStat", (float) (VPUtil.getChance(random.nextDouble(),player)*12 + 4));
            case 6 -> VPUtil.setNbt(stack,"VPStat", 1.0F + random.nextFloat());
            default -> {
            }
        }
    }

    public boolean lvlUp(ItemStack stack, ItemStack ingredient, Player player){
        double baseChance = 0.9;
        int lvl = getLvl(stack);
        if(lvl > 0) {
            for (int i = 0; i < lvl; i++)
                baseChance *= 0.8;
        }
        RandomSource random = player.level().getRandom();
        if(random.nextDouble() < VPUtil.getChance(baseChance,player)){
            VPUtil.play(player, SoundRegistry.RUNE1.get());
            VPUtil.setNbt(stack,"VPLvl",lvl+1);
            int type = getType(stack);
            if (type >= 1 && type <= 6) {
                float bonus;
                if (ingredient.getItem() instanceof Accessory second && second.getLvl(ingredient) == 0 && getType(ingredient) == type) {
                    bonus = second.getStatAmount(ingredient);
                } else {
                    float min = getUpgradeMin(type);
                    float max = getUpgradeMax(type);
                    double roll = type == 6 ? random.nextFloat() : Math.min(1.0, Math.max(0.0, VPUtil.getChance(random.nextDouble(), player)));
                    bonus = (float) (min + (max - min) * roll);
                }
                VPUtil.setNbt(stack, "VPStat", getStatAmount(stack) + bonus);
            }
            return true;
        } else VPUtil.play(player,SoundRegistry.RUNE2.get());
        return false;
    }
    public static float getUpgradeMin(int type) {
        return switch (type) {
            case 1, 6 -> 1.0F;
            case 2 -> 2.0F;
            case 3 -> 5.0F;
            case 4 -> 3.0F;
            case 5 -> 4.0F;
            default -> 0.0F;
        };
    }

    public static float getUpgradeMax(int type) {
        return switch (type) {
            case 1 -> 4.0F;
            case 2 -> 8.0F;
            case 3 -> 20.0F;
            case 4 -> 12.0F;
            case 5 -> 16.0F;
            case 6 -> 2.0F;
            default -> 0.0F;
        };
    }

    public int getLvl(ItemStack stack){
        return VPUtil.getNbtI(stack, "VPLvl");
    }

    public static int getType(ItemStack stack){
        return VPUtil.getNbtI(stack, "VPType");
    }

    public float getStatAmount(ItemStack stack){
        return VPUtil.getNbtF(stack, "VPStat");
    }

    @Override
    public void onEquip(SlotContext slotContext, ItemStack prevStack, ItemStack stack) {
        Player player = (Player) slotContext.entity();
        if (!player.level().isClientSide()) player.getPersistentData().putBoolean("VPAcsNeedsRefresh", true);
        ICurioItem.super.onEquip(slotContext, prevStack, stack);
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        Player player = (Player) slotContext.entity();
        List<ItemStack> list = VPUtil.getVestigeList(player);
        for(ItemStack itemStack: list){
            if(itemStack.getItem() instanceof Vestige vestige){
                vestige.curioSucks(player,itemStack);
            }
        }
        if (!player.level().isClientSide()) player.getPersistentData().putBoolean("VPAcsNeedsRefresh", true);
        ICurioItem.super.onUnequip(slotContext, newStack, stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> components, TooltipFlag flag) {
        if (net.neoforged.fml.loading.FMLEnvironment.getDist() != net.neoforged.api.distmarker.Dist.CLIENT) return;
        Player player = Minecraft.getInstance().player;
        int set = player == null ? 0 : VPUtil.getSet(player);
        if(flag.hasShiftDown()){
            components.accept(Component.translatable("vp.acs.types"));
        } else if (flag.hasControlDown()){
            components.accept(Component.translatable("vp.acs.sets").withStyle(ChatFormatting.DARK_PURPLE));
            for(int i = 1; i <= 12; i++){
                if(set > 0 && set == i)
                    components.accept(Component.translatable("vp.acs.set."+i).withStyle(ChatFormatting.GREEN));
                else components.accept(Component.translatable("vp.acs.set."+i).withStyle(ChatFormatting.GRAY));
            }
        } else if (flag.hasAltDown()){
            components.accept(Component.translatable("vp.acs.upgrade"));
        }
        else {
            components.accept(Component.translatable("vp.acs.lvl").append(Component.literal(" "+getLvl(stack)).withStyle(ChatFormatting.LIGHT_PURPLE)).withStyle(ChatFormatting.DARK_PURPLE));
            if(getType(stack) > 0) {
                if(getType(stack) < 3)
                    components.accept(Component.translatable("vp.acs.stats").withStyle(ChatFormatting.DARK_PURPLE).append(Component.literal(" +" + String.format("%.1f", getStatAmount(stack))).append(Component.translatable("vp.acs.stats." + getType(stack))).withStyle(ChatFormatting.LIGHT_PURPLE)));
                else components.accept(Component.translatable("vp.acs.stats").withStyle(ChatFormatting.DARK_PURPLE).append(Component.literal(" +"+String.format("%.1f", getStatAmount(stack)) + "%").append(Component.translatable("vp.acs.stats."+getType(stack))).withStyle(ChatFormatting.LIGHT_PURPLE)));
            }
            if (VPUtil.getNbtI(stack, "VPFusionPreview") == 1) {
                int type = getType(stack);
                if (type >= 1 && type <= 6) {
                    float stat = getStatAmount(stack);
                    String suffix = type >= 3 ? "%" : "";
                    if (VPUtil.getNbtI(stack, "VPFusionMaterialLevel") == 0) {
                        components.accept(Component.translatable("vp.acs.fusion.inherit",
                                String.format("%.1f", stat + VPUtil.getNbtF(stack, "VPFusionMaterialStat")) + suffix).withStyle(ChatFormatting.GREEN));
                    } else {
                        components.accept(Component.translatable("vp.acs.fusion.range",
                                String.format("%.1f", stat + getUpgradeMin(type)) + suffix,
                                String.format("%.1f", stat + getUpgradeMax(type)) + suffix).withStyle(ChatFormatting.GREEN));
                    }
                }
                components.accept(Component.translatable("vp.acs.fusion.preview").withStyle(ChatFormatting.GRAY));
            }
            components.accept(Component.translatable("vp.acs.shift"));
            components.accept(Component.translatable("vp.acs.ctrl"));
            components.accept(Component.translatable("vp.acs.alt"));
        }
    }

    public void refreshStats(Player player){
        List<ItemStack> accessories = VPUtil.getAccessoryList(player);
        float health = 0;
        float attack = 0;
        float damage = 0;
        float heal = 0;
        float shields = 0;
        float radiance = 0;
        for (ItemStack equipped : accessories) {
            if (!(equipped.getItem() instanceof Accessory accessory)) continue;
            switch (getType(equipped)) {
                case 1 -> health += accessory.getStatAmount(equipped);
                case 2 -> attack += accessory.getStatAmount(equipped);
                case 3 -> damage += accessory.getStatAmount(equipped);
                case 4 -> heal += accessory.getStatAmount(equipped);
                case 5 -> shields += accessory.getStatAmount(equipped);
                case 6 -> radiance += accessory.getStatAmount(equipped);
                default -> { }
            }
        }
        VPUtil.setAccessoryRadianceBonus(player, radiance);
        VPUtil.removeAttributeModifier(player, Attributes.MAX_HEALTH, "vp_accessory.health");
        VPUtil.removeAttributeModifier(player, Attributes.MAX_HEALTH, "vp_accessory.radiance_health");
        VPUtil.removeAttributeModifier(player, Attributes.ATTACK_DAMAGE, "vp_accessory.attack");
        if (health != 0)
            player.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(
                    Attributes.MAX_HEALTH, health, AttributeModifier.Operation.ADD_VALUE, "vp_accessory.health"));
        if (attack != 0)
            player.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(
                    Attributes.ATTACK_DAMAGE, attack, AttributeModifier.Operation.ADD_VALUE, "vp_accessory.attack"));
        if (VPUtil.getSet(player) == 12)
            player.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(
                    Attributes.MAX_HEALTH, 10.0D * radiance / 100.0D,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "vp_accessory.radiance_health"));
        if (player.isAlive() && player.getHealth() > player.getMaxHealth())
            player.setHealth(player.getMaxHealth());
        player.getPersistentData().putFloat("VPAcsDamage", damage);
        player.getPersistentData().putFloat("VPAcsHeal", heal);
        player.getPersistentData().putFloat("VPAcsShields", shields);
        if (!player.level().isClientSide()) {
            for (ItemStack vestigeStack : VPUtil.getVestigeList(player)) {
                if (vestigeStack.getItem() instanceof Vestige vestige) vestige.applyBonus(vestigeStack, player);
            }
        }
    }
}
