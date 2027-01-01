# Changelog

All notable changes to **NeroNotes** are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.16.0] - 2027-01-01

### Added

- Concerts count towards NeroTrophies' Trophy Seasons with a new season challenge, Play concerts. A concert counts when its
  last song is over, for everybody in the band who hit at least half of their notes in one of its songs.
- Wiki page Trophy Seasons.

### Changed

- Needs Neroland Core 1.42.0.
- Updated NeoForge to its latest builds.

## [0.15.0] - 2027-01-01

### Added

- **Seven instruments** to hold and play with your number keys: Void Bass, Pulse Keytar, Crystal Harp, Plasma Drums, Grav
  Pad, Reactor Horn and Nebula Synth. Every key is a note of the scale you chose, and the arrow keys change octave and scale.
- **Stage Desk**: put in up to five pressed disks, take one of four parts each and play the song together. Notes fall towards a
  line, and each one you hit is judged. The stage plays the parts nobody took. Speed from 50% to 150%.
- **Jam mode**: choose a key and a tempo and make music up. You hear the others exactly one bar later, so the band stays in
  time on any connection.
- **Concerts**: villagers, wandering traders and NeroColonies' Nerans walk over, bob to the beat, clap and cheer, and go home
  afterwards. Datapacks can add others through the entity tag `neronotes:audience`.
- **Stage Monitors** to choose your part, **Beat Lights** in any colour that flash with the beat or a part, and the **Cue Box**,
  which gives a redstone signal on a beat, a bar or the end of a song.
- Optional tips for a band when a mod provides money (`concert.tip_amount`, off by default).
- `/neronotes band accept` and `/neronotes band leave`.
- Five new quests in the Resonance chapter and five trophies for NeroTrophies.
- The companion app can read your stages (link schema 2, section `stages`).
- Settings `concert.crowd_enabled`, `concert.max_listeners`, `concert.listener_range`, `client.volume.crowd` and
  `client.reduced_effects`.
- The gallery has a row for live bands and one for the instruments, and the demo world has a Live Stage.
- Wiki pages Instruments, and Live Bands and Concerts, with pictures.

### Changed

- Every voice now has its own samples instead of borrowed Minecraft sounds. Songs you already made keep their notes.
- Plasma Kick is a whole drum kit: its low, middle and high notes are kick, snare and hi-hat.
- The privacy notice covers Stage Desks: a desk remembers its owner, and nothing is kept about who plays or listens.
- Requires Neroland Core 1.41.1.
- Builds against NeroEconomy 0.16.0.
- Updated the Neroland build plugins to 0.6.3, and NeoForge and Forge to their latest builds.
- Crashes that only follow from another mod's failed start are no longer reported as NeroNotes errors.

### Fixed

- All voices are in tune with each other. Before, the same note could sound higher or lower from one voice to the next.
- The highest and lowest notes of a voice no longer all sound the same.
- The message of an empty library no longer runs out of the Disk Exchanger's list.
- For contributors: builds no longer need the `maven.kikugie.dev` server.
- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

## [0.14.0] - 2026-12-28

### Changed

- Block textures have new, slightly brighter shading. Every block keeps its own colours. Unlit
  Resonant Blocks, an idle Resonator and an uncharged Harmonic Gate stay clearly darker than when they are lit. The disk
  item textures are unchanged.
- Requires Neroland Core 1.39.2.
- For contributors: block textures are finished by `tools/neroland_style.py` (`--check` finds one that is not).
- For contributors: the Run, Debug and Server tasks in the workspace now build the Neroland mods they need before the game
  starts, through `tools/launch.py`, and the Fabric jars Gradle asks for whichever loader you start. They also cover
  Minecraft 26.4.1.

## [0.13.0] - 2026-12-24

### Added

- NeroNotes has an exhibit in Neroland Core's Nero Mods Demo world (Minecraft 26.3 and newer): a stage with a playing
  Resonator, a Disk Exchanger with three pieces in the library, a charged Harmonic Gate, tuned chimes and the
  Soundforge's composing blocks.

