package com.pyding.vp.item.vestiges;

import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.ParticlePacket;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import top.theillusivec4.curios.api.SlotContext;

import java.util.UUID;

public class Treasure extends Vestige{
    public Treasure(){
        super(com.pyding.vp.item.ModItems.properties("treasure").stacksTo(1));
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(26, ChatFormatting.GOLD, 3, 60, 1, 145, 3, 20, true, stack);
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.setNbt(stack,"VPTicks",player.tickCount);
        VPUtil.setNbt(stack,"VPEarthquake",0);
        super.doSpecial(seconds, player, level, stack);
    }

    public int getRadius(ItemStack stack){
        return Math.min(10,Math.max(0,VPUtil.getNbtI(stack, "VPRadius")));
    }

    @Override
    public void whileSpecial(Player player, ItemStack stack) {
        if((player.tickCount-VPUtil.getNbtI(stack, "VPTicks")) % 20 == 0){
            int earthquake = VPUtil.getNbtI(stack, "VPEarthquake");
            if(earthquake < 6)
                VPUtil.setNbt(stack,"VPEarthquake",earthquake+1);
            for(LivingEntity entity: VPUtil.getAbilityEntities(player,Math.max(1,3 * earthquake),Math.max(1,earthquake),Math.max(1,3 * earthquake),true,2,stack)){
                if(entity != player) {
                    VPUtil.dealDamage(entity,player,player.damageSources().inWall(),VPUtil.scalePower((float)player.getArmorValue()*(4+earthquake),26,player),2,true);
                }
            }
            if (player instanceof ServerPlayer serverPlayer && holdsPickaxe(player)) {
                createOvalHoleUnderPlayer(serverPlayer, Math.max(1,3 * earthquake), Math.max(1,earthquake));
            }
        }
        super.whileSpecial(player, stack);
    }

