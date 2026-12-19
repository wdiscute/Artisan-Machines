package com.wdiscute.artisan.recipe;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.List;

public class ArtisanRecipes
{
    //recipes synced from the server
    public static RecipeMap clientRecipes = RecipeMap.EMPTY;

    //all recipes of a type, highest rank first
    public static <T extends AbstractArtisanRecipe> List<T> getAll(Level level, RecipeType<T> type)
    {
        RecipeMap recipes = clientRecipes;
        if (level instanceof ServerLevel sl)
            recipes = sl.recipeAccess().recipeMap();

        return recipes.byType(type).stream()
                .sorted((a, b) ->
                {
                    int c = Integer.compare(b.value().rank, a.value().rank);
                    return c != 0 ? c : a.id().compareTo(b.id());
                })
                .map(RecipeHolder::value)
                .toList();
    }
}
