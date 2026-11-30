# Changelog

## 1.0.2 — Unreleased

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
