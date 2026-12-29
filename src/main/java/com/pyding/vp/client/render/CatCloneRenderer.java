package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A clone of the wearer: neon copy with ears, tail and slit eyes that runs on all fours and sits like a cat. */
public final class CatCloneRenderer {
    private static final Identifier WHITE = Identifier.fromNamespaceAndPath("vp", "textures/entity/cat_white.png");
    /** Only the inner side of a slightly bigger model: a bright line around the body. */
    private static final RenderType OUTLINE = RenderType.create("vp_cat_outline", RenderSetup.builder(VPShaderPipelines.CAT_OUTLINE)
            .withTexture("Sampler0", WHITE).bufferSize(16384).createRenderSetup());
    private static final RenderType PLAIN = RenderTypes.entityTranslucentEmissive(WHITE);

    /** Turns every quad inside out, so the usual culling hides the outer side of the model. */
    private static class Flipped implements VertexConsumer {
        private final VertexConsumer buffer;
        private final float[][] points = new float[4][];
        private int size;

        Flipped(VertexConsumer buffer) {
            this.buffer = buffer;
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float nx, float ny, float nz) {
            points[size++] = new float[]{x, y, z, u, v, nx, ny, nz};
            if (size < 4) return;
            size = 0;
            for (int i = 3; i >= 0; i--) {
                float[] p = points[i];
                buffer.addVertex(p[0], p[1], p[2], color, p[3], p[4], overlay, light, p[5], p[6], p[7]);
            }
        }

        // models use only the method above
        @Override public VertexConsumer addVertex(float x, float y, float z) { throw new UnsupportedOperationException(); }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { throw new UnsupportedOperationException(); }
        @Override public VertexConsumer setColor(int color) { throw new UnsupportedOperationException(); }
        @Override public VertexConsumer setUv(float u, float v) { throw new UnsupportedOperationException(); }
        @Override public VertexConsumer setUv1(int u, int v) { throw new UnsupportedOperationException(); }
        @Override public VertexConsumer setUv2(int u, int v) { throw new UnsupportedOperationException(); }
        @Override public VertexConsumer setNormal(float x, float y, float z) { throw new UnsupportedOperationException(); }
        @Override public VertexConsumer setLineWidth(float width) { throw new UnsupportedOperationException(); }
    }

    private static class Body {
        final PlayerModel model, outline;

