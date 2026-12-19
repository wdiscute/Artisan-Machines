package com.wdiscute.artisan;

import com.wdiscute.artisan.registry.ArtisanDataMaps;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.nikdo53.neobackports.event.RegisterDataMapTypesEvent;

@Mod.EventBusSubscriber(modid = Artisan.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ArtisanEvents
{
    @SubscribeEvent
    public static void addDataMap(RegisterDataMapTypesEvent event)
    {
        event.register(ArtisanDataMaps.ARTISAN_UPGRADES);
        event.register(ArtisanDataMaps.MACHINE_SETTINGS);
        event.register(ArtisanDataMaps.HOPPER_FUEL);
        event.register(ArtisanDataMaps.TAPPER);
        event.register(ArtisanDataMaps.MUSHROOM_LOG);
        event.register(ArtisanDataMaps.EFFECT_MODIFIERS);
    }
}
