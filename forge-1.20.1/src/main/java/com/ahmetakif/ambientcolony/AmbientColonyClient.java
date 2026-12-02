package com.ahmetakif.ambientcolony;

import com.ahmetakif.ambientcolony.audio.AudioDirector;
import com.ahmetakif.ambientcolony.audio.MinecraftSoundPlaybackBridge;
import com.ahmetakif.ambientcolony.client.gui.AmbientColonyConfigScreen;
import com.ahmetakif.ambientcolony.config.AmbientColonyConfig;
import com.ahmetakif.ambientcolony.debug.AmbientColonyCommands;
import com.ahmetakif.ambientcolony.debug.AmbientColonyDebugHud;
import com.ahmetakif.ambientcolony.registry.BuildingProfileRegistry;
import com.ahmetakif.ambientcolony.registry.ModSounds;
import com.ahmetakif.ambientcolony.tracker.ColonyAcousticTracker;
import com.ahmetakif.ambientcolony.tracker.ColonyEventTracker;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.sound.SoundEngineLoadEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

public final class AmbientColonyClient {
    private static AudioDirector audioDirector;

    private AmbientColonyClient() {
    }

    public static void init(IEventBus modEventBus) {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, AmbientColonyConfig.SPEC);

        ModSounds.register(modEventBus);

        BuildingProfileRegistry profileRegistry = new BuildingProfileRegistry();
        profileRegistry.registerDefaults();

        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> new AmbientColonyConfigScreen(parent, profileRegistry)
                )
        );
        modEventBus.addListener(AmbientColonyClient::onConfigReloading);
        modEventBus.addListener(AmbientColonyClient::onSoundEngineLoad);

        audioDirector = new AudioDirector(
                profileRegistry,
                new ColonyAcousticTracker(),
                new ColonyEventTracker(),
                new MinecraftSoundPlaybackBridge()
        );
        audioDirector.register(MinecraftForge.EVENT_BUS);

        AmbientColonyDebugHud.register(modEventBus);
        AmbientColonyCommands.register(MinecraftForge.EVENT_BUS);

        AmbientColonyMod.LOGGER.debug("AmbientColony client entrypoint and AudioDirector initialized.");
    }

    private static void onConfigReloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() != AmbientColonyConfig.SPEC) {
            return;
        }
        if (audioDirector != null) {
            Minecraft.getInstance().execute(audioDirector::onConfigChanged);
        }
    }

    private static void onSoundEngineLoad(SoundEngineLoadEvent event) {
        if (audioDirector == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isSameThread()) {
            audioDirector.onResourceReload();
        } else {
            minecraft.execute(audioDirector::onResourceReload);
        }
    }

    public static AudioDirector getAudioDirector() {
        return audioDirector;
    }
}
