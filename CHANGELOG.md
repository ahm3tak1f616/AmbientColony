# Changelog

## [1.2.0] — 2026-12-26

### Added

- **`/ambientcolony inspect` Command:** Reports the nearest built colony building (or the one you are standing inside) with its level, distance, anchor mode, citizen counts, movement state, cooldown, active ambient loop, and exact reasons any one-shot layers are currently gated.
- **9-Language Localization & Mod-Menu Descriptions:** Added idiomatic translations for Turkish (`tr_tr`), German (`de_de`), Spanish (`es_es`), French (`fr_fr`), Japanese (`ja_jp`), Brazilian Portuguese (`pt_br`), Russian (`ru_ru`), and Simplified Chinese (`zh_cn`), plus matching mod-menu description entries across all nine locales.
- **Status Flags:** Added `[RAID]` and `[QUIET]` indicators to `/ambientcolony status` and the compact debug HUD overlay.
- **Stone Smeltery Forge Loop:** Added `bed/forge_roar_bed` support for `stonesmeltery`, matching `blacksmith`, `smeltery`, and `glassblower`.

### Changed

- **Reproducible Builds & Stronger Verification:** Standardized `mod_license` to `GPL-3.0-only`, enabled reproducible archive ordering with stripped timestamps on both loaders, removed `Implementation-Timestamp` from the Forge manifest, and expanded `verifyJars` to check license metadata, all nine locales (keys, non-blank strings, `%s` placeholders, and description aliases), `ModSoundIds` ↔ `sounds.json` parity, subtitles, and `.ogg` asset references.
- **Open-Air Raid Horns:** Included `gatehouse` in raid horn anchor selection and placed raid horn anchors in open sky above the roof via `resolveBelfryAnchor` for clean outdoor Sound Physics propagation.
- **Disabled-Mode Efficiency:** Avoided repeated `stopAllSounds()` calls and snapshot allocations on every client tick while `enabled = false`.

### Fixed

- **Dawn Quiet-Hours Gap (`23000–23999`):** Extended late-night quiet hours up to the morning bell and clamped `EVENING_AND_NIGHT` to `12000–22999`, preventing tavern and cookhouse crowd audio from bursting on for 50 seconds right before dawn.
- **Colony-Wide Event Range Alignment:** Matched `isOutsideColonyWideRange` and pending bell toll checks to the `96`-block `COLONY_WIDE` attenuation distance instead of `1.15x` (`110.4` blocks), preventing silent event playback from consuming cooldowns.
- **`requireActiveCitizen = false` Ambient Loops:** Allowed crowd ambient loops (`tavern`, `cook`, `school`, `university`, `library`) to play when `requireActiveCitizen` is disabled, matching one-shot behavior.
- **Grace-Period Priority Stability:** Preserved each active bed's real `buildingLevel` during the 3-second ineligibility grace window instead of falling back to level `1`.
- **Muted Filters Search Focus:** Updated only candidate row buttons while typing or paging in `Browse Buildings` / `Browse Sounds`, keeping focus and cursor position in the search box.
- **Config Screen Overflow at High GUI Scale:** Clamped the config panel height to the viewport and added scrollable rows with a scrollbar when tabs exceed available screen height.

## [1.1.1] — 2026-12-02

### Added

- **Minecraft 1.20.1 Forge Support:** Refactored into a shared-sources multi-module build (`common/`, `neoforge-1.21.1/`, `forge-1.20.1/`) supporting both **Minecraft 1.21.1 (NeoForge 21.1.268+, Java 21)** and **Minecraft 1.20.1 (Forge 47.3.0+, Java 17)** with full feature parity and strictly client-side execution.

### Fixed

- **Crowd Chatter Occupancy Gating:** Added per-layer `minActiveCitizens` gating on multi-person chatter/murmur one-shots (`social/tavern_murmur_soft` ≥ 2, `social/tavern_murmur_lively` ≥ 3, `civic/school_murmur` ≥ 2), fixing lone citizens in a new Tavern, Cookhouse, or School triggering crowd chatter while keeping solo foley active.

## 1.1.0 — 2026-11-30

### Added

- **Continuous Building Ambience Loops:** Added **8** seamless 12s `-22 LUFS` mono `.ogg` loops (`bed/*`, bringing total assets to **63** `SoundEvent`s and **125** CC0 mono sounds) driven by `ColonyLoopingBedSoundInstance` and `AmbientBedController` with smooth `0.4f/sec` fade-in/out, pause protection, deterministic per-building pitch dispersion (`0.96–1.04`), Sound Physics–safe building anchors (raised `+2.2` crowd anchors with `+1.3` low-ceiling fallback), `maxConcurrentBeds` budgeting (`3` default, separate from `maxConcurrentSounds`), `SoundEvent` uniqueness, 2-scan approach dwell, `+4.0m` / `3s` hysteresis, one-shot deduplication (`hearth_crackle`, `tavern_murmur_soft`, `school_murmur`), and full reload/world-change cleanup.
- **Progressive Colony-Wide Town Ambience:** Added non-positional `bed/town_bustle_bed` gated by global colony size (`>= 10` built buildings and `>= 12` citizens) and local `48m` density (`>= 4` built buildings and `>= 3` awake citizens), scaling across `3–10+` nearby awake citizens under a subtle `0.30` ceiling with dusk taper (`12000–13000` ticks), `0.30x` rain scaling, raid fade-out, and `0.45x` indoor muffling.
- **Settings & Diagnostics:** Added `ambientBedVolume` (**Building Ambience**), `townAmbienceVolume` (**Town Ambience**), and `maxConcurrentBeds` (**Max Ambient Loops**) in the `Volumes` and `General` tabs with live config updates, plus `Loops: X/Y (...) | Town: Z` in `/ambientcolony hud` and `/ambientcolony status`.

