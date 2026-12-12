# AmbientColony

![Warm-lit timber-framed colony workshops radiate acoustic waves across a twilight island on a deep indigo background.](https://raw.githubusercontent.com/ahm3tak1f616/AmbientColony/main/docs/assets/ambientcolony-banner.png)

Positional client-side soundscapes for MineColonies settlements: workshops hammer and saw while citizens craft, taverns warm up after dusk, Town Halls ring morning and evening bells, and guard towers sound a horn when raids begin — with zero server overhead.

[![CurseForge](https://img.shields.io/badge/CurseForge-Download-F16436?style=for-the-badge&logo=curseforge&logoColor=white)](https://www.curseforge.com/minecraft/mc-mods/ambientcolony) [![Modrinth](https://img.shields.io/badge/Modrinth-Download-1BD96A?style=for-the-badge&logo=modrinth&logoColor=white)](https://modrinth.com/mod/ambientcolony) [![DevStand](https://www.devstand.com/xenotokens/badge.svg)](https://www.devstand.com/ambientcolony) [![GitHub Releases](https://img.shields.io/badge/GitHub-Releases-24292F?style=for-the-badge&logo=github&logoColor=white)](https://github.com/ahm3tak1f616/AmbientColony/releases)

[Install](#install) · [Settings](#settings) · [Commands](#commands) · [Compatibility](#compatibility)

> 👣 **Building a living colony?** Pair AmbientColony with my companion mod, **Safepaths** — dynamic footstep trails, customizable road speed bonuses, and natural path decay with citizen permission support. ([CurseForge](https://www.curseforge.com/minecraft/mc-mods/safepaths) · [Modrinth](https://modrinth.com/mod/safepaths))

| 🔨 Citizen-gated workshop audio                                                                                                                                                                                                                                                                                                                       | 🌊 Continuous ambient loops &amp; town bustle                                                                                                                                                                                                                                                                                                                                          |
| ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Covers <strong>52 functional MineColonies buildings</strong> across <strong>63 sound events</strong> and <strong>125 CC0 mono sounds</strong>. One-shot foley only plays when citizens are actually present and working — stationary worksite foley stops while builders or miners are walking in transit, and couriers emit crate foley on the move. | <strong>8 seamless 12s ambient loops</strong> layer warmth beneath one-shots — occupancy-scaled tavern and study murmurs, crackling hearths, roaring forges, simmering cauldrons, buzzing apiaries, arcane hums, late-night quiet hours, and progressive colony-wide town ambience with local density gating and indoor muffling.                                                      |
| <strong>🔔 Belfry bells &amp; raid readiness</strong>                                                                                                                                                                                                                                                                                                 | <strong>🎧 Built for modded audio</strong>                                                                                                                                                                                                                                                                                                                                             |
| Town Halls ring multi-toll morning (2 chimes) and evening (3 chimes) bells from an open-air belfry anchor above the roof, and guard buildings blow a raid horn when attacks begin. During raids, military buildings stay active with a <strong>0.65x tempo boost</strong> while civilian loops and workers shelter quietly.                           | Every sound is pre-processed to <strong>44.1 kHz mono</strong> with explicit <code>attenuation_distance</code> tiers (<code>12</code>, <code>24</code>, <code>36</code>, <code>96</code> blocks) for <strong>Sound Physics</strong> occlusion and reverb, uses <code>"stream": false</code> for zero streaming-channel contention, and fades smoothly without pausing/unpausing snaps. |

## Install

Choose the jar that matches **both** your Minecraft version and loader:

| Minecraft               | Loader             | Java | File ending                       | Status    |
| ----------------------- | ------------------ | ---- | --------------------------------- | --------- |
| <strong>1.21.1</strong> | NeoForge 21.1.268+ | 21   | <code>-1.21.1-neoforge.jar</code> | Available |
| <strong>1.20.1</strong> | Forge 47.3.0+      | 17   | <code>-1.20.1-forge.jar</code>    | Available |

1.  Install **NeoForge 21.1.268+** (Minecraft **1.21.1**) or **Forge 47.3.0+** (Minecraft **1.20.1**) and **MineColonies**.
2.  Drop the matching JAR (e.g., `ambientcolony-1.1.1-1.21.1-neoforge.jar` or `ambientcolony-1.1.1-1.20.1-forge.jar`) into your client's `mods/` folder.
3.  Launch the game and walk through your colony.

**Playing on a multiplayer server?** AmbientColony is **strictly client-side** (`Dist.CLIENT` / `displayTest="IGNORE_ALL_VERSION"`). The server does not need AmbientColony installed, and if a modpack drops the JAR onto a dedicated server by mistake, the loader cleanly skips initializing client systems with zero server impact.

## Settings

Open **Mods → AmbientColony → Config** in-game, or edit `config/ambientcolony-client.toml`:

*   **General:** `enabled`, `masterVolume`, `cooldownMultiplier` (`0.25`–`4.0`), `soundChannel` (`BLOCKS` by default so lowering Minecraft's Ambient slider for AmbientSounds/MAtmos does not mute colony workshops), `maxConcurrentSounds` (`8` by default for one-shots), `maxConcurrentBeds` (**Max Ambient Loops**, `3` by default for building loops), `scanIntervalTicks`, `maxScanRadius`.
*   **Volumes:** independent `0.0`–`2.0` sliders for category foley (`craft`, `military`, `social`, `agriculture`, `gathering`, `civic`, `event`) plus **Building Ambience** (`ambientBedVolume`) and **Town Ambience** (`townAmbienceVolume`).
*   **Realism & Filters:** `requireActiveCitizen`, `scaleWithBuildingLevel`, `enableColonyBells`, `enableRaidHorn`, `disabledBuildings`, and `disabledSounds`.
*   **Debug & Overlay:** `showDebugHud` and `debugLogging`.

## Commands

All commands run strictly on the client:

*   `/ambientcolony toggle` — Enable or disable AmbientColony and immediately stop active voices.
*   `/ambientcolony volume [value]` — Show or set `masterVolume` (`0.0`–`2.0`, e.g., `0.85`).
*   `/ambientcolony status` — Print active colony, candidate count, active voice and loop/town ambience summary (`Loops: ... | Town: ...`), mixer channel, and pacing.
*   `/ambientcolony hud` — Toggle the compact top-left diagnostic HUD overlay (persisted in `showDebugHud`).
*   `/ambientcolony play <sound_path>` — Audition any of the 63 registered sound events with tab-completion (e.g., `/ambientcolony play craft/anvil_hit_light`).

## Modpack & Resource Pack Customization

Modpack authors can mute individual buildings or sound events directly in `config/ambientcolony-client.toml` without creating a resource pack:

```
[general]
cooldownMultiplier = 0.85

[realism]
disabledBuildings = ["tavern", "school"]
disabledSounds = ["social/lute_strum_distant", "event/raid_horn"]
```

To replace sounds via a resource pack, override entries under `assets/ambientcolony/sounds.json` and `assets/ambientcolony/sounds/<path>.ogg`. Keep replacement `.ogg` files **mono** (required for 3D OpenAL positioning and Sound Physics) and keep `"stream": false`:

```
{
  "craft/anvil_hit_light": {
    "subtitle": "subtitles.ambientcolony.craft.anvil_hit_light",
    "sounds": [
      { "name": "ambientcolony:craft/anvil_hit_light_1", "stream": false, "attenuation_distance": 36 }
    ]
  }
}
```

## Compatibility

| Mod                                                   | Status     | Notes                                                                                                                                                                             |
| ----------------------------------------------------- | ---------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| <strong>MineColonies</strong>                         | Required   | Provides client colony, building, and citizen views.                                                                                                                              |
| <strong>Sound Physics Remastered / Perfected</strong> | Compatible | Uses mono 3D non-relative <code>SoundInstance</code>s with linear attenuation, stable building anchors, open-air belfry bells, and per-tier <code>attenuation_distance</code>.    |
| <strong>AmbientSounds / MAtmos</strong>               | Compatible | Uses <code>"stream": false</code> (zero OpenAL streaming channels) and defaults to the <code>BLOCKS</code> mixer channel so environment ambience sliders never mute colony audio. |
| <strong>Configured / Catalogue</strong>               | Compatible | Uses standard <code>ModConfigSpec</code> / <code>ForgeConfigSpec</code> and native config screen factories.                                                                       |

## Help and support

**[Report a bug](https://github.com/ahm3tak1f616/AmbientColony/issues)** with your Minecraft, NeoForge/Forge, MineColonies, and AmbientColony versions, reproduction steps, and a `latest.log` or `/ambientcolony status` output.

[Changelog](https://github.com/ahm3tak1f616/AmbientColony/blob/main/CHANGELOG.md) · [Sound Attributions](https://github.com/ahm3tak1f616/AmbientColony/blob/main/SOUNDS_LICENSE.md) · [Support development on Patreon](https://www.patreon.com/ahmetakif616)

**Modpacks are welcome with credit.** Mod code is licensed under the **GNU GPLv3** ([LICENSE](https://github.com/ahm3tak1f616/AmbientColony/blob/main/LICENSE)); bundled custom `.ogg` audio assets are licensed under **CC0 1.0 Universal** ([SOUNDS\_LICENSE.md](https://github.com/ahm3tak1f616/AmbientColony/blob/main/SOUNDS_LICENSE.md)).

## Development

### Build from source

Install **JDK 17** and **JDK 21**, then run the Gradle wrapper from the repository root:

**Windows / PowerShell**

```powershell
git clone https://github.com/ahm3tak1f616/AmbientColony.git
cd AmbientColony
.\gradlew.bat build --console=plain
```

**Linux / macOS**

```bash
git clone https://github.com/ahm3tak1f616/AmbientColony.git
cd AmbientColony
./gradlew build --console=plain
```

Production JARs are output to `neoforge-1.21.1/build/libs/`, `forge-1.20.1/build/libs/`, and collected into root `build/libs/`.
