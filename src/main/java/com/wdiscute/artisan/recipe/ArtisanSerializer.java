package com.wdiscute.artisan.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wdiscute.artisan.ChancedStack;
import com.wdiscute.artisan.modifiers.AbstractModifier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.*;

import java.util.List;

public interface ArtisanSerializer
{
    static <T extends AbstractArtisanRecipe> RecipeSerializer<T> create(AbstractArtisanRecipe.Factory<T> factory)
    {
        MapCodec<T> codec = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                                Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.ingredients),
                                ChancedStack.CODEC.listOf().fieldOf("chanced_results").forGetter(recipe -> recipe.result),
                                Codec.INT.fieldOf("processing_hours").forGetter(recipe -> recipe.processing_hours),
                                Ingredient.CODEC.listOf().fieldOf("required_upgrades").forGetter(recipe -> recipe.requiresUpgrade),
                                Codec.INT.fieldOf("rank").forGetter(recipe -> recipe.rank),
                                AbstractModifier.CODEC.listOf().optionalFieldOf("modifiers", List.of()).forGetter(recipe -> recipe.modifiers)
                        )
                        .apply(instance, factory::create)
        );

        StreamCodec<RegistryFriendlyByteBuf, T> streamCodec = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), o -> o.ingredients,
                ChancedStack.LIST_STREAM_CODEC, o -> o.result,
                ByteBufCodecs.INT, o -> o.processing_hours,
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), o -> o.requiresUpgrade,
                ByteBufCodecs.INT, o -> o.rank,
                ByteBufCodecs.fromCodecWithRegistries(AbstractModifier.CODEC.listOf()), o -> o.modifiers,
                factory::create
        );

        return new RecipeSerializer<>(codec, streamCodec);
    }
}
