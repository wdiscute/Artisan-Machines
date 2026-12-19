package com.wdiscute.artisan.registry;

import com.wdiscute.artisan.Artisan;
import net.mcexpanded.fancytabsections.FancyTabSections;
import net.mcexpanded.fancytabsections.Section.SectionColored;
import net.mcexpanded.fancytabsections.creativetab.ConglomerateOfItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Supplier;

public interface ArtisanCreativeModeTabs
{
    DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Artisan.MOD_ID);

    static void register(IEventBus eventBus)
    {
        CREATIVE_MODE_TABS.register(eventBus);
        addItems();
    }

    static void addItems()
    {
        //Machines
        FancyTabSections.addSection(Artisan.rl("artisan_machines"),
                new SectionColored(
                        Artisan.rl("machines"),
                        Component.translatable("creativetab.artisan_machines.artisan_machines.machines"),
                        0xff344545,
                        0xffffffff,
                        ConglomerateOfItems.create()
                                .add(o -> ArtisanItems.ITEMS.getEntries().stream().map(e -> e.get().getDefaultInstance()).toList())
                )
        );

        //Upgrades
        FancyTabSections.addSection(Artisan.rl("artisan_machines"),
                new SectionColored(
                        Artisan.rl("upgrades"),
                        Component.translatable("creativetab.artisan_machines.artisan_machines.upgrades"),
                        0xff344545,
                        0xffffffff,
                        ConglomerateOfItems.create()
                                .add(o -> ArtisanItems.UPGRADES.getEntries().stream().map(e -> e.get().getDefaultInstance()).toList())
                )
        );


        Supplier<CreativeModeTab> ARTISAN_MACHINES = CREATIVE_MODE_TABS.register(
                "artisan_machines", () -> CreativeModeTab.builder().icon(() -> new ItemStack(ArtisanBlocks.CHEESE_PRESS))
                        .title(Component.translatable("creativetab.artisan_machines.artisan_machines"))
                        .displayItems((itemDisplayParameters, output) ->
                        {
                            //empty as it's added through Fancy Tab Sections instead
                        })
                        .build()
        );
    }
}
