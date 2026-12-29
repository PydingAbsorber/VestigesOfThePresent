package com.pyding.vp.item;


import com.pyding.vp.capability.VestigeCap;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.ItemAnimationPacket;
import com.pyding.vp.util.GradientUtil;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class VipActivator extends Item {
    public VipActivator(Properties p_41383_) {
        super(p_41383_);
    }

    long day = 24*60*60*1000;

    @Override
    public net.minecraft.world.InteractionResult use(Level level, Player player, InteractionHand p_41434_) {
        ItemStack stack = player.getItemInHand(p_41434_);
        if(VPUtil.hasUUID(stack, "VPPlayer") && VPUtil.getNbtU(stack, "VPPlayer").compareTo(player.getUUID()) != 0){
            player.sendSystemMessage(Component.literal("It's not yours."));
            return super.use(level, player, p_41434_);
        }
        VestigeCap cap = VPUtil.getCap(player);
        cap.setVip((day*VPUtil.getNbtI(stack, "VPDays"))+System.currentTimeMillis());
        cap.sync(player);
        if(player instanceof ServerPlayer serverPlayer)
            PacketHandler.sendToClient(new ItemAnimationPacket(stack),serverPlayer);
        stack.split(1);
        VPUtil.play(player, SoundEvents.TOTEM_USE);
        VPUtil.play(player, SoundRegistry.SUCCESS.get());
        VPUtil.spawnParticles(player, ParticleTypes.GLOW, player.getX(), player.getY(), player.getZ(), 8, 0, 0, 0);
        return super.use(level, player, p_41434_);
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel p_41405_, Entity entity, net.minecraft.world.entity.EquipmentSlot p_41407_) {
        if(entity instanceof Player player && !VPUtil.getNbtB(stack, "VPTrade") && !player.isCreative() && !VPUtil.hasUUID(stack, "VPPlayer"))
            VPUtil.setNbt(stack,"VPPlayer",player.getUUID());
        super.inventoryTick(stack, p_41405_, entity, p_41407_);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> components, TooltipFlag flag) {
        //stack.setHoverName(GradientUtil.goldenGradient(stack.getHoverName().getString()));
        components.accept(GradientUtil.goldenGradient(Component.translatable("item.vip.desc1",VPUtil.getNbtI(stack, "VPDays")).getString()));
        components.accept(GradientUtil.goldenGradient(Component.translatable("item.vip.desc2").getString()).copy().append(GradientUtil.stellarGradient("Stellar")));
        components.accept(GradientUtil.goldenGradient(Component.translatable("item.vip.desc2.2").getString()));
        if(VPUtil.hasUUID(stack, "VPPlayer"))
            components.accept(Component.translatable("item.vip.desc3").withStyle(ChatFormatting.DARK_RED));
        super.appendHoverText(stack, context, vpTooltipDisplay, components, flag);
    }

    public static class BackupData {
        public List<ItemStack> main;
        public List<ItemStack> armor;
        public List<ItemStack> offhand;
        public int exp;
        public int expPoints;
    }

    private static final List<net.minecraft.world.entity.EquipmentSlot> VIP_ARMOR_SLOTS = List.of(net.minecraft.world.entity.EquipmentSlot.FEET, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.HEAD);

    private static final String KEEP_TAG = "VPVipKeepInventory";
    private static final Map<UUID, BackupData> backups = new HashMap<>();

    public static void saveInventory(Player player) {
        BackupData data = new BackupData();

        data.main = new ArrayList<>();
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            data.main.add(stack.copy());
        }
        data.armor = new ArrayList<>();
        for (var slot : VIP_ARMOR_SLOTS) {
            data.armor.add(player.getItemBySlot(slot).copy());
        }
        data.offhand = new ArrayList<>();
        data.offhand.add(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND).copy());
        if(player instanceof ServerPlayer serverPlayer) {
            data.exp = serverPlayer.experienceLevel;
            data.expPoints = (int)(serverPlayer.experienceProgress*serverPlayer.getXpNeededForNextLevel());
        }
        backups.put(player.getUUID(), data);
        player.getPersistentData().putBoolean(KEEP_TAG, true);
    }

    public static void discardBackup(Player player) {
        backups.remove(player.getUUID());
        player.getPersistentData().remove(KEEP_TAG);
    }

    public static void loadInventory(Player oldPlayer, Player newPlayer){
        // The in-memory backup is gone if the server restarted before respawn, but the dead player still holds the items.
        if (!backups.containsKey(oldPlayer.getUUID()) && oldPlayer.getPersistentData().getBooleanOr(KEEP_TAG, false))
            saveInventory(oldPlayer);
        BackupData data = backups.get(oldPlayer.getUUID());
        if (data != null) {
            for (int i = 0; i < data.main.size(); i++) {
                if (i < newPlayer.getInventory().getNonEquipmentItems().size()) {
                    newPlayer.getInventory().setItem(i, data.main.get(i).copy());
                }
            }
            for (int i = 0; i < data.armor.size(); i++) {
                if (i < VIP_ARMOR_SLOTS.size()) {
                    newPlayer.setItemSlot(VIP_ARMOR_SLOTS.get(i), data.armor.get(i).copy());
                }
            }
            for (int i = 0; i < data.offhand.size(); i++) {
                if (i < 1) {
                    newPlayer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, data.offhand.get(i).copy());
                }
            }
            if(newPlayer instanceof ServerPlayer serverPlayer){
                serverPlayer.setExperienceLevels(data.exp);
                serverPlayer.setExperiencePoints(data.expPoints);
            }
            backups.remove(oldPlayer.getUUID());
        }
    }
}
