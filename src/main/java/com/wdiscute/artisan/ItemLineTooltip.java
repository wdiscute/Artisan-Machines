package com.wdiscute.artisan;

import com.wdiscute.utils.ScreenUtils;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

public record ItemLineTooltip(ItemStack stack, Component text) implements TooltipComponent
{
    public record Client(ItemLineTooltip tooltip) implements ClientTooltipComponent
    {
        @Override
        public int getHeight(Font font)
        {
            return 18;
        }

        @Override
        public int getWidth(Font font)
        {
            return 20 + font.width(tooltip.text);
        }

        @Override
        public void extractText(GuiGraphicsExtractor guiGraphics, Font font, int x, int y)
        {
            //text right of the item
            ScreenUtils.text(guiGraphics, font, tooltip.text, x + 20, y + 4, -1, true);
        }

        @Override
        public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor guiGraphics)
        {
            ScreenUtils.item(guiGraphics, tooltip.stack, x, y);
        }
    }
}
