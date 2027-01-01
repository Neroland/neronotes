# Trophy Seasons

On a server that runs NeroTrophies' Trophy Seasons, a season can draw this NeroNotes challenge:

| Challenge | What counts |
| --- | --- |
| Play concerts | you played in a [concert](Live-Bands-and-Concerts.md#concerts) until its last song was over |

![A crowd of villagers in front of a player who just finished a song](images/concert_result.jpg)

A concert counts when:

- the desk was set to **Concert** and played its disks to the end of the last song;
- you were still in the band at that moment;
- you hit at least half of your notes in one or more of its songs.

One, four and ten concerts reach the three steps, and at most two concerts a day count. A concert that was stopped early
does not count, and neither does a jam session, because it has no last song.

NeroNotes stores nothing for the seasons. NeroTrophies keeps the count, and its own wiki explains how.

## For mod makers

NeroNotes reports `neronotes:concert_given` to Neroland Core's deeds, once for each player and concert.
