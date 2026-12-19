package com.wdiscute.artisan.recipe;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class ArtisanRecipeInput extends SimpleContainer
{
    List<ItemStack> items;
    List<ItemStack> upgrades;

    public ArtisanRecipeInput(List<ItemStack> items, List<ItemStack> requiredUpgrades)
    {
        super(items.toArray(new ItemStack[0]));
        this.items = items;
        this.upgrades = requiredUpgrades;
    }

    public List<ItemStack> getUpgrades()
    {
        return upgrades;
    }
}
