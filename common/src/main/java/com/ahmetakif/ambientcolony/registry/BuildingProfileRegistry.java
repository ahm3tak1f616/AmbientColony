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

public class BuildingProfileRegistry {
    private final Map<String, BuildingAcousticProfile> profiles = new LinkedHashMap<>();

    public void register(BuildingAcousticProfile profile) {
        Objects.requireNonNull(profile, "profile must not be null");
        String normalizedKey = normalizeKey(profile.buildingRegistryId());
        if (normalizedKey.isEmpty()) {
            throw new IllegalArgumentException("Normalized building registry id must not be empty");
        }
        profiles.put(normalizedKey, profile);
    }

    public Optional<BuildingAcousticProfile> getProfile(@Nullable IBuildingView buildingView) {
        String key = extractRegistryKey(buildingView);
        return key == null ? Optional.empty() : Optional.ofNullable(profiles.get(key));
    }

    public Collection<BuildingAcousticProfile> getAllProfiles() {
        return Collections.unmodifiableCollection(profiles.values());
    }

    public boolean isEmpty() {
        return profiles.isEmpty();
    }

    public void registerDefaults() {
        DefaultBuildingProfiles.registerAll(this);
    }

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

    public static String normalizeKey(String registryPath) {
        String trimmed = Objects.requireNonNull(registryPath, "registryPath must not be null").trim();
        int colonIdx = trimmed.indexOf(':');
        String path = colonIdx >= 0 ? trimmed.substring(colonIdx + 1) : trimmed;
        return path.toLowerCase(Locale.ROOT);
    }
}
