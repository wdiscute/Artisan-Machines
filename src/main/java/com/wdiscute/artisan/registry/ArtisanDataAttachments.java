package com.wdiscute.artisan.registry;

import com.wdiscute.artisan.Artisan;
import com.wdiscute.artisan.modifiers.AbstractModifier;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.nikdo53.neobackports.io.attachment.AdvancedCapabilityType;
import net.nikdo53.neobackports.io.attachment.AttachmentType;
import net.nikdo53.neobackports.io.attachment.DataAttachment;
import net.nikdo53.neobackports.registry.NeoForgeRegistries;

import java.util.List;
import java.util.function.Supplier;

public interface ArtisanDataAttachments
{
    DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(
            NeoForgeRegistries.ATTACHMENT_TYPES, Artisan.MOD_ID);

    class ModifiersCap extends DataAttachment<List<AbstractModifier>> {}
    Capability<ModifiersCap> MODIFIERS_CAP = CapabilityManager.get(new CapabilityToken<>() {});

    Supplier<AttachmentType<List<AbstractModifier>>> MODIFIERS = ATTACHMENT_TYPES.register(
            "modifiers", () -> AttachmentType.builder(MODIFIERS_CAP, () -> List.<AbstractModifier>of())
                    .serialize(AbstractModifier.CODEC.listOf())
                    .copyOnDeath()
                    .canAttachTo(AdvancedCapabilityType.PLAYER)
                    .build()
    );

    static void register(IEventBus eventBus)
    {
        ATTACHMENT_TYPES.register(eventBus);
    }
}
