package com.pyding.vp.client;

import org.joml.Matrix3x2fStack;
import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.entity.SillySeashell;
import com.pyding.vp.entity.VortexEntity;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.Vortex;
import com.pyding.vp.item.vestiges.Catalyst;
import com.pyding.vp.item.vestiges.Vestige;
import com.pyding.vp.util.ClientConfig;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.neoforge.client.gui.GuiLayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

import static com.pyding.vp.VestigesOfThePresent.MODID;

public class ShieldOverlay {
    private static final Identifier HEALDEBT = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/heal_debt.png");
    private static final Identifier SHIELD = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/shield.png");
    private static final Identifier OVER_SHIELD = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/overshield.png");
    private static final Identifier HEAL1 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/heal1.png");
    private static final Identifier HEAL2 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/heal2.png");
    private static final Identifier HEAL3 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/heal3.png");
    private static final Identifier ORCHESTRA = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/orchestra.png");
    private static final Identifier NOTE1 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/note1.png");
    private static final Identifier NOTE2 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/note2.png");
    private static final Identifier NOTE3 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/note3.png");
    private static final Identifier NOTE4 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/note4.png");
    private static final Identifier NOTE5 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/note5.png");
    private static final Identifier NOTE6 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/note6.png");
    private static final Identifier NOTE7 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/note7.png");
    private static final Identifier NOTE8 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/note8.png");
    private static final Identifier SOUL = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/soul.png");
    private static final Identifier ULT = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/ult.png");
    private static final Identifier ULT1 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/ult1.png");
    private static final Identifier ULT2 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/ult2.png");
    private static final Identifier ULT3 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/ult3.png");
    private static final Identifier ULT4 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/ult4.png");
    private static final Identifier ULT5 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/ult5.png");
    private static final Identifier ULT6 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/ult6.png");
    private static final Identifier ULT7 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/ult7.png");
    private static final Identifier ULT8 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/ult8.png");
    private static final Identifier ULT9 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/ult9.png");
    private static final Identifier ULT10 = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,
            "textures/gui/ult10.png");

    public static Identifier getNote(int number) {
        return switch (number) {
            case 1 -> NOTE1;
            case 2 -> NOTE2;
            case 3 -> NOTE3;
            case 4 -> NOTE4;
            case 5 -> NOTE5;
            case 6 -> NOTE6;
            case 7 -> NOTE7;
            case 8 -> NOTE8;
            default -> ORCHESTRA;
        };
    }

    public static Identifier getUlt(int number) {
        return switch (number) {
            case 1 -> ULT1;
            case 2 -> ULT2;
            case 3 -> ULT3;
            case 4 -> ULT4;
            case 5 -> ULT5;
            case 6 -> ULT6;
            case 7 -> ULT7;
            case 8 -> ULT8;
            case 9 -> ULT9;
            case 10 -> ULT10;
            default -> ULT;
        };
    }

    public static final GuiLayer HUD_SHIELD = (GuiGraphicsExtractor guiGraphics, DeltaTracker partialTick) -> {
        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        int x = width / 2;
        int y = height-6;

        Player player = Minecraft.getInstance().player;
        Font fontRenderer = Minecraft.getInstance().font;
        List<ItemStack> vestiges = VPUtil.getVestigeList(player);
        int centerHeight = y - 230;
        if(vestiges.size() > 0){
            for(int i = 0; i < vestiges.size(); i++){
                if(vestiges.get(i).getItem() instanceof Vestige vestige){
                    ItemStack stack = vestiges.get(i);
                    int vestigeNumber = vestige.vestigeNumber;
                    if(vestigeNumber == 0)
                        continue;
                    guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, getTexture(vestigeNumber),x+(130+i*40),y-22, 0, 0, 16, 16,
                            16, 16);
                    int currentChargeSpecial = VPUtil.getNbtI(stack,"VPCurrentChargeSpecial");
                    int currentChargeUltimate = VPUtil.getNbtI(stack,"VPCurrentChargeUltimate");
                    long timeUlt = VPUtil.getNbtL(stack,"VPTimeUlt");
                    guiGraphics.text(fontRenderer, ""+currentChargeSpecial, x+(150+i*40), y-24, VPPortGui.legacyTextColor(vestige.color.getColor()));
                    guiGraphics.text(fontRenderer, ""+currentChargeUltimate, x+(150+i*40), y-15, VPPortGui.legacyTextColor(vestige.color.getColor()));
                    //fontRenderer.draw(poseStack, ""+vestige.currentChargeSpecial, x+(150+i*40),y-24, vestige.color.getColor());
                    //fontRenderer.draw(poseStack, ""+vestige.currentChargeUltimate, x+(150+i*40),y-15, vestige.color.getColor());
                    String info = "";
                    if(vestigeNumber == 3){
                        info = String.valueOf(player.getPersistentData().getIntOr("VPGravity", 0));
                    }
                    if(vestigeNumber == 5 && vestige.isSpecialActive(stack)){
                        if(vestige.isStellar(vestiges.get(i)))
                            info = ((int)VPUtil.scalePower(VPUtil.missingHealth(player)*8,5,player) + "%");
                        else info = ((int)VPUtil.scalePower(VPUtil.missingHealth(player)*4,5,player) + "%");
                    }
                    if(vestigeNumber == 6){
                        info = String.valueOf((int)player.getPersistentData().getFloatOr("VPSaturation", 0.0F));
                    }
                    if(vestigeNumber == 7){
                        info = String.valueOf(player.getPersistentData().getIntOr("VPMadness", 0));
                    }
                    if(vestigeNumber == 9){
                        info = VPUtil.getNbtI(stack,"VPKills")+"";
                    }
                    if(vestigeNumber == 11){
                        info = String.valueOf((int)VPUtil.getNbtF(stack,"VPArmor"));
                    }
                    if(vestigeNumber == 15){
                        info = String.valueOf(player.getPersistentData().getIntOr("VPDevourerHits", 0));
                    }
                    if(vestigeNumber == 16){
                        info = ((int)player.getPersistentData().getFloatOr("VPHealResFlower", 0.0F) + "%");
                    }
                    if(vestigeNumber == 17 && vestige.isStellar(vestiges.get(i)) && vestige instanceof Catalyst catalyst){
                        info = (player.getPersistentData().getIntOr("VPDebuffDefence", 0) + "");
                    }
                    if(vestigeNumber == 18){
                        info = String.valueOf(VPUtil.getNbtI(stack,"VPStatic"));
                    }
                    if(vestigeNumber == 19){
                        info = ((int)player.getPersistentData().getFloatOr("VPTrigonBonus", 0.0F) + "%");
                    }
                    if(vestigeNumber == 23){
                        info = (player.getPersistentData().getIntOr("VPLures", 0) + "");
                    }
                    if(vestigeNumber == 24){
                        info = (player.getPersistentData().getIntOr("VPWhirlpool", 0) + "");
                    }
                    if(vestigeNumber == 25){
                        info = (player.getPersistentData().getIntOr("VPArchdamage", 0) + "");
                    }
                    String durationUlt = "";
                    String durationSpecial = "";
                    int[] ultTime = {1,2,4,8,12,13,22,26};
                    for(int id: ultTime){
                        if(id == vestigeNumber){
                            int number = Math.round(timeUlt-System.currentTimeMillis())/1000;
                            if(number > 0)
                                durationUlt = String.valueOf(number);
                        }
                    }
                    if(!info.isEmpty())
                        guiGraphics.text(fontRenderer, ""+info, x+(132+i*40), y-33, VPPortGui.legacyTextColor(vestige.color.getColor()));
                    if(!durationSpecial.isEmpty())
                        guiGraphics.text(fontRenderer, ""+durationSpecial, x+(132+i*40), y-33, VPPortGui.legacyTextColor(0x00BFFF));
                    if(!durationUlt.isEmpty())
                        guiGraphics.text(fontRenderer, ""+durationUlt, x+(132+i*40), y-33, VPPortGui.legacyTextColor(0x9932CC));
                    info = "";
                    if(vestigeNumber == 15){
                        int show = player.getPersistentData().getIntOr("VPDevourerShow", 0);
                        if(show > 0)
                            guiGraphics.text(fontRenderer, ""+show, x+(132+i*40), y-43, VPPortGui.legacyTextColor(0x54717B));
                    }
                    if(vestigeNumber == 13 || vestigeNumber == 18){
                        int number = Math.round(timeUlt-System.currentTimeMillis())/1000;
                        if(number > 0)
                            info = String.valueOf(number);
                    }
                    if(vestigeNumber == 7){
                        int number = Math.round(timeUlt-System.currentTimeMillis())/1000;
                        if(number > 0)
                            info = String.valueOf(number);
                    }
                    if(vestigeNumber == 12){
                        int number = Math.round(timeUlt-System.currentTimeMillis())/1000;
                        if(number > 0)
                            info = String.valueOf(number);
                    }
                    if(vestigeNumber == 11) {
                        long time = (player.getPersistentData().getLongOr("VPArmorAdapt", 0L)-System.currentTimeMillis())/1000;
                        if (time > 0)
                            info = time+"";
                    }
                    if(vestigeNumber == 26 && !durationUlt.isEmpty()){
                        info = (VPUtil.getNbtI(stack,"VPRadius") + "");
                    }
                    if(!info.isEmpty())
                        guiGraphics.text(fontRenderer, ""+info, x+(132+i*40), y-43, VPPortGui.legacyTextColor(0x9932CC));
                    //fontRenderer.draw(poseStack, ""+info, x+(132+i*40),y-30, vestige.color.getColor());
                    if(vestigeNumber == 22){
                        int sizeX = 20;
                        int sizeY = 20;
                        int pictureSizeX = 20;
                        int pictureSizeY = 20;
                        if(player.getPersistentData().getLongOr("VPOrchestra", 0L) > System.currentTimeMillis()){
                            long song = player.getPersistentData().getLongOr("VPOrchestra", 0L);
                            long duration = Math.round(song - System.currentTimeMillis()) / 1000;

                            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, ORCHESTRA, x + (132 + i * 40), y - (70), 0, 0, sizeX, sizeY,
                                    pictureSizeX, pictureSizeY);
                            guiGraphics.text(fontRenderer, "" + duration, x + (132 + i * 33), y - (43), VPPortGui.legacyTextColor(0x9932CC));

                        } else {
                            for (int s = 1; s < 9; s++) {
                                long song = player.getPersistentData().getLongOr("VPLyra" + s, 0L);
                                long duration = Math.round(song - System.currentTimeMillis()) / 1000;
                                int moveY = 0;
                                int moveX = s * 20;
                                if (s > 4) {
                                    moveY = 30;
                                    moveX = (s-4) * 20;
                                }
                                int xPos = x - moveX + (183 + i * 40);
                                if (duration > 0) {

                                    guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, getNote(s), xPos, y - (70 + moveY), 0, 0, sizeX, sizeY,
                                            pictureSizeX, pictureSizeY);
                                    guiGraphics.text(fontRenderer, "" + duration, xPos, y - (43 + moveY), VPPortGui.legacyTextColor(0x9932CC));
                                }
                            }
                        }
                    }
                    int radiance = (int)(vestige.getRadiance(stack) / vestige.getMaxRadiance(stack) * 10);
                    if(currentChargeUltimate == vestige.ultimateCharges(stack))
                        radiance = 10;

                    int size = 24;
                    guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, getUlt(radiance), x+(126+i*40),y-14, 0, 0, size, size,
                            size, size);
                }
            }
        }

        float targetShield = player.getPersistentData().getFloatOr("VPRender1", 0.0F);
        float targetOverShield = player.getPersistentData().getFloatOr("VPRender2", 0.0F);
        float targetHealingDebt = player.getPersistentData().getFloatOr("VPRender3", 0.0F);
        String targetSoul = player.getPersistentData().getStringOr("VPRender4", "");
        LivingEntity target = null;
        for(Object o : VPUtil.rayClass(Entity.class,player,3,20,true)){
            if(o instanceof LivingEntity livingEntity)
                target = livingEntity;
            if(o instanceof VortexEntity vortexEntity){
                String current = (vortexEntity.getPersistentData().getStringOr("VPVortexList", ""));
                String max = "";
                for(ItemStack stack: Vortex.getItems()){
                    max += stack.getItem().getDescriptionId() + ",";
                }
                int currentNumber = 0;
                int maxNumber = 0;
                List<String> listMax = new ArrayList<>();
                List<String> listCurrent = new ArrayList<>();
                if(!current.isEmpty()) {
                    for (String name : current.split(",")) {
                        currentNumber++;
                        listCurrent.add(name.trim());
                    }
                }
                for(String name: max.split(",")) {
                    maxNumber++;
                    listMax.add(name.trim());
                }
                listMax.removeAll(listCurrent);
                guiGraphics.text(fontRenderer, currentNumber + " / " + maxNumber, x - 10, centerHeight +10, VPPortGui.legacyTextColor(0x9932CC));
                guiGraphics.text(fontRenderer, VPUtil.filterAndTranslate(listMax.toString(), ChatFormatting.LIGHT_PURPLE), x - 10, centerHeight +30, VPPortGui.legacyTextColor(0x9932CC));
                break;
            }
            if(o instanceof SillySeashell sillySeashell){
                int wave = sillySeashell.getPersistentData().getIntOr("VPWave", 0);
                if(wave > 0)
                    guiGraphics.text(fontRenderer, Component.translatable("vp.wave",wave), x - 15, centerHeight - 60, VPPortGui.legacyTextColor(0xA699E6));
            }
        }
        if(targetOverShield > 0){
            int sizeX = 20;
            int sizeY = 20;
            int pictureSizeX = 20;
            int pictureSizeY = 20;

            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, OVER_SHIELD, x - 10, centerHeight, 0, 0, sizeX, sizeY,
                    pictureSizeX, pictureSizeY);
            int move = (int) Math.floor(Math.log10(targetOverShield))*2 + 1;
            guiGraphics.text(fontRenderer, ""+Math.round(targetOverShield * 100.0f) / 100.0f, x - (10 + move), centerHeight - 9, VPPortGui.legacyTextColor(0x9932CC));
            if(targetShield > 0)
                guiGraphics.text(fontRenderer, ""+Math.round(targetShield * 100.0f) / 100.0f, x - (10 + move), centerHeight + 22, VPPortGui.legacyTextColor(0x808080));
        }
        else if(targetShield > 0) {
            int sizeX = 16;
            int sizeY = 16;
            int pictureSizeX = 16;
            int pictureSizeY = 16;

            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SHIELD, x - 8, centerHeight-3, 0, 0, sizeX, sizeY,
                    pictureSizeX, pictureSizeY);
            int move = (int) Math.floor(Math.log10(targetShield))*2 + 1;
            guiGraphics.text(fontRenderer, ""+Math.round(targetShield * 100.0f) / 100.0f, x - (8 + move), centerHeight + 22, VPPortGui.legacyTextColor(0x808080));
        }
        if(targetHealingDebt > 0 && target != null){
            int sizeX = 16;
            int sizeY = 16;
            int pictureSizeX = 16;
            int pictureSizeY = 16;

            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, HEALDEBT, x - (40), centerHeight-3, 0, 0, sizeX, sizeY,
                    pictureSizeX, pictureSizeY);
            int move = (int) Math.floor(Math.log10(targetHealingDebt))*2 + 1;
            guiGraphics.text(fontRenderer, (int)(targetHealingDebt/target.getMaxHealth()*100)+"%", x - (40+move), centerHeight + 22, VPPortGui.legacyTextColor(0xCE5858));
        }
        if(ClientConfig.renderSoulIntegrity.get() && !targetSoul.isEmpty() && target != null && Integer.parseInt(targetSoul.split("/")[0]) < Integer.parseInt(targetSoul.split("/")[1])
                && (VPUtil.hasVestige(ModItems.DEVOURER.get(),player) || VPUtil.hasVestige(ModItems.NIGHTMARE_DEVOURER.get(),player) || VPUtil.hasVestige(ModItems.SOULBLIGHTER.get(),player))){
            int size = 32;

            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SOUL, x + (32), centerHeight-7, 0, 0, size, size,
                    size, size);
            int move = (int) Math.floor(Math.log10(Integer.parseInt(targetSoul.split("/")[1])))*2 + 1;
            guiGraphics.text(fontRenderer, targetSoul, x + (32+move), centerHeight + 22, VPPortGui.legacyTextColor(0x808080));
        }

        if(player.isCreative() || player.isSpectator())
            return;
        float healBonus = VPUtil.getHealBonus(player);
        if(healBonus < 0) {
            healBonus *= -1;
            int sizeX = 8;
            int sizeY = 8;
            int pictureSizeX = 9;
            int pictureSizeY = 9;


            for (int i = 0; i < Math.min(10,player.getMaxHealth()/2); i++) {
                /*poseStack.pushPose();
                renderTextureFromCenter(poseStack,x - 90 + (i * sizeX - 1), y - 39,width,height,16,16,16,16,1);*/
                if (healBonus <= 30)
                    guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, HEAL1, x - 90 + (i * sizeX - 1), y - 39, 0, 0, sizeX, sizeY,
                            pictureSizeX, pictureSizeY);
                else if (healBonus <= 60)
                    guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, HEAL2, x - 90 + (i * sizeX - 1), y - 39, 0, 0, sizeX, sizeY,
                            pictureSizeX, pictureSizeY);
                else guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, HEAL3, x - 90 + (i * sizeX - 1), y - 39, 0, 0, sizeX, sizeY,
                            pictureSizeX, pictureSizeY);
            }
        }
        float healDebt = VPUtil.getHealDebt(player);
        if(healDebt > 0){
            int sizeX = 16;
            int sizeY = 16;
            int pictureSizeX = 16;
            int pictureSizeY = 16;

            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, HEALDEBT, x - (114), y - 43, 0, 0, sizeX, sizeY,
                    pictureSizeX, pictureSizeY);
            int move = (int) Math.floor(Math.log10(healDebt))*2 + 1;
            guiGraphics.text(fontRenderer, (int)(healDebt/player.getMaxHealth()*100)+"%", x - (117+ move), y - 27, VPPortGui.legacyTextColor(0xCE5858));
        }
        float overShield = VPUtil.getOverShield(player); //x больше-левее, меньше-правее, y меньше-выше, больше-ниже
        float shield = VPUtil.getShield(player);
        int soul = VPUtil.getSoulIntegrity(player);
        int maxSoul = VPUtil.getMaxSoulIntegrity(player);
        if(overShield > 0){
            int sizeX = 20;
            int sizeY = 20;
            int pictureSizeX = 20;
            int pictureSizeY = 20;

            /*poseStack.pushPose();
            renderTextureFromCenter(poseStack,x - (132+20), y - 42,width,height,16,16,16,16,1);*/
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, OVER_SHIELD, x - (132+20), y - 42, 0, 0, sizeX, sizeY,
                    pictureSizeX, pictureSizeY);
            //GuiComponent.text(poseStack, fontRenderer, "666 "+shield, x - 110, VPPortGui.legacyTextColor(y - 50), 0); same shit lol
            int move = (int) Math.floor(Math.log10(overShield))*2 + 1;
            guiGraphics.text(fontRenderer, ""+Math.round(overShield * 100.0f) / 100.0f, x - (129+20 + move), y - 51, VPPortGui.legacyTextColor(0x9932CC));
            //fontRenderer.draw(poseStack, ""+Math.round(overShield * 100.0f) / 100.0f, x - (129+20 + move), y - 51, 0x9932CC); //0x000000 for black
            if(shield > 0)
                guiGraphics.text(fontRenderer, ""+Math.round(shield * 100.0f) / 100.0f, x - (129+20 + move), y - 20, VPPortGui.legacyTextColor(0x808080));
                //fontRenderer.draw(poseStack, ""+Math.round(shield * 100.0f) / 100.0f, x - (129+20 + move), y - 20, 0x808080); //0x000000 for black
        }
        else if(shield > 0) {
            int sizeX = 20;
            int sizeY = 20;
            int pictureSizeX = 20;
            int pictureSizeY = 20;

            /*poseStack.pushPose();
            renderTextureFromCenter(poseStack,x - (130+20), y - 39,width,height,16,16,16,16,1);*/
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SHIELD, x - (130+20), y - 42, 0, 0, sizeX, sizeY,
                    pictureSizeX, pictureSizeY);
            int move = (int) Math.floor(Math.log10(shield))*2 + 1;
            guiGraphics.text(fontRenderer, ""+Math.round(shield * 100.0f) / 100.0f, x - (129+20 + move), y - 20, VPPortGui.legacyTextColor(0x808080));
            //fontRenderer.(poseStack, ""+Math.round(shield * 100.0f) / 100.0f, x - (129+20 + move), y - 20, 0x808080); //0x000000 for black
        }
        try {
            if(ClientConfig.renderSoulIntegrity.get() && ((soul < maxSoul && player.getPersistentData().getLongOr("VPSoulShow", 0L) > System.currentTimeMillis()) || VPUtil.hasVestige(ModItems.DEVOURER.get(),player) || VPUtil.hasVestige(ModItems.NIGHTMARE_DEVOURER.get(),player) || VPUtil.hasVestige(ModItems.SOULBLIGHTER.get(),player))){
                int size = 32;

                guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SOUL, x - (130+80), y - 50, 0, 0, size, size,
                        size, size);
                int move = (int) Math.floor(Math.log10(maxSoul))*2 + 1;
                guiGraphics.text(fontRenderer, soul+"/"+maxSoul, x - (129+80 + move), y - 20, VPPortGui.legacyTextColor(0x808080));
            }
        } catch (Exception ignored){

        }
    };

    private static final List<Identifier> VESTIGE_TEXTURES = List.of(
            Identifier.fromNamespaceAndPath(MODID, "textures/item/anemoculus.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/crown.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/atlas.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/killer.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/mask.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/donut_static.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/mark.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/ears.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/midas.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/anomaly.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/armor.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/book.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/prism.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/chaos.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/devourer.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/flower.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/catalyst.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/ball.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/trigon.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/soulblighter.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/rune_static.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/lyra.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/pearl_static.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/whirlpool_static.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/archlinx.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/treasure.png"),
            Identifier.fromNamespaceAndPath(MODID, "textures/item/snowflake.png")
    );
    private static final Identifier NIGHTMARE_TEXTURE = Identifier.fromNamespaceAndPath(MODID, "textures/item/n_devourer.png");
    private static final Identifier UNKNOWN_VESTIGE_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/item/barrier.png");

    public static Identifier getTexture(int vp) {
        if (vp == 666)
            return NIGHTMARE_TEXTURE;
        return vp > 0 && vp <= VESTIGE_TEXTURES.size() ? VESTIGE_TEXTURES.get(vp - 1) : UNKNOWN_VESTIGE_TEXTURE;
    }
}
