package com.pyding.vp.client;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.client.sounds.MysteryChestMusic;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.ButtonPressPacket;
import com.pyding.vp.util.ClientConfig;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public class MysteryChestScreen extends Screen {

    private float chestY;
    private float velocityY;
    private final float gravity = 6.0F;
    private final float groundY = 0F;
    private final float bounceDamping = 0.41f;
    public static ItemStack drop;
    public static String rarity = "";
    public boolean firstDrop = false;
    float tick = 0;
    public static final int SIZE = 20;
    public static Map<ItemStack,String> randomItems = new HashMap<>();
    private float time;
    public boolean levitato = false;
    public long block = 0;

    public MysteryChestScreen() {
        super(Component.literal("Feeling lucky today?!"));
    }

    @Override
    protected void init() {
        super.init();
        this.chestY = -200f;
        this.velocityY = 0f;
        firstDrop = false;
        drop = null;
        tick = 0;
        levitato = false;
        LocalPlayer player = Minecraft.getInstance().player;
        MysteryChestMusic.open();
        if (player != null) VPUtil.setNbt(player.getMainHandItem(), "VPOpen", 0);
        int buttonSize = 32;
        int padding = 5;
        int right = this.width - padding - buttonSize;
        int top = this.height - padding - buttonSize;
        Button zoomInButton = new NiceButton(
                right - buttonSize - padding, top,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/zoom-in.png"),
                buttonSize, buttonSize,
                button -> ClientConfig.setAndSave(ClientConfig.guiScaleChest, Math.min(2.0, ClientConfig.guiScaleChest.get() + 0.1))
        );
        Button zoomOutButton = new NiceButton(
                right, top,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/zoom-out.png"),
                buttonSize, buttonSize,
                button -> ClientConfig.setAndSave(ClientConfig.guiScaleChest, Math.max(0.1, ClientConfig.guiScaleChest.get() - 0.1))
        );
        this.addRenderableWidget(zoomInButton);
        this.addRenderableWidget(zoomOutButton);
    }

    @Override
    public void tick() {
        super.tick();
        velocityY += gravity;
        chestY += velocityY;
        if (chestY > groundY) {
            chestY = groundY;
            firstDrop = true;
            velocityY = -velocityY * bounceDamping;
            if (Math.abs(velocityY) < 0.1f) {
                velocityY = 0f;
            }
        }
        if(chestY == groundY && drop == null) {
            firstDrop = true;
            if(new Random().nextDouble() < 0.02)
                this.velocityY = -24f;
        }
    }



    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {

        time += partialTick * 0.015f;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        ItemStack chest = player.getMainHandItem();
        float scaleMultiplier = (float) (ClientConfig.guiScaleChest.get()+0f);
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        float scale = SIZE*scaleMultiplier;
        var poseStack = guiGraphics.pose();
        poseStack.pushMatrix();
        poseStack.translate((float)(centerX - 8*scale), (float)(centerY - 8*scale + chestY));
        poseStack.scale((float)(scale), (float)(scale));
        guiGraphics.item(chest, 0, 0);
        poseStack.popMatrix();
        if(drop != null && Minecraft.getInstance().player != null){
            if(tick == 0)
                tick = player.tickCount;
            float localTick = Math.max(0, player.tickCount - tick);
            if(localTick % 2 == 0)
                VPUtil.setNbt(chest,"VPOpen",(int) Math.min(3,localTick/2));
            scale = 5*scaleMultiplier;
            float x = -80;
            float y = -120 + chestY;
            float jumpDuration = 9.0f;
            float fallDuration = 6.0f;
            float yVelocity;
            float xVelocity;
            Random random = new Random((long)tick);
            float xMove = Math.min(jumpDuration+fallDuration+3,localTick)/10;
            if(random.nextDouble() < 0.5)
                xVelocity = Mth.lerp(Mth.sqrt(xMove), x, x - random.nextInt(Math.max(1, this.width / 4)));
            else xVelocity = Mth.lerp(Mth.sqrt(xMove), x, x + random.nextInt(Math.max(1, this.width / 4)));
            if(levitato)
                yVelocity = y + Mth.sin(time * Mth.TWO_PI) * 10;
            else if (localTick <= jumpDuration) {
                float progress = localTick / jumpDuration;
                yVelocity = Mth.lerp(Mth.sqrt(progress), y, y - 120);
            }
            else{ //if (localTick <= jumpDuration + fallDuration) {
                float progress = (localTick - jumpDuration) / fallDuration;
                float bottom = (float) this.height/2;
                yVelocity = Mth.lerp(progress * progress, y - 120, bottom);
                if(yVelocity >= bottom) {
                    progress = (localTick-(jumpDuration+fallDuration)) / jumpDuration;
                    yVelocity = Mth.lerp(Mth.sqrt(progress), bottom, y);
                    if(yVelocity >= (y - 120) && yVelocity <= y - 60){
                        levitato = true;
                        yVelocity = Mth.lerp(Mth.sqrt(progress), bottom,  y + Mth.sin(time * Mth.TWO_PI) * 10);
                    }
                }
            }
            int size = 16;
            MysteryDropScreen.renderBack(guiGraphics,centerX+xVelocity+(size*scale)/2,centerY+yVelocity+(size*scale)/2,3200, rarity, time, scale, size);
            poseStack.pushMatrix();
            poseStack.translate((float)(xVelocity), (float)(yVelocity));
            poseStack.scale((float)(scale), (float)(scale));
            guiGraphics.item(drop, (int) (centerX/scale), (int) (centerY/scale));
            poseStack.popMatrix();

            /// ////////////
            for(ItemStack stack: randomItems.keySet()){
                random = new Random(stack.getItem().getDescriptionId().hashCode());
                if(random.nextDouble() < 0.5)
                    xVelocity = Mth.lerp(Mth.sqrt(localTick/10), x, x - random.nextInt(Math.max(1, this.width / 3)));
                else xVelocity = Mth.lerp(Mth.sqrt(localTick/10), x, x + random.nextInt(Math.max(1, this.width / 3)));
                String rarity = randomItems.get(stack);
                if(tick == 0)
                    tick = player.tickCount;
                if (localTick <= jumpDuration) {
                    float progress = localTick / jumpDuration;
                    yVelocity = Mth.lerp(Mth.sqrt(progress), y, y - 120);
                }
                else {
                    float progress = (localTick - jumpDuration) / fallDuration;
                    yVelocity = Mth.lerp(progress * progress, y - 120, this.height);
                }
                //yVelocity *= 1 + random.nextFloat(0.2f);
                MysteryDropScreen.renderBack(guiGraphics,centerX+xVelocity+(size*scale)/2,centerY+yVelocity+(size*scale)/2,3200, rarity, time, scale, size);
                poseStack.pushMatrix();
                poseStack.translate((float)(xVelocity), (float)(yVelocity));
                poseStack.scale((float)(scale), (float)(scale));
                guiGraphics.item(stack, (int) (centerX/scale), (int) (centerY/scale));
                poseStack.popMatrix();
            }

            if (localTick >= 80)
                this.onClose();
        }
        guiGraphics.centeredText(this.font, this.title.getString(), this.width / 2, 10, VPPortGui.legacyTextColor(0xFFFFFF));
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent vpClick, boolean doubleClick) {
        double mouseX = vpClick.x(), mouseY = vpClick.y();
        int button = vpClick.button();
        if (chestY == groundY && drop == null && block < System.currentTimeMillis()) {
            int chestSize = (int) (SIZE*ClientConfig.guiScaleChest.get()*15);
            int centerX = this.width / 2;
            int centerY = this.height / 2;
            int left = centerX - chestSize / 2;
            int top = (int) (centerY - chestSize / 2 + chestY);
            int right = left + chestSize;
            int bottom = top + chestSize;
            if (mouseX >= left && mouseX <= right && mouseY >= top && mouseY <= bottom) {
                block = System.currentTimeMillis()+3000;
                this.velocityY = -24f;
                PacketHandler.sendToServer(new ButtonPressPacket(6665242));
                return true;
            }
        }
        return super.mouseClicked(vpClick, doubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent vpKey) {
        int keyCode = vpKey.key(), scanCode = vpKey.scancode(), modifiers = vpKey.modifiers();
        if (drop == null && (keyCode == GLFW.GLFW_KEY_E ||
                keyCode == GLFW.GLFW_KEY_W ||
                keyCode == GLFW.GLFW_KEY_A ||
                keyCode == GLFW.GLFW_KEY_S ||
                keyCode == GLFW.GLFW_KEY_D ||
                keyCode == GLFW.GLFW_KEY_ESCAPE ||
                keyCode == GLFW.GLFW_KEY_SPACE)) {
            this.onClose();
            return true;
        }
        return true;
    }

    @Override
    public void onClose() {
        super.onClose();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) VPUtil.setNbt(player.getMainHandItem(),"VPOpen",0);
        MysteryChestMusic.close();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, 0x80000000, 0x80000000);
    }
}
