package com.wdiscute.artisan.datagen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.wdiscute.artisan.Artisan;
import com.wdiscute.artisan.machines.AbstractMachineBlock;
import com.wdiscute.artisan.machines.AbstractTallMachineBlock;
import com.wdiscute.artisan.registry.ArtisanBlocks;
import com.wdiscute.artisan.registry.ArtisanItems;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.io.IOException;
import java.io.Reader;
import java.util.*;

public class DGArtisanModelProvider extends ModelProvider
{
    final ResourceManager resources;
    final Map<String, Identifier> upgradedModels = new HashMap<>();
    private BlockModelGenerators blockModels;
    private ItemModelGenerators itemModels;

    public DGArtisanModelProvider(PackOutput output, ResourceManager resources)
    {
        super(output, Artisan.MOD_ID);
        this.resources = resources;
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels)
    {
        this.blockModels = blockModels;
        this.itemModels = itemModels;

        //block states
        simpleBlock(ArtisanBlocks.HOPPER.get(), "hopper");
        simpleBlock(ArtisanBlocks.MINI_HOPPER.get(), "mini_hopper");

        ArtisanBlocks.BLOCKS.getEntries().stream().filter(o -> o.get() instanceof AbstractMachineBlock).forEach(o -> machine(o.get(), o.getId().getPath()));

        //make item model that just links to base block model
        ArtisanBlocks.BLOCKS.getEntries().stream().filter(o -> o.get() instanceof AbstractMachineBlock && o != ArtisanBlocks.TAPPER && o != ArtisanBlocks.MUSHROOM_LOG).forEach(
                o -> blockItem(o.get(), o.getId().getPath() + "_working"));

        blockItem(ArtisanBlocks.HOPPER.get(), "hopper");
        blockItem(ArtisanBlocks.MINI_HOPPER.get(), "mini_hopper");
        blockItem(ArtisanBlocks.TAPPER.get(), "tapper");
        blockItem(ArtisanBlocks.MUSHROOM_LOG.get(), "mushroom_log_idle");

        ArtisanItems.UPGRADES.getEntries().forEach(o -> itemModels.generateFlatItem(o.get(), ModelTemplates.FLAT_ITEM));
    }

    private void simpleBlock(Block block, String model)
    {
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(Artisan.rl("block/" + model))));
    }

    private void blockItem(Block block, String model)
    {
        itemModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.plainModel(Artisan.rl("block/" + model)));
    }

    private void machine(Block block, String name)
    {
        PropertyDispatch<MultiVariant> models;
        if (block instanceof AbstractTallMachineBlock)
            models = PropertyDispatch.initial(AbstractMachineBlock.STATE, AbstractMachineBlock.UPGRADED, AbstractTallMachineBlock.HALF)
                    .generate((state, upgraded, half) -> machineModel(block, name, state, upgraded, half.equals(DoubleBlockHalf.UPPER) ? "_upper" : "_lower"));
        else
            models = PropertyDispatch.initial(AbstractMachineBlock.STATE, AbstractMachineBlock.UPGRADED)
                    .generate((state, upgraded) -> machineModel(block, name, state, upgraded, ""));

        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(models).with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }

    private MultiVariant machineModel(Block block, String name, AbstractMachineBlock.State state, boolean upgraded, String half)
    {
        //tapper has one model for every state
        String model = name;
        if (block != ArtisanBlocks.TAPPER.get())
            model = name + "_" + state.getSerializedName();

        model += half;

        Identifier file = Artisan.rl("block/" + model);
        if (upgraded)
            file = upgraded(model, file);

        return BlockModelGenerators.plainVariant(file);
    }

    private Identifier upgraded(String model, Identifier normal)
    {
        //already made for another state
        if (upgradedModels.containsKey(model))
            return upgradedModels.get(model);

        Identifier rl = Artisan.rl("block/" + model + "_upgraded");

        //hand made upgraded model
        if (exists(rl, "models", ".json"))
        {
            upgradedModels.put(model, rl);
            return rl;
        }

        //normal model with every texture that has an _upgraded version swapped
        TextureMapping textures = new TextureMapping();
        List<TextureSlot> slots = new ArrayList<>();
        for (Map.Entry<String, String> entry : textures(model).entrySet())
        {
            if (entry.getValue().startsWith("#")) continue;

            Identifier texture = Identifier.parse(entry.getValue() + "_upgraded");
            if (!exists(texture, "textures", ".png")) continue;

            TextureSlot slot = TextureSlot.create(entry.getKey());
            slots.add(slot);
            textures.put(slot, new Material(texture));
        }

        Identifier result = normal;
        if (!slots.isEmpty())
            result = new ModelTemplate(Optional.of(normal), Optional.empty(), slots.toArray(new TextureSlot[0])).create(rl, textures, blockModels.modelOutput);

        upgradedModels.put(model, result);
        return result;
    }

    private boolean exists(Identifier rl, String folder, String extension)
    {
        return resources.getResource(rl.withPath(folder + "/" + rl.getPath() + extension)).isPresent();
    }

    private Map<String, String> textures(String model)
    {
        Map<String, String> map = new HashMap<>();
        Identifier rl = Artisan.rl("models/block/" + model + ".json");
        try (Reader reader = resources.getResourceOrThrow(rl).openAsReader())
        {
            JsonObject textures = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("textures");
            textures.entrySet().forEach(o -> map.put(o.getKey(), o.getValue().getAsString()));
        }
        catch (IOException e)
        {
            throw new RuntimeException(e);
        }
        return map;
    }
}
