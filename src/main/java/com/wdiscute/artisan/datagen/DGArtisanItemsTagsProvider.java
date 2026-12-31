package com.wdiscute.artisan.datagen;

import com.wdiscute.artisan.Artisan;
import com.wdiscute.artisan.ArtisanTags;
import com.wdiscute.artisan.machines.AbstractMachineBlock;
import com.wdiscute.artisan.registry.ArtisanBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ItemTagsProvider;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.concurrent.CompletableFuture;

public class DGArtisanItemsTagsProvider extends ItemTagsProvider
{
    public DGArtisanItemsTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider)
    {
        super(output, lookupProvider, Artisan.MOD_ID);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider)
    {
        for (DeferredHolder<Block, ? extends Block> entry : ArtisanBlocks.BLOCKS.getEntries())
            if (entry.value() instanceof AbstractMachineBlock)
                tag(ArtisanTags.MACHINES).add(ResourceKey.create(Registries.ITEM, entry.getId()));
    }
}
