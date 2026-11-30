package com.ahmetakif.ambientcolony.model;

/**
 * Defines acoustic propagation distances and baseline volume bounds for positioned 3D sounds.
 */
public enum PropagationTier {
    /**
     * Indoor details (pages, utensils, quiet creaks) that stay inside the room.
     */
    INTIMATE(12, 0.60f, 0.85f),
    /**
     * Standard craft and social sounds, audible inside and just outside the building.
     */
    LOCAL(24, 0.80f, 1.00f),
    /**
     * Loud outdoor or heavy craft sounds (anvil, quarry, sawmill, combat training).
     */
    CARRYING(36, 0.95f, 1.20f),
    /**
     * Colony-wide signals such as town hall bells and guard tower raid horns.
     */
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
