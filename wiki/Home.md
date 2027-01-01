# NeroNotes Wiki

Player- and contributor-facing documentation for **NeroNotes**, part of the
Neroland ecosystem. Built on **Neroland Core**.

NeroNotes requires **Neroland Core 1.42.0 or newer** (below 2.0). The 1.20 series is supported through 1.20.6 on Fabric, through 1.20.4 and on 1.20.6 on Forge, and on 1.20.4 through 1.20.6 on NeoForge. NeoForge 1.20.1 uses the Forge 1.20.1 jar. The 1.21 series and 26.1 through 26.4.1 are supported on all three loaders.

> **Status:** version `0.16.0`. You can compose, press, play, publish and copy songs, and now also play them live: seven
> instruments you hold in your hand, stages for up to four parts, jam sessions, and concerts that villagers come to.
>
> **What is not there:** real audio or MIDI import, placing notes as blocks (the sequencer is a screen), recording a live
> performance onto a disk, playlists for Resonators, channels that reach across dimensions, and a way to edit a channel's
> trust list in the game.

![Notes fall towards the line while a player drums on a stage](images/playing_a_song.jpg)

Minecraft 1.20.5 on NeoForge requires loader 20.5.21-beta.

## Contents

- [Demo World](Demo-World.md) — the ready-built NeroNotes exhibit in the Nero Mods Demo world: the quickest way to
  hear and try the mod.
- [Resonance channels](Resonance-Channels.md) — channel ownership, trust lists, the emit range and
  the audio-spam cap (the server-side foundation everything plays through).
- [Resonant Blocks and Resonators](Resonant-Blocks-and-Resonators.md) — the seven family-tuned
  Resonant Blocks, the Resonator disk player, synchronised playback and the client audio/glow
  settings.
- [Instruments](Instruments.md) — the seven instruments you hold in your hand, how to play them, and the keys.
- [Live bands and concerts](Live-Bands-and-Concerts.md) — the Stage Desk, playing a disk together, jam sessions, monitors,
  lights, redstone cues, villagers in the audience and tips.
- [The Harmonic Gate and the Soundforge](Harmonic-Gate-and-Soundforge.md) — the powered gate
  machine (its energy charge is the only requirement — no progression gate), the starlit
  composing dimension, and the never-stranded return guarantees.
- [The Sequencer, Custom Disks and the Disk Press](Sequencer-and-Disk-Press.md) — the transport
  lectern's grid sequencer, pattern walls and voice pedestals, blank disks, the size budget, title
  rules, and pressing with or without credit.
- [Publishing and the Disk Exchanger](Publishing-and-the-Disk-Exchanger.md) — the Publish Lectern,
  the server-wide shared library (size cap, quotas, optional operator approval), the Disk Exchanger
  for downloading and duplicating disks, the `/neronotes library` commands, and the aggregate-only
  download counting.
- [Integrations and threshold events](Integrations-and-Threshold-Events.md) — the server-wide
  milestone events pack makers can build quests on, the bundled NeroQuests "Resonance" chapter and
  the personal milestone gates it reads, the ids a quest pack can reference, NeroEconomy
  pricing for library copies, and how everything degrades silently when a companion mod is absent.
- [Trophy Seasons](Trophy-Seasons.md) — how your concerts count towards the season challenges of NeroTrophies.
- [Companion link module (NeroLink)](Companion-Link-Module.md) — what a paired companion app can
  see (the library, your own disks, channels and stages, what is playing) and do (play/stop on your own
  channels only), the anonymity guarantees, and the `link.module_enabled` switch.
- [Colony Bandstand](Colony-Bandstand.md) — the open-air stage NeroNotes adds to NeroColonies (1.0.0 or
  later): its three levels, what each costs, the morale it gives a colony, and why it holds Resonant Blocks but
  no Resonator.
- [Commands](Commands.md) — every `/neronotes` command: the Soundforge exit hatch, the library
  commands, and the data access/erasure commands, with who may run each.
- [Configuration](Configuration.md) — every key in `config/neronotes.properties` with its
  default and range, and which keys are server-authoritative vs. client-local.
- [Privacy and your data](Privacy-and-Your-Data.md) — what the mod stores, the
  `/neronotes data export` and `/neronotes data erase-me` commands, what erasure does to published
  compositions and disks in circulation, and the automatic retention sweep.

Add one page per block, item, machine, or system as it is built, and link it here. Keep this page
as the index.

## See also

- [Build & contributor context](../AGENTS.md)
