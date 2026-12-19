package com.wdiscute.artisan.registry;

import com.wdiscute.artisan.Artisan;
import com.wdiscute.artisan.machines.hopper.HopperMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.nikdo53.neobackports.utils.IMenuTypeExtension;
import net.minecraftforge.network.IContainerFactory;
import net.nikdo53.neobackports.registry.DeferredHolder;
import net.nikdo53.neobackports.registry.DeferredRegisterTyped;

import java.util.function.Supplier;

public interface ArtisanMenuTypes
{
    DeferredRegisterTyped<MenuType<?>> MENUS =
            DeferredRegisterTyped.create(Registries.MENU, Artisan.MOD_ID);

    Supplier<MenuType<HopperMenu>> HOPPER = register("hopper", HopperMenu::new);


    static <T extends AbstractContainerMenu> DeferredHolder<MenuType<?>, MenuType<T>> register(String name, IContainerFactory<T> factory)
    {
        return MENUS.register(name, () -> IMenuTypeExtension.create(factory));
    }

    static void register(IEventBus eventBus)
    {
        MENUS.register(eventBus);
    }
}
