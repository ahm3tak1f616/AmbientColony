package com.ahmetakif.ambientcolony.debug;

import com.ahmetakif.ambientcolony.AmbientColonyClient;
import com.ahmetakif.ambientcolony.AmbientColonyMod;
import com.ahmetakif.ambientcolony.audio.AudioDirector;
import com.ahmetakif.ambientcolony.config.AmbientColonyConfig;
import com.ahmetakif.ambientcolony.registry.ModSoundIds;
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
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.IEventBus;

import java.util.List;
import java.util.Locale;

public final class AmbientColonyCommands {
    private static final int MAX_STATUS_RECENT_SOUNDS = 3;

    private static final SuggestionProvider<CommandSourceStack> SOUND_PATH_SUGGESTIONS = (context, builder) -> {
        List<String> paths = ModSoundIds.allIds().stream()
                .map(ResourceLocation::getPath)
                .sorted()
                .toList();
        return SharedSuggestionProvider.suggest(paths, builder);
    };

    private AmbientColonyCommands() {
    }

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
                        .then(Commands.literal("inspect").executes(AmbientColonyCommands::executeInspect))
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

        AudioDirector director = AmbientColonyClient.getAudioDirector();
        if (director != null) {
            director.onConfigChanged();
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

        AudioDirector director = AmbientColonyClient.getAudioDirector();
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
        AudioDirector director = AmbientColonyClient.getAudioDirector();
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

        String statusFlags = "";
        if (snapshot.raiding()) {
            statusFlags += " [RAID]";
        }
        if (snapshot.lateNight()) {
            statusFlags += " [QUIET]";
        }

        String mainStatus = String.format(
                Locale.ROOT,
                "[AmbientColony] Enabled=%s | Vol=%d%% | Pace=%.2fx | Colony=%s | Candidates=%d | Voices=%d/%d | Channel=%s%s",
                enabled,
                volumePercent,
                cooldownMultiplier,
                colonyName,
                snapshot.candidateCount(),
                activeVoices,
                maxVoices,
                channel.name(),
                statusFlags
        );
        context.getSource().sendSuccess(
                () -> Component.literal(mainStatus).withStyle(ChatFormatting.GREEN),
                false
        );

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

    private static int executeInspect(CommandContext<CommandSourceStack> context) {
        AudioDirector director = AmbientColonyClient.getAudioDirector();
        Minecraft minecraft = Minecraft.getInstance();
        if (director == null || minecraft.level == null || minecraft.player == null) {
            context.getSource().sendFailure(Component.literal("Player or AudioDirector is unavailable."));
            return 0;
        }

        AudioDirector.BuildingInspectionReport report = director.inspectNearestBuilding(minecraft.level, minecraft.player);
        if (report == null) {
            context.getSource().sendFailure(Component.literal("No built colony building found nearby."));
            return 0;
        }

        String distLabel = report.insideBuilding()
                ? String.format(Locale.ROOT, "inside (%.1fm)", report.distanceBlocks())
                : String.format(Locale.ROOT, "%.1fm", report.distanceBlocks());
        String mutedTag = report.buildingMuted() ? " [MUTED]" : "";
        String profileInfo = report.category() != null
                ? report.category() + "/" + report.anchorMode()
                : "no profile";
        String header = String.format(
                Locale.ROOT,
                "[AmbientColony] %s L%d (%s) | %s | %s%s",
                report.buildingId(),
                report.buildingLevel(),
                report.colonyName(),
                distLabel,
                profileInfo,
                mutedTag
        );
        context.getSource().sendSuccess(() -> Component.literal(header).withStyle(ChatFormatting.GREEN), false);

        String moveState = report.anchorCitizenMoving() ? "moving" : "stationary";
        String citizensLine = String.format(
                Locale.ROOT,
                "  Citizens: assigned=%d | inside=%d | awake=%d | working=%d | activeAssigned=%d (%s)",
                report.assignedCount(),
                report.totalInside(),
                report.awakeInside(),
                report.workingInside(),
                report.activeAssignedInside(),
                moveState
        );
        context.getSource().sendSuccess(() -> Component.literal(citizensLine).withStyle(ChatFormatting.GRAY), false);

        String cooldownText = report.cooldownRemainingTicks() > 0
                ? report.cooldownRemainingTicks() + "t"
                : "ready";
        String flags = "";
        if (report.raiding()) {
            flags += " [RAID]";
        }
        if (report.lateNight()) {
            flags += " [QUIET]";
        }
        String playbackLine = String.format(
                Locale.ROOT,
                "  Playback: %s | cooldown=%s | %s | %s%s",
                report.currentlyPlaying() ? "playing" : "idle",
                cooldownText,
                report.timeWindow(),
                report.weather(),
                flags
        );
        context.getSource().sendSuccess(() -> Component.literal(playbackLine).withStyle(ChatFormatting.GRAY), false);

        var bed = report.bedInfo();
        String bedLine;
        if (bed.active()) {
            bedLine = String.format(
                    Locale.ROOT,
                    "  Ambient loop: %s (vol=%.2f -> %.2f)",
                    bed.soundPath(),
                    bed.currentVolume(),
                    bed.targetVolume()
            );
        } else if ("not_supported".equals(bed.inactiveReason())) {
            bedLine = "  Ambient loop: none";
        } else {
            String target = bed.soundPath() != null ? bed.soundPath() + " " : "";
            bedLine = String.format(
                    Locale.ROOT,
                    "  Ambient loop: %sinactive (%s)",
                    target,
                    bed.inactiveReason()
            );
        }
        context.getSource().sendSuccess(() -> Component.literal(bedLine).withStyle(ChatFormatting.AQUA), false);

        if (report.totalLayerCount() == 0) {
            context.getSource().sendSuccess(() -> Component.literal("  One-shot layers: none").withStyle(ChatFormatting.GRAY), false);
        } else if (report.skipReasons().isEmpty()) {
            String layersLine = String.format(
                    Locale.ROOT,
                    "  One-shot layers: %d/%d eligible",
                    report.eligibleLayerCount(),
                    report.totalLayerCount()
            );
            context.getSource().sendSuccess(() -> Component.literal(layersLine).withStyle(ChatFormatting.AQUA), false);
        } else {
            StringBuilder reasons = new StringBuilder();
            report.skipReasons().forEach((reason, count) -> {
                if (reasons.length() > 0) {
                    reasons.append(", ");
                }
                reasons.append(reason).append(':').append(count);
            });
            String layersLine = String.format(
                    Locale.ROOT,
                    "  One-shot layers: %d/%d eligible (gated: %s)",
                    report.eligibleLayerCount(),
                    report.totalLayerCount(),
                    reasons
            );
            context.getSource().sendSuccess(() -> Component.literal(layersLine).withStyle(ChatFormatting.AQUA), false);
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
        AudioDirector director = AmbientColonyClient.getAudioDirector();
        Player player = Minecraft.getInstance().player;
        if (director == null || player == null) {
            context.getSource().sendFailure(Component.literal("Player or AudioDirector is unavailable."));
            return 0;
        }

        ResourceLocation rawArg = ResourceLocationArgument.getId(context, "sound");
        ResourceLocation soundId = ResourceLocation.DEFAULT_NAMESPACE.equals(rawArg.getNamespace())
                ? new ResourceLocation(AmbientColonyMod.MOD_ID, rawArg.getPath())
                : rawArg;

        if (!ModSoundIds.contains(soundId)) {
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
