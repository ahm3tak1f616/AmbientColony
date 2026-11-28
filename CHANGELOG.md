# Changelog

## 1.0.0 — 2026-11-29

### Added

- Initial release for Minecraft 1.21.1 NeoForge (strictly client-side).
- Acoustic profiles for **52** functional MineColonies buildings with level progression (levels 1–5), per-layer `PropagationTier` attenuation (`8`, `16`, `36`, `80` blocks), time-of-day windows, and weather rules.
- **55** core `SoundEvent`s and **118** CC0 1.0 mono 44.1 kHz OGG Vorbis foley and ambience variants (normalized at `-16 LUFS` for foley and `-22 LUFS` for sustained ambience, with `"stream": false` on every entry).
- Occupancy and citizen-movement gating: stationary worksite foley (`builder`, `miner`, `lumberjack`, `farmer`, `fisherman`, `plantation`, quarries), moving courier foley (`deliveryman`), and citizen-centric distance tracking even when the hut block is far away.
- Colony-wide morning/evening Town Hall bells and Guard Tower raid horns, plus military raid responsiveness (`RAIDED` status exemption, `0.65x` military cooldown tempo boost, and active combat layers).
- Native NeoForge in-game config UI (`Mods → AmbientColony → Config`), live `ModConfigEvent.Reloading` support, and `ambientcolony-client.toml` modpack controls (`disabledBuildings`, `disabledSounds`, `cooldownMultiplier`, category volume multipliers, and `showDebugHud`).
- Client debug and audition commands: `/ambientcolony toggle`, `/ambientcolony volume [value]`, `/ambientcolony status`, `/ambientcolony hud`, and `/ambientcolony play <sound_path>`.
