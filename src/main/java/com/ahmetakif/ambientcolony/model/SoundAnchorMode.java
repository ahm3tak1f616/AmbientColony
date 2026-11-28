package com.ahmetakif.ambientcolony.model;

/**
 * Determines how a building's 3D sound position is anchored in world space.
 */
public enum SoundAnchorMode {
    /**
     * Anchor to an active citizen inside or near the building.
     */
    ACTIVE_CITIZEN,
    /**
     * Anchor to the building's hut/center block position.
     */
    BUILDING_CENTER,
    /**
     * Anchor to a citizen actively working at a remote worksite (e.g., builder).
     */
    WORKSITE_CITIZEN
}
