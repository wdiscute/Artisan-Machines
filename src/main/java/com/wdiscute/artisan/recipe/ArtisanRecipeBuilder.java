package com.wdiscute.artisan.recipe;

import com.wdiscute.artisan.Artisan;
import com.wdiscute.artisan.ChancedStack;
import com.wdiscute.artisan.modifiers.AbstractModifier;
import com.wdiscute.utils.MaybeStack;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.RecipeUnlockedTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

import javax.annotation.Nullable;
import java.util.*;

public class ArtisanRecipeBuilder implements RecipeBuilder
{
    private final List<ChancedStack> stackResult;
    private final List<Ingredient> ingredients;
    private final int processing_time;
    private final List<Ingredient> requiredUpgrades;
    private int rank;
    private List<AbstractModifier> modifiers = List.of();
    private String group;
    private final Map<String, Criterion<?>> criteria = new LinkedHashMap<>();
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

    public ArtisanRecipeBuilder(MaybeStack result, AbstractArtisanRecipe.Factory<?> factory, int processing_time, List<Ingredient> requiredUpgrades, Ingredient... ingredients)
    {
        this.ingredients = Arrays.stream(ingredients).toList();
        this.stackResult = List.of(new ChancedStack(result));
        this.processing_time = processing_time;
        this.factory = factory;
        this.requiredUpgrades = requiredUpgrades;
    }

    public ArtisanRecipeBuilder(MaybeStack result, AbstractArtisanRecipe.Factory<?> factory, int processing_time, Ingredient... ingredients)
    {
        this.ingredients = Arrays.stream(ingredients).toList();
        this.stackResult = List.of(new ChancedStack(result));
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

    public ArtisanRecipeBuilder unlockedBy(String name, Criterion<?> criterion)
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
    public ResourceKey<Recipe<?>> defaultId()
    {
        return ResourceKey.create(Registries.RECIPE, Artisan.rl(
                stackResult.getFirst().stacks().getFirst().identifier().getPath()
                        + "_from_" + group));
    }

    @Override
    public void save(RecipeOutput recipeOutput, String append)
    {
        save(recipeOutput, ResourceKey.create(Registries.RECIPE, Artisan.rl(
                stackResult.getFirst().stacks().getFirst().identifier().getPath()
                        + "_from_" + group + "_" + append)));
    }

    @Override
    public void save(RecipeOutput recipeOutput, ResourceKey<Recipe<?>> key)
    {
        Identifier id = key.identifier();
        this.ensureValid(id);

        Advancement.Builder advancement$builder = recipeOutput.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeOutput.lookup(Registries.RECIPE).getOrThrow(key)))
                .rewards(AdvancementRewards.Builder.recipe(key))
                .requirements(AdvancementRequirements.Strategy.OR);

        this.criteria.forEach(advancement$builder::addCriterion);

        AbstractArtisanRecipe abstractArtisanRecipe = this.factory
                .create(this.ingredients, this.stackResult, this.processing_time, this.requiredUpgrades, this.rank, this.modifiers);

        recipeOutput.accept(key, abstractArtisanRecipe, advancement$builder
                .build(id.withPrefix("recipes/")));
    }

    private void ensureValid(Identifier id)
    {
        if (this.criteria.isEmpty())
        {
            throw new IllegalStateException("No way of obtaining recipe " + id);
        }
    }
}
