package com.wdiscute.artisan.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.wdiscute.artisan.Artisan;
import com.wdiscute.artisan.ChancedStack;
import com.wdiscute.artisan.modifiers.AbstractModifier;
import com.wdiscute.utils.MaybeStack;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.RequirementsStrategy;
import net.minecraft.advancements.critereon.RecipeUnlockedTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

import javax.annotation.Nullable;
import java.util.*;
import java.util.function.Consumer;

public class ArtisanRecipeBuilder implements RecipeBuilder
{
    private final List<ChancedStack> stackResult;
    private final List<Ingredient> ingredients;
    private final int processing_time;
    private final List<Ingredient> requiredUpgrades;
    private int rank;
    private List<AbstractModifier> modifiers = List.of();
    private String group;
    private final Map<String, CriterionTriggerInstance> criteria = new LinkedHashMap<>();
    private final AbstractArtisanRecipe.Factory<?> factory;

    public ArtisanRecipeBuilder(List<ChancedStack> result, AbstractArtisanRecipe.Factory<?> factory, int processing_time, List<Ingredient> requiredUpgrades, Ingredient... ingredients)
    {
        this.ingredients = Arrays.stream(ingredients).toList();
        this.stackResult = result;
        this.processing_time = processing_time;
        this.factory = factory;
        this.requiredUpgrades = requiredUpgrades;
    }

    public ArtisanRecipeBuilder(List<ChancedStack> result, AbstractArtisanRecipe.Factory<?> factory, int processing_time, Ingredient... ingredients)
    {
        this.ingredients = Arrays.stream(ingredients).toList();
        this.stackResult = result;
        this.processing_time = processing_time;
        this.factory = factory;
        this.requiredUpgrades = List.of();
    }

    public ArtisanRecipeBuilder(ItemStack result, AbstractArtisanRecipe.Factory<?> factory, int processing_time, List<Ingredient> requiredUpgrades, Ingredient... ingredients)
    {
        this.ingredients = Arrays.stream(ingredients).toList();
        this.stackResult = List.of(new ChancedStack(new MaybeStack(result)));
        this.processing_time = processing_time;
        this.factory = factory;
        this.requiredUpgrades = requiredUpgrades;
    }

    public ArtisanRecipeBuilder(ItemStack result, AbstractArtisanRecipe.Factory<?> factory, int processing_time, Ingredient... ingredients)
    {
        this.ingredients = Arrays.stream(ingredients).toList();
        this.stackResult = List.of(new ChancedStack(new MaybeStack(result)));
        this.processing_time = processing_time;
        this.factory = factory;
        this.requiredUpgrades = List.of();
    }

    public void setRank(int rank)
    {
        this.rank = rank;
    }

    public void setModifiers(AbstractModifier... modifiers)
    {
        this.modifiers = List.of(modifiers);
    }

    public ArtisanRecipeBuilder unlockedBy(String name, CriterionTriggerInstance criterion)
    {
        this.criteria.put(name, criterion);
        return this;
    }

    public ArtisanRecipeBuilder group(@Nullable String groupName)
    {
        this.group = groupName;
        return this;
    }

    @Override
    public Item getResult()
    {
        return this.stackResult.get(0).firstStack().getItem();
    }

    @Override
    public void save(Consumer<FinishedRecipe> recipeOutput)
    {
        save(recipeOutput, Artisan.rl(
                BuiltInRegistries.ITEM.getKey(stackResult.get(0).firstStack().getItem()).getPath()
                        + "_from_" + group));
    }


    @Override
    public void save(Consumer<FinishedRecipe> recipeOutput, String append)
    {
        save(recipeOutput, Artisan.rl(
                BuiltInRegistries.ITEM.getKey(stackResult.get(0).firstStack().getItem()).getPath()
                        + "_from_" + group + "_" + append));
    }

    @Override
    public void save(Consumer<FinishedRecipe> recipeOutput, ResourceLocation id)
    {
        this.ensureValid(id);

        Advancement.Builder advancement$builder = Advancement.Builder.recipeAdvancement()
                .parent(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT)
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(id))
                .rewards(AdvancementRewards.Builder.recipe(id))
                .requirements(RequirementsStrategy.OR);

        this.criteria.forEach(advancement$builder::addCriterion);

        AbstractArtisanRecipe abstractArtisanRecipe = this.factory
                .create(this.ingredients, this.stackResult, this.processing_time, this.requiredUpgrades, this.rank, this.modifiers);

        recipeOutput.accept(new Result(id, abstractArtisanRecipe, advancement$builder, id.withPrefix("recipes/")));
    }

    private void ensureValid(ResourceLocation id)
    {
        if (this.criteria.isEmpty())
        {
            throw new IllegalStateException("No way of obtaining recipe " + id);
        }
    }

    public record Result(ResourceLocation id, AbstractArtisanRecipe recipe, Advancement.Builder advancement, ResourceLocation advancementId) implements FinishedRecipe
    {
        @Override
        @SuppressWarnings("unchecked")
        public void serializeRecipeData(JsonObject json)
        {
            ArtisanSerializer<AbstractArtisanRecipe> serializer = (ArtisanSerializer<AbstractArtisanRecipe>) recipe.getSerializer();
            JsonElement encoded = serializer.codec().codec().encodeStart(JsonOps.INSTANCE, recipe).getOrThrow(false, Artisan.LOGGER::error);
            encoded.getAsJsonObject().entrySet().forEach(o -> json.add(o.getKey(), o.getValue()));
        }

        @Override
        public ResourceLocation getId()
        {
            return id;
        }

        @Override
        public RecipeSerializer<?> getType()
        {
            return recipe.getSerializer();
        }

        @Override
        public @Nullable JsonObject serializeAdvancement()
        {
            return advancement.serializeToJson();
        }

        @Override
        public @Nullable ResourceLocation getAdvancementId()
        {
            return advancementId;
        }
    }
}
