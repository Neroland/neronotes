# Colony Bandstand

Since 0.10.0 NeroNotes ships a building for NeroColonies: the **Bandstand**, an open-air stage where a colony's
Nerans gather in the evening. A colony can build it in three levels, from a small stage on a lit plaza to a full
bandstand under a glass canopy, with a Resonant Block of every voice family at the back of the stage.

The Bandstand is **data only**. It adds no new block or item to NeroNotes, and NeroNotes does not depend on
NeroColonies: without NeroColonies 1.0.0 or later the files are simply never read. Nothing in NeroNotes is locked
behind it.

## The building

| Level | Size (W x D x H) | Colony stage | What it has |
| --- | --- | --- | --- |
| Bandstand I | 9 x 7 x 4 | Settled | A raised Starsteel stage with two Void Crystal footlights, a Starsteel plaza with a Nero Alloy kerb, and two lamp posts at the entrance |
| Bandstand II | 13 x 10 x 6 | Growing | A wider stage under a Plasma Glass canopy on four Nero Alloy posts, two rows of benches either side of a centre aisle, and four lamp posts |
| Bandstand III | 15 x 13 x 8 | Thriving | A rounded stage under a stepped glass canopy crowned with a Void Crystal, a glowing Plasma Glass aisle, two long rows of benches, six lamp posts, and the seven Resonant Blocks in an arc at the back of the stage |

The instruments of Bandstand III stand from left to right as Deep Bass, Sub Pad, Low Drone, Percussion (in the
middle, at the back), Synth Texture, Glassy Pluck and High Lead.

Each level is an upgrade of the one before, on the same plot. The colony builds it like any other mod building: it
starts only when the whole bill is in colony storage, and a colony may have one Bandstand. Every spot a Neran or a
player can stand on, open or under the canopy, is lit by its lamps and glass.

### The bill

| Level | Neroland Core | NeroNotes |
| --- | --- | --- |
| Bandstand I | 24 Starsteel Blocks, 14 Nero Alloy Blocks, 5 Void Crystal Blocks | 2 Blank Resonant Disks |
| Bandstand II | 62 Starsteel Blocks, 33 Nero Alloy Blocks, 11 Void Crystal Blocks, 7 Plasma Glass Blocks | 4 Blank Resonant Disks |
| Bandstand III | 101 Starsteel Blocks, 40 Nero Alloy Blocks, 39 Plasma Glass Blocks, 16 Void Crystal Blocks | 8 Blank Resonant Disks, one Resonant Block of each of the seven voice families |

Blank Resonant Disks are crafted in survival (see [The Sequencer, Custom Disks and the Disk
Press](Sequencer-and-Disk-Press.md)). The colony keeps them as the Bandstand's repertoire; they are not pressed.
The seven Resonant Blocks are crafted in survival too, four at a time (see
[Resonant Blocks and Resonators](Resonant-Blocks-and-Resonators.md#crafting)), so every level can be supplied
without creative mode.

## What it does for the colony

- It is a **gathering place**: Nerans come to it in the evening, as they do to any social building.
- It **raises the colony's morale**: **+2** for level I, **+3** for level II and **+4** for level III, in morale
  points on NeroColonies' 0 to 100 scale. Only the colony's best morale building counts, never a sum, and a server
  can lower or turn off the bonus with NeroColonies' `moraleBuildingBonusCap` and `moraleBuildingBonus` settings.
- It opens no trade and holds no jobs, housing or storage.

## Playing the Bandstand

The Resonant Blocks on the stage are ordinary [Resonant Blocks](Resonant-Blocks-and-Resonators.md): anyone may tap
one to sound its note, or sneak-tap it to tune it a step higher, exactly as anywhere else. A tap is a local note on
no channel, heard by everyone nearby, like tapping a vanilla note block. When a Resonator you own plays nearby, the
Bandstand's blocks of the same family flare and follow the music.

## What is not in it, and why

- **No Resonator.** A Resonator belongs to the player who places it, and plays on that player's channel. A colony
  places blocks without a player, so a colony-built Resonator would have no owner and no channel, and would refuse
  every disk. Place your own Resonator beside the stage if you want the Bandstand to play a composition: it works
  there exactly as anywhere else, on your channel.
- **No Harmonic Gate.** It carries players into the Soundforge.
- **No Disk Exchanger.** It is a library machine for players, not a stage fitting.
- **No Soundforge blocks.** The transport lectern, pattern walls, voice pedestals, Disk Press and Publish Lectern
  work only inside the Soundforge.

## Privacy

The Bandstand stores nothing about anyone. A Resonant Block keeps only its current pitch, never who tapped or tuned
it. Building morale is worked out from the colony's finished buildings and kept in memory only. See
[Privacy and your data](Privacy-and-Your-Data.md).

## For pack makers

The blueprints are under `data/neronotes/nerocolonies/blueprints/bandstand_{1,2,3}.json`, and the morale bonus is
in `data/neronotes/nerocolonies/morale/bandstand.json`:

```json
{
  "buildings": [
    {"building": "neronotes:bandstand_1", "bonus": 2},
    {"building": "neronotes:bandstand_2", "bonus": 3},
    {"building": "neronotes:bandstand_3", "bonus": 4}
  ]
}
```

A data pack can replace them; NeroColonies checks them when it loads them and drops a file that breaks its rules,
with the reason in its log.

## See also

- [Resonant Blocks and Resonators](Resonant-Blocks-and-Resonators.md) — the seven Resonant Blocks and the Resonator
- [Resonance channels](Resonance-Channels.md) — who may play on a channel
