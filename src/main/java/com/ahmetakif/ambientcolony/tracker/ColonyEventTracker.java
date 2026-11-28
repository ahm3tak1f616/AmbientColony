package com.ahmetakif.ambientcolony.tracker;

import com.ahmetakif.ambientcolony.model.PropagationTier;
import com.ahmetakif.ambientcolony.model.SoundLayer;
import com.ahmetakif.ambientcolony.model.TimeWindow;
import com.ahmetakif.ambientcolony.model.WeatherRule;
import com.ahmetakif.ambientcolony.registry.BuildingProfileRegistry;
import com.ahmetakif.ambientcolony.registry.ModSounds;
import com.minecolonies.api.colony.IColonyView;
import com.minecolonies.api.colony.buildings.ModBuildings;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import com.minecolonies.api.colony.buildings.workerbuildings.ITownHallView;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Tracks Minecraft time-of-day, weather rules, and edge-triggered colony-wide audio events
 * (town hall morning/evening bells and raid horns).
 */
public class ColonyEventTracker {
    private static final long TICKS_PER_DAY = 24000L;
    private static final long MORNING_BELL_MAX_TICK = 120L;
    private static final long EVENING_BELL_START_TICK = 12000L;
    private static final long EVENING_BELL_END_TICK = 12120L;
    private static final long NIGHT_START_TICK = 13000L;
    private static final long NIGHT_END_TICK = 23000L;

    private static final long BELL_COOLDOWN_TICKS = 1200L;
    private static final long RAID_HORN_COOLDOWN_TICKS = 1200L;
    private static final float RAIN_VOLUME_FACTOR = 0.5f;

    private static final SoundLayer MORNING_BELL_LAYER = createEventLayer(
            ModSounds.EVENT_COLONY_BELL.getId(),
            0.98f,
            1.04f
    );
    private static final SoundLayer EVENING_BELL_LAYER = createEventLayer(
            ModSounds.EVENT_COLONY_BELL.getId(),
            0.90f,
            0.96f
    );
    private static final SoundLayer RAID_HORN_LAYER = createEventLayer(
            ModSounds.EVENT_RAID_HORN.getId(),
            0.95f,
            1.05f
    );

    public enum ColonyEventType {
        MORNING_BELL("townhall"),
        EVENING_BELL("townhall"),
        RAID_HORN("guardtower");

        private final String defaultProfileId;

        ColonyEventType(String defaultProfileId) {
            this.defaultProfileId = defaultProfileId;
        }

        public String getDefaultProfileId() {
            return defaultProfileId;
        }
    }

    public record ColonyEventTrigger(
            ColonyEventType type,
            BlockPos anchorBuildingId,
            String sourceProfileId,
            Vec3 anchorPos,
            SoundLayer layer
    ) {
    }

    @Nullable
    private ResourceKey<Level> activeDimension;
    private int activeColonyId = -1;
    private boolean initializedForColony;
    private long lastObservedTimeOfDay = -1L;
    private boolean wasRaiding;
    private long lastBellGameTime = Long.MIN_VALUE;
    private long lastRaidHornGameTime = Long.MIN_VALUE;

    /**
     * Returns a concise human-readable label for the current Minecraft time-of-day window.
     */
    public String describeTimeWindow(ClientLevel level) {
        long timeOfDay = Math.floorMod(level.getDayTime(), TICKS_PER_DAY);
        if (timeOfDay < EVENING_BELL_START_TICK) {
            return "DAY (" + timeOfDay + ")";
        }
        if (timeOfDay < NIGHT_START_TICK) {
            return "EVENING (" + timeOfDay + ")";
        }
        if (timeOfDay < NIGHT_END_TICK) {
            return "NIGHT (" + timeOfDay + ")";
        }
        return "DAWN (" + timeOfDay + ")";
    }

    /**
     * Returns a concise human-readable weather label for {@code level}.
     */
    public String describeWeather(ClientLevel level) {
        if (level.isThundering()) {
            return "THUNDER";
        }
        if (level.isRaining()) {
            return "RAIN";
        }
        return "CLEAR";
    }

    /**
     * Returns all built-in colony event sound layers (morning bell, evening bell, raid horn).
     */
    public static List<SoundLayer> getEventLayers() {
        return List.of(MORNING_BELL_LAYER, EVENING_BELL_LAYER, RAID_HORN_LAYER);
    }