### Changed

- Requires Neroland Core 1.37.3.
- Builds against NeroEconomy 0.14.1.
- Updated the Neroland build plugins to 0.6.1.
- Updated NeoForge, Forge and Fabric API to their latest builds.
- Rewritten store page description: shorter, current, with a first-hour guide.

### Fixed

- The creative inventory no longer crashes when a Forge client joins a server without NeroNotes.

## [0.12.0] - 2026-12-20

### Added

- Minecraft 26.4.1 on NeoForge, Fabric and Forge.

### Changed

- The Minecraft 26.4 builds now declare 26.4 only; 26.4.1 has its own builds.
- Requires Neroland Core 1.37.0.
- Updated NeoForge for 26.4 to 26.4.0.34-beta and Forge for 26.4 to 26.4-67.0.8.
- Updated the Neroland build plugins to 0.6.0.

## [0.11.3] - 2026-12-17

### Added

- Gallery images in `art/gallery/`, taken by the new `captureGallery` Gradle task (a Fabric 26.4 client game test that
  builds the gallery scene and saves 1920x1080 screenshots; see `art/gallery/README.md`).

### Changed

- Builds against Neroland Core 1.35.2, NeroEconomy 0.13.2. Neroland Core 1.35.2 or newer is now required.

## [0.11.2] - 2026-12-14

### Changed

- Build: Gradle 9.9.4 and the Neroland convention plugins 0.5.0 (Stonecutter 0.10.1, Fabric Loom 1.20.2,
  ForgeGradle 7.0.42).
- Dependencies: Neroland Core 1.35.1, NeroEconomy 0.13.1, NeoForge 26.4.0.31-beta, Forge 26.2-65.1.8, Forge
  26.4-67.0.4, Fabric API 0.155.5+26.1.2, Fabric API 0.161.2+26.2, Fabric API 0.169.4+26.3, Fabric API 0.169.4+26.4,
  Sentry 8.68.0.
- CI: every GitHub Action now follows its latest major tag, so fixes and minor updates arrive without a change here.
- Tooling: markdownlint 0.42.2 for the local Gradle helper server.

## [0.11.1] - 2026-12-10

### Fixed

- Minecraft 26.4: creating or loading a world no longer stops on "Preparing for world creation". Minecraft 26.4
  accepts only its own command argument types, and this mod's commands used Brigadier's text and number arguments,
  which crashed the command setup. They now use Neroland Core's `CommandArguments`, which picks the right type for
  each Minecraft version; the commands work as before.

### Changed

- Dependencies: Neroland Core 1.32.0, NeroEconomy 0.12.0.
- Store page: the NeroLink app is out of beta, so the description now links to the app instead of the beta sign-up.

## [0.11.0] - 2026-12-08

### Added

- Minecraft 26.4 on NeoForge, Fabric and Forge.
- The code is updated for the Minecraft 26.4 API (block sound sets, menu slot sections, the new screen, command permission and client registry calls).

### Changed

- Dependencies: Forge 26.4-67.0.0, NeoForge 26.4.0.4-beta, Fabric API 0.169.3+26.4, Neroland Core 1.31.0, Fabric API 0.92.13+1.20.1, Fabric API 0.116.19+1.21.1, Fabric API
  0.141.7+1.21.11, Fabric API 0.155.4+26.1.2, Fabric API 0.161.1+26.2, Fabric API 0.169.0+26.3, Forge 26.2-65.1.7,
  Forge 26.3-66.1.11, JEI 29.54.0.123 (26.1.2), JEI 31.25.0.136 (26.3), NeoForge 21.1.268, NeoForge 26.1.2.130,
  NeoForge 26.2.0.95, NeoForge 26.3.0.119, NeroEconomy 0.11.0, the Neroland convention plugins 0.3.0.

## [0.10.0] - 2026-12-04

### Added

