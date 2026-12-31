package com.wdiscute.artisan.datagen;

import com.wdiscute.artisan.Artisan;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@EventBusSubscriber(modid = Artisan.MOD_ID)
public class ArtisanDataGenerators
{

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event)
    {
//        event.createDatapackRegistryObjects(
//                new RegistrySetBuilder()
//                        .add(Starcatcher.FISH_REGISTRY_KEY, DGSCFishProperties::bootstrap)
//        );

        DataGenerator gen = event.getGenerator();

        CompletableFuture<HolderLookup.Provider> lookupProvider = event.getReloadableLookupProvider();
        PackOutput output = gen.getPackOutput();

        //fish properties
//        gen.addProvider(
//                event.includeServer(),
//                new DGSCFishProperties(output, lookupProvider)
//        );

        //block states and item models
        gen.addProvider(true, new DGArtisanModelProvider(output, event.getResourceManager(PackType.CLIENT_RESOURCES)));

        //block tags
        event.createProvider(DGArtisanBlocksTagsProvider::new);

        //item tags
        event.createProvider(DGArtisanItemsTagsProvider::new);

        //advancements
        //gen.addProvider(event.includeServer(), new DGSCAdvancementProvider(output, lookupProvider, existingFileHelper));

        //loot modifiers
        //gen.addProvider(event.includeServer(), new DGSCLootModifiers(output, lookupProvider));

        //loot table and recipes
        event.getDefaultPackGenerator().createReloadableRegistryObjects(new RegistrySetBuilder()
                .add(Registries.LOOT_TABLE, new LootTableProvider(Set.of(),
                        List.of(new LootTableProvider.SubProviderEntry(DGArtisanBlockLootTableProvider::new, LootContextParamSets.BLOCK))))
                .add(RecipeProvider.asBootstrap(DGArtisanRecipeProvider::new)));

        //data maps
        gen.addProvider(true, new DGArtisanDataMapsProvider(output, lookupProvider));
    }
}
