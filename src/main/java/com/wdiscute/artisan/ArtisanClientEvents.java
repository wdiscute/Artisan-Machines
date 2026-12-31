package com.wdiscute.artisan;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wdiscute.artisan.machines.AbstractMachineBlockEntity;
import com.wdiscute.artisan.machines.AbstractTallMachineBlock;
import com.wdiscute.artisan.machines.hopper.HopperScreen;
import com.wdiscute.artisan.machines.MachineBlockRenderer;
import com.wdiscute.artisan.modifiers.AbstractModifier;
import com.wdiscute.artisan.recipe.ArtisanRecipes;
import com.wdiscute.artisan.registry.ArtisanBlockEntities;
import com.wdiscute.artisan.registry.ArtisanDataMaps;
import com.wdiscute.artisan.registry.ArtisanMenuTypes;
import com.wdiscute.artisan.upgrades.MachineUpgrade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = Artisan.MOD_ID, value = Dist.CLIENT)
public class ArtisanClientEvents
{
    static BlockPos mirroredCrack = null;
    static boolean bobEnabled = true;

    @SubscribeEvent
    public static void onConfigLoad(ModConfigEvent.Loading event)
    {
        if (event.getConfig().getSpec() != ArtisanConfig.SPEC) return;

        bobEnabled = ArtisanConfig.BOB_ENABLED.get();
    }