- The **Bandstand** for NeroColonies: three blueprint levels of an open-air stage where a colony's Nerans gather in
  the evening (`data/neronotes/nerocolonies/blueprints/bandstand_{1,2,3}.json`, the `social` role). Level I is a
  small raised stage with footlights on a lit plaza; level II adds a plasma-glass canopy and benches either side of
  a centre aisle; level III is a full bandstand under a stepped canopy, with a glowing aisle, more benches and lamp
  posts, and one Resonant Block of each of the seven voice families in an arc at the back of the stage (anyone may
  tap them, as anywhere else). A building morale file (`data/neronotes/nerocolonies/morale/bandstand.json`) gives a
  colony with a finished Bandstand a morale bonus of 2, 3 or 4 points for levels I, II and III (NeroColonies counts
  only the best one, never a sum, capped by its `moraleBuildingBonusCap`). It is built from Neroland Core blocks,
  Blank Resonant Disks and, for level III, the seven Resonant Blocks; no Resonator, Harmonic Gate, Disk Exchanger or
  Soundforge block is ever placed. Needs NeroColonies 1.0.0 or later. Data only: no new block or item, no
  Java or manifest dependency on NeroColonies, and nothing stored. Generated by `tools/gen_colony_blueprints.py`
  with the morale file (`--check` fails on drift); the display names are in `en_us`;
  `colony/ColonyBlueprintsTest` checks them; wiki page `Colony-Bandstand.md`.
- Survival crafting recipes for the seven **Resonant Blocks** and the **Resonator**, so the Bandstand's level III
  bill can be supplied in survival. Each Resonant Block recipe is one shared frame (six Polished Blackstone, an
  Amethyst Shard and Plasma Glass) around a family ingredient (Deep Bass: any log, Sub Pad: any wool, Low Drone:
  Pumpkin, High Lead: Glowstone Dust, Glassy Pluck: Nether Quartz, Percussion: Leather, Synth Texture: Redstone
  Dust) and makes four. The Resonator takes four Nero Alloy Plates, Plasma Glass, two Amethyst Shards, a Jukebox and
  a Blank Resonant Disk. Recipe-book unlocks come from `tools/gen_recipe_unlocks.py`; `block/SurvivalRecipesTest`
  checks all eight; wiki `Resonant-Blocks-and-Resonators.md` and `Colony-Bandstand.md`.

## [0.9.2] - 2026-12-03

### Changed

- Build: the Gradle scripts use neroland-gradle 0.2.0. Maven Central dependencies are fetched through Google's
  mirror first, so release builds stall less often when Maven Central is slow (`-Pneroland.centralMirror=false`
  turns the mirror off).
- The GitHub wiki copy of each page now opens with a link to the same page on nerolandmc.net (wiki publish workflow only; the mod is unchanged).

## [0.9.1] - 2026-12-02

### Changed

