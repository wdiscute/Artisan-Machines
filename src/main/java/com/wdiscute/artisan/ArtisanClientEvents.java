package com.wdiscute.artisan;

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
import net.minecraft.util.ARGB;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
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
        mc.execute(() -> mc.levelExtractor.allChanged());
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
        float width = mc.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;

        event.addCustomRenderer((state, submitNodeCollector, poseStack, levelRenderState) ->
        {
            Vec3 cam = levelRenderState.cameraRenderState.pos;

            poseStack.pushPose();
            poseStack.translate(pos.getX() + 0.5 - cam.x, pos.getY() + hop - cam.y, pos.getZ() + 0.5 - cam.z);
            poseStack.scale(sxz, sy, sxz);
            poseStack.translate(-0.5, 0, -0.5);
            submitNodeCollector.submitShapeOutline(poseStack, shape, RenderTypes.lines(), ARGB.black(102), width, state.isTranslucent());
            poseStack.popPose();

            return true;
        });
    }

    public static void register(IEventBus eventBus)
    {
        DependentDeferredRegister.MenuScreen screens = DependentDeferredRegister.createMenuScreens(Artisan.MOD_ID);
        screens.registerScreen(ArtisanMenuTypes.HOPPER, HopperScreen::new);
        screens.register(eventBus);

        DependentDeferredRegister.BlockEntityRenderers blockEntityRenderers = DependentDeferredRegister.createBlockEntityRenderers(Artisan.MOD_ID);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.LOOM, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.CHEESE_PRESS, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.WINE_KEG, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.AGING_CASK, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.ANCIENT_CASK, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.CRYSTALARIUM, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.DELUXE_WORM_FARM, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.FISH_SMOKER, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.DEHYDRATOR, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.MAYONNAISE_MACHINE, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.PRESERVES_JAR, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.SEED_MAKER, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.RECYCLING_MACHINE, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.BAIT_MAKER, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.OIL_MAKER, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.CHARGING_ROD, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.ESPRESSO_MACHINE, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.TAPPER, MachineBlockRenderer::new);
        blockEntityRenderers.registerRenderer(ArtisanBlockEntities.MUSHROOM_LOG, MachineBlockRenderer::new);
        blockEntityRenderers.register(eventBus);
    }

    @SubscribeEvent
    public static void registerTooltipComponents(RegisterClientTooltipComponentFactoriesEvent event)
    {
        event.register(ItemLineTooltip.class, ItemLineTooltip.Client::new);
    }
}
