package com.pyding.vp.client;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.capability.VestigeCap;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.SendClientDataToServerPacket;
import com.pyding.vp.util.ClientConfig;
import com.pyding.vp.util.GradientUtil;
import com.pyding.vp.util.LeaderboardUtil;
import com.pyding.vp.util.ServerConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

public class WelcomeScreen extends Screen {
    private static final Identifier FRAME = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "textures/gui/frame.png");
    private static final Identifier SCROLL = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "textures/gui/scroll.png");
    private static final Identifier STELLAR = Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "textures/item/stellar.png");

    private Button zoomInButton;
    private Button zoomOutButton;
    private double scrollAmount = 0;
    private int totalContentHeight = 0;
    private int scissorHeight = 0;
    private int contentTop = 0;
    private int contentBottom = 0;
    private Button choseButton1;
    private Button choseButton2;
    private Button choseButton3;
    private Button choseButton4;
    int challengeDifficulty = 3;
    private Button choseButton11;
    private Button choseButton12;
    private Button choseButton13;
    int vestigePower = 2;
    private Button choseButton31;
    private Button choseButton32;
    private Button choseButton33;
    int worldDifficulty = 1;
    private Button exit;

    public WelcomeScreen() {
        super(Component.empty());
    }

    @Override
    protected void init() {
        super.init();
        int buttonSize = 32;
        int padding = 5;
        int right = this.width - padding - buttonSize;
        int top = this.height - padding - buttonSize;
        Player player = Minecraft.getInstance().player;
        zoomInButton = new NiceButton(
                right - buttonSize - padding, top,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/zoom-in.png"),
                buttonSize, buttonSize,
                button -> ClientConfig.setAndSave(ClientConfig.guiScaleWelcome, Math.min(2.0, ClientConfig.guiScaleWelcome.get() + 0.1))
        );
        zoomOutButton = new NiceButton(
                right, top,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/zoom-out.png"),
                buttonSize, buttonSize,
                button -> ClientConfig.setAndSave(ClientConfig.guiScaleWelcome, Math.max(0.1, ClientConfig.guiScaleWelcome.get() - 0.1))
        );
        this.addRenderableWidget(zoomInButton);
        this.addRenderableWidget(zoomOutButton);
        buttonSize = 86;
        choseButton1 = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/info_button.png"),
                buttonSize, buttonSize,
                button -> challengeDifficulty = 1
        );
        this.addWidget(choseButton1);
        choseButton2 = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/info_button.png"),
                buttonSize, buttonSize,
                button -> challengeDifficulty = 2
        );
        this.addWidget(choseButton2);
        choseButton3 = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/info_button.png"),
                buttonSize, buttonSize,
                button -> challengeDifficulty = 3
        );
        this.addWidget(choseButton3);
        choseButton4 = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/info_button.png"),
                buttonSize, buttonSize,
                button -> challengeDifficulty = 4
        );
        this.addWidget(choseButton4);
        choseButton11 = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/info_button.png"),
                buttonSize, buttonSize,
                button -> vestigePower = 1
        );
        this.addWidget(choseButton11);
        choseButton12 = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/info_button.png"),
                buttonSize, buttonSize,
                button -> vestigePower = 2
        );
        this.addWidget(choseButton12);
        choseButton13 = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/info_button.png"),
                buttonSize, buttonSize,
                button -> vestigePower = 3
        );
        this.addWidget(choseButton13);
        choseButton31 = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/info_button.png"),
                buttonSize, buttonSize,
                button -> worldDifficulty = 1
        );
        this.addWidget(choseButton31);
        choseButton32 = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/info_button.png"),
                buttonSize, buttonSize,
                button -> worldDifficulty = 2
        );
        this.addWidget(choseButton32);
        choseButton33 = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/info_button.png"),
                buttonSize, buttonSize,
                button -> worldDifficulty = 3
        );
        this.addWidget(choseButton33);
        exit = new NiceButton(
                0, 0,
                buttonSize, buttonSize,
                0, 0, 0,
                Identifier.fromNamespaceAndPath("vp", "textures/gui/info_button.png"),
                buttonSize, buttonSize,
                button -> onClose()
        );
        this.addWidget(exit);
        choseButton1.setTooltip(Tooltip.create(Component.translatable("vp.chdif.easy").withStyle(ChatFormatting.GREEN)));
        choseButton2.setTooltip(Tooltip.create(Component.translatable("vp.chdif.normal").withStyle(ChatFormatting.GOLD)));
        choseButton3.setTooltip(Tooltip.create(Component.translatable("vp.chdif.hard").withStyle(ChatFormatting.RED)));
        choseButton4.setTooltip(Tooltip.create(Component.translatable("vp.chdif.original").withStyle(ChatFormatting.DARK_PURPLE)));
        choseButton11.setTooltip(Tooltip.create(Component.translatable("vp.vpower.weak").withStyle(ChatFormatting.GREEN)));
        choseButton12.setTooltip(Tooltip.create(Component.translatable("vp.vpower.normal").withStyle(ChatFormatting.GOLD)));
        choseButton13.setTooltip(Tooltip.create(Component.translatable("vp.vpower.strong").withStyle(ChatFormatting.RED)));
        choseButton31.setTooltip(Tooltip.create(Component.translatable("vp.worldfid.default").withStyle(ChatFormatting.GREEN)));
        choseButton32.setTooltip(Tooltip.create(cruelDescription()));
        choseButton33.setTooltip(Tooltip.create(Component.translatable("vp.worldfid.extra_cruel").withStyle(ChatFormatting.RED)));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {


        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate((float)(-15), (float)(0));
        double scale = ClientConfig.guiScaleWelcome.get();
        int size = (int) (420 * scale);
        int x = this.width / 2 - size / 2;
        int y = (int) (this.height / 2 - size / 2);
        guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, FRAME, x, y, 0, 0, size, size, size, size);
        guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SCROLL, this.width / 2 + size / 2, this.height / 2 - size / 6 + 35, 0, 0, size / 6, size / 6, size / 6, size / 6);
        int scissorTop = (int) (y + size / 4.0);
        this.scissorHeight = (int) (size / 1.7);
        int scissorBottom = scissorTop + this.scissorHeight;
        this.contentTop = scissorTop;
        this.contentBottom = scissorBottom;
        guiGraphics.enableScissor(0, scissorTop, this.width, scissorBottom);
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate((float)(0), (float)(-scrollAmount));
        int currentY = scissorTop + 10;

        List<Component> list = new ArrayList<>();
        list.add(Component.translatable("vp.welcome.1"));
        list.add(Component.translatable("vp.welcome.2"));
        list.add(Component.translatable("vp.welcome.3"));
        list.add(Component.translatable("vp.welcome.4"));
        Component support;
        Player player = Minecraft.getInstance().player;
        if(player != null && LeaderboardUtil.isSupporter(player.getName().getString(),player))
            support = Component.translatable("vp.supporter");
        else support = Component.translatable("vp.support");
        list.add(Component.literal("========================================================"));
        list.add(Component.translatable("vp.welcome.5"));
        list.add(Component.translatable("vp.welcome.6"));
        int number = 0;
        int secondColor = 0x592340;
        for (Component component: list) {
            if(number == 0)
                component = GradientUtil.stellarGradient(component.getString());
            number++;
            List<FormattedCharSequence> lines = font.split(component, (int) (size * 0.85));
            for (FormattedCharSequence line : lines) {
                int lineWidth = font.width(line);
                int textX = (this.width / 2) - (lineWidth / 2);
                int mainColor = 0xFFB673;
                if(number > 1) {
                    guiGraphics.text(font, line, textX - 1, currentY, VPPortGui.legacyTextColor(secondColor), false);
                    guiGraphics.text(font, line, textX + 1, currentY, VPPortGui.legacyTextColor(secondColor), false);
                    guiGraphics.text(font, line, textX, currentY - 1, VPPortGui.legacyTextColor(secondColor), false);
                    guiGraphics.text(font, line, textX, currentY + 1, VPPortGui.legacyTextColor(secondColor), false);
                }
                if(number >= 6)
                    mainColor = 0xC5B4E3;
                guiGraphics.text(font, line, textX, currentY, VPPortGui.legacyTextColor(mainColor), false); //0xC5B4E3   0xFFB673
                currentY += font.lineHeight + 2;
            }
            currentY += 10;
        }
        int iconSize = 24;
        int stellarX = -24;
        int stellarY = -8;

        int btnWidth = choseButton1.getWidth();
        int btnHeight = choseButton1.getHeight();
        currentY -= btnHeight/4;
        int spacing = 10;
        int totalRowWidth = (btnWidth * 4) + (spacing * 3);
        int startRowX = x + (size / 2) - (totalRowWidth / 2) + 10;
        int actualYForMouse = currentY;
        int b1X = startRowX;
        choseButton1.setX(b1X);
        choseButton1.setY(currentY - (int)scrollAmount);
        int backupY1 = choseButton1.getY();
        choseButton1.setY(currentY);
        choseButton1.extractRenderState(guiGraphics, mouseX + 15, mouseY + (int)scrollAmount, partialTicks);
        choseButton1.setY(backupY1);


        String t1 = "Easy";
        guiGraphics.text(font, t1, b1X + (btnWidth / 2) - (font.width(t1) / 2), currentY + (btnHeight / 2) - (font.lineHeight / 2), VPPortGui.legacyTextColor(0x78BE21), false);
        if (challengeDifficulty == 1) {
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, STELLAR, b1X + (btnWidth / 2) - (font.width(t1) / 2) + stellarX, currentY + (btnHeight / 2) - (font.lineHeight / 2) + stellarY, 0, 0, iconSize, iconSize, iconSize, iconSize);
        }


        int b2X = startRowX + btnWidth + spacing;
        choseButton2.setX(b2X);
        choseButton2.setY(currentY - (int)scrollAmount);
        int backupY2 = choseButton2.getY();
        choseButton2.setY(currentY);
        choseButton2.extractRenderState(guiGraphics, mouseX + 15, mouseY + (int)scrollAmount, partialTicks);
        choseButton2.setY(backupY2);

        String t2 = "Normal";
        guiGraphics.text(font, t2, b2X + (btnWidth / 2) - (font.width(t2) / 2), currentY + (btnHeight / 2) - (font.lineHeight / 2), VPPortGui.legacyTextColor(0xFC4C02), false);
        if (challengeDifficulty == 2) {
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, STELLAR, b2X + (btnWidth / 2) - (font.width(t2) / 2)+ stellarX, currentY + (btnHeight / 2) - (font.lineHeight / 2)+ stellarY, 0, 0, iconSize, iconSize, iconSize, iconSize);
        }


        int b3X = startRowX + (btnWidth + spacing) * 2;
        choseButton3.setX(b3X);
        choseButton3.setY(currentY - (int)scrollAmount);
        int backupY3 = choseButton3.getY();
        choseButton3.setY(currentY);
        choseButton3.extractRenderState(guiGraphics, mouseX + 15, mouseY + (int)scrollAmount, partialTicks);
        choseButton3.setY(backupY3);

        String t3 = "Hard";
        guiGraphics.text(font, t3, b3X + (btnWidth / 2) - (font.width(t3) / 2), currentY + (btnHeight / 2) - (font.lineHeight / 2), VPPortGui.legacyTextColor(0xE10600), false);
        if (challengeDifficulty == 3) {
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, STELLAR, b3X + (btnWidth / 2) - (font.width(t3) / 2)+ stellarX, currentY + (btnHeight / 2) - (font.lineHeight / 2)+ stellarY, 0, 0, iconSize, iconSize, iconSize, iconSize);
        }


        int b4X = startRowX + (btnWidth + spacing) * 3;
        choseButton4.setX(b4X);
        choseButton4.setY(currentY - (int)scrollAmount);
        int backupY4 = choseButton4.getY();
        choseButton4.setY(currentY);
        choseButton4.extractRenderState(guiGraphics, mouseX + 15, mouseY + (int)scrollAmount, partialTicks);
        choseButton4.setY(backupY4);

        String t4 = "Original";
        guiGraphics.text(font, t4, b4X + (btnWidth / 2) - (font.width(t4) / 2), currentY + (btnHeight / 2) - (font.lineHeight / 2), VPPortGui.legacyTextColor(0x8031A7), false);
        currentY += btnHeight;
        if (challengeDifficulty == 4) {
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, STELLAR, b4X + (btnWidth / 2) - (font.width(t4) / 2)+ stellarX, currentY + (btnHeight / 2) - (font.lineHeight / 2)+ stellarY - btnHeight, 0, 0, iconSize, iconSize, iconSize, iconSize);
        }

        Component component = Component.translatable("vp.welcome.7");
        int textX = (this.width / 2) - (component.getString().length()*2);
        guiGraphics.text(font, component, textX, currentY, VPPortGui.legacyTextColor(0xC5B4E3), false);
        List<FormattedCharSequence> lines = font.split(component, (int) (size * 0.85));
        for (FormattedCharSequence line : lines) {
            int mainColor = 0xFFB673;
            if(number > 1) {
                guiGraphics.text(font, line, textX - 1, currentY, VPPortGui.legacyTextColor(secondColor), false);
                guiGraphics.text(font, line, textX + 1, currentY, VPPortGui.legacyTextColor(secondColor), false);
                guiGraphics.text(font, line, textX, currentY - 1, VPPortGui.legacyTextColor(secondColor), false);
                guiGraphics.text(font, line, textX, currentY + 1, VPPortGui.legacyTextColor(secondColor), false);
            }
            if(number >= 5)
                mainColor = 0xC5B4E3;
            guiGraphics.text(font, line, textX, currentY, VPPortGui.legacyTextColor(mainColor), false);
            currentY += font.lineHeight + 2;
        }
        currentY += font.lineHeight;


        choseButton11.setX(b1X);
        choseButton11.setY(currentY - (int)scrollAmount);
        int backupY11 = choseButton11.getY();
        choseButton11.setY(currentY);
        choseButton11.extractRenderState(guiGraphics, mouseX + 15, mouseY + (int)scrollAmount, partialTicks);
        choseButton11.setY(backupY11);

        t1 = "Weak";
        guiGraphics.text(font, t1, b1X + (btnWidth / 2) - (font.width(t1) / 2), currentY + (btnHeight / 2) - (font.lineHeight / 2), VPPortGui.legacyTextColor(0x78BE21), false);
        if (vestigePower == 1) {
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, STELLAR, b1X + (btnWidth / 2) - (font.width(t1) / 2) + stellarX, currentY + (btnHeight / 2) - (font.lineHeight / 2) + stellarY, 0, 0, iconSize, iconSize, iconSize, iconSize);
        }


        choseButton12.setX(b2X);
        choseButton12.setY(currentY - (int)scrollAmount);
        int backupY12 = choseButton12.getY();
        choseButton12.setY(currentY);
        choseButton12.extractRenderState(guiGraphics, mouseX + 15, mouseY + (int)scrollAmount, partialTicks);
        choseButton12.setY(backupY12);

        t2 = "Normal";
        guiGraphics.text(font, t2, b2X + (btnWidth / 2) - (font.width(t2) / 2), currentY + (btnHeight / 2) - (font.lineHeight / 2), VPPortGui.legacyTextColor(0xFC4C02), false);
        if (vestigePower == 2) {
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, STELLAR, b2X + (btnWidth / 2) - (font.width(t2) / 2)+ stellarX, currentY + (btnHeight / 2) - (font.lineHeight / 2)+ stellarY, 0, 0, iconSize, iconSize, iconSize, iconSize);
        }


        choseButton13.setX(b3X);
        choseButton13.setY(currentY - (int)scrollAmount);
        int backupY13 = choseButton13.getY();
        choseButton13.setY(currentY);
        choseButton13.extractRenderState(guiGraphics, mouseX + 15, mouseY + (int)scrollAmount, partialTicks);
        choseButton13.setY(backupY13);

        t3 = "Strong";
        guiGraphics.text(font, t3, b3X + (btnWidth / 2) - (font.width(t3) / 2), currentY + (btnHeight / 2) - (font.lineHeight / 2), VPPortGui.legacyTextColor(0xE10600), false);
        currentY += btnHeight;
        if (vestigePower == 3) {
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, STELLAR, b3X + (btnWidth / 2) - (font.width(t3) / 2)+ stellarX, currentY + (btnHeight / 2) - (font.lineHeight / 2)+ stellarY - btnHeight, 0, 0, iconSize, iconSize, iconSize, iconSize);
        }

        component = Component.translatable("vp.welcome.8");
        textX = (this.width / 2) - (component.getString().length()*2);
        guiGraphics.text(font, component, textX, currentY, VPPortGui.legacyTextColor(0xC5B4E3), false);
        lines = font.split(component, (int) (size * 0.85));
        for (FormattedCharSequence line : lines) {
            int mainColor = 0xFFB673;
            if(number > 1) {
                guiGraphics.text(font, line, textX - 1, currentY, VPPortGui.legacyTextColor(secondColor), false);
                guiGraphics.text(font, line, textX + 1, currentY, VPPortGui.legacyTextColor(secondColor), false);
                guiGraphics.text(font, line, textX, currentY - 1, VPPortGui.legacyTextColor(secondColor), false);
                guiGraphics.text(font, line, textX, currentY + 1, VPPortGui.legacyTextColor(secondColor), false);
            }
            if(number >= 5)
                mainColor = 0xC5B4E3;
            guiGraphics.text(font, line, textX, currentY, VPPortGui.legacyTextColor(mainColor), false);
            currentY += font.lineHeight + 2;
        }
        currentY += font.lineHeight;


        choseButton31.setX(b1X);
        choseButton31.setY(currentY - (int)scrollAmount);
        int backupY31 = choseButton31.getY();
        choseButton31.setY(currentY);
        choseButton31.extractRenderState(guiGraphics, mouseX + 15, mouseY + (int)scrollAmount, partialTicks);
        choseButton31.setY(backupY31);

        t1 = "Default";
        guiGraphics.text(font, t1, b1X + (btnWidth / 2) - (font.width(t1) / 2), currentY + (btnHeight / 2) - (font.lineHeight / 2), VPPortGui.legacyTextColor(0x78BE21), false);
        if (worldDifficulty == 1) {
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, STELLAR, b1X + (btnWidth / 2) - (font.width(t1) / 2) + stellarX, currentY + (btnHeight / 2) - (font.lineHeight / 2) + stellarY, 0, 0, iconSize, iconSize, iconSize, iconSize);
        }


        choseButton32.setX(b2X);
        choseButton32.setY(currentY - (int)scrollAmount);
        int backupY32 = choseButton32.getY();
        choseButton32.setY(currentY);
        choseButton32.extractRenderState(guiGraphics, mouseX + 15, mouseY + (int)scrollAmount, partialTicks);
        choseButton32.setY(backupY32);

        t2 = "Cruel";
        guiGraphics.text(font, t2, b2X + (btnWidth / 2) - (font.width(t2) / 2), currentY + (btnHeight / 2) - (font.lineHeight / 2), VPPortGui.legacyTextColor(0xFC4C02), false);
        if (worldDifficulty == 2) {
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, STELLAR, b2X + (btnWidth / 2) - (font.width(t2) / 2)+ stellarX, currentY + (btnHeight / 2) - (font.lineHeight / 2)+ stellarY, 0, 0, iconSize, iconSize, iconSize, iconSize);
        }


        choseButton33.setX(b3X);
        choseButton33.setY(currentY - (int)scrollAmount);
        int backupY33 = choseButton33.getY();
        choseButton33.setY(currentY);
        choseButton33.extractRenderState(guiGraphics, mouseX + 15, mouseY + (int)scrollAmount, partialTicks);
        choseButton33.setY(backupY33);

        t3 = "Extra Cruel";
        guiGraphics.text(font, t3, b3X + (btnWidth / 2) - (font.width(t3) / 2), currentY + (btnHeight / 2) - (font.lineHeight / 2), VPPortGui.legacyTextColor(0xE10600), false);
        if (worldDifficulty == 3) {
            guiGraphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, STELLAR, b3X + (btnWidth / 2) - (font.width(t3) / 2)+ stellarX, currentY + (btnHeight / 2) - (font.lineHeight / 2)+ stellarY, 0, 0, iconSize, iconSize, iconSize, iconSize);
        }

        currentY += btnHeight;
        this.totalContentHeight = currentY - scissorTop;
        guiGraphics.pose().popMatrix();
        guiGraphics.disableScissor();

        guiGraphics.pose().translate((float)(15), (float)(0));
        exit.setX(this.width/2 - exit.getWidth()/2);
        exit.setY((int) (scissorBottom));
        exit.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);

        t3 = "Exit";
        guiGraphics.text(font, t3, exit.getX() + (btnWidth / 2) - (font.width(t3) / 2), exit.getY() - (font.lineHeight / 2) + (btnHeight / 2), VPPortGui.legacyTextColor(0xE10600), false);

        guiGraphics.pose().popMatrix();
        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        if (mouseY >= contentTop && mouseY <= contentBottom) {
            if (overContentButton(choseButton31, mouseX, mouseY))
                guiGraphics.setTooltipForNextFrame(font, font.split(Component.translatable("vp.worldfid.default"), Math.min(300, width - 20)), mouseX, mouseY);
            else if (overContentButton(choseButton32, mouseX, mouseY))
                guiGraphics.setTooltipForNextFrame(font, font.split(cruelDescription(), Math.min(300, width - 20)), mouseX, mouseY);
            else if (overContentButton(choseButton33, mouseX, mouseY))
                guiGraphics.setTooltipForNextFrame(font, font.split(Component.translatable("vp.worldfid.extra_cruel"), Math.min(300, width - 20)), mouseX, mouseY);
        }
    }

    private Component cruelDescription() {
        return Component.translatable("vp.worldfid.cruel").withStyle(ChatFormatting.RED)
                .append(Component.literal("\n§7Additional Paragon damage from drowning, lava, starvation and void."
                        + "\n§7Boss HP/attack multipliers: §c" + ServerConfig.bossHP.get()
                        + "\n§7Boss shields: §c" + ServerConfig.shieldCruel.get()
                        + "§7, overshields: §c" + ServerConfig.overShieldCruel.get()
                        + "\n§7Boss DPS cap: §c" + (ServerConfig.absorbCruel.get() * 100) + "%"
                        + "\n§7Monsters gain x" + ServerConfig.healthBoost.get() + " max health."))
                .append("\n").append(Component.translatable("vp.worldfid.cruel.frost", ServerConfig.cruelIceFreezeChancePercent()).withStyle(ChatFormatting.AQUA));
    }

    private boolean overContentButton(Button button, double mouseX, double mouseY) {
        return button != null && button.active && mouseX >= button.getX() - 15
                && mouseX < button.getX() - 15 + button.getWidth()
                && mouseY >= button.getY() && mouseY < button.getY() + button.getHeight();
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent vpClick, boolean doubleClick) {
        double mouseX = vpClick.x(), mouseY = vpClick.y();
        int mouseButton = vpClick.button();
        if (zoomInButton.mouseClicked(vpClick, doubleClick)
                || zoomOutButton.mouseClicked(vpClick, doubleClick)) return true;
        if (mouseButton != 0) return false;
        if (mouseY >= contentTop && mouseY <= contentBottom) {
            for (Button button : new Button[]{choseButton1, choseButton2, choseButton3, choseButton4,
                    choseButton11, choseButton12, choseButton13, choseButton31, choseButton32, choseButton33}) {
                if (overContentButton(button, mouseX, mouseY)) {
                    button.onPress(vpClick);
                    return true;
                }
            }
        }
        if (exit != null && mouseX >= exit.getX() && mouseX < exit.getX() + exit.getWidth()
                && mouseY >= exit.getY() && mouseY < exit.getY() + exit.getHeight()) {
            exit.onPress(vpClick);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        this.scrollAmount -= scrollY * 15;
        int maxScrollAllowed = Math.max(0, this.totalContentHeight - this.scissorHeight);
        this.scrollAmount = Mth.clamp(this.scrollAmount, 0, maxScrollAllowed);
        return true;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, 0x80000000, 0x80000000);
    }

    @Override
    public void onClose() {
        onExit();
        super.onClose();
    }

    public void onExit(){
        PacketHandler.sendToServer(new SendClientDataToServerPacket(2,challengeDifficulty+","+vestigePower+","+worldDifficulty));
    }
}