- Build: the Gradle scripts now use the shared Neroland convention plugins (`za.co.neroland.*` from
  [neroland-gradle](https://github.com/Neroland/neroland-gradle)), so they hold only what NeroNotes does differently.

### Fixed

- The 26.x jars now declare an upper Minecraft bound (for example `[26.3,26.4)` on NeoForge, `>=26.3 <26.4` on
  Fabric), so they no longer claim to load on newer Minecraft versions they were never built for.
- Forge: `mods.toml` now declares the minimum Forge build NeroNotes was compiled against, and the bundled Sentry
  matches the version the other loaders ship (8.64.0).

## [0.9.0]

### Added

- Minecraft 1.21.3, 26.1 and 26.1.1 on Fabric, Forge and NeoForge.
- Minecraft 1.20.2 and 1.20.3 on NeoForge (20.2.93 and 20.3.8-beta).

## [0.8.1]

### Added

- Minecraft 1.20 through 1.20.4 on Fabric and Forge, and 1.20.4 on NeoForge.
- Minecraft 1.20.5 on NeoForge 20.5.21-beta, with Neroland Core 1.24.0 or newer.

### Changed

- Build: every Gradle script is now Kotlin DSL (`settings.gradle.kts`, `stonecutter.gradle.kts` and
  each loader's `build.gradle.kts`). The conversion is one to one: the jars, their contents and the
  build tasks are unchanged. The inert root build file is now a comment-only `build.gradle.kts`, kept
  so Dependabot recognises the Gradle project.

## [0.8.0] - 2026-11-24

### Added

- Minecraft 1.20.5 on Fabric and 1.20.6 on Fabric, Forge and NeoForge.

### Changed

- Requires Neroland Core 1.23.0 or newer.

## [0.7.0] - 2026-11-22

### Added

- Your NeroNotes record is now part of Neroland Core's `/neroland data exportme` (Core 1.20.1): the same document as `/neronotes data export`, returned in chat instead of written to the world folder, with scores listed by size. Nothing is logged.

### Fixed

- Crash reports no longer go silent when another mod starts Sentry. NeroNotes now reports through its own isolated Sentry client instead of the shared global one, with the same opt-out, filtering and scrubbing.

### Changed

- Requires Neroland Core 1.20.1 or newer.

## [0.6.2] - 2026-11-26

### Added

- Player-scope record gates for trophy and quest packs: `neronotes:listeners/10` and `/25` (one of
  the owner's channels reaches that many listeners other than them, counted from the live
  subscriber set), `neronotes:published/10` and `/25` (that many visible compositions, counted from
  the library) and `neronotes:entered_soundforge` (on entering the Soundforge, or leaving it for
  earlier visits). Only the player UUID reaches Core's gate store; nothing new is stored.

### Changed

- Hovering a gauge now shows what it is, how much, and the rate.

## [0.6.1] - 2026-11-21

### Changed

- Transitioning to stable versions: the alpha/beta label is dropped from the version number, so this release is **0.6.1** (previously 0.6.1-beta.3). Nothing else changes with the version label.

### Dependencies

- Updated Neroland Core from 1.17.0 to 1.17.6.
- Updated NeroEconomy from 0.5.0-beta.1 to 0.5.1-beta.1.
- Updated Fabric Loader from 0.19.5 to 0.20.1.
- Updated Fabric API (Minecraft 1.21.1) from 0.116.17+1.21.1 to 0.116.18+1.21.1.
- Updated Fabric API (Minecraft 26.3) from 0.162.0+26.3 to 0.166.2+26.3.
- Updated NeoForge (Minecraft 1.21.1) from 21.1.265 to 21.1.266.
- Updated NeoForge (Minecraft 26.1.2) from 26.1.2.116 to 26.1.2.126.
- Updated NeoForge (Minecraft 26.2) from 26.2.0.90 to 26.2.0.93.
- Updated NeoForge (Minecraft 26.3) from 26.3.0.76 to 26.3.0.103.
- Updated Forge (Minecraft 1.21.1) from 1.21.1-52.1.20 to 1.21.1-52.1.21.
- Updated Forge (Minecraft 1.21.11) from 1.21.11-61.2.4 to 1.21.11-61.2.5.
- Updated Forge (Minecraft 26.1.2) from 26.1.2-64.1.4 to 26.1.2-64.1.6.
- Updated Forge (Minecraft 26.2) from 26.2-65.1.4 to 26.2-65.1.6.
- Updated Forge (Minecraft 26.3) from 26.3-66.0.11 to 26.3-66.1.8.
- Updated JEI (Minecraft 26.1.2) from 29.47.0.109 to 29.53.0.115.
- Updated JEI (Minecraft 26.2) from 30.42.0.236 to 30.48.0.244.
- Updated JEI (Minecraft 26.3) from 31.12.0.65 to 31.17.0.113.
- Updated the EMI port for Minecraft 26.3 to build+62 on Fabric and NeoForge.
- Updated Stonecutter from 0.9.8 to 0.10.
- Updated the Gradle distribution from 9.8.1 to 9.9.1.
- Updated the Sentry Java SDK from 8.60.0 to 8.64.0.

## [0.6.1-beta.3] - 2026-11-08

### Fixed

- **Escape did not close the Disk Press screen on Minecraft 26.3.** Minecraft 26.3 reports keys differently, so
  the Disk Press ignored Escape. Escape closes it again.

## [0.6.1-beta.2] - 2026-10-31

### Changed

- Release uploads now target CurseForge and GitHub Releases only.
- Removed automatic project description and gallery uploads.
- Renamed the website overview source to `art/description.md` and refreshed public documentation links.

## [0.6.0-beta.2] - 2026-10-31

NeroNotes now also runs on Minecraft 1.21.x, alongside the 26.x builds. Existing worlds load
unchanged.

### Added

- **Minecraft 1.21.x builds.** NeroNotes now builds for Minecraft 1.21.1, 1.21.4, 1.21.5, 1.21.8
  (also runs on 1.21.7), 1.21.10 (also runs on 1.21.9) and 1.21.11 on NeoForge, Fabric and Forge,
  next to the 26.x jars. These builds need Java 21. Everything works the same as on 26.x, including
  paid Disk Exchanger library copies with NeroEconomy 0.5.0-beta.1 or later (its first 1.21.x builds).

### Changed

- Now requires Neroland Core 1.17.0 or later.
- Crash reporting is now live: the build ships the NeroNotes Sentry project key, so anonymous,
  NeroNotes-only crash reports are sent unless you opt out (`telemetryEnabled=false` in
  `config/neronotes.properties`). What is and isn't collected is unchanged; see `PRIVACY.md`.

### Fixed

- Crafting recipes now unlock in the recipe book the first time a player picks up one of their ingredients (3 recipe-unlock advancements, generated by `tools/gen_recipe_unlocks.py`; run it again after adding a recipe, `--check` verifies).
- **Block and loot drops work as intended on Minecraft 26.3** (NeoForge, Fabric and Forge). Minecraft
  26.3 changed the loot-table file format and silently ignores the old one, so conditions and drop
  modifiers (explosion survival, door/slab block-state checks, drop counts, random chances) were skipped.
  The 26.3 builds now ship every loot table in the new format. 26.1.2 and 26.2 were not affected.
- NeroNotes' metal blocks (Resonant Blocks, Resonator, Harmonic Gate, lecterns, Pattern Wall, Voice
  Pedestal, Disk Press and Disk Exchanger) now mine at pickaxe speed. Drops are unchanged.

## [0.5.0-beta.1] - 2026-10-11

A NeroQuests quest chapter and the two personal milestones it reads. Requires Neroland Core
1.15.0. NeroQuests stays optional: the pack is plain data inside the jar and nothing in NeroNotes
depends on it.

### Added

- **A NeroQuests quest pack.** Ships chapter `neronotes:resonance` "Resonance", 11 quests, that
  appears in the quest book when NeroQuests is installed; inert otherwise, no dependency. Seven
  player quests follow the compose loop — craft a blank disk, build a Harmonic Gate and a Disk
  Exchanger, enter the Soundforge, hold a pressed disk, publish a composition, draw your first
  listener — and four server-wide "world log" quests mark the shared library's first, tenth and
  hundredth composition and the first channel with five listeners.
- **Two personal milestone gates.** `neronotes:first_publish` ("Published Composer") opens for a
  composer when one of their disks is published — on operator approval instead when
  `library.op_approval_required` is on — and `neronotes:first_broadcast` ("On the Air") opens for
  a channel owner the first time someone other than them tunes in, whether or not the owner is
  online. Both are player-scope record gates in Neroland Core's gate store: they have no
  requirements, gate nothing (nothing in NeroNotes is progression-gated), and record only *that*
  the player published or was heard — never which composition. An anonymous publication stays
  anonymous.

### Changed

- Threshold crossings on `neronotes:compositions_published` and `neronotes:channel_listeners` now
  name NeroNotes as their source (Core 1.15.0 sourced crossings). Scopes are unchanged: `library`
  and the dimension id, never a player.
- Requires Neroland Core 1.15.0 (was 1.13.0).

## [0.4.0-beta.1] - 2026-10-11

Optional NeroEconomy pricing for Disk Exchanger library copies. NeroEconomy stays optional:
without it nothing changes and copies stay free.

### Added

- **Paid library copies with NeroEconomy.** With NeroEconomy 0.3.0 or later installed, copying a
  library entry at the Disk Exchanger costs `exchanger.library_copy_price` credits (new key,
  default 25, 0 = free). For an entry whose composer is someone else, the price goes to the
  composer less NeroEconomy's transfer fee, which goes to its Reserve; for anonymous,
  erased-author or your own entries the whole price goes to the Reserve. A refused payment writes
  nothing and the Exchanger says why. Duplicating a disk you hold stays free.
- **The split on the Exchanger screen.** The title bar shows the copy price, and the Copy button's
  tooltip states what you pay and what the composer receives before you confirm. The composer is
  never named or identified.
- **Pressed disks are untradeable in NeroEconomy.** `neronotes:custom_disk` joins the
  `neroeconomy:untradeable` item tag (data only, harmless without NeroEconomy), so disks are never
  listed, vaulted or sent to the companion app with their composer and title data.

### Changed

- The Disk Exchanger pricing seam gains add-only defaults: a server-aware `chargeCopy` overload
  and price/fee quotes for the screen. Existing implementations keep working unchanged.
- Mod metadata lists NeroEconomy as an optional dependency (`[0.3.0-beta.1,)`); the build
  compiles against its API only and never bundles it.

## [0.3.0-beta.1] - 2026-09-24

EMI compatibility. No gameplay, id, tag or config change.

### Added

- **EMI support.** Every NeroNotes recipe uses a vanilla recipe type, which EMI shows on its own, so
  nothing needed a plugin. The build now compiles against the community EMI Unofficial Port (Unstable),
  the only EMI build for Minecraft 26.x, and dev clients load it with `-PwithEmi` (default runs stay
  JEI-only). EMI stays optional.

## [0.2.0-beta.1] - 2026-09-20

Minecraft **26.3** support. No gameplay, id, tag or config change.

### Added

- **Minecraft 26.3** as a new Stonecutter node on every loader — NeoForge `26.3.0.7-beta`,
  Forge `26.3-66.0.2` and Fabric (fabric-api `0.161.0+26.3`, NeoForm `26.3-1`) — built alongside
  26.1.2 and 26.2, so every release now ships **nine** loader × version jars.

### Changed

- VS Code run/debug configurations (`.vscode/launch.json`, `.vscode/tasks.json`) gain the three
  26.3 cells; the "Build all" task now builds all nine.
- CI (`multiloader.yml`, `publish.yml`) builds, attaches and publishes the 26.3 jars.
- Requires **Neroland Core 1.13.0** (was `1.11.0`) — the first Core release with a 26.3
  build. The loader range still derives from the pin (`[${nerolandcore_version},2.0)`).
- JEI pins moved to the newest published builds on each Minecraft version: `29.40.0.101` (26.1.2), `30.35.0.223` (26.2) and `31.3.0.18` (26.3). Compile-time API only — JEI remains a soft dependency and the shipped jar gains no hard requirement.

### 26.3 port notes

- 26.3 API differences are handled with Stonecutter blocks: `PoseStack#rotate` (was `mulPose`), the new `Prediction` argument on `drop` / `placeItemBackInInventory`, `setPermanentlyInvulnerable`, and similar renames.
- Build: the shared `common/` Java source is now preprocessed by Stonecutter for every non-active node (`stonecutterProcessCommon`), so common code can carry `//? if >=26.3 {` blocks, and `common/src/main/resources-<mc>` overlay folders are merged over the shared resources for matching nodes (`mergeCommonResources`). The active node still compiles the raw `common/` folder.
- Build plugins aligned with Neroland Core: ModDevGradle `2.0.147` (the older 2.0.141 cannot set up NeoForge 26.3), ForgeGradle `7.0.40`, Stonecutter `0.9.8`.
