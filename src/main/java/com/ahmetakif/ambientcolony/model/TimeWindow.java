package com.ahmetakif.ambientcolony.model;

/**
 * Time-of-day window during which a sound layer is eligible to play.
 */
public enum TimeWindow {
    ANY,
    DAY_ONLY,
    NIGHT_ONLY,
    EVENING_AND_NIGHT
}
