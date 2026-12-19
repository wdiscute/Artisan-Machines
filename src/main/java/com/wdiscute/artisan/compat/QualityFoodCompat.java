package com.wdiscute.artisan.compat;

import de.cadentem.quality_food.core.Quality;
import de.cadentem.quality_food.util.QualityUtils;
import net.minecraft.world.item.ItemStack;

public class QualityFoodCompat
{
    public static int getLevel(ItemStack stack)
    {
        Quality quality = QualityUtils.getQuality(stack);
        if (!QualityUtils.isValidQuality(quality)) return 0;
        return quality.level();
    }

    public static void setLevel(ItemStack stack, int level)
    {
        //clear old quality
        stack.removeTagKey(QualityUtils.QUALITY_TAG);

        //level 0 removes the quality
        if (level <= 0) return;

        //highest quality at or below level
        Quality quality = null;
        for (Quality q : Quality.values())
        {
            if (!QualityUtils.isValidQuality(q)) continue;
            if (q.level() > level) continue;
            if (quality == null || q.level() > quality.level())
                quality = q;
        }

        if (quality == null) return;

        QualityUtils.applyQuality(stack, quality, true);
    }
}
