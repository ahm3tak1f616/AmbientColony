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
    private static final long LATE_NIGHT_START_TICK = 15500L;
    private static final long NIGHT_END_TICK = 23000L;

    private static final long BELL_COOLDOWN_TICKS = 1200L;
    private static final long RAID_HORN_COOLDOWN_TICKS = 1200L;
    private static final float RAIN_VOLUME_FACTOR = 0.5f;

    private static final int MORNING_BELL_TOLLS = 2;
    private static final int MORNING_BELL_INTERVAL_TICKS = 40;
    private static final int EVENING_BELL_TOLLS = 3;
    private static final int EVENING_BELL_INTERVAL_TICKS = 42;

    private static final int BELFRY_ROOF_SCAN_HEIGHT = 48;
    private static final double BELFRY_CLEARANCE_BLOCKS = 3.0;
    private static final double BELFRY_OPEN_SKY_FALLBACK_OFFSET = 3.5;

    private static final SoundLayer MORNING_BELL_LAYER = createEventLayer(
            ModSounds.EVENT_COLONY_BELL.getId(),
            1.04f,
            1.08f,
            1.05f
    );
    private static final SoundLayer EVENING_BELL_LAYER = createEventLayer(
            ModSounds.EVENT_COLONY_BELL.getId(),
            0.89f,
            0.93f,
            1.10f
    );
    private static final SoundLayer RAID_HORN_LAYER = createEventLayer(
            ModSounds.EVENT_RAID_HORN.getId(),
            0.95f,
            1.05f,
            1.15f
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
            SoundLayer layer,
            int tollCount,
            int tollIntervalTicks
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
     * Returns true during Minecraft's dusk/evening window ({@code 12000..12999}).
     */
    public boolean isEvening(ClientLevel level) {
        long timeOfDay = Math.floorMod(level.getDayTime(), TICKS_PER_DAY);
        return timeOfDay >= EVENING_BELL_START_TICK && timeOfDay < NIGHT_START_TICK;
    }

    /**
     * Returns true during quiet late-night hours ({@code 15500..22999}) when social chatter settles down.
     */
    public boolean isLateNight(ClientLevel level) {
        long timeOfDay = Math.floorMod(level.getDayTime(), TICKS_PER_DAY);
        return timeOfDay >= LATE_NIGHT_START_TICK && timeOfDay < NIGHT_END_TICK;
    }

    /**
     * Returns the time-of-day scalar for colony-wide town bustle: full during daytime,
     * smoothly tapering across dusk ({@code 12000..13000}), and silent at night ({@code 13000..23999}).
     */
    public float getTownBustleTimeScale(ClientLevel level) {
        long timeOfDay = Math.floorMod(level.getDayTime(), TICKS_PER_DAY);
        if (timeOfDay < EVENING_BELL_START_TICK) {
            return 1.0f;
        }
        if (timeOfDay < NIGHT_START_TICK) {
            return Math.max(0.0f, 1.0f - (timeOfDay - EVENING_BELL_START_TICK) / 1000.0f);
        }
        return 0.0f;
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
            ColonyEventTrigger bellTrigger = checkBellTransition(level, colony, listenerPos, timeOfDay);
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
    private ColonyEventTrigger checkBellTransition(ClientLevel level, IColonyView colony, Vec3 listenerPos, long timeOfDay) {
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
        Vec3 anchor = resolveBelfryAnchor(level, townHallPos);
        if (isOutsideColonyWideRange(anchor, listenerPos)) {
            return null;
        }

        return crossedIntoMorning
                ? new ColonyEventTrigger(
                        ColonyEventType.MORNING_BELL,
                        townHallPos,
                        ModBuildings.TOWNHALL_ID,
                        anchor,
                        MORNING_BELL_LAYER,
                        MORNING_BELL_TOLLS,
                        MORNING_BELL_INTERVAL_TICKS
                )
                : new ColonyEventTrigger(
                        ColonyEventType.EVENING_BELL,
                        townHallPos,
                        ModBuildings.TOWNHALL_ID,
                        anchor,
                        EVENING_BELL_LAYER,
                        EVENING_BELL_TOLLS,
                        EVENING_BELL_INTERVAL_TICKS
                );
    }

    /**
     * Places the bell anchor in open sky above the Town Hall's highest solid roof block so Sound Physics
     * preserves crisp outdoor directionality and natural reverb, with a safe subterranean fallback.
     */
    public static Vec3 resolveBelfryAnchor(ClientLevel level, BlockPos hutPos) {
        if (!level.isLoaded(hutPos)) {
            return new Vec3(hutPos.getX() + 0.5, hutPos.getY() + BELFRY_OPEN_SKY_FALLBACK_OFFSET, hutPos.getZ() + 0.5);
        }

        int maxY = Math.min(level.getMaxBuildHeight() - 4, hutPos.getY() + BELFRY_ROOF_SCAN_HEIGHT);
        int highestSolidY = Integer.MIN_VALUE;
        for (int y = hutPos.getY(); y <= maxY; y++) {
            BlockPos probe = new BlockPos(hutPos.getX(), y, hutPos.getZ());
            if (!level.getBlockState(probe).getCollisionShape(level, probe).isEmpty()) {
                highestSolidY = y;
            }
        }

        if (highestSolidY == Integer.MIN_VALUE) {
            return new Vec3(hutPos.getX() + 0.5, hutPos.getY() + BELFRY_OPEN_SKY_FALLBACK_OFFSET, hutPos.getZ() + 0.5);
        }

        int targetY = (int) Math.ceil(highestSolidY + BELFRY_CLEARANCE_BLOCKS);
        int maxSkySearchY = Math.min(level.getMaxBuildHeight() - 1, targetY + 4);
        for (int y = targetY; y <= maxSkySearchY; y++) {
            BlockPos skyPos = new BlockPos(hutPos.getX(), y, hutPos.getZ());
            if (level.getBlockState(skyPos).getCollisionShape(level, skyPos).isEmpty() && level.canSeeSky(skyPos)) {
                double anchorY = Math.max(highestSolidY + BELFRY_CLEARANCE_BLOCKS, y + 0.25);
                return new Vec3(hutPos.getX() + 0.5, anchorY, hutPos.getZ() + 0.5);
            }
        }

        // Subterranean fallback: pick the lowest open interior space above the hut block.
        int maxCaveY = Math.min(level.getMaxBuildHeight() - 1, hutPos.getY() + 12);
        for (int y = hutPos.getY() + 1; y <= maxCaveY; y++) {
            BlockPos interior = new BlockPos(hutPos.getX(), y, hutPos.getZ());
            if (level.getBlockState(interior).getCollisionShape(level, interior).isEmpty()) {
                return new Vec3(hutPos.getX() + 0.5, y + 0.5, hutPos.getZ() + 0.5);
            }
        }
        return new Vec3(hutPos.getX() + 0.5, hutPos.getY() + 2.5, hutPos.getZ() + 0.5);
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
        if (isOutsideColonyWideRange(anchorPos, listenerPos)) {
            return null;
        }

        return new ColonyEventTrigger(ColonyEventType.RAID_HORN, anchorId, profileId, anchorPos, RAID_HORN_LAYER, 1, 0);
    }

    private boolean canTriggerBell(long gameTime) {
        return lastBellGameTime == Long.MIN_VALUE || (gameTime - lastBellGameTime) >= BELL_COOLDOWN_TICKS;
    }

    private boolean canTriggerRaidHorn(long gameTime) {
        return lastRaidHornGameTime == Long.MIN_VALUE || (gameTime - lastRaidHornGameTime) >= RAID_HORN_COOLDOWN_TICKS;
    }

    private static boolean isOutsideColonyWideRange(Vec3 anchorPos, Vec3 listenerPos) {
        double maxDistance = PropagationTier.COLONY_WIDE.getAttenuationDistance() * 1.15;
        return anchorPos.distanceToSqr(listenerPos) > maxDistance * maxDistance;
    }

    private static boolean isRainingOrThundering(ClientLevel level) {
        return level.isRaining() || level.isThundering();
    }

    private static SoundLayer createEventLayer(
            ResourceLocation soundId,
            float pitchMin,
            float pitchMax,
            float volumeMultiplier
    ) {
        return new SoundLayer(
                soundId,
                1,
                5,
                PropagationTier.COLONY_WIDE,
                1.0f,
                pitchMin,
                pitchMax,
                volumeMultiplier,
                TimeWindow.ANY,
                WeatherRule.ANY
        );
    }
}
