# NeroNotes

> The music layer of the Neroland sci-fi Minecraft mod family, built on **Neroland Core**.

**Version `0.15.0`.** See [`CHANGELOG.md`](CHANGELOG.md) for exactly what shipped and what was deliberately
cut.

Minecraft 1.20.5 on NeoForge requires loader 20.5.21-beta.

## What it does

**Music is data, not audio.** A composition is a compact, versioned score — notes, voices,
timing, loop points — stored and synced by the server and rendered client-side from registered
sound events. Nothing is streamed, nothing is uploaded, and vanilla note blocks and jukeboxes are
untouched.

The loop: **compose → press → sync → play → publish → download.**

- **Resonant Blocks** — seven matte-black, family-tuned blocks that sound and flare to notes on
  nearby resonance channels. Available from the start, no progression required.
- **Resonance channels** — owner-scoped, server-authoritative signal channels. Anyone in range
  listens; only the owner, trusted players or an operator can emit or control transport. A
  per-chunk-radius cap keeps overlapping bases civil, and a client-side "mute other players'
  bases" toggle exists from day one.
- **Resonators** — disk players with a neon ring. Load a pressed disk (the disk is read, not
  consumed), toggle play/stop, and playback stays **audibly in step for every listener**: the
  server owns the timeline anchor, clients compensate for latency (clamped) and hard-seek on
  drift — playback rate is never bent.
- **The Harmonic Gate and the Soundforge** — a Core-powered machine that carries you to a small
  starlit composing dimension. Its energy charge is the only requirement — no progression gate.
  Returning is always free and you can never be stranded.
- **The sequencer and the Disk Press** — a paged grid editor at the transport lectern (4 layers,
  1000 notes per layer, server-validated), pressed onto disks with a hard size budget (16 KiB
  default, 64 KiB ceiling — refused with both byte counts, never truncated) and a **first-class
  anonymous-publishing choice**.
- **The shared library and the Disk Exchanger** — publish compositions server-wide, browse
  paginated listings, download onto blank disks. The library stores an aggregate download count
  and nothing else about who listened.
- **Live bands** — seven held instruments, a Stage Desk that plays a pressed disk in up to four parts with the band
  filling in for whoever is missing, jam sessions that stay in time on slow connections, Beat Lights, a redstone Cue Box,
  and concerts that villagers walk over to hear.
- **Data protection built in** — self-service `/neronotes data export` and
  `/neronotes data erase-me`, a retention sweep for inactive players, and a documented
  sever-the-link-keep-the-work answer for erased authors. See [`PRIVACY.md`](PRIVACY.md).
- **Ecosystem-aware, never dependent** — a NeroQuests quest chapter (`neronotes:resonance`
  "Resonance", 16 quests) shipped as inert data that appears in the quest book only when
  NeroQuests is installed, driven by threshold-event milestones and personal milestone gates;
  paid library copies with a composer royalty through NeroEconomy; and a companion (NeroLink)
  module with strictly requester-scoped data and `play`/`stop` actions. All optional, all
  feature-detected at runtime.

Every voice uses the mod's own samples, made by `tools/gen_sounds.py`. There is no real-audio import, no MIDI, no playlist
for Resonators and no channel across dimensions.

## Requirements

- **Neroland Core 1.42.0 or newer** (below 2.0).
- **Minecraft 1.20 through 1.20.6** on Fabric, **1.20 through 1.20.4 and 1.20.6** on Forge, and **1.20.2 through 1.20.6** on NeoForge. NeoForge 1.20.1 uses the Forge 1.20.1 jar.
- **Minecraft 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.7–1.21.8, 1.21.9–1.21.10, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 or 26.4.1** on
  **NeoForge, MinecraftForge/Forge, or Fabric**.
- **Java 17** for 1.20 through 1.20.4, **Java 21** for 1.20.5 through 1.21.x, and **Java 25** for 26.x.

## Building

The build is the repo root, a flattened cross-loader structure driven by Stonecutter:

- `common/` — shared, loader-agnostic source spliced into every loader node
- `neoforge/` (ModDevGradle) · `forge/` (ForgeGradle) · `fabric/` (Fabric Loom)
- `stonecutter.gradle.kts` — the real root build script (Kotlin DSL, like every build script);
  the root `build.gradle.kts` is intentionally inert and exists only so Dependabot finds the Gradle project

```sh
./gradlew :fabric:26.2:build          # one cell
./gradlew :neoforge:26.1.2:build :neoforge:26.2:build :neoforge:26.3:build \
          :forge:26.1.2:build :forge:26.2:build :forge:26.3:build \
          :fabric:26.1.2:build :fabric:26.2:build :fabric:26.3:build   # all nine
./gradlew :fabric:26.2:ecjCheck       # static analysis
./gradlew :neoforge:26.2:test         # unit tests (wired into the NeoForge nodes)
```

Neroland Core resolves from Maven Local or GitHub Packages — see
[`USING-CORE.md`](USING-CORE.md).

## Documentation

- [`wiki/`](wiki/Home.md) — player-facing docs: blocks, channels, instruments, live bands, the Soundforge, the sequencer,
  disks, publishing, commands, configuration, privacy, the companion module.
- [`USING-CORE.md`](USING-CORE.md) — every Neroland Core API this mod consumes, and how the Core
  dependency is declared.
- [`PRIVACY.md`](PRIVACY.md) — what the anonymous error reporting (**on by default**, **opt-out** with
  `telemetryEnabled=false` in `config/neronotes.properties`) does and does not collect, and how
  gameplay data in your world save is handled.
- [`CHANGELOG.md`](CHANGELOG.md) — release history, including the explicit not-in-this-release
  list.
- [`AGENTS.md`](AGENTS.md) / [`CLAUDE.md`](CLAUDE.md) — contributor and AI-agent context.