### Changed

- **Open-Air Belfry Colony Bells & Tolling Sequences:** Town Hall bells now anchor `+3.0` blocks above the highest solid roof block in open sky (with a safe subterranean fallback), bypass `maxConcurrentSounds` voice caps alongside raid horns, raise `COLONY_WIDE` `attenuation_distance` to `96` blocks, and ring resonant multi-toll sequences (2 bright morning tolls `2.0s` apart; 3 warmer evening tolls `2.1s` apart).
- **Late-Night Quiet Hours & Night-Time Gating:** Evening (`12000–15500` ticks) stays lively while late night (`15500–23000` ticks) fades out `bed/tavern_chatter_bed` on `tavern` and `cook`, suppresses tavern/cook social and bakery/kitchen active-prep one-shots (`tavern_murmur_soft`, `tavern_murmur_lively`, `mug_clink`, `lute_strum_distant`, `dishes_clatter`, `sifter_shake`, `furnace_roar`, `kitchen_chop`, `pot_simmer`) while leaving soft `0.55x` `bed/hearth_loop_bed` and `hearth_crackle` intact, and restricts daytime-only study, logistics, fishing, floral, and livestock work layers (`university`, `library`, `townhall`, `warehouse`, `fisherman`, `florist`, `cowboy`, `shepherd`, `swineherder`, `chickenherder`) to `DAY_ONLY`.

### Fixed

- Smoothed the `event/raid_horn_1.ogg` release tail and removed the unreferenced hard-cut `event/colony_bell_2.ogg` city-ambience clip so multi-toll colony bells always ring cleanly without abrupt cutoff.

## 1.0.2 — 2026-11-30

### Changed

- Raised baseline tier volumes and attenuation distances so colony streets sound lively without indoor clipping: `INTIMATE` (`8` → `12` blocks, `0.60–0.85`, bridge cap `0.60` → `0.95`), `LOCAL` (`16` → `24` blocks, `0.80–1.00`), and `CARRYING` (`0.95–1.20` at `36` blocks), with matching `sounds.json` `attenuation_distance` updates.
- Enabled L1 street-level `LOCAL` presence on `tavern`, `school`, `kitchen`, `guardtower`, `barracks`, and `barrackstower`, lowered `minOccupancy` (`2` → `1`) on `tavern`, `school`, and `cook`, and allowed occupied `home` buildings to emit subtle daytime ambience (`240` ticks) while residents are out at work.
- Tuned pacing and concurrency: raised `maxConcurrentSounds` default (`6` → `8`) and per-scan dispatch limit (`2` → `3`), smoothed the level cooldown curve (`1.25x..0.75x` → `1.05x..0.75x`), and trimmed active building `baseCooldownTicks` by ~25% (`100–220` ticks).

### Fixed

- Aligned `AudioDirector` layer culling with `MinecraftSoundPlaybackBridge` `attenuationDistance` (`1.0x` instead of `1.15x`), preventing `INTIMATE` layers from being selected only to be rejected at playback.

## 1.0.1 — 2026-11-29

### Added

- Initial public release for Minecraft 1.21.1 NeoForge (strictly client-side via `Dist.CLIENT`).
- Acoustic profiles for **52** functional MineColonies buildings with upgrade level progression (levels 1–5), per-layer `PropagationTier` attenuation (`8`, `16`, `36`, `80` blocks), time-of-day windows, and weather rules.
- **55** core `SoundEvent`s and **118** CC0 1.0 mono 44.1 kHz OGG Vorbis foley and ambience variants (normalized at `-16 LUFS` for foley and `-22 LUFS` for sustained ambience, with `"stream": false` on every entry).
- Occupancy and citizen-movement gating: stationary worksite foley (`builder`, `miner`, `lumberjack`, `farmer`, `fisherman`, `plantation`, quarries), moving courier foley (`deliveryman`), and citizen-centric distance tracking even when the hut block is far away.
- Colony-wide morning and evening Town Hall bells and Guard Tower raid horns, plus military raid responsiveness (`RAIDED` status exemption, `0.65x` military cooldown boost, and active combat layers).
- Tabbed in-game settings screen (`General`, `Categories`, `Realism`, `Debug`) accessible via **Mods → AmbientColony → Config**, with percentage volume inputs, searchable `Muted Buildings` and `Muted Sounds` pickers, live `ModConfigEvent.Reloading` support, and `config/ambientcolony-client.toml` modpack controls.
- Client debug and audition commands: `/ambientcolony toggle`, `/ambientcolony volume [value]`, `/ambientcolony status`, `/ambientcolony hud`, and `/ambientcolony play <sound_path>`.
