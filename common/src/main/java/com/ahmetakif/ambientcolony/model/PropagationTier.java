package com.ahmetakif.ambientcolony.model;

public enum PropagationTier {
    INTIMATE(12, 0.60f, 0.85f),
    LOCAL(24, 0.80f, 1.00f),
    CARRYING(36, 0.95f, 1.20f),
    COLONY_WIDE(96, 1.05f, 1.15f);

    private final int attenuationDistance;
    private final float defaultMinVolume;
    private final float defaultMaxVolume;

    PropagationTier(int attenuationDistance, float defaultMinVolume, float defaultMaxVolume) {
        this.attenuationDistance = attenuationDistance;
        this.defaultMinVolume = defaultMinVolume;
        this.defaultMaxVolume = defaultMaxVolume;
    }

    public int getAttenuationDistance() {
        return attenuationDistance;
    }

    public float getDefaultMinVolume() {
        return defaultMinVolume;
    }

    public float getDefaultMaxVolume() {
        return defaultMaxVolume;
    }
}
