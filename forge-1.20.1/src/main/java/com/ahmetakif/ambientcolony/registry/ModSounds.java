package com.ahmetakif.ambientcolony.registry;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ModSoundIds.MOD_ID);

    private static final Map<ResourceLocation, RegistryObject<SoundEvent>> REGISTERED_SOUNDS =
            new LinkedHashMap<>();

    static {
        for (ResourceLocation id : ModSoundIds.allIds()) {
            RegistryObject<SoundEvent> holder = SOUND_EVENTS.register(
                    id.getPath(),
                    () -> SoundEvent.createVariableRangeEvent(id)
            );
            REGISTERED_SOUNDS.put(id, holder);
        }
    }

    private ModSounds() {
    }

    public static Optional<SoundEvent> getSoundEvent(ResourceLocation id) {
        if (id == null) {
            return Optional.empty();
        }
        RegistryObject<SoundEvent> holder = REGISTERED_SOUNDS.get(id);
        if (holder != null && holder.isPresent()) {
            return Optional.of(holder.get());
        }
        return Optional.ofNullable(ForgeRegistries.SOUND_EVENTS.getValue(id));
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}
