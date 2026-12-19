package com.wdiscute.artisan;

import com.mojang.logging.LogUtils;
import com.wdiscute.artisan.modifiers.AbstractModifier;
import com.wdiscute.artisan.registry.*;
import com.wdiscute.utils.Utils;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.nikdo53.neobackports.registry.RegistryBuilderNeo;
import org.slf4j.Logger;

import java.text.DecimalFormat;
import java.util.Random;

@Mod(Artisan.MOD_ID)
public class Artisan
{
    public static final Random r = new Random();
    public static final String MOD_ID = "artisan_machines";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final DecimalFormat FORMAT = new DecimalFormat("#");

    public static ResourceLocation rl(String path)
    {
        return new ResourceLocation(MOD_ID, path);
    }

    public static final ResourceKey<Registry<AbstractModifier>> MODIFIER =
            ResourceKey.createRegistryKey(Artisan.rl("modifier"));

    //registry
    public static final Registry<AbstractModifier> MODIFIER_REGISTRY = new RegistryBuilderNeo<>(MODIFIER)
            .sync(true)
            .defaultKey(Artisan.rl("empty"))
            .create();

    public Artisan()
    {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext context = ModLoadingContext.get();

        ArtisanItems.register(modEventBus);
        ArtisanBlocks.register(modEventBus);
        ArtisanBlockEntities.register(modEventBus);
        ArtisanDataAttachments.register(modEventBus);
        ArtisanCreativeModeTabs.register(modEventBus);
        ArtisanRecipeTypes.register(modEventBus);
        ArtisanRecipeSerializers.register(modEventBus);
        ArtisanModifiers.register(modEventBus);
        ArtisanMenuTypes.register(modEventBus);

        context.registerConfig(ModConfig.Type.CLIENT, ArtisanConfig.SPEC);
        context.registerConfig(ModConfig.Type.SERVER, ArtisanConfig.SPEC_SERVER);
        Utils.registerConfigScreen(0xFFff9a8f);
    }
}
