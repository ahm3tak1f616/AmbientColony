package com.ahmetakif.ambientcolony.registry;

import com.ahmetakif.ambientcolony.model.BuildingAcousticProfile;
import com.minecolonies.api.colony.buildings.registry.BuildingEntry;
import com.minecolonies.api.colony.buildings.views.IBuildingView;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Registry mapping normalized MineColonies building registry paths to their {@link BuildingAcousticProfile}.
 */
public class BuildingProfileRegistry {
    private final Map<String, BuildingAcousticProfile> profiles = new LinkedHashMap<>();

    /**
     * Registers or replaces a building acoustic profile under its normalized registry key.
     */
    public void register(BuildingAcousticProfile profile) {
        Objects.requireNonNull(profile, "profile must not be null");
        String normalizedKey = normalizeKey(profile.buildingRegistryId());
        if (normalizedKey.isEmpty()) {
            throw new IllegalArgumentException("Normalized building registry id must not be empty");
        }
        profiles.put(normalizedKey, profile);
    }

    /**
     * Looks up a registered profile by building registry path (or namespaced ID).
     */
    public Optional<BuildingAcousticProfile> getProfile(@Nullable String registryPath) {
        if (registryPath == null || registryPath.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(profiles.get(normalizeKey(registryPath)));
    }

    /**
     * Looks up a registered profile for a MineColonies {@link IBuildingView}.
     */
    public Optional<BuildingAcousticProfile> getProfile(@Nullable IBuildingView buildingView) {
        String key = extractRegistryKey(buildingView);
        return key == null ? Optional.empty() : Optional.ofNullable(profiles.get(key));
    }

    /**
     * Returns an unmodifiable view of all registered profiles.
     */
    public Collection<BuildingAcousticProfile> getAllProfiles() {
        return Collections.unmodifiableCollection(profiles.values());
    }

    public boolean isEmpty() {
        return profiles.isEmpty();
    }

    public int size() {
        return profiles.size();
    }

    public void clear() {
        profiles.clear();
    }

    /**
     * Registers all built-in MineColonies building acoustic profiles.
     */
    public void registerDefaults() {
        DefaultBuildingProfiles.registerAll(this);
    }

    /**
     * Extracts and normalizes the building registry path from a MineColonies {@link IBuildingView}.
     */
    @Nullable
    public static String extractRegistryKey(@Nullable IBuildingView buildingView) {
        if (buildingView == null) {
            return null;
        }
        BuildingEntry entry = buildingView.getBuildingType();
        if (entry == null) {
            return null;
        }
        ResourceLocation registryName = entry.getRegistryName();
        if (registryName == null) {
            return null;
        }
        return normalizeKey(registryName.getPath());
    }

    /**
     * Normalizes a registry ID or path to a lowercase path key (e.g. {@code "minecolonies:Blacksmith"} -> {@code "blacksmith"}).
     */
    public static String normalizeKey(String registryPath) {
        String trimmed = Objects.requireNonNull(registryPath, "registryPath must not be null").trim();
        int colonIdx = trimmed.indexOf(':');
        String path = colonIdx >= 0 ? trimmed.substring(colonIdx + 1) : trimmed;
        return path.toLowerCase(Locale.ROOT);
    }
}
