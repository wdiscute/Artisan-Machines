package com.wdiscute.artisan.machines;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wdiscute.artisan.ArtisanConfig;
import com.wdiscute.utils.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class MachineBlockRenderer implements BlockEntityRenderer<AbstractMachineBlockEntity, MachineBlockRenderer.State>
{
    public MachineBlockRenderer(BlockEntityRendererProvider.Context context)
    {
    }

    private static void box(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1)
    {
        quad(vc, pose, 1f, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        quad(vc, pose, 0.5f, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(vc, pose, 0.8f, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        quad(vc, pose, 0.8f, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(vc, pose, 0.65f, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(vc, pose, 0.65f, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
    }

    private static void quad(VertexConsumer vc, PoseStack.Pose pose, float shade,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz)
    {
        float r = 0.33f * shade;
        float g = shade;
        float b = 0.33f * shade;

        vertex(vc, pose, ax, ay, az, r, g, b);
        vertex(vc, pose, bx, by, bz, r, g, b);
        vertex(vc, pose, cx, cy, cz, r, g, b);
        vertex(vc, pose, dx, dy, dz, r, g, b);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float r, float g, float b)
    {
        vc.addVertex(pose, x, y, z)
                .setColor(r, g, b, 1f)
                .setUv(0.5f, 0.5f)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                .setNormal(pose, 0, 1, 0);
    }

    public static float[] squish(BlockPos pos, float partialTick, boolean upgraded)
    {
        double intensity = upgraded ? ArtisanConfig.BOB_AMOUNT_UPGRADED.get() : ArtisanConfig.BOB_AMOUNT.get();
        double angle = ((Minecraft.getInstance().gui.hud.getGuiTicks() + (double) partialTick) + pos.getX() + pos.getZ()) * 0.3;
        float s = Mth.sin((float) (angle % (Math.PI * 2)));
        float sy = (float) (1f + s * 0.1f * intensity);
        float sxz = 1f / Mth.sqrt(sy);
        float hop = (float) (Math.max(0f, s) * 0.05f * intensity);
        return new float[]{sxz, sy, hop};
    }

    @Override
    public AABB getRenderBoundingBox(AbstractMachineBlockEntity blockEntity)
    {
        BlockPos pos = blockEntity.getBlockPos();
        return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 3, pos.getZ() + 1);
    }

    @Override
    public State createRenderState()
    {
        return new State();
    }

    @Override
    public void extractRenderState(AbstractMachineBlockEntity blockEntity, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress)
    {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTick, cameraPosition, breakProgress);
        state.harvestable = false;
        state.block = null;
        state.above = null;

        BlockState bs = blockEntity.getBlockState();

        if (!(blockEntity.getLevel() instanceof ClientLevel level)) return;
        if (bs.isAir()) return;

        BlockPos pos = blockEntity.getBlockPos();

        if (bs.getOptionalValue(AbstractMachineBlock.STATE).orElse(AbstractMachineBlock.State.IDLE).equals(AbstractMachineBlock.State.HARVESTABLE))
        {
            if (!ArtisanConfig.RENDER_HARVESTABLE_INDICATOR.get())
                return;

            state.harvestable = true;
            state.time = Minecraft.getInstance().gui.hud.getGuiTicks() + partialTick + pos.getX() + pos.getZ();
            state.offset = bs.getBlock() instanceof AbstractMachineBlock amb ? amb.getExclamationOffset(bs) : Vec3.ZERO;
            return;
        }

        if (!blockEntity.isWorking())
            return;

        if (!ArtisanConfig.BOB_ENABLED.get())
            return;

        state.squish = squish(pos, partialTick, !blockEntity.upgrades.isEmpty());
        state.block = movingBlock(level, pos, bs);

        BlockState above = level.getBlockState(pos.above());
        if (AbstractTallMachineBlock.isUpper(above))
            state.above = movingBlock(level, pos.above(), above);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera)
    {
        if (state.harvestable)
        {
            poseStack.pushPose();
            poseStack.translate(0.5 + state.offset.x, 1.1 + state.offset.y + Mth.sin(state.time * 0.1f) * 0.05, 0.5 + state.offset.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(state.time * 2));
            poseStack.scale(1 / 16f, 1 / 16f, 1 / 16f);

            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.beaconBeam(Utils.rl("neoforge", "textures/white.png"), false), (pose, vc) ->
            {
                box(vc, pose, -1, 0, -1, 1, 2, 1);
                box(vc, pose, -1, 3, -1, 1, 10, 1);
            });

            poseStack.popPose();
            return;
        }

        if (state.block == null)
            return;

        poseStack.pushPose();

        //very squishy machine
        float[] a = state.squish;
        poseStack.translate(0.5, a[2], 0.5);
        poseStack.scale(a[0], a[1], a[0]);
        poseStack.translate(-0.5, 0, -0.5);

        submitNodeCollector.submitMovingBlock(poseStack, state.block, 0);

        if (state.above != null)
        {
            poseStack.translate(0, 1, 0);
            submitNodeCollector.submitMovingBlock(poseStack, state.above, 0);
        }

        poseStack.popPose();
    }

    private static MovingBlockRenderState movingBlock(ClientLevel level, BlockPos pos, BlockState bs)
    {
        MovingBlockRenderState block = new MovingBlockRenderState();
        block.randomSeedPos = pos;
        block.blockPos = pos;
        block.blockState = bs;
        block.biome = level.getBiome(pos);
        block.cardinalLighting = level.cardinalLighting();
        block.lightEngine = level.getLightEngine();
        return block;
    }

    public static class State extends BlockEntityRenderState
    {
        public boolean harvestable;
        public float time;
        public Vec3 offset = Vec3.ZERO;
        public float[] squish = new float[]{1, 1, 0};
        public MovingBlockRenderState block;
        public MovingBlockRenderState above;
    }
}
