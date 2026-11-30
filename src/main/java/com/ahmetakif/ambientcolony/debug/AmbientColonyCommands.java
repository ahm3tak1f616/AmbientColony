package com.ahmetakif.ambientcolony.debug;

import com.ahmetakif.ambientcolony.AmbientColonyMod;
import com.ahmetakif.ambientcolony.audio.AudioDirector;
import com.ahmetakif.ambientcolony.config.AmbientColonyConfig;
import com.ahmetakif.ambientcolony.registry.ModSounds;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

import java.util.List;
import java.util.Locale;

/**
 * Client-side {@code /ambientcolony} commands for controlling playback, HUD, and inspecting acoustic state.
 */
public final class AmbientColonyCommands {
    private static final int MAX_STATUS_RECENT_SOUNDS = 3;

    private static final SuggestionProvider<CommandSourceStack> SOUND_PATH_SUGGESTIONS = (context, builder) -> {
        List<String> paths = ModSounds.getAllRegisteredSounds().stream()
                .map(holder -> holder.getId().getPath())
                .sorted()
                .toList();
        return SharedSuggestionProvider.suggest(paths, builder);
    };

    private AmbientColonyCommands() {
    }

    /**
     * Registers the client command listener on the NeoForge event bus.
     */
    public static void register(IEventBus eventBus) {
        eventBus.addListener(AmbientColonyCommands::onRegisterClientCommands);
    }

