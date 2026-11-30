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
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.client.event.sound.SoundEngineLoadEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Client-only entrypoint for AmbientColony.
 */
@Mod(value = AmbientColonyMod.MOD_ID, dist = Dist.CLIENT)
public class AmbientColonyMod {
    public static final String MOD_ID = "ambientcolony";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static AudioDirector audioDirector;

    public AmbientColonyMod(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, AmbientColonyConfig.SPEC);

        ModSounds.register(modEventBus);

        BuildingProfileRegistry profileRegistry = new BuildingProfileRegistry();
        profileRegistry.registerDefaults();

        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (container, parent) -> new AmbientColonyConfigScreen(parent, profileRegistry)
        );
        modEventBus.addListener(AmbientColonyMod::onConfigReloading);
        modEventBus.addListener(AmbientColonyMod::onSoundEngineLoad);

        audioDirector = new AudioDirector(
                profileRegistry,
                new ColonyAcousticTracker(),
                new ColonyEventTracker(),
                new MinecraftSoundPlaybackBridge()
        );
        audioDirector.register(NeoForge.EVENT_BUS);

        AmbientColonyDebugHud.register(modEventBus);
        AmbientColonyCommands.register(NeoForge.EVENT_BUS);

        LOGGER.debug("AmbientColony client entrypoint and AudioDirector initialized.");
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
