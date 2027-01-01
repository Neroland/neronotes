# Live Bands and Concerts

A **Stage Desk** turns the songs you press onto disks into something you play together. Each player takes a part, the
stage plays the parts nobody took, and villagers come to listen.

![A small stage with a Stage Desk, monitors, Beat Lights and a Cue Box](images/live_stage.jpg)

## Your first song

1. Put down a **Stage Desk** and open it. It belongs to you.
2. Put one or more [Custom Disks](Sequencer-and-Disk-Press.md) into its five slots. They are the set list.
3. Press **Join**, and pick a **part**, 1 to 4. They are the four layers of the song.
4. Close the screen and use your [instrument](Instruments.md). Any instrument can play any part.
5. Press **Play** in the desk. After four clicks the song starts.

![Notes fall towards the line while a player drums](images/playing_a_song.jpg)

Notes fall towards a line. Press the key under a note as it reaches the line. A hit is **Perfect**, **Good** or **OK**,
depending on how close you were, and a note you miss stays silent. At the end you see how much of your part you hit and
your longest run.

Songs with many different notes are folded onto the eight keys, so a hit always plays the song's own note.

**Too fast?** The desk's speed goes from 50% to 150%. A slow run is a fair way to practise and counts like any other.

## The Stage Desk

![The Stage Desk's screen](images/stage_desk_screen.jpg)

| Control | What it does |
| --- | --- |
| Disk slots | The songs, played from left to right |
| **Song / Jam** | Play the disks, or make something up together |
| **Speed** or **Tempo** | 50% to 150% in Song mode, 60 to 180 beats a minute in Jam mode |
| Key, **Major / Minor** | The key everybody's pads are tuned to in Jam mode |
| **Open to all / Invited only** | Who may join. Otherwise, press **Invite** next to a player who is near |
| **Rehearsal / Concert** | Whether an audience comes |
| **Play / Stop** | Starts and stops the stage |
| **Join / Leave**, **Part** | Your own place in the band |

Only the owner and operators change the settings and the disks. A band has up to 16 players, and more than one player can
take the same part. Stay within 16 blocks of the desk; walk more than 20 blocks away and you leave the band.

An invited player can also answer with `/neronotes band accept`, and `/neronotes band leave` works from anywhere.

A desk that is broken drops its disks.

## Jam mode

In Jam mode there is no song. Choose a key, major or minor, and a tempo, press **Play**, and everybody plays what they
like. All pads are tuned to the same key.

What the others play reaches you exactly **one bar later**, in time with the beat. That way a slow connection never
pulls the band apart, and you can answer what you hear.

## Monitors, lights and cues

![Stage Monitors, Beat Lights and a Stage Desk](images/stage_blocks.jpg)

- **Stage Monitor**: use it to take its part at the nearest desk, and again to give the part back. Sneak and use to change
  its number.
- **Beat Light**: a lamp for floors, walls and ceilings that flashes with the beat. Use it to make it follow one part
  instead. Use a dye on it to colour it. Turn on `client.reduced_effects` and lights near you shine steadily.
- **Cue Box**: gives a short redstone signal on every beat, every bar, one bar you choose, or at the end of a song. It
  listens to a stage within 32 blocks. Connect doors, pistons, fireworks or another mod's effects to it.

## Concerts

Switch the desk to **Concert** and press **Play**. Villagers and wandering traders within 32 blocks walk over, stand in
front of the band and bob to the beat. With NeroColonies, its Nerans come too, but only in their free time in the evening.
Everybody goes back to where they came from when the music ends.

![A crowd of villagers in front of a player who just finished a song](images/concert_result.jpg)

The bar under the number of listeners is their **applause**. It rises when the band hits its notes and falls when it
misses. A song that goes down well ends in cheering.

- Villagers who are asleep, due in bed, on a lead, riding, hiding or fleeing are left alone. You can still trade with one
  in the crowd.
- At most 24 listeners come. Server owners can change the number and the distance, or switch the crowd off.

### Tips

Server owners can let players tip a band. It is **off** until `concert.tip_amount` is set, and it needs a mod that
provides money, such as NeroEconomy. Anybody near who is not in the band can then press **Tip** during a concert. The tip
is shared evenly between the players in the band. The desk shows its owner only the total, never who paid.

## Milestones

These are kept for quests and trophies and never lock anything: first song, a song with another player, 95% or more in a
song, first concert, and a concert for twelve listeners or more. [NeroQuests](Integrations-and-Threshold-Events.md)
has five quests for live bands, and NeroTrophies has a trophy for each milestone.
Its seasons can also count your concerts: see [Trophy Seasons](Trophy-Seasons.md).

## What is remembered

A Stage Desk remembers its owner, so that only they can change it, and a total of tips. Who was in a band, how well they
played and who listened is forgotten as soon as it is over. See [Privacy and your data](Privacy-and-Your-Data.md).
