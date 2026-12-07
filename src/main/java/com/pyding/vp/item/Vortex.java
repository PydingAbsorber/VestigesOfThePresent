package com.pyding.vp.item;

import com.pyding.vp.client.VortexScreen;
import com.pyding.vp.entity.VortexEntity;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class Vortex extends Item {
    public Vortex(Properties p_41383_) {
        super(p_41383_);
    }

    public Vortex() {
        super(com.pyding.vp.item.ModItems.properties("vortex").stacksTo(64));
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack item, Player player) {
        if(player.getY() <= -69) {
            item.shrink(1);
            VortexEntity vortexEntity = new VortexEntity(player.level(),player);
            vortexEntity.setPos(player.getX(),player.getY()-1,player.getZ());
            player.level().addFreshEntity(vortexEntity);
            return false;
        }
        return super.onDroppedByPlayer(item, player);
    }

    public static int hold = 0;
    public static List<ItemStack> items = new ArrayList<>();

    public static List<ItemStack> getItems(){
        if(items.isEmpty())
            init();
        return items;
    }

    public static void init(){
        items.clear();
        for(Item item: VPUtil.items) {
            for (String element : ConfigHandler.repairObjects.get().toString().split(",")) {
                if (item.getDescriptionId().contains(element) && !isBlackListed(element)) {
                    items.add(new ItemStack(item));
                    break;
                }
            }
        }
    }

    public static boolean isBlackListed(String element){
        for(String name : ConfigHandler.repairBlackList.get().toString().split(",")){
            if (name.equals(element)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> components, TooltipFlag flag) {
        if (net.neoforged.fml.loading.FMLEnvironment.getDist() != net.neoforged.api.distmarker.Dist.CLIENT) return;
        components.accept(Component.translatable("vp.vortex").withStyle(ChatFormatting.GRAY));
        components.accept(Component.translatable("vp.vortex.shift").withStyle(ChatFormatting.GRAY));
        if (flag.hasShiftDown()) {
            hold += 2;
            components.accept(Component.literal(hold+"/"+100).withStyle(ChatFormatting.GRAY));
            if(hold >= 100) {
                init();
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new VortexScreen()));
                hold = 0;
            }
        }
        if(hold >0)
            hold--;
        super.appendHoverText(stack, context, vpTooltipDisplay, components, flag);
    }
}
