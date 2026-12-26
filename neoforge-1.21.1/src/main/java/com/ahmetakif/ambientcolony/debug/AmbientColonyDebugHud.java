package com.ahmetakif.ambientcolony.debug;

import com.ahmetakif.ambientcolony.AmbientColonyMod;
import com.ahmetakif.ambientcolony.audio.AudioDirector;
import com.ahmetakif.ambientcolony.config.AmbientColonyConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class AmbientColonyDebugHud {
    private static final ResourceLocation LAYER_ID =
            ResourceLocation.fromNamespaceAndPath(AmbientColonyMod.MOD_ID, "debug_hud");

    private static final int PANEL_X = 6;
    private static final int PANEL_Y = 6;
    private static final int PADDING = 5;
    private static final int LINE_HEIGHT = 10;
    private static final int MAX_RECENT_HUD_SOUNDS = 5;

    private static final int BACKGROUND_COLOR = 0xA810141C;
    private static final int BORDER_COLOR = 0xFF3A4659;
    private static final int HEADER_COLOR = 0xFF7EE787;
    private static final int TEXT_COLOR = 0xFFE6EDF3;
    private static final int MUTED_COLOR = 0xFF9AA7B8;

    private AmbientColonyDebugHud() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(AmbientColonyDebugHud::onRegisterGuiLayers);
    }

    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.DEBUG_OVERLAY, LAYER_ID, AmbientColonyDebugHud::render);
    }

    private static void render(GuiGraphics guiGraphics, DeltaTracker deltaTracker) {
        if (!AmbientColonyConfig.DEBUG.showDebugHud.get()) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }

        ClientLevel level = minecraft.level;
        AudioDirector director = AmbientColonyMod.getAudioDirector();
        if (level == null || minecraft.player == null || director == null) {
            return;
        }

        AudioDirector.DebugSnapshot snapshot = director.getDebugSnapshot();
        int activeVoices = director.getActiveVoiceCount();
        int maxVoices = AmbientColonyConfig.GENERAL.maxConcurrentSounds.get();
        boolean enabled = AmbientColonyConfig.GENERAL.enabled.get();
        int volumePercent = (int) Math.round(AmbientColonyConfig.GENERAL.masterVolume.get() * 100.0);
        String colonyName = snapshot.activeColonyName() != null ? snapshot.activeColonyName() : "None";
        String timeWindow = director.getEventTracker().describeTimeWindow(level);
        String weather = director.getEventTracker().describeWeather(level);

        List<String> lines = new ArrayList<>();
        lines.add(String.format(
                Locale.ROOT,
                "AmbientColony [%s] | Vol: %d%% | Pace: %.2fx",
                enabled ? "ON" : "OFF",
                volumePercent,
                AmbientColonyConfig.GENERAL.cooldownMultiplier.get()
        ));
        lines.add(String.format(
                Locale.ROOT,
                "Colony: %s | Candidates: %d | Voices: %d/%d",
                colonyName,
                snapshot.candidateCount(),
                activeVoices,
                maxVoices
        ));
        lines.add(director.getBedDebugSummary().formatSummaryLine());
        String flags = "";
        if (snapshot.raiding()) {
            flags += " | RAID";
        }
        if (snapshot.lateNight()) {
            flags += " | QUIET";
        }
        lines.add(String.format(
                Locale.ROOT,
                "Time: %s | Weather: %s%s",
                timeWindow,
                weather,
                flags
        ));
        int recentHeaderIndex = lines.size();
        lines.add("Recent Sounds:");

        List<AudioDirector.PlayedSoundRecord> recent = snapshot.recentSounds();
        if (recent.isEmpty()) {
            lines.add("  (none yet)");
        } else {
            int start = Math.max(0, recent.size() - MAX_RECENT_HUD_SOUNDS);
            for (int i = recent.size() - 1; i >= start; i--) {
                AudioDirector.PlayedSoundRecord entry = recent.get(i);
                lines.add(String.format(
                        Locale.ROOT,
                        "  %s | %s [%s] %.1fm v=%.2f p=%.2f",
                        entry.buildingProfileId(),
                        entry.soundKey(),
                        entry.tier().name(),
                        entry.distanceBlocks(),
                        entry.volume(),
                        entry.pitch()
                ));
            }
        }

        Font font = minecraft.font;
        int maxWidth = 0;
        for (String line : lines) {
            maxWidth = Math.max(maxWidth, font.width(line));
        }

        int panelWidth = maxWidth + PADDING * 2;
        int panelHeight = lines.size() * LINE_HEIGHT + PADDING * 2 - 2;

        guiGraphics.fill(PANEL_X, PANEL_Y, PANEL_X + panelWidth, PANEL_Y + panelHeight, BACKGROUND_COLOR);
        guiGraphics.renderOutline(PANEL_X, PANEL_Y, panelWidth, panelHeight, BORDER_COLOR);

        int y = PANEL_Y + PADDING;
        for (int i = 0; i < lines.size(); i++) {
            int color;
            if (i == 0) {
                color = HEADER_COLOR;
            } else if (i == recentHeaderIndex || (recent.isEmpty() && i == recentHeaderIndex + 1)) {
                color = MUTED_COLOR;
            } else {
                color = TEXT_COLOR;
            }
            guiGraphics.drawString(font, lines.get(i), PANEL_X + PADDING, y, color, true);
            y += LINE_HEIGHT;
        }
    }
}