    /**
     * Checks whether the current {@link ClientLevel} time-of-day satisfies {@code window}.
     */
    public boolean matchesTimeWindow(ClientLevel level, TimeWindow window) {
        long timeOfDay = Math.floorMod(level.getDayTime(), TICKS_PER_DAY);
        return switch (window) {
            case ANY -> true;
            case DAY_ONLY -> timeOfDay < EVENING_BELL_START_TICK;
            case EVENING_AND_NIGHT -> timeOfDay >= EVENING_BELL_START_TICK;
            case NIGHT_ONLY -> timeOfDay >= NIGHT_START_TICK && timeOfDay < NIGHT_END_TICK;
        };
    }

    /**
     * Checks whether the current {@link ClientLevel} weather satisfies {@code rule}.
     */
    public boolean matchesWeatherRule(ClientLevel level, WeatherRule rule) {
        if (rule == WeatherRule.CLEAR_ONLY) {
            return !isRainingOrThundering(level);
        }
        return true;
    }

    /**
     * Returns the weather volume scaling factor for {@code rule}.
     */
    public float getWeatherVolumeFactor(ClientLevel level, WeatherRule rule) {
        if (rule == WeatherRule.REDUCED_IN_RAIN && isRainingOrThundering(level)) {
            return RAIN_VOLUME_FACTOR;
        }
        return 1.0f;
    }

    /**
     * Evaluates discrete edge-triggered colony events for the current scan tick.
     * Baseline state is captured on first observation of a colony/dimension to prevent join-time spam.
     */
    public List<ColonyEventTrigger> pollEvents(
            ClientLevel level,
            @Nullable IColonyView colony,
            Vec3 listenerPos,
            boolean enableColonyBells,
            boolean enableRaidHorn
    ) {
        if (colony == null) {
            return Collections.emptyList();
        }

        ResourceKey<Level> dimension = level.dimension();
        long timeOfDay = Math.floorMod(level.getDayTime(), TICKS_PER_DAY);
        long gameTime = level.getGameTime();
        boolean currentlyRaiding = colony.isRaiding();

        if (!initializedForColony || activeColonyId != colony.getID() || !Objects.equals(activeDimension, dimension)) {
            activeDimension = dimension;
            activeColonyId = colony.getID();
            initializedForColony = true;
            lastObservedTimeOfDay = timeOfDay;
            wasRaiding = currentlyRaiding;
            return Collections.emptyList();
        }

        List<ColonyEventTrigger> triggered = null;

        if (enableColonyBells && canTriggerBell(gameTime)) {
            ColonyEventTrigger bellTrigger = checkBellTransition(colony, listenerPos, timeOfDay);
            if (bellTrigger != null) {
                lastBellGameTime = gameTime;
                triggered = new ArrayList<>(2);
                triggered.add(bellTrigger);
            }
        }

        if (enableRaidHorn && !wasRaiding && currentlyRaiding && canTriggerRaidHorn(gameTime)) {
            ColonyEventTrigger hornTrigger = createRaidHornTrigger(colony, listenerPos);
            if (hornTrigger != null) {
                lastRaidHornGameTime = gameTime;
                if (triggered == null) {
                    triggered = new ArrayList<>(1);
                }
                triggered.add(hornTrigger);
            }
        }

        lastObservedTimeOfDay = timeOfDay;
        wasRaiding = currentlyRaiding;
        return triggered == null ? Collections.emptyList() : triggered;
    }

    /**
     * Resets all tracked state on client disconnect or world/dimension unload.
     */
    public void reset() {
        activeDimension = null;
        activeColonyId = -1;
        initializedForColony = false;
        lastObservedTimeOfDay = -1L;
        wasRaiding = false;
        lastBellGameTime = Long.MIN_VALUE;
        lastRaidHornGameTime = Long.MIN_VALUE;
    }