    @Override
    public void whileUltimate(Player player, ItemStack stack) {
        int radius = VPUtil.getNbtI(stack, "VPRadiusOst");
        while (radius >= 10){
            radius -= 10;
            VPUtil.setNbt(stack,"VPRadius", (VPUtil.getNbtI(stack, "VPRadius") + 1));
        }
        VPUtil.setNbt(stack,"VPRadiusOst",radius);
        super.whileUltimate(player, stack);
    }

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.setNbt(stack,"VPRadius",0);
        VPUtil.setNbt(stack,"VPRadiusOst",0);
        super.doUltimate(seconds, player, level, stack);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        super.curioTick(slotContext, stack);
        if(slotContext.entity() instanceof ServerPlayer serverPlayer){
            // stacks made before the ultimate was shortened keep the old duration
            if (ultimateDurationBase(stack) != ULTIMATE_TIME) {
                setUltimateDurationBase(ULTIMATE_TIME, stack);
                applyBonus(stack, serverPlayer);
            }
            continueDigging(serverPlayer);
        }
        if(slotContext.entity() instanceof Player player && player.tickCount % 20 == 0){
            if(holdsPickaxe(player)){
                float armor = VPUtil.scalePower(getOres(player)/20,26,player);
                float tough = VPUtil.scalePower(getMinerals(player)/32,26,player);
                player.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.ARMOR,armor, AttributeModifier.Operation.ADD_VALUE,"vp.treasure.armor"));
                player.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.ARMOR_TOUGHNESS,tough, AttributeModifier.Operation.ADD_VALUE,"vp.treasure.armor_tough"));
            } else {
                VPUtil.removeAttributeModifier(player,Attributes.ARMOR,"vp.treasure.armor");
                VPUtil.removeAttributeModifier(player,Attributes.ARMOR_TOUGHNESS,"vp.treasure.armor_tough");
            }
        }
    }

    private static final long ULTIMATE_TIME = 20 * 1000L;
    /** A full radius is 9261 blocks, so they are broken in portions. */
    private static final int BLOCKS_PER_TICK = 600;
    private static final java.util.Map<ServerPlayer, DigJob> DIG_JOBS = new java.util.WeakHashMap<>();
    private static boolean digging;

    private record DigJob(ServerLevel level, float hardness, java.util.ArrayDeque<BlockPos> blocks) {}

    private static boolean holdsPickaxe(Player player) {
        return player.getMainHandItem().is(net.minecraft.tags.ItemTags.PICKAXES) || player.getOffhandItem().is(net.minecraft.tags.ItemTags.PICKAXES);
    }

    /** True while the vestige itself breaks blocks: those must not start a new area. */
    public static boolean isDigging() {
        return digging;
    }

    public static void dig(ServerPlayer player, BlockPos center, float hardness, int radius) {
        if (radius <= 0 || !(player.level() instanceof ServerLevel level)) return;
        java.util.List<BlockPos> blocks = new java.util.ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x != 0 || y != 0 || z != 0) blocks.add(center.offset(x, y, z));
                }
            }
        }
        blocks.sort(java.util.Comparator.comparingDouble(pos -> pos.distSqr(center)));
        DIG_JOBS.put(player, new DigJob(level, hardness, new java.util.ArrayDeque<>(blocks)));
        continueDigging(player);
    }

    private static void continueDigging(ServerPlayer player) {
        DigJob job = DIG_JOBS.get(player);
        if (job == null || digging) return;
        if (job.level() != player.level() || !player.isAlive()) {
            DIG_JOBS.remove(player);
            return;
        }
        digging = true;
        try {
            for (int i = 0; i < BLOCKS_PER_TICK && !job.blocks().isEmpty(); i++) {
                ItemStack tool = player.getMainHandItem();
                // a big area must not eat the whole pickaxe
                if (tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= 2) {
                    job.blocks().clear();
                    break;
                }
                BlockPos pos = job.blocks().poll();
                if (!job.level().isLoaded(pos) || job.level().isEmptyBlock(pos)) continue;
                BlockState state = job.level().getBlockState(pos);
                float speed = state.getDestroySpeed(job.level(), pos);
                if (speed >= 0 && Math.abs(speed - job.hardness()) <= 1.5f && player.hasCorrectToolForDrops(state))
                    player.gameMode.destroyBlock(pos);
            }
        } finally {
            digging = false;
        }
        if (job.blocks().isEmpty()) DIG_JOBS.remove(player);
    }

    public static float getOres(Player player){
        float ores = 0;
        for(ItemStack stack: player.getInventory().getNonEquipmentItems()){
            if(VPUtil.getOres().contains(stack.getItem().getDescriptionId()))
                ores += stack.getCount();
        }
        return ores;
    }

    public static float getMinerals(Player player){
        float ores = 0;
        for(ItemStack stack: player.getInventory().getNonEquipmentItems()){
            if(com.pyding.vp.item.MineralCluster.getDrops().contains(stack.getItem()) && stack.getMaxStackSize() > 1 && !VPUtil.getOres().contains(stack.getItem().getDescriptionId()))
                ores += stack.getCount();
        }
        return ores;
    }

    public static void createOvalHoleUnderPlayer(ServerPlayer player, int radius, int depth) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos playerPos = player.blockPosition();
        BlockPos center = playerPos.below();
        int minX = center.getX() - radius;
        int maxX = center.getX() + radius;
        int minZ = center.getZ() - radius;
        int maxZ = center.getZ() + radius;
        int minY = Math.max(level.getMinY(), center.getY() - depth);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (isPointInEllipse(x, z, center.getX(), center.getZ(), radius, radius)) {
                    digColumnToDepth(level, new BlockPos(x, center.getY(), z), minY,player);
                }
            }
        }
        spawnDestructionEffects(level, center, radius, player);
    }

    private static boolean isPointInEllipse(int x, int z, int centerX, int centerZ,
                                            int radiusX, int radiusZ) {
        double dx = (x - centerX) / (double) radiusX;
        double dz = (z - centerZ) / (double) radiusZ;
        return dx * dx + dz * dz <= 1.0;
    }

    private static void digColumnToDepth(ServerLevel level, BlockPos topPos, int minY,ServerPlayer serverPlayer) {
        for (int y = topPos.getY(); y >= minY; y--) {
            BlockPos currentPos = new BlockPos(topPos.getX(), y, topPos.getZ());
            BlockState state = level.getBlockState(currentPos);
            if (state.is(Blocks.BEDROCK)) {
                break;
            }
            if (!state.isAir()) {
                level.playSound(null, currentPos, state.getSoundType().getBreakSound(),
                        SoundSource.BLOCKS, 0.8F, 1.0F);
                serverPlayer.gameMode.destroyBlock(currentPos);
            }
        }
    }

    private static void spawnDestructionEffects(ServerLevel level, BlockPos center, int radius, ServerPlayer serverPlayer) {
        for (int i = 0; i < 360; i += 15) {
            double angle = Math.toRadians(i);
            double x = center.getX() + radius * Math.cos(angle);
            double z = center.getZ() + radius * Math.sin(angle);
            level.sendParticles(ParticleTypes.POOF,
                    x, center.getY() + 1, z,
                    10, 0.5, 0.1, 0.5, 0.05);
        }
        PacketHandler.sendToClient(new ParticlePacket(666,center.getX(), center.getY(), center.getZ(), 0, 0, 0),serverPlayer);
    }
}
