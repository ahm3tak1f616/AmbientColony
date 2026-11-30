# AmbientColony

![Warm-lit timber-framed colony workshops radiate acoustic waves across a twilight island on a deep indigo background.](https://raw.githubusercontent.com/ahm3tak1f616/AmbientColony/main/docs/assets/ambientcolony-banner.png)

Positional client-side soundscapes for MineColonies settlements: workshops hammer and saw while citizens craft, taverns warm up after dusk, Town Halls ring morning and evening bells, and guard towers sound a horn when raids begin — with zero server overhead.

[![CurseForge](https://img.shields.io/badge/CurseForge-Download-F16436?style=for-the-badge&logo=curseforge&logoColor=white)](https://www.curseforge.com/minecraft/mc-mods/ambientcolony) [![Modrinth](https://img.shields.io/badge/Modrinth-Download-1BD96A?style=for-the-badge&logo=modrinth&logoColor=white)](https://modrinth.com/mod/ambientcolony) [![GitHub Releases](https://img.shields.io/badge/GitHub-Releases-24292F?style=for-the-badge&logo=github&logoColor=white)](https://github.com/ahm3tak1f616/AmbientColony/releases)

[Install](#install) · [Settings](#settings) · [Commands](#commands) · [Customization](#modpack--resource-pack-customization) · [Compatibility](#compatibility)

|                                                                                                                                                                                                                                                                                                                                                                                      |                                                                                                                                                                                                                                                                                                                                                                                         |
| ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| <h3>🔨 Citizen-gated workshop audio</h3>Covers <strong>52 functional MineColonies buildings</strong> across <strong>55 sound events</strong> and <strong>118 CC0 mono sounds</strong>. Sounds only play when citizens are actually present and working — stationary worksite foley stops while builders or miners are walking in transit, and couriers emit crate foley on the move. | <h3>📈 Acoustic growth from level 1 to 5</h3>Every building evolves as you upgrade it: level 1 huts start with sparse base foley, level 3 unlocks intermediate tools and soft chatter, and level 5 introduces master-tier craft, heavy anvils, large saws, or lively evening lute strums.                                                                                               |
| <h3>🔔 Colony bells &amp; raid readiness</h3>Town Halls ring morning and evening colony bells, and the nearest guard building blows a raid horn when an attack begins. During raids, military buildings stay active, gain a <strong>0.65x tempo boost</strong>, and add active combat clashes while civilian workers shelter quietly.                                                | <h3>🎧 Built for modded audio</h3>Every sound is pre-processed to <strong>44.1 kHz mono</strong> with explicit <code>attenuation_distance</code> tiers (<code>12</code>, <code>24</code>, <code>36</code>, <code>80</code> blocks) for <strong>Sound Physics</strong> occlusion and reverb, and uses <code>"stream": false</code> so it never touches AmbientSounds' streaming channels. |

## Install

Choose the jar that matches **both** your Minecraft version and loader:

| Minecraft               | Loader             | Java | File ending                       | Status    |
| ----------------------- | ------------------ | ---- | --------------------------------- | --------- |
| <strong>1.21.1</strong> | NeoForge 21.1.268+ | 21   | <code>-1.21.1-neoforge.jar</code> | Available |
| <strong>1.20.1</strong> | Forge              | 17   | <code>-1.20.1-forge.jar</code>    | Planned   |

1. Install **NeoForge 21.1.268+** and **MineColonies** for Minecraft 1.21.1.
2. Drop the matching JAR (e.g., `ambientcolony-1.0.2-1.21.1-neoforge.jar`) into your client's `mods/` folder.
3. Launch the game and walk through your colony.

**Playing on a multiplayer server?** AmbientColony is **strictly client-side** (`Dist.CLIENT`). The server does not need AmbientColony installed, and if a modpack drops the JAR onto a dedicated server by mistake, NeoForge cleanly skips loading it with zero server impact.

## Settings

Open **Mods → AmbientColony → Config** in-game, or edit `config/ambientcolony-client.toml`:

- **General:** `enabled`, `masterVolume`, `cooldownMultiplier` (`0.25`–`4.0`), `soundChannel` (`BLOCKS` by default so lowering Minecraft's Ambient slider for AmbientSounds does not mute colony workshops), `maxConcurrentSounds`, `scanIntervalTicks`, `maxScanRadius`.
- **Category Volumes:** independent `0.0`–`2.0` sliders for `craft`, `military`, `social`, `agriculture`, `gathering`, `civic`, and `event`.
- **Realism & Filters:** `requireActiveCitizen`, `scaleWithBuildingLevel`, `enableColonyBells`, `enableRaidHorn`, `disabledBuildings`, and `disabledSounds`.
- **Debug & Overlay:** `showDebugHud` and `debugLogging`.

## Commands

All commands run strictly on the client:

- `/ambientcolony toggle` — Enable or disable AmbientColony and immediately stop active voices.
- `/ambientcolony volume [value]` — Show or set `masterVolume` (`0.0`–`2.0`, e.g., `0.85`).
- `/ambientcolony status` — Print active colony, candidate count, active voice budget, mixer channel, and pacing.
- `/ambientcolony hud` — Toggle the compact top-left diagnostic HUD overlay (persisted in `showDebugHud`).
- `/ambientcolony play <sound_path>` — Audition any of the 55 registered sound events with tab-completion (e.g., `/ambientcolony play craft/anvil_hit_light`).

## Modpack & Resource Pack Customization

Modpack authors can mute individual buildings or sound events directly in `config/ambientcolony-client.toml` without creating a resource pack:

```toml
[general]
cooldownMultiplier = 0.85

[realism]
disabledBuildings = ["tavern", "school"]
disabledSounds = ["social/lute_strum_distant", "event/raid_horn"]
```

To replace sounds via a resource pack, override entries under `assets/ambientcolony/sounds.json` and `assets/ambientcolony/sounds/<path>.ogg`. Keep replacement `.ogg` files **mono** (required for 3D OpenAL positioning and Sound Physics) and keep `"stream": false`:

```json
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

| Mod                                                   | Status     | Notes                                                                                                                         |
| ----------------------------------------------------- | ---------- | ----------------------------------------------------------------------------------------------------------------------------- |
| <strong>MineColonies</strong>                         | Required   | Provides client colony, building, and citizen views.                                                                          |
| <strong>Sound Physics Remastered / Perfected</strong> | Compatible | Uses mono 3D non-relative <code>SoundInstance</code>s with linear attenuation and per-tier <code>attenuation_distance</code>. |
| <strong>AmbientSounds</strong>                        | Compatible | Uses <code>"stream": false</code> (zero OpenAL streaming channels) and defaults to the <code>BLOCKS</code> mixer channel.     |
| <strong>Configured / Catalogue</strong>               | Compatible | Uses standard NeoForge <code>ModConfigSpec</code> and <code>IConfigScreenFactory</code>.                                      |

## Help and support

[**Report a bug**](https://github.com/ahm3tak1f616/AmbientColony/issues) with your Minecraft, NeoForge, MineColonies, and AmbientColony versions, reproduction steps, and a `latest.log` or `/ambientcolony status` output.

[Changelog](https://github.com/ahm3tak1f616/AmbientColony/blob/main/CHANGELOG.md) · [Sound Attributions](https://github.com/ahm3tak1f616/AmbientColony/blob/main/SOUNDS_LICENSE.md) · [Support development on Patreon](https://www.patreon.com/ahmetakif616)

**Modpacks are welcome with credit.** Mod code is licensed under the **MIT License** ([LICENSE](https://github.com/ahm3tak1f616/AmbientColony/blob/main/LICENSE)); bundled custom `.ogg` audio assets are licensed under **CC0 1.0 Universal** ([SOUNDS\_LICENSE.md](https://github.com/ahm3tak1f616/AmbientColony/blob/main/SOUNDS_LICENSE.md)).
## Development

### Build from source

Install **JDK 21** and run the Gradle wrapper from the repository root:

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

The production JAR is output to `build/libs/`.
