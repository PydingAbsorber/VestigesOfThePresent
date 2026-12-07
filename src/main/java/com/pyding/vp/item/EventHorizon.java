package com.pyding.vp.item;

import com.pyding.vp.mixin.EntityVzlom;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class EventHorizon extends Item {
    public EventHorizon(Properties p_41383_) {
        super(p_41383_);
    }

    public EventHorizon() {
        super(com.pyding.vp.item.ModItems.properties("event_horizon").stacksTo(1));
    }

    public static void destroy(Entity entity, Player player){
        if(entity instanceof ItemEntity)
            { if (entity.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) entity.kill(serverLevel); }
        else if (entity instanceof LivingEntity livingEntity && (!VPUtil.isProtectedFromHit(player,entity) || player.getOffhandItem().is(ModItems.STELLAR.get())))
            VPUtil.deadInsideWithoutKillCredit(livingEntity, player);
        else {
            entity.discard();
        }
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level p_41432_, Player player, InteractionHand p_41434_) {
        if(!(player instanceof ServerPlayer) || !player.isCreative() || !player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
            return super.use(p_41432_, player, p_41434_);
        if(player.isCrouching()) {
            VPUtil.deadInside(player,player);
        }
        else if(player instanceof ServerPlayer serverPlayer) {
            try {
                List<Entity> list = new ArrayList<>();
                serverPlayer.level().getAllEntities().forEach(list::add);
                for(Entity entity: list){
                    if(entity != player)
                        destroy(entity,player);
                }
            } catch (Exception e) {
                player.sendSystemMessage(Component.literal(e.getMessage()).withStyle(ChatFormatting.DARK_RED));
            }
        }
        return super.use(p_41432_, player, p_41434_);
    }

    @Override
    public boolean onEntitySwing(ItemStack stack, LivingEntity swinger, InteractionHand hand) {
        if(swinger instanceof Player player && player.isCreative() && player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER) && !swinger.level().isClientSide()) {
            LivingEntity entity = null;
            for (LivingEntity livingEntity : VPUtil.ray(player, 2, 60, true)) {
                entity = livingEntity;
                break;
            }
            if(entity != null && !VPUtil.isProtectedFromHit(player,entity)){
                VPUtil.deadInside(entity, player);
            }
        }
        return super.onEntitySwing(stack, swinger, hand);
    }


    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("vp.event_horizon.desc").withStyle(ChatFormatting.GRAY));
    }
}
