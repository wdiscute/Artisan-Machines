package com.wdiscute.artisan.modifiers;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.artisan.machines.AbstractMachineBlockEntity;
import com.wdiscute.artisan.registry.ArtisanModifiers;
import com.wdiscute.utils.EntryOrTag;
import com.wdiscute.utils.MaybeStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.nikdo53.neobackports.registry.DeferredHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CopyComponentsModifier extends AbstractModifier
{
    List<String> components;
    Optional<List<EntryOrTag<Item>>> inputs;
    Optional<List<EntryOrTag<Item>>> outputs;

    public static final MapCodec<CopyComponentsModifier> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.STRING.listOf().fieldOf("components").forGetter(o -> o.components),
                    EntryOrTag.listCodec(Registries.ITEM).optionalFieldOf("inputs").forGetter(o -> o.inputs),
                    EntryOrTag.listCodec(Registries.ITEM).optionalFieldOf("outputs").forGetter(o -> o.outputs)
            ).apply(instance, CopyComponentsModifier::new));

    public CopyComponentsModifier()
    {
        this(List.of(), Optional.empty(), Optional.empty());
    }

    public CopyComponentsModifier(List<String> components, Optional<List<EntryOrTag<Item>>> inputs, Optional<List<EntryOrTag<Item>>> outputs)
    {
        this.components = components;
        this.inputs = inputs;
        this.outputs = outputs;
    }

    @Override
    public List<ItemStack> modifyHarvestResult(AbstractMachineBlockEntity machine, List<ItemStack> results)
    {
        for (String key : components)
        {
            //first input that has the tag
            ItemStack from = ItemStack.EMPTY;
            for (MaybeStack stack : machine.items)
            {
                ItemStack input = stack.toStack();
                if (inputs.isPresent())
                    if (!EntryOrTag.matchesAny(inputs.get(), input.getItemHolder(), BuiltInRegistries.ITEM)) continue;

                if (from.isEmpty() && input.getTag() != null && input.getTag().contains(key))
                    from = input;
            }

            if (from.isEmpty()) continue;

            for (ItemStack result : results)
            {
                if (outputs.isPresent())
                    if (!EntryOrTag.matchesAny(outputs.get(), result.getItemHolder(), BuiltInRegistries.ITEM)) continue;

                result.getOrCreateTag().put(key, from.getTag().get(key).copy());
            }
        }

        return results;
    }

    @Override
    public List<Component> getDetails()
    {
        List<Component> names = new ArrayList<>();
        for (String key : components)
            names.add(Component.literal(key));

        List<Component> list = new ArrayList<>();
        list.add(detail("copies", join(names)));
        if (inputs.isPresent())
            list.add(detail("from", items(inputs.get())));
        if (outputs.isPresent())
            list.add(detail("onto", items(outputs.get())));
        return list;
    }

    @Override
    public MapCodec<? extends AbstractModifier> codec()
    {
        return CODEC;
    }

    @Override
    public DeferredHolder<AbstractModifier, ? extends AbstractModifier> getRegistryHolder()
    {
        return ArtisanModifiers.COPY_COMPONENTS;
    }
}
