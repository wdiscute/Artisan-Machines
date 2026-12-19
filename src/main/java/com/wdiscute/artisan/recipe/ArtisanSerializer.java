package com.wdiscute.artisan.recipe;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.artisan.Artisan;
import com.wdiscute.artisan.ChancedStack;
import com.wdiscute.artisan.modifiers.AbstractModifier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.*;
import net.nikdo53.neobackports.io.StreamCodec;
import net.nikdo53.neobackports.io.utils.ByteBufCodecs;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ArtisanSerializer<T extends AbstractArtisanRecipe> implements RecipeSerializer<T>
{
    private final MapCodec<T> codec;
    private final StreamCodec<T> streamCodec;

    public ArtisanSerializer(AbstractArtisanRecipe.Factory<T> factory)
    {
        this.codec = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                                Ingredient.LIST_CODEC.fieldOf("ingredients").forGetter(recipe -> recipe.ingredients),
                                ChancedStack.CODEC.listOf().fieldOf("chanced_results").forGetter(recipe -> recipe.result),
                                Codec.INT.fieldOf("processing_hours").forGetter(recipe -> recipe.processing_hours),
                                Ingredient.LIST_CODEC.fieldOf("required_upgrades").forGetter(recipe -> recipe.requiresUpgrade),
                                Codec.INT.fieldOf("rank").forGetter(recipe -> recipe.rank),
                                AbstractModifier.CODEC.listOf().optionalFieldOf("modifiers", List.of()).forGetter(recipe -> recipe.modifiers)
                        )
                        .apply(instance, factory::create)
        );

        this.streamCodec = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), o -> o.ingredients,
                ChancedStack.LIST_STREAM_CODEC, o -> o.result,
                ByteBufCodecs.INT, o -> o.processing_hours,
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), o -> o.requiresUpgrade,
                ByteBufCodecs.INT, o -> o.rank,
                ByteBufCodecs.fromCodec(AbstractModifier.CODEC.listOf()), o -> o.modifiers,
                factory::create
        );
    }

    public MapCodec<T> codec()
    {
        return this.codec;
    }

    public StreamCodec<T> streamCodec()
    {
        return this.streamCodec;
    }

    @Override
    public T fromJson(ResourceLocation id, JsonObject json)
    {
        T recipe = codec.codec().parse(JsonOps.INSTANCE, json).getOrThrow(false, Artisan.LOGGER::error);
        recipe.id = id;
        return recipe;
    }

    @Override
    public @Nullable T fromNetwork(ResourceLocation id, FriendlyByteBuf buf)
    {
        T recipe = streamCodec.decode(buf);
        recipe.id = id;
        return recipe;
    }

    @Override
    public void toNetwork(FriendlyByteBuf buf, T recipe)
    {
        streamCodec.encode(buf, recipe);
    }
}
