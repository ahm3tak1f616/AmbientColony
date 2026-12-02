package com.ahmetakif.ambientcolony.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, ModSoundIds.MOD_ID);

    private static final Map<ResourceLocation, DeferredHolder<SoundEvent, SoundEvent>> REGISTERED_SOUNDS =
            new LinkedHashMap<>();

    static {
        for (ResourceLocation id : ModSoundIds.allIds()) {
            DeferredHolder<SoundEvent, SoundEvent> holder = SOUND_EVENTS.register(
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
        DeferredHolder<SoundEvent, SoundEvent> holder = REGISTERED_SOUNDS.get(id);
        if (holder != null && holder.isBound()) {
            return Optional.of(holder.get());
        }
        return BuiltInRegistries.SOUND_EVENT.getOptional(id);
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}
