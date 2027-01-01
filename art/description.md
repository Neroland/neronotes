# NeroNotes

**Write a song, press it onto a disk, then play it live with your friends while the villagers clap along.** NeroNotes is a Minecraft music maker mod with a real sequencer, seven instruments to hold and play, stages, concerts and a dimension built for composing.

![A floating composing platform in the dark, ringed with glowing instrument pedestals and stations](https://raw.githubusercontent.com/Neroland/neronotes/main/art/gallery/neronotes_gallery_09_soundforge_platform.png)

Note blocks are fun until you need forty repeaters for one tune. Here you click notes onto a grid, hear them at once, and carry the result home on a disk. Your blocks flare in time with the beat.

## Why you'll want it

- 🎸 **Start a band.** Hold a bass, keytar, harp, drums, pad, horn or synth and play it with your number keys. Put a disk in a Stage Desk, take a part each, and hit the falling notes in time. The stage plays any part nobody took.
- 👏 **Play to a crowd.** Switch to Concert and villagers walk over, bob to the beat and cheer if you play well.
- 🎶 **Jam together.** Pick a key and a tempo and make it up as you go. Nobody can hit a wrong note, and a slow connection never throws the band out of time.
- 🎹 **Compose without redstone.** Lay out notes on up to four layers, set the tempo, loop it, and preview before you commit.
- 🌌 **Your own studio dimension.** Step through a charged Harmonic Gate into the Soundforge, a quiet void with everything a composer needs.
- 💡 **Music you can see.** Seven Resonant Blocks, from Void Bass to Crystal Pluck, light up when their voice plays.
- 🔊 **Fill the whole base.** Put Resonators in several rooms on one channel and they play together, in sync.
- 💿 **Press a real disk.** Give your track a title and sign it, or stay anonymous.
- 🌍 **Become the server's DJ.** Publish to the shared library, and other players can copy your song at a Disk Exchanger.

![A player drumming a song on stage while notes fall towards the line](https://raw.githubusercontent.com/Neroland/neronotes/main/wiki/images/playing_a_song.jpg)

![The sequencer screen with coloured notes laid out on a grid](https://raw.githubusercontent.com/Neroland/neronotes/main/art/gallery/neronotes_gallery_10_sequencer_screen.png)

## Your first hour

1. Craft **Resonant Blocks**: six polished blackstone, an amethyst shard, Plasma Glass and one extra ingredient that picks the voice. A log or redstone dust are two of the seven. One craft gives four.
2. Right-click a block to play it, and sneak-tap to tune it up. You already have an instrument.
3. Build a **Harmonic Gate** from Nero Alloy Plates, Plasma Glass and an amethyst block, then charge it with a generator.
4. Step into the Soundforge with a **Blank Disk**, write your track at the lectern and press it. Going home is always free.
5. Craft a **Resonator**, right-click it with your disk, and right-click again to play.
6. Craft an **instrument** and a **Stage Desk**, put your disk in, and play your own song live.

## Even better together

All of these are optional:

- **[NeroTech](https://www.curseforge.com/minecraft/mc-mods/nerotech)** gives you the generators that charge your Harmonic Gate.
- **[NeroQuests](https://www.curseforge.com/minecraft/mc-mods/neroquests)** adds Resonance, a chapter of 16 music quests.
- **[NeroEconomy](https://www.curseforge.com/minecraft/mc-mods/neroeconomy)** lets players pay coins to copy a library track, and the composer gets a share. Servers can also let listeners tip a band.
- **[NeroTrophies](https://www.curseforge.com/minecraft/mc-mods/nerotrophies)** has five trophies for life on stage, and its Trophy Seasons count your concerts.
- **[NeroColonies](https://www.curseforge.com/minecraft/mc-mods/nerocolonies)** can build a Bandstand that keeps your Nerans cheerful, and they come to your concerts in the evening.
- **[NeroEvents](https://www.curseforge.com/minecraft/mc-mods/neroevents)** brings supply drops and wrecks that can carry Plasma Glass, which you need for your blocks and disks.

## Good to know

- **Minecraft 1.20 to 26.4.1** on NeoForge (1.20.2 and up), Forge (every version except 1.20.5) and Fabric.
- **Required:** [Neroland Core](https://www.curseforge.com/minecraft/mc-mods/neroland-core), plus Fabric API on Fabric.
- **You need materials from another mod.** Plasma Glass and Nero Alloy Plates have no recipe in NeroNotes or Neroland Core. NeroEvents can drop Plasma Glass, Nerospace can grind it out of meteor rock, and [NeroRuins](https://www.curseforge.com/minecraft/mc-mods/neroruins) vaults can hold the plates.
- **Bring power.** The gate needs energy for each trip in. NeroTech or NeroPower generators work, and so do Forge Energy generators on NeoForge and Forge.
- **Every voice is the mod's own.** You compose and play in the game; you cannot import audio files.
- **Sensitive to flashing?** `client.reduced_effects=true` in `config/neronotes.properties` keeps Beat Lights steady.
- **Multiplayer:** install it on the server and every client. Only you control your own Resonators, apart from operators, and server owners can review library tracks first.
- **See it working:** operators can run `/neronotes gallery`, which plays a looping demo and shows every block and instrument.
- **Modpacks are welcome.** No need to ask, just credit "NeroNotes by Neroland" and link this page and the [GitHub repository](https://github.com/Neroland/neronotes).

## Links

- [NeroNotes on nerolandmc.net](https://nerolandmc.net/mods/neronotes/)
- [Wiki](https://github.com/Neroland/neronotes/wiki)
- [Discord](https://discord.gg/ArPXvYUzJG)
- [Issues](https://github.com/Neroland/neronotes/issues)
- [Changelog](https://github.com/Neroland/neronotes/blob/main/CHANGELOG.md)
- [NeroLink app](https://nerolandmc.net/nerolink/): browse the song library, see your disks and stages, and start or stop your own Resonators while you are online.

**Privacy:** NeroNotes sends anonymous crash reports: the error message, where it happened and the mod version, never your name, IP, songs or mod list. Turn them off with `telemetryEnabled=false` in `config/neronotes.properties`. The server stores your compositions, channels, stages, studio session and way home under your player ID, with your name on credited disks. It keeps no listening history and never who played in a band. `/neronotes data export` shows your data and `/neronotes data erase-me` erases it. Details: [PRIVACY.md](https://github.com/Neroland/neronotes/blob/main/PRIVACY.md).
