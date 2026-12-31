package com.wdiscute.artisan.datagen;

import com.wdiscute.artisan.Artisan;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;

import java.util.List;
import java.util.Set;

@EventBusSubscriber(modid = Artisan.MOD_ID)
public class ArtisanDataGenerators
{

    @SubscribeEvent
    public static void gatherRegistries(GatherDataRegistryEntriesEvent event)
    {
        //loot table
        event.add(Registries.LOOT_TABLE, new LootTableProvider(Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(DGArtisanBlockLootTableProvider::new, LootContextParamSets.BLOCK))));

        //recipes
        event.add(RecipeProvider.asBootstrap(DGArtisanRecipeProvider::new));
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event)
    {
//        event.createDatapackRegistryObjects(
//                new RegistrySetBuilder()
//                        .add(Starcatcher.FISH_REGISTRY_KEY, DGSCFishProperties::bootstrap)
//        );

        //fish properties
//        gen.addProvider(
//                event.includeServer(),
//                new DGSCFishProperties(output, lookupProvider)
//        );

        //block states and item models
        event.addProvider(o -> new DGArtisanModelProvider(o, event.getResourceManager(PackType.CLIENT_RESOURCES)));

        //block tags
        event.addProvider(DGArtisanBlocksTagsProvider::new);

        //item tags
        event.addProvider(DGArtisanItemsTagsProvider::new);

        //advancements
        //gen.addProvider(event.includeServer(), new DGSCAdvancementProvider(output, lookupProvider, existingFileHelper));

        //loot modifiers
        //gen.addProvider(event.includeServer(), new DGSCLootModifiers(output, lookupProvider));

        //data maps
        event.addProvider(DGArtisanDataMapsProvider::new);
    }
}