        Body(boolean slim) {
            model = new PlayerModel(Minecraft.getInstance().getEntityModels().bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
            outline = new PlayerModel(LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(0.75F), slim), 64, 64).bakeRoot(), slim);
            outline.hat.visible = outline.jacket.visible = outline.leftSleeve.visible = outline.rightSleeve.visible = outline.leftPants.visible = outline.rightPants.visible = false;
        }
    }

    private static Body wide, slim;
    private static ModelPart ears, tail;

    private CatCloneRenderer() {}

    private static void bake() {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder ear = CubeListBuilder.create();
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 2.7F;
            ear.texOffs(0, 0).addBox(x - 1.6F, -9.6F, -1, 3.2F, 1.6F, 1.2F).addBox(x - 1.1F + side * 0.2F, -10.8F, -1, 2.2F, 1.2F, 1.2F).addBox(x - 0.55F + side * 0.4F, -11.8F, -1, 1.1F, 1, 1.2F);
        }
        mesh.getRoot().addOrReplaceChild("ears", ear, PartPose.ZERO);
        PartDefinition part = mesh.getRoot();
        for (int i = 0; i < 5; i++) {
            float width = 1.9F - i * 0.22F;
            part = part.addOrReplaceChild(i == 0 ? "tail" : "next", CubeListBuilder.create().texOffs(0, 0).addBox(-width / 2, -0.2F, -width / 2, width, 3.4F, width), PartPose.offset(0, i == 0 ? 11 : 3, i == 0 ? 1.6F : 0));
        }
        ModelPart root = LayerDefinition.create(mesh, 8, 8).bakeRoot();
        ears = root.getChild("ears");
        tail = root.getChild("tail");
        wide = new Body(false);
        slim = new Body(true);
    }

    /**
     * @param at    feet, relative to the camera
     * @param gait  0 sits, 1 runs
     * @param phase legs of the run
     */
    static void render(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player, Vec3 at, float yaw, float gait, float phase, boolean wild, float attack, int hue, float alpha, long time) {
        if (ears == null) bake();
        PlayerSkin skin = player.getSkin();
        Body body = skin.model() == PlayerModelType.SLIM ? slim : wide;
        PlayerModel model = body.model;
        float swing = (float) Math.sin(phase), late = (float) Math.sin(phase + 2.5F), power = wild ? 1 : 0.6F, breath = (float) Math.sin(time / 500D);
        // sitting pose and running pose, mixed by the gait
        float lean = Mth.lerp(gait, 24, 80 + swing * 11 * power), height = Mth.lerp(gait, 0.36F, 0.72F + Math.max(0, swing) * 0.16F * power);
        model.head.setPos(0, 0, 0);
        model.head.setRotation((float) Math.toRadians(-lean * 0.92F + 4), gait < 0.5F ? (float) Math.sin(time / 1700D) * 0.25F : 0, gait < 0.5F ? (float) Math.sin(time / 2300D) * 0.12F : 0);
        model.body.setRotation(0, 0, 0);
        float paw = attack > 0 ? (float) Math.sin(Math.sqrt(attack) * Math.PI) * 110 : 0;
        limb(model.rightArm, -5, 2, 0, Mth.lerp(gait, -22 - paw, -lean + 48 * swing * power), Mth.lerp(gait, -4, 2));
        limb(model.leftArm, 5, 2, 0, Mth.lerp(gait, -22, -lean + 48 * (float) Math.sin(phase + 0.45F) * power), Mth.lerp(gait, 4, -2));
        limb(model.rightLeg, -1.9F, 12, 0, Mth.lerp(gait, -104, -lean + 50 * late * power), Mth.lerp(gait, 14, 0));
        limb(model.leftLeg, 1.9F, 12, 0, Mth.lerp(gait, -104, -lean + 50 * (float) Math.sin(phase + 2.95F) * power), Mth.lerp(gait, -14, 0));
        copy(model, body.outline);

        pose.pushPose();
        pose.translate(at.x, at.y + height * 0.9375F, at.z);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.scale(-0.9375F, -0.9375F, 0.9375F);
        pose.mulPose(Axis.XP.rotationDegrees(lean));
        pose.scale(1, 1 + breath * 0.012F * (1 - gait), 1);
        pose.translate(0, -9 / 16F, 0);
        int light = LightCoordsUtil.FULL_BRIGHT, overlay = OverlayTexture.NO_OVERLAY;
        int body_ = color(mix(hue, 0xFFFFFF, 0.3F), alpha), bright = color(hue, alpha * 0.9F), fur = color(mix(hue, 0x2A0A20, 0.25F), alpha);
        model.renderToBuffer(pose, buffers.getBuffer(RenderTypes.entityTranslucent(skin.body().texturePath())), light, overlay, body_);

        VertexConsumer plain = buffers.getBuffer(PLAIN);
        ears.loadPose(model.head.storePose());
        ears.render(pose, plain, light, overlay, fur);
        ModelPart part = tail;
        float wag = wild ? 260 : 620;
        for (int i = 0; i < 5; i++) {
            part.xRot = (float) Math.toRadians(i == 0 ? Mth.lerp(gait, 78, 28) : Mth.lerp(gait, 16, 14) + Math.sin(time / (double) wag - i * 0.8) * 9);
            part.zRot = (float) Math.toRadians(Math.sin(time / (wag * 1.3) - i * 0.7) * (gait < 0.5F ? 20 : 12));
            if (i < 4) part = part.getChild("next");
        }
        tail.render(pose, plain, light, overlay, fur);
        eyes(pose, model, plain, alpha, time);

        body.outline.renderToBuffer(pose, new Flipped(buffers.getBuffer(OUTLINE)), light, overlay, bright);
        pose.popPose();
    }

    static void end(MultiBufferSource.BufferSource buffers) {
        buffers.endBatch();
    }

    private static void limb(ModelPart part, float x, float y, float z, float pitch, float roll) {
        part.setPos(x, y, z);
        part.setRotation((float) Math.toRadians(pitch), 0, (float) Math.toRadians(roll));
    }

    /** Clothes are children of the limbs and follow them. */
    private static void copy(PlayerModel from, PlayerModel to) {
        to.head.loadPose(from.head.storePose());
        to.body.loadPose(from.body.storePose());
        to.rightArm.loadPose(from.rightArm.storePose());
        to.leftArm.loadPose(from.leftArm.storePose());
        to.rightLeg.loadPose(from.rightLeg.storePose());
        to.leftLeg.loadPose(from.leftLeg.storePose());
    }

    /** Two glowing eyes with slits on the face. */
    private static void eyes(PoseStack pose, PlayerModel model, VertexConsumer buffer, float alpha, long time) {
        pose.pushPose();
        model.head.translateAndRotate(pose);
        float open = time % 4100 < 140 ? 0.12F : 1;
        for (int side = -1; side <= 1; side += 2) {
            rect(pose, buffer, side * 2F, -3.6F, 1.15F, 0.85F * open, -4.72F, color(0xFFD23C, alpha));
            rect(pose, buffer, side * 2F, -3.6F, 0.28F, 0.85F * open, -4.78F, color(0x1A0510, alpha));
        }
        pose.popPose();
    }

    private static void rect(PoseStack pose, VertexConsumer buffer, float x, float y, float width, float height, float z, int color) {
        PoseStack.Pose last = pose.last();
        for (int i = 0; i < 4; i++) {
            float dx = i == 0 || i == 1 ? -width : width, dy = i == 0 || i == 3 ? -height : height;
            buffer.addVertex(last.pose(), (x + dx) / 16, (y + dy) / 16, z / 16).setColor(color).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(last, 0, 0, -1);
        }
    }

    private static int mix(int a, int b, float part) {
        return ARGB.srgbLerp(part, a | 0xFF000000, b | 0xFF000000);
    }

    private static int color(int rgb, float alpha) {
        return (int) (255 * Mth.clamp(alpha, 0, 1)) << 24 | rgb & 0xFFFFFF;
    }
}