    private static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("ambientcolony")
                        .then(Commands.literal("toggle").executes(AmbientColonyCommands::executeToggle))
                        .then(Commands.literal("volume")
                                .executes(AmbientColonyCommands::executeGetVolume)
                                .then(Commands.argument("value", DoubleArgumentType.doubleArg(0.0, 2.0))
                                        .executes(AmbientColonyCommands::executeSetVolume)))
                        .then(Commands.literal("status").executes(AmbientColonyCommands::executeStatus))
                        .then(Commands.literal("hud").executes(AmbientColonyCommands::executeHud))
                        .then(Commands.literal("play")
                                .then(Commands.argument("sound", ResourceLocationArgument.id())
                                        .suggests(SOUND_PATH_SUGGESTIONS)
                                        .executes(AmbientColonyCommands::executePlay)))
        );
    }

    private static int executeToggle(CommandContext<CommandSourceStack> context) {
        boolean nextEnabled = !AmbientColonyConfig.GENERAL.enabled.get();
        AmbientColonyConfig.GENERAL.enabled.set(nextEnabled);
        AmbientColonyConfig.GENERAL.enabled.save();

        AudioDirector director = AmbientColonyMod.getAudioDirector();
        if (director != null) {
            if (!nextEnabled) {
                director.stopAllSounds();
            } else {
                director.onConfigChanged();
            }
        }

        context.getSource().sendSuccess(
                () -> Component.literal("[AmbientColony] Audio engine " + (nextEnabled ? "enabled" : "disabled") + ".")
                        .withStyle(nextEnabled ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                false
        );
        return 1;
    }

    private static int executeGetVolume(CommandContext<CommandSourceStack> context) {
        int percent = (int) Math.round(AmbientColonyConfig.GENERAL.masterVolume.get() * 100.0);
        context.getSource().sendSuccess(
                () -> Component.literal("[AmbientColony] Master volume: " + percent + "%.")
                        .withStyle(ChatFormatting.AQUA),
                false
        );
        return 1;
    }

    private static int executeSetVolume(CommandContext<CommandSourceStack> context) {
        double value = DoubleArgumentType.getDouble(context, "value");
        AmbientColonyConfig.GENERAL.masterVolume.set(value);
        AmbientColonyConfig.GENERAL.masterVolume.save();

        AudioDirector director = AmbientColonyMod.getAudioDirector();
        if (director != null) {
            director.onConfigChanged();
        }

        int percent = (int) Math.round(value * 100.0);
        context.getSource().sendSuccess(
                () -> Component.literal("[AmbientColony] Master volume set to " + percent + "%.")
                        .withStyle(ChatFormatting.GREEN),
                false
        );
        return 1;
    }

    private static int executeStatus(CommandContext<CommandSourceStack> context) {
        AudioDirector director = AmbientColonyMod.getAudioDirector();
        if (director == null) {
            context.getSource().sendFailure(Component.literal("AmbientColony AudioDirector is not initialized."));
            return 0;
        }

        AudioDirector.DebugSnapshot snapshot = director.getDebugSnapshot();
        boolean enabled = AmbientColonyConfig.GENERAL.enabled.get();
        int volumePercent = (int) Math.round(AmbientColonyConfig.GENERAL.masterVolume.get() * 100.0);
        double cooldownMultiplier = AmbientColonyConfig.GENERAL.cooldownMultiplier.get();
        AmbientColonyConfig.SoundChannel channel = AmbientColonyConfig.GENERAL.soundChannel.get();
        int activeVoices = director.getActiveVoiceCount();
        int maxVoices = AmbientColonyConfig.GENERAL.maxConcurrentSounds.get();
        String colonyName = snapshot.activeColonyName() != null ? snapshot.activeColonyName() : "None";

        context.getSource().sendSuccess(() -> Component.literal(String.format(
                Locale.ROOT,
                "[AmbientColony] Enabled=%s | Vol=%d%% | Pace=%.2fx | Colony=%s | Candidates=%d | Voices=%d/%d | Channel=%s",
                enabled,
                volumePercent,
                cooldownMultiplier,
                colonyName,
                snapshot.candidateCount(),
                activeVoices,
                maxVoices,
                channel.name()
        )).withStyle(ChatFormatting.GREEN), false);

        String bedSummaryLine = "  " + director.getBedDebugSummary().formatSummaryLine();
        context.getSource().sendSuccess(
                () -> Component.literal(bedSummaryLine).withStyle(ChatFormatting.GRAY),
                false
        );

        List<AudioDirector.PlayedSoundRecord> recent = snapshot.recentSounds();
        if (recent.isEmpty()) {
            context.getSource().sendSuccess(
                    () -> Component.literal("  Recent sounds: (none)").withStyle(ChatFormatting.GRAY),
                    false
            );
            return 1;
        }

        int start = Math.max(0, recent.size() - MAX_STATUS_RECENT_SOUNDS);
        for (int i = recent.size() - 1; i >= start; i--) {
            AudioDirector.PlayedSoundRecord entry = recent.get(i);
            context.getSource().sendSuccess(() -> Component.literal(String.format(
                    Locale.ROOT,
                    "  • %s (%s) [%s] %.1fm",
                    entry.soundKey(),
                    entry.buildingProfileId(),
                    entry.tier().name(),
                    entry.distanceBlocks()
            )).withStyle(ChatFormatting.AQUA), false);
        }
        return 1;
    }

    private static int executeHud(CommandContext<CommandSourceStack> context) {
        boolean nextVisible = !AmbientColonyConfig.DEBUG.showDebugHud.get();
        AmbientColonyConfig.DEBUG.showDebugHud.set(nextVisible);
        AmbientColonyConfig.DEBUG.showDebugHud.save();

        context.getSource().sendSuccess(
                () -> Component.literal("[AmbientColony] Debug HUD " + (nextVisible ? "enabled" : "disabled") + ".")
                        .withStyle(nextVisible ? ChatFormatting.GREEN : ChatFormatting.YELLOW),
                false
        );
        return 1;
    }

    private static int executePlay(CommandContext<CommandSourceStack> context) {
        AudioDirector director = AmbientColonyMod.getAudioDirector();
        Player player = Minecraft.getInstance().player;
        if (director == null || player == null) {
            context.getSource().sendFailure(Component.literal("Player or AudioDirector is unavailable."));
            return 0;
        }

        ResourceLocation rawArg = ResourceLocationArgument.getId(context, "sound");
        ResourceLocation soundId = ResourceLocation.DEFAULT_NAMESPACE.equals(rawArg.getNamespace())
                ? ResourceLocation.fromNamespaceAndPath(AmbientColonyMod.MOD_ID, rawArg.getPath())
                : rawArg;

        if (ModSounds.getRegisteredHolder(soundId).isEmpty()) {
            context.getSource().sendFailure(Component.literal("Unknown AmbientColony sound: " + soundId));
            return 0;
        }

        boolean played = director.playDebugPreview(soundId, player.getEyePosition());
        if (!played) {
            context.getSource().sendFailure(Component.literal(
                    "Could not play " + soundId + " (check volume sliders, voice budget, or sound registration)."
            ));
            return 0;
        }

        context.getSource().sendSuccess(
                () -> Component.literal("[AmbientColony] Playing " + soundId + ".")
                        .withStyle(ChatFormatting.GREEN),
                false
        );
        return 1;
    }
}