    @SubscribeEvent
    public static void onConfigReload(ModConfigEvent.Reloading event)
    {
        if (event.getConfig().getSpec() != ArtisanConfig.SPEC) return;
        if (bobEnabled == ArtisanConfig.BOB_ENABLED.get()) return;

        bobEnabled = ArtisanConfig.BOB_ENABLED.get();

        //rebuild chunks to add or remove the machine models
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.levelRenderer.allChanged());
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.gameMode == null)
            return;

        int id = -mc.player.getId() - 1;
        BlockPos target = null;
        int stage = -1;

        if (mc.gameMode.isDestroying() && mc.hitResult instanceof BlockHitResult bhr)
        {
            BlockState bs = mc.level.getBlockState(bhr.getBlockPos());
            if (bs.getBlock() instanceof AbstractTallMachineBlock)
            {
                target = AbstractTallMachineBlock.isUpper(bs) ? bhr.getBlockPos().below() : bhr.getBlockPos().above();
                stage = mc.gameMode.getDestroyStage();
            }
        }

        if (mirroredCrack != null && !mirroredCrack.equals(target))
            mc.level.destroyBlockProgress(id, mirroredCrack, -1);

        if (target != null)
            mc.level.destroyBlockProgress(id, target, stage);

        mirroredCrack = target;
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event)
    {
        if (!ArtisanConfig.SHOW_MODIFIER_TOOLTIPS.get()) return;

        MachineUpgrade upgrade = ArtisanDataMaps.getOrDefault(event.getItemStack());
        List<Component> lines = new ArrayList<>();
        for (AbstractModifier modifier : upgrade.modifiers())
            addModifierLines(lines, modifier, "");

        //machines it fits in
        if (!upgrade.machines().isEmpty())
            lines.add(Component.translatable("tooltip.artisan_machines.can_fit_in").withStyle(ChatFormatting.GOLD));
        for (BlockEntityType<?> type : upgrade.machines())
            for (Block block : BuiltInRegistries.BLOCK)
                if (type.isValid(block.defaultBlockState()))
                    lines.add(Component.literal("- ").append(block.getName()).withStyle(ChatFormatting.GRAY));

        //right under the item name
        event.getToolTip().addAll(1, lines);
    }

    private static void addModifierLines(List<Component> lines, AbstractModifier modifier, String indent)
    {
        for (Component detail : modifier.getDetails())
            lines.add(Component.literal(indent + "- ").append(detail).withStyle(ChatFormatting.GRAY));

        //nested modifiers
        for (AbstractModifier child : modifier.getChildren())
            addModifierLines(lines, child, indent + "   ");
    }

    @SubscribeEvent
    public static void onRecipesReceived(RecipesReceivedEvent event)
    {
        ArtisanRecipes.clientRecipes = event.getRecipeMap();
    }

    @SubscribeEvent
    public static void onHighlight(ExtractBlockOutlineRenderStateEvent event)
    {
        Minecraft mc = Minecraft.getInstance();
        Level level = event.getLevel();

        BlockPos bp = event.getBlockPos();
        BlockPos pos = AbstractTallMachineBlock.isUpper(level.getBlockState(bp)) ? bp.below() : bp;
        if (!(level.getBlockEntity(pos) instanceof AbstractMachineBlockEntity be))
            return;

        boolean tall = be.getBlockState().getBlock() instanceof AbstractTallMachineBlock;
        boolean bobbing = be.isWorking() && ArtisanConfig.BOB_ENABLED.get();
        if (!bobbing && !tall)
            return;

        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float[] a = bobbing ? MachineBlockRenderer.squish(pos, partial, !be.upgrades.isEmpty()) : new float[]{1, 1, 0};
        float sxz = a[0], sy = a[1], hop = a[2];

        CollisionContext ctx = event.getCollisionContext();
        VoxelShape blockShape = be.getBlockState().getShape(level, pos, ctx);

        BlockState above = level.getBlockState(pos.above());
        if (AbstractTallMachineBlock.isUpper(above))
            blockShape = Shapes.or(blockShape, above.getShape(level, pos.above(), ctx).move(0, 1, 0));

        VoxelShape shape = blockShape;
        float width = mc.gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;

        event.addCustomRenderer((state, buffer, poseStack, translucentPass, levelRenderState) ->
        {
            if (state.isTranslucent() != translucentPass) return true;

            Vec3 cam = levelRenderState.cameraRenderState.pos;
            VertexConsumer consumer = buffer.getBuffer(RenderTypes.lines());

            double ox = pos.getX() - cam.x;
            double oy = pos.getY() - cam.y;
            double oz = pos.getZ() - cam.z;
            PoseStack.Pose pose = poseStack.last();

            shape.forAllEdges((x1, y1, z1, x2, y2, z2) ->
            {
                float ax = (float) (0.5 + (x1 - 0.5) * sxz + ox);
                float ay = (float) (y1 * sy + hop + oy);
                float az = (float) (0.5 + (z1 - 0.5) * sxz + oz);
                float bx = (float) (0.5 + (x2 - 0.5) * sxz + ox);
                float by = (float) (y2 * sy + hop + oy);
                float bz = (float) (0.5 + (z2 - 0.5) * sxz + oz);

                float dx = bx - ax, dy = by - ay, dz = bz - az;
                float len = Mth.sqrt(dx * dx + dy * dy + dz * dz);
                if (len == 0f) return;
                dx /= len; dy /= len; dz /= len;

                consumer.addVertex(pose, ax, ay, az).setColor(0f, 0f, 0f, 0.4f).setNormal(pose, dx, dy, dz).setLineWidth(width);
                consumer.addVertex(pose, bx, by, bz).setColor(0f, 0f, 0f, 0.4f).setNormal(pose, dx, dy, dz).setLineWidth(width);
            });

            return true;
        });
    }

    @SubscribeEvent
    public static void registerBER(EntityRenderersEvent.RegisterRenderers event)
    {
        event.registerBlockEntityRenderer(ArtisanBlockEntities.LOOM.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.CHEESE_PRESS.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.WINE_KEG.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.AGING_CASK.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.ANCIENT_CASK.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.CRYSTALARIUM.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.DELUXE_WORM_FARM.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.FISH_SMOKER.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.DEHYDRATOR.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.MAYONNAISE_MACHINE.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.PRESERVES_JAR.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.SEED_MAKER.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.RECYCLING_MACHINE.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.BAIT_MAKER.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.OIL_MAKER.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.CHARGING_ROD.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.ESPRESSO_MACHINE.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.TAPPER.get(), MachineBlockRenderer::new);
        event.registerBlockEntityRenderer(ArtisanBlockEntities.MUSHROOM_LOG.get(), MachineBlockRenderer::new);
    }

    @SubscribeEvent
    public static void registerTooltipComponents(RegisterClientTooltipComponentFactoriesEvent event)
    {
        event.register(ItemLineTooltip.class, ItemLineTooltip.Client::new);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event)
    {
        event.register(ArtisanMenuTypes.HOPPER.get(), HopperScreen::new);
    }
}