    @Nullable
    private ColonyEventTrigger checkBellTransition(IColonyView colony, Vec3 listenerPos, long timeOfDay) {
        boolean crossedIntoMorning = timeOfDay <= MORNING_BELL_MAX_TICK
                && (lastObservedTimeOfDay > EVENING_BELL_START_TICK || lastObservedTimeOfDay > timeOfDay);
        boolean crossedIntoEvening = timeOfDay >= EVENING_BELL_START_TICK
                && timeOfDay <= EVENING_BELL_END_TICK
                && lastObservedTimeOfDay >= 0
                && lastObservedTimeOfDay < EVENING_BELL_START_TICK;

        if (!crossedIntoMorning && !crossedIntoEvening) {
            return null;
        }

        ITownHallView townHall = colony.getClientBuildingManager().getTownHall();
        if (townHall == null || townHall.isDeconstructed() || townHall.getBuildingLevel() < 1) {
            return null;
        }

        BlockPos townHallPos = townHall.getID();
        Vec3 anchor = Vec3.atCenterOf(townHallPos);
        if (!isWithinColonyWideRange(anchor, listenerPos)) {
            return null;
        }

        return crossedIntoMorning
                ? new ColonyEventTrigger(ColonyEventType.MORNING_BELL, townHallPos, ModBuildings.TOWNHALL_ID, anchor, MORNING_BELL_LAYER)
                : new ColonyEventTrigger(ColonyEventType.EVENING_BELL, townHallPos, ModBuildings.TOWNHALL_ID, anchor, EVENING_BELL_LAYER);
    }

    @Nullable
    private ColonyEventTrigger createRaidHornTrigger(IColonyView colony, Vec3 listenerPos) {
        IBuildingView bestDefenseBuilding = null;
        double bestDefenseDistSq = Double.MAX_VALUE;

        for (IBuildingView building : colony.getClientBuildingManager().getBuildings().values()) {
            if (building == null || building.isDeconstructed() || building.getBuildingLevel() < 1) {
                continue;
            }
            String key = BuildingProfileRegistry.extractRegistryKey(building);
            if (ModBuildings.GUARD_TOWER_ID.equals(key)
                    || ModBuildings.BARRACKS_TOWER_ID.equals(key)
                    || ModBuildings.BARRACKS_ID.equals(key)) {
                double distSq = building.getPosition().distToCenterSqr(listenerPos);
                if (distSq < bestDefenseDistSq) {
                    bestDefenseDistSq = distSq;
                    bestDefenseBuilding = building;
                }
            }
        }

        BlockPos anchorId;
        String profileId;
        if (bestDefenseBuilding != null) {
            anchorId = bestDefenseBuilding.getID();
            String key = BuildingProfileRegistry.extractRegistryKey(bestDefenseBuilding);
            profileId = key != null ? key : ColonyEventType.RAID_HORN.getDefaultProfileId();
        } else {
            ITownHallView townHall = colony.getClientBuildingManager().getTownHall();
            if (townHall != null && !townHall.isDeconstructed() && townHall.getBuildingLevel() >= 1) {
                anchorId = townHall.getID();
                profileId = ModBuildings.TOWNHALL_ID;
            } else if (colony.getCenter() != null) {
                anchorId = colony.getCenter();
                profileId = ModBuildings.TOWNHALL_ID;
            } else {
                return null;
            }
        }

        Vec3 anchorPos = Vec3.atCenterOf(anchorId);
        if (!isWithinColonyWideRange(anchorPos, listenerPos)) {
            return null;
        }

        return new ColonyEventTrigger(ColonyEventType.RAID_HORN, anchorId, profileId, anchorPos, RAID_HORN_LAYER);
    }

    private boolean canTriggerBell(long gameTime) {
        return lastBellGameTime == Long.MIN_VALUE || (gameTime - lastBellGameTime) >= BELL_COOLDOWN_TICKS;
    }

    private boolean canTriggerRaidHorn(long gameTime) {
        return lastRaidHornGameTime == Long.MIN_VALUE || (gameTime - lastRaidHornGameTime) >= RAID_HORN_COOLDOWN_TICKS;
    }

    private static boolean isWithinColonyWideRange(Vec3 anchorPos, Vec3 listenerPos) {
        double maxDistance = PropagationTier.COLONY_WIDE.getAttenuationDistance() * 1.15;
        return anchorPos.distanceToSqr(listenerPos) <= maxDistance * maxDistance;
    }

    private static boolean isRainingOrThundering(ClientLevel level) {
        return level.isRaining() || level.isThundering();
    }

    private static SoundLayer createEventLayer(
            ResourceLocation soundId,
            float pitchMin,
            float pitchMax
    ) {
        return new SoundLayer(
                soundId,
                1,
                5,
                PropagationTier.COLONY_WIDE,
                1.0f,
                pitchMin,
                pitchMax,
                1.0f,
                TimeWindow.ANY,
                WeatherRule.ANY
        );
    }
}
