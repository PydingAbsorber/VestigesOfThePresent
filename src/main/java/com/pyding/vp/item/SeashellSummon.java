package com.pyding.vp.item;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.entity.ModEntities;
import com.pyding.vp.entity.SillySeashell;
import com.pyding.vp.util.VPUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class SeashellSummon extends Item {
    public SeashellSummon(Properties p_41383_) {
        super(p_41383_);
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return net.minecraft.world.InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        SillySeashell shell = new SillySeashell(ModEntities.SEASHELL.get(), level);
        if (!VPUtil.placeAquaticEntity(shell, player.position(), 30) || !level.addFreshEntity(shell)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("vp.seashell.no_water"));
            return net.minecraft.world.InteractionResult.FAIL;
        }
        if (!player.isCreative()) stack.shrink(1);
        VPUtil.play(player, SoundRegistry.BUBBLEPOP.get(), shell.getX(), shell.getY(), shell.getZ(), 0.4f);
        return net.minecraft.world.InteractionResult.SUCCESS_SERVER;
    }
}
