# Project context for AI coding agents — neronotes

> Modrinth is temporarily being removed from the upload and is no longer being referenced. Avoid making references to modrinth.

> `AGENTS.md` and `CLAUDE.md` are kept **byte-identical**; update both together.

## The mod

- **NeroNotes** — the music layer of the Neroland sci-fi Minecraft mod ecosystem, built on
  **Neroland Core** (required dependency, `nerolandcore_version` in `gradle.properties`; the
  manifest version ranges are DERIVED from it — never hardcode `[1.0,2.0)`).
- **Status:** **Stage 10 complete — 0.1.0-beta.1 is release-ready; only the owner-run Stage 11
  runtime verification remains.** `mod_version=0.1.0-beta.1` (bumped, rebuilt green, **untagged**
  — the owner reviews, commits, tags `v0.1.0-beta.1`). Docs now
  describe the shipped source: `CHANGELOG.md` (Keep-a-Changelog, with the explicit
  "Not in this release" scope-cut list), rewritten `README.md`, `USING-CORE.md` (every Core API
  actually consumed + the derived-range dependency wiring), `PLAN-0.1.0.md` (the Stage 11 script:
  13 checks, exact expected log lines), and a wiki completeness pass — new `wiki/Commands.md` +
  `wiki/Configuration.md`, stale "arrives later" claims fixed, `preview`-channel wording fixed,
  the trust-surface and `note_on`-one-shots limitations documented, index updated. Stage 10 also
  closed the loop's one missing wire found in the docs audit: `ResonatorBlock` gained `useItemOn`
  (right-click with a pressed disk loads its score through the previously call-site-less
  `ResonatorBlockEntity.setScore`; the disk is read, not consumed) and sneak-use-empty-hand
  clear, both gated server-side by the new `ResonatorBlockEntity.mayLoad` →
  `ResonanceService.canControl` (owner / trust / operator) + two new lang keys
  (`neronotes.resonator.disk_loaded` / `.disk_cleared`); nine cells + tests green after.
  Post-Stage-10 addition: the op-gated **`/neronotes gallery` [+ `clear`]** showcase
  (`command/NotesGallery` + the plain-JVM `command/GalleryDemoScore`, mirroring
  `/nerospace gallery`): every block on a labelled plaza (armour-stand labels, fixed strings)
  with a Resonator playing a looping four-layer in-code demo score on the SENDER's own
  `gallery` channel via the normal owner-authorised transport path (no bypass, no new
  SavedData); rebuild-in-place idempotent, clear removes the footprint; the Nerospace client
  capture harness (`/nsgallery`) was deliberately NOT mirrored. Wiki/CHANGELOG/PLAN updated;
  tests cover the demo score (round-trip, budget, loop, registered voices in-band).
  2026-08-15 first-run remediation (after the owner's in-game gallery pass): (1) the reported
  off-beat demo — root cause score-tick→game-tick quantisation (120 BPM × 4 tpb = 125 ms =
  2.5 game ticks; both the server Resonator emit and the client `playDelayed` schedule are
  whole-game-tick, so alternate notes landed 100/150 ms apart) — fixed by rewriting
  `GalleryDemoScore` tick-perfect (150 × 4 → 100 ms = exactly 2 game ticks) with a stronger
  groove, making the server treat loopEnd as EXCLUSIVE when emitting, epsilon-guarding the
  client's delay ceil against float noise, defaulting new sequencer sessions to 150 BPM, and
  documenting the 50 ms grid rule (Score javadoc + wiki Sequencer page; sequencer NOT
  restricted). (2) The reported pink block — three byte-corrupt committed PNGs
  (`transport_lectern_side`/`_top`, latent `pattern_wall_0_lit`), regenerated via
  `tools/gen_textures.py` (byte-identity sha-verified); new plain-JVM `AssetCompletenessTest`
  walks blockstate→model→texture + item definitions + sounds.json and CRC/inflate-validates
  every shipped PNG; `*.png binary` added to `.gitattributes`. (3) All items MOVED off Core's
  shared Neroland tab into a dedicated NeroNotes creative tab (`item/NeroNotesCreativeTab`,
  `itemGroup.neronotes`, Resonator icon, vanilla `CreativeModeTab.builder(Row, column)` over
  Core's `RegistrationProvider` — the no-arg builder is NeoForge-only; init step 6).
  2026-08-15 (same day, second pass): **all hard progression gates removed** (standalone-first,
  following Nerotech) — the `neronotes:soundforge` gate JSON (`neroland_gates/` deleted), the
  `ProgressionGates` check in `SoundforgeTravel`, `SoundforgeDimension.PROGRESSION_GATE`, the
  `GATE_SEALED` result + `neronotes.gate.sealed` lang key and `QuestContent.GATE_SOUNDFORGE` are
  all gone; a **charged Harmonic Gate is the only entry requirement** (energy keys unchanged —
  `gate.teleport_energy_cost` 0 makes entry free); `SoundforgeResourcesTest` now asserts the gate
  file is ABSENT; wiki/README/USING-CORE/PLAN/CHANGELOG updated to match.
  2026-08-15 (third pass): **the reported "game won't save and shut down" freeze fixed** — the
  owner's save-and-quit hung forever at `Saving worlds` (log ends there, no error, no crash
  report) whenever a Resonator was PLAYING at shutdown. Root cause: on 26.x
  `BlockEntity.setRemoved` fires on **chunk unload** too (`LevelChunk.clearAllBlockEntities`),
  including every unload inside `MinecraftServer.stopServer`'s `chunkMap.hasWork()` drain loop,
  and `ResonatorBlockEntity.setRemoved → stopQuietly → updateRingState` did a
  `getBlockState`/`setBlock` there — which synchronously RE-LOADS the very chunk being unloaded;
  the reloaded copy's persisted `playing` flag re-armed the next unload and the loop never
  emptied. **Gotcha for every future BE: `setRemoved` must be world-inert (index bookkeeping
  only); destruction-only side effects belong in `preRemoveSideEffects(BlockPos, BlockState)`**,
  which vanilla calls from `LevelChunk.setBlockState` on real removal only (exists on 26.1.2 AND
  26.2) — applied to `ResonatorBlockEntity` (STOP transport moved there; new world-write-free
  `stopTransportOnly`) and `TransportLecternBlockEntity` (stopPreview moved there; unload just
  drops runtime preview fields), pinned by the plain-JVM `block/RemovalSideEffectsTest`. Same
  pass wired the missing lifecycle edges on all three loaders: server-stopped (NeoForge/Forge
  `ServerStoppedEvent`, Fabric `ServerLifecycleEvents.SERVER_STOPPED`) →
  `NeroNotesCommon.onServerStopped` clearing `ResonanceService.clearRuntime()` (existed, was
  never wired), `ResonantBlockIndex`/`ResonatorIndex`, the link module's server handle
  (`NotesLinkModule.forgetServer`, identity-guarded) and the retention tick counter; player
  logout → `ResonanceService.unsubscribeAll`; client disconnect (NeoForge/Forge
  `ClientPlayerNetworkEvent.LoggingOut`, Fabric `ClientPlayConnectionEvents.DISCONNECT`) →
  `ClientPlaybackEngine.clearClientState()` + sequencer/exchanger cache clears. Audited clean in
  the same pass: `ResonantBlockEntity`/`HarmonicGateBlockEntity` setRemoved paths (inert), all
  five stores' 4-arg `SavedDataType` with null DataFixTypes (matches Nerospace's runtime-proven
  stores — NOT a bug; the stores saved fine in the owner's logs), no chunk tickets anywhere, and
  the shutdown drain loop runs no NeroNotes tick hooks. PLAN-0.1.0.md gained check 13 (save &
  quit while the gallery plays; relaunch; resume-from-position). Known
  documented limitations: channel trust/rename/delete have no in-game surface in 0.1.0 (enforced
  server-side only), and notes voice as `note_on` one-shots. Stage history: Stage 9 complete (on
  Stages 0–2: Core wiring, `platform/` seams,
  `config/NeroNotesConfig`, `telemetry/NeroNotesTelemetry` + `PRIVACY.md`, `menu/MenuOpener`,
  own channel `neronotes:main`, numbered `init()`; versioned `score/Score` + `ScoreCodec`;
  data-driven `voice/VoiceRegistry` + `sound/NeroNotesSounds` — until 0.15.0 vanilla sound
  aliases, since then the mod's own samples; the server-side resonance signal in `signal/` — owner-scoped channels persisted in
  `ChannelStore` behind Core's `SavedDataRecovery`, `ChannelAccess` authorisation (**proximity is
  never permission**), the `ChannelConcurrencyGuard` audio-spam cap, `ResonanceService`, and the
  tiny `ResonanceNotePayload`/`ResonanceTransportPayload` wired per loader). Stage 3 adds
  **Resonant Blocks, Resonators and synchronised playback**: `block/` + `item/` registrations via
  Core's `RegistrationProvider` (init steps 3/4, creative tab at 6; tooltips on `NotesBlockItem` —
  `Block` has no hover text) — seven family-tuned matte-black Resonant Blocks (`lit` blockstate
  flare, tap / sneak-tap interaction, pitch adoption via the bounded `ResonantBlockIndex`) and the
  Resonator disk player (`playing`/`pulse` neon-ring blockstates, owner recorded server-side at
  placement, server tick schedule emitting through `ResonanceService` as its owner — machines get
  no operator bypass). Sync per locked decision 4 lives in `sync/PlaybackClock` +
  `sync/ChannelPlayhead` (server anchor, clamped RTT/2 compensation, hard seek on drift — never a
  rate change) with `client/ClientPlaybackEngine` installed from each loader's client entry point;
  `client.volume.*`, `client.glow_intensity` and `client.mute_other_bases` are honoured now.
  Block textures are **generated placeholders** (`tools/gen_textures.py`, `./gradlew genAssets`,
  additive). Resonators play a `Score` from NBT; the disk items that write one arrive in Stage 5.
  Stage 4 adds **the Harmonic Gate and the Soundforge**: `block/HarmonicGateBlock` +
  `entity/HarmonicGateBlockEntity` (extends Core's `machine.AbstractMachineBlockEntity`; `charged`
  blockstate; energy exposed on Core's shared `nerolandcore:energy` capability per loader —
  NeoForge `NeoForgeCapabilities`, Forge `ForgeCapabilities`, Fabric `FabricEnergyLookup`
  registration in the entry point — so FE sources like Energized Power charge it); originally
  also a `neronotes:soundforge` progression gate, **removed 2026-08-15** (standalone-first —
  nothing in NeroNotes is progression-gated; a charged gate is the only key); the Soundforge
  void dimension by datapack
  (`dimension/soundforge.json` + `dimension_type/soundforge.json`, tagged optionally into
  `neroland:space/dimensions` — never `orElseThrow` on SpaceTags, empty is normal) with a
  code-built platform on first entry (`soundforge/SoundforgeDimension`); teleport/session/return
  logic in `soundforge/SoundforgeTravel` with per-player return anchors persisted in
  `soundforge/SoundforgeSessionStore` behind Core's `SavedDataRecovery`
  (`neronotes:soundforge_sessions`, purge-ready: `purgePlayer`/`purgePlayerAndBackup`/`hasRow`);
  returning is always free (centre gate, or the `/neronotes soundforge return` safety hatch in
  `command/NeroNotesCommands` — works only inside, no op needed); gate recipe uses Core material
  tags (`c:plates/nero_alloy`, `nerolandcore:materials/plasma_glass`) + a vanilla amethyst block,
  config keys `gate.energy_capacity` / `gate.teleport_energy_cost`.
  26.x API notes learned here: `BlockEntityType`'s `(BlockEntitySupplier, Set)` constructor is
  public on 26.2 but on 26.1.2 vanilla keeps it private with NO builder/factory path — NeoForge
  and Forge patch it public, Fabric needs the two `neronotes.accesswidener` entries (harmless
  no-ops on 26.2); `BlockPos.getCenter()` was removed in 26.2 (use `Vec3.atCenterOf`);
  `Level.random` is protected (use `getRandom()`); `Item.appendHoverText` is the 5-arg
  `(ItemStack, TooltipContext, TooltipDisplay, Consumer<Component>, TooltipFlag)` form on both.
  Stage 5 adds **sequencer sessions, the Disk Press and custom disks**: the transport lectern
  (`block/TransportLecternBlock` + preview-playing BE) opens `menu/SequencerMenu` via `MenuOpener`
  → `client/SequencerScreen`, a pragmatic paged grid editor (NOT a DAW) editing the per-player
  session score persisted in `SoundforgeSessionStore` session data (`soundforge/SequencerSessions`,
  pure bounds in `soundforge/SessionEditor`: 4 layers, 1000 notes/layer, tick < 16384 — provably
  under the 64 KiB wire ceiling). Every edit is a serverbound `SequencerEditPayload` (the FIRST
  serverbound payloads — all three loaders now wire `NotesNetwork.serverboundPayloads()`; Forge
  channel went `.bidirectional()`, Fabric `sendToServer` via the lazily-resolved
  `FabricClientNetworkSender`, NeoForge via `ClientPacketDistributor`); the server echoes
  authoritative state as the budget-bounded `SessionScorePayload` (decoded ONLY through
  `NotesNetwork.decodeScoreFromWire`) and all gauges are data-slot backed (`addDataSlots`).
  Pattern walls (`layer` 0–3 + `lit` flash) and voice pedestals (`family` 0–6) are in-world
  layer/voice selection; `SoundforgeDimension.ensurePlatform` now places lectern, press, 4 walls,
  7 pedestals (guard checks gate AND lectern, so old platforms heal). The Disk Press
  (`block/DiskPressBlock`, no BE; `menu/DiskPressMenu` + `client/DiskPressScreen` with EditBox
  title + the FIRST-CLASS anonymity toggle) presses the session onto a `blank_disk` →
  `custom_disk` carrying the `neronotes:disk_contents` component (`item/DiskContents`, registered
  in `item/NeroNotesDataComponents`): budget enforced via `ScoreCodec.toBytes(score, budget)` with
  a translated refusal naming BOTH byte counts (never truncates), name validation in
  `item/DiskNames` (config `disk.name_max_length` + new `moderation.blocked_words`), pure press
  decision in `item/DiskPressLogic`. Anonymous disks store the author UUID (erasure needs it) but
  NO display name — `DiskContents` scrubs it in the compact ctor and `authorDisplay()` is empty;
  tooltips show "By an anonymous composer". Core highlight tags shipped under
  `data/neroland/tags/item/highlight/{machines,tools,materials}.json`. Blank disks have a survival
  recipe (copper + plasma-glass tag + amethyst). Preview plays the session once on the player's
  own `preview` channel through the normal resonance auth path (no operator bypass). Lectern,
  walls, pedestals and press all refuse politely outside the Soundforge (locked decision 2).
  Stage 6 adds **publishing, the shared library and the Disk Exchanger**: the server-wide library
  in `library/LibraryStore` (`"neronotes:library"`, behind Core's `SavedDataRecovery`; all row
  logic + policy in the plain-JVM `library/LibraryTable`) — entry = int id, title, author UUID +
  display choice, family, score bytes, pending flag and an **aggregate download count ONLY** (no
  listening history, no per-download identity/timestamps, no play logs — a design constraint).
  Erasure seams pre-wired for Stage 7: `hasRow(UUID)` probe + `anonymiseAuthor(UUID)` /
  `anonymiseAuthorAndBackup` implementing "sever the link, keep the work" (strip UUID + name, mark
  anonymous, keep the score; already-copied disks keep playing; copies of severed entries carry the
  nil UUID). Publishing (`library/LibraryService.publishHeldDisk`, shared by the new
  `block/PublishLecternBlock` on the Soundforge platform — `ensurePlatform` guard now also checks
  it, so old platforms heal — and by `/neronotes library publish`) enforces
  `library.publishing_enabled`, author-only ("only a disk's composer may publish it"), publish-time
  `DiskNames` re-validation, a budget re-check, `library.size_cap`, `library.per_player_quota` and
  `library.op_approval_required` (entry hidden until `approve`; pending rows still occupy quota).
  The **Disk Exchanger** (`block/DiskExchangerBlock`, overworld machine, survival recipe,
  `exchanger.enabled`; no BE) opens `menu/DiskExchangerMenu` via `MenuOpener` →
  `client/DiskExchangerScreen`: source/blank/output slots, data-slot page gauges, and the listing
  as the metadata-only clientbound `LibraryPagePayload` (titles/authors/families/counts, hard cap
  `LibraryTable.MAX_PAGE_SIZE` = 100 rows, `library.page_size` per page — paginated from day one;
  **no score ever crosses the wire for the Exchanger**: the client sends
  `ExchangerActionPayload` COPY/DUPLICATE/REQUEST_PAGE and the server writes the disk itself,
  incrementing only the aggregate count). Anonymous entries render "an anonymous composer"
  everywhere and the author UUID appears in no payload. Commands under `/neronotes library`:
  `browse [page]` (1-based), `publish`, `unpublish <id>` (author-only), and op-gated
  (`Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)`) `remove <id>` + `approve <id>`.
  Stage 7 adds **compliance (POPIA / GDPR)**: `data/NeroNotesData` registers ONE eraser with
  Core's `PlayerDataErasure` at init step 7 — library `anonymiseAuthorAndBackup` ("sever the
  link, keep the work"), session/channel/activity `purgePlayerAndBackup` (each refreshes the
  recovery backup in the same request) and `ResonanceService.unsubscribeAll` for live state.
  New `data/ActivityStore` (+ plain-JVM `ActivityTable`, `"neronotes:activity"`, UUID + login
  epoch-millis ONLY) feeds `data/RetentionSweep`: the join hook touches, the server-tick hook
  sweeps on a pure schedule (1 min after each server start, then daily), purging via the SAME
  `NeroNotesData.eraseFor` path — NeroNotes data only (never Core's full fan-out from OUR
  retention key), never a connected player, anonymous counts logged. All three loaders wire the
  join + tick hooks. `data/DataExport` implements data-subject access (GDPR Art. 15/20):
  everything about ONE player as JSON at `<world>/neronotes/exports/<uuid>.json` — owned
  channels (trusted players as a COUNT only), trust memberships (owner identity omitted:
  third-party data), Soundforge session summary + return anchor, authored library entries incl.
  anonymous ones with base64 scores, and self-explaining policy notes. Commands in
  `command/NeroNotesCommands`: `/neronotes data export` (self-service), op-gated
  `/neronotes data export <uuid>`, and `/neronotes data erase-me` + `erase-me confirm`
  (irreversible; Core's full `PlayerDataErasure.erase` fan-out, like `/neroland data eraseme`).
  Core's `ErasureConformance` runs green in the tests (probes
  `neronotes:{library,soundforge_sessions,channels,activity}`; the library probe is author-keyed
  so severing reads as erased; bystanders survive; the report carries no UUID; expect ONE
  deliberate "Data eraser ... failed" warning per run — the harness's canary, not a bug). There
  is NO separate disk-authorship store: pressed disks in circulation are item components — world
  data outside erasure scope — and the library is the authoritative anonymisation point; decided
  and documented in `PRIVACY.md` (finalised: sever-the-link answer, disks-in-circulation,
  retention, Art. 6(1)(f) / s11(1)(f), `info@neroland.co.za`) and `wiki/Privacy-and-Your-Data.md`.
  Info-level logs audited: no player-authored strings, no identities, anywhere.
  Stage 8 adds **soft integrations and threshold events**, all in `integration/` (init step 10 —
  `NeroNotesIntegrations.init()`, feature-detecting via `Services.platform().isModLoaded`, debug
  logs only, NO reflection, zero new compile-time deps): Core `event.ThresholdEvents` crossings
  via the pure rising-edge detector `ThresholdCrossings` (fires once per threshold on rising
  edges, no repeat while above, nothing on an unchanged value; re-crossing after a real drop
  re-fires) + `NotesThresholds` — `neronotes:compositions_published` (1/10/50/100/500/1000, scope
  `"library"`, fired from `LibraryService.publishHeldDisk` off `LibraryStore.totalCount()` —
  pending-approval entries count, publishing is the author's act) and
  `neronotes:channel_listeners` (2/5/10/25, scope = the channel's DIMENSION id ONLY, fired from
  `ResonanceService.subscribe`; **a crossing scope is a place/system key, never a player, owner or
  channel identity** — Core's contract and ours). That bus IS the NeroQuests pairing: its
  `custom_event` objective consumes the crossings with no compile edge in either direction;
  `integration/QuestContent` documents every id a quest pack can reference (disk items, both
  channels; no gate ids — NeroNotes declares no progression gates since 2026-08-15; per-player
  "first disk" triggers are quests-side
  content — threshold scopes may not identify players; voice unlocks don't exist in 0.1.0).
  NeroEconomy seam: `integration/ExchangerPricing` (UUID-based so plain-JVM testable, like
  `ChannelAccess`; default `FREE`) consulted LAST in `DiskExchangerMenu.tryCopy` — after every
  other refusal, before the disk is written (`neronotes.exchanger.payment_refused`); holder
  `NeroNotesIntegrations.exchangerPricing()`/`setExchangerPricing(...)`. Since 0.4.0 the ONLY
  NeroEconomy importer is `compat/neroeconomy/NeroEconomyExchangerBridge` (compileOnly, installed
  from `NeroNotesIntegrations.init()` behind `isModLoaded("neroeconomy")`; API_VERSION read
  reflectively, Core `CurrencyApi` fallback below v1): caller `neronotes`, reason `library_copy`,
  `transfer` to a composer who is not the copier else `charge`, price `exchanger.library_copy_price`.
  The menu calls the server-aware `chargeCopy(server, …)` overload; price/fee reach the screen as
  data slots (`DATA_COPY_PRICE`/`DATA_COPY_FEE`) — never a composer id. Duplication is outside the seam.
  NeroEvents: `integration/ChannelTakeover` is a documented stub ONLY — nothing implements or
  consults it. Dimension neutrality verified: `server.overworld()` appears only as the SavedData
  home (all five stores) + SoundforgeTravel's vanilla-respawn fallback; channels, playback and
  broadcast key off `level.dimension()` everywhere, and SpaceTags-empty safety has been tested
  since Stage 4. Left for the Stage 10 runtime plan: Resonator sync in a non-overworld dimension
  (two clients in the Soundforge) and the Core-only vs Core+NeroQuests load configurations.
  Stage 9 adds **the companion (NeroLink) link module** in `link/` (init step 11 — LAST, the whole
  registration inside try/catch (RuntimeException | LinkageError) in `NotesLinkModule.init()`;
  new `link.module_enabled` config master switch): the ecosystem five-class shape —
  `NotesLinkModule` (MODULE_ID = mod id, SCHEMA_VERSION = 1, every section/action/topic constant;
  Core's `NeroLinkRegistry.register*` methods take TWO arguments, provider + `LinkModuleInfo` —
  the single-argument javadoc is stale), `NotesLinkAccess` (THE single visibility/permission
  point: the volatile server handle written every tick by each loader's server-tick hook via
  `NotesLinkModule.rememberServer` beside the retention sweep — Core's SPI delivers only a UUID;
  `channelRef` = an opaque one-way name-UUID over (dimension, owner, name) so trusted channels
  are referenceable WITHOUT emitting their owner's UUID; `controllableChannel` resolves an
  action's channel ONLY inside the requester's own owned+trusted sets, then re-checks
  `ChannelAccess.canControl` with NO operator bypass — "not yours" and "does not exist" answer
  identically), `NotesLinkSnapshots` (sections: `library` — visible entries, paginated by the
  `page` param, metadata only, **anonymous/severed entries carry NO author key at all**; `disks`
  — the ONLINE requester's carried custom disks, empty + `player_online: false` offline
  (inventories exist only online — decided and documented); `channels`/`now_playing` — ONLY
  owned/trusted channels, live playing state + subscriber COUNTS, trust list as a COUNT, never a
  roster, no owner UUID anywhere), `NotesLinkActions` (`play`/`stop` on the requester's own
  channels through the new `block/ResonatorIndex` — loaded Resonators per dimension, registered
  in `ResonatorBlockEntity.setLevel`/`setRemoved` exactly like `ResonantBlockIndex` — driving the
  new UUID transport paths `ResonatorBlockEntity.startPlaybackAs`/`stopPlaybackAs`; non-owner or
  unknown = `NOT_OWNER`; **NO `skip` — 0.1.0 has no playlists/queues, so skip has nothing honest
  to skip to** (cut documented in the wiki); nothing creates/renames/trusts/publishes/
  unpublishes/approves/removes over the link; `allowOffline` default kept — playback control is
  online-only) and `NotesLinkEvents` (`now_playing` to the channel OWNER on GENUINE transitions
  only, fired from `ResonanceService.applyTransport`'s wasPlaying edge — re-anchors/seeks never
  fire; `library` BROADCAST with counts only — no titles/authors/ids — from
  `LibraryService.publishHeldDisk` and the unpublish/remove/approve commands; no per-player state
  held, nothing for erasure to clear). `link/NotesLinkTest` proves NOT_OWNER for non-owners, the
  no-author-key anonymity invariant (chosen AND erased), the empty-for-strangers channel set, no
  owner UUID in any row, and empty unknown-section snapshots. Wiki:
  `wiki/Companion-Link-Module.md`.
- Mod id: **`neronotes`** (matches the registry namespace + every loader manifest). Package root:
  `za.co.neroland.neronotes`. Author: **Neroland**.
- Version: **0.16.0** (`mod_version` in `gradle.properties` is the source of truth; Core pin 1.42.0). 0.16.0 adds
  `integration/NotesDeeds`: a finished concert is reported to Core's `Deeds` for each player who played well enough
  (`NotesMilestoneRules.counts`, `Stage.given`; an id is never renamed), and `data/neronotes/neroland_seasons/` ships
  NeroTrophies' season challenge over it (`SeasonDataTest`). 0.15.0 adds live bands
  (see "Live bands") and the mod's own samples. 0.14.0 finishes the
  block textures in the Neroland block style. 0.13.0 adds
  `demo/NeroNotesDemoModule`, the exhibit for Core's Nero Mods Demo world (`>=26.3` only; music in `demo/DemoScores`,
  tested). Its Resonator's channel belongs to a made-up id and its library rows have no author; keep the Resonator at
  least 16 blocks from every neighbouring plot. Check it with `:fabric:26.4.1:captureDemo`. 0.11.0 adds
  Minecraft 26.4 (NeoForge, Fabric and Forge). 0.5.0 ships the NeroQuests quest pack
  (`data/neronotes/neroquests/`, chapter `resonance`, 16 quests since 0.15.0, inert data — NO dependency on
  NeroQuests in any form) and two player-scope **record** gates in `data/neronotes/neroland_gates/`
  (`first_publish`, `first_broadcast`), opened via `integration/NotesMilestones` →
  `ProgressionGates.open(server, uuid, gate)` (Core 1.15.0, offline-capable) from
  `LibraryService.publishHeldDisk` / the `approve` command and `ResonanceService.subscribe`. Record
  gates have no `requires` and are NEVER checked for access. `NotesThresholds` fires sourced
  crossings (`ThresholdEvents.fire("neronotes", …)`).
- **Bandstand for NeroColonies (0.10.0).** Data only: three blueprint levels under
  `data/neronotes/nerocolonies/blueprints/` and a building morale file
  (`data/neronotes/nerocolonies/morale/bandstand.json`, bonus 2, 3 and 4), both generated by
  `tools/gen_colony_blueprints.py` (stdlib only; `--check` fails on drift); then run
  `python3 ../nerocolonies/tools/check_blueprints.py --mod neronotes <that blueprints folder>`. Edit the Python,
  never the JSON. Display names are hand-added to `en_us`. `colony/ColonyBlueprintsTest` checks them. Every level
  has the `social` role and opens no trade. The only NeroNotes blocks in it are the seven Resonant Blocks (level III,
  default state; their block entity holds a pitch only). Never a Resonator (its owner is set only by a placing
  player's `setPlacedBy`; a colony-built one would be ownerless and refuse everything), Harmonic Gate, Disk
  Exchanger or Soundforge block. Needs NeroColonies 1.0.0 or later; no new block or item, nothing stored, no Java or
  manifest dependency on NeroColonies, and nothing gates NeroNotes content. The same release adds survival recipes
  for the seven Resonant Blocks (shared frame + one family ingredient, 4 each) and the Resonator
  (`data/neronotes/recipe/`, unlocks from `tools/gen_recipe_unlocks.py`, checked by `block/SurvivalRecipesTest`).
- Targets **MC 1.20 through 26.4.1** (`mc_versions`) on **NeoForge (1.20.2+), MinecraftForge/Forge (all but 1.20.5),
  and Fabric** → **60 cells**.
  **Java 25.** Mappings = official Mojang names (26.x ships de-obfuscated; no Parchment).

## Live bands (0.15.0)

- **Sounds come from `tools/gen_sounds.py`** (numpy and vorbis-tools, `--check`): one sample every few semitones per voice, so a note is
  never bent far. Edit the Python, never an `.ogg`. `voice/` picks the sample; a new voice needs its samples there.
- **`instrument/` and most of `band/` are pure** (`Song`, `StageClock`, `JamClock`, `StageTime`, `Grade`, `Tally`, `Applause`,
  `CrowdRules`) and unit-tested. `band/Stage` is the world side of one desk, `Stages` the live ones, `Crowd` the audience.
- **The server's clock leads.** A player hears their own note at once; the server judges it by the song time they pressed it at,
  within `Grade.WINDOW_MS`, and passes it to listeners about half a second later. In a jam it sounds one bar later. Never send a
  note to play "now".
- **One player fact is stored**: who owns a desk (`band/StageStore`, `neronotes:stages`, a random desk id and a UUID, never a
  place). Erased, exported as a count, and purged with the rest. Members, scores, invitations, audiences and who tipped are memory
  only; never save, log or show who paid.
- **Listeners are ordinary mobs** in the tag `neronotes:audience`. They are steered by walk targets only, never teleported or
  tagged, and always walk home.
- **The Cue Box is the tie to other mods** (redstone). Do not add an API for lights or effects.
- **Art**: `tools/gen_band_assets.py` (`--check`) writes the band blocks' and instruments' models, textures and data. Edit the Python.
- **Checks**: `:fabric:26.4.1:testBands` (`NN_BANDS=stage|concert`) plays a song in a real client; `tools/duo_bands.py` runs two
  clients with a slow connection between them. Run them after a change to timing, the HUD or the crowd.

## Working rules

- **Keep responses concise and direct** — minimal verbosity, minimal formatting.
- **POPIA & GDPR**: keep all logging/telemetry/scripts compliant — only public version strings, never
  personal data; minimise data, set retention limits, support export/erasure and opt-out. No
  player-authored strings (disk names, titles, author display names) in telemetry or info-level logs.
- **NEVER commit or push automatically.** Leave changes **staged**; the developer reviews and commits
  with native git (the source of truth).
- **Use relative paths only** — never hard-code machine-specific absolute paths in committed files.
- **Never run commands against production databases.** Treat any DB command as illustrative.

## Repo layout — flattened cross-loader build

- **The build IS the repo root.** `common/` (shared source spliced into every node), `neoforge/`
  (ModDevGradle), `forge/` (ForgeGradle), `fabric/` (Fabric Loom). Root build files: `settings.gradle.kts`,
  `stonecutter.gradle.kts` (the REAL root build script — Stonecutter repoints `buildFileName` here; the root
  `build.gradle.kts` is inert and exists only so Dependabot finds the Gradle project), `gradle.properties`,
  `gradlew`, `gradle/`. Every build script is **Kotlin DSL** (`.gradle.kts`); each loader's
  `build.gradle.kts` is the central script for all of its nodes.
- **Version/loader axis = Stonecutter.** Each loader×MC is a real node `:<loader>:<mc>`
  (`:fabric:26.1.2 :fabric:26.2 :fabric:26.3 :neoforge:26.1.2 :neoforge:26.2 :neoforge:26.3 :forge:26.1.2 :forge:26.2 :forge:26.3`). `common` is
  NOT a node — its source is spliced via `rootProject.ext.commonJava` / `commonResources`. Dependency pins
  live in `gradle.properties` as `*_version_<mc>` keys; `mc_versions=1.20,…,26.4`.
- **Version-specific code in `common/`.** Non-active nodes run `common/` through Stonecutter (`stonecutterProcessCommon`), so shared code uses the same `//? if >=26.3 {` blocks as the loader `src/` trees. Keep the files in the 26.4.1 state (the main target, always the newest Minecraft line), and never put a `*/` inside a disabled block. Datapack files whose format differs by version go in `common/src/main/resources-<mc>/`, which is merged over `common/src/main/resources` for every node at or above `<mc>` (`mergeCommonResources`).
- **Shared build conventions.** The scripts apply the `za.co.neroland.*` convention plugins from
  [neroland-gradle](https://github.com/Neroland/neroland-gradle) (`settings`, `controller`, `neoforge`, `forge`,
  `fabric`) and hold only what this mod does differently, through the `neroland { }` extension. Change shared build
  behaviour in neroland-gradle, not here; plugin and loader-tool versions are pinned there.

## Build & verify

- Build with **per-node tasks, never plain `build`**. All nine cells:
  `./gradlew :neoforge:26.1.2:build :neoforge:26.2:build :neoforge:26.3:build :forge:26.1.2:build :forge:26.2:build :forge:26.3:build :fabric:26.1.2:build :fabric:26.2:build :fabric:26.3:build`
- Static analysis: `./gradlew :fabric:26.4.1:ecjCheck` (the VS Code Problems panel, via `tools/ecj.prefs`).
  The task only FAILS on errors.
- Tests: JUnit 5 sources live in `common/src/test/java` but `common` is not a Gradle project — they are
  wired into the **NeoForge nodes only** (see `neoforge/build.gradle.kts`): `./gradlew :neoforge:26.4.1:test`.
  Loom and ForgeGradle have no equivalent wiring.
- Neroland Core resolves from **mavenLocal or GitHub Packages** (repositories in `stonecutter.gradle.kts`;
  lazy `gpr.user`/`gpr.key` → `GITHUB_ACTOR`/`GITHUB_TOKEN` credentials).
- A Cowork agent sandbox cannot decompile Minecraft — run builds natively (or via the local gradle MCP)
  on the developer's machine.
- **Verify the cells build before marking a task done.** Never sign off on an uncompiled change.

## Conventions (cross-loader)

- **Resources are HAND-AUTHORED in `common/src/main/resources`** — the multiloader does not run datagen.
  Validate JSON after edits.
- **Block textures go through `tools/neroland_style.py`** (`save_block` in a generator; `--check` fails on an
  unfinished one). It keeps every pixel's colour and only changes shading; natural blocks are skipped by name.
  Never run a hue change over a block.
- **Platform seams via ServiceLoader (no Architectury).** `platform/Services.init()` resolves EVERY
  service eagerly at init step 0 — never lazily mid-tick. One impl per loader (same package) plus a
  `META-INF/services` entry. Keep `common/` free of `net.neoforged.*` / `net.fabricmc.*` /
  `net.minecraftforge.*` imports.
- **Numbered `init()` ordering** in `NeroNotesCommon.init()` (0 platform → 1 config → 2 telemetry →
  3 blocks+BEs → 4 items+menus → 5 sounds+voices → 6 creative tab → 7 data/erasure → 8 network →
  9 channel/playback → 10 integrations → 11 link module in try/catch). Later stages fill the numbered
  placeholder slots; do not reorder.
- **All menus open through `menu/MenuOpener`** — never raw `player.openMenu(...)`.
- **Network payloads go on NeroNotes' own `neronotes:main` channel** (`network/NotesNetwork`), never
  into Core's `CoreNetwork`.
- **Every `SavedData` accessor routes through Core's `SavedDataRecovery`** — a direct
  `computeIfAbsent` is a review failure.
- Config via Core's `ConfigSchema`/`ConfigManager` (`config/NeroNotesConfig`,
  `config/neronotes.properties`). Gameplay keys are server-authoritative; client-local keys are exactly
  telemetry opt-out, per-voice-family volumes, glow intensity, mute-other-bases.
- Loader entry points: `NeroNotesFabric` (+ `NeroNotesFabricClient`), `NeroNotesForge`,
  `NeroNotesNeoForge` — each calls `NeroNotesCommon.init()` during construction.
- NeoForge/Forge debug tasks use `-PneronotesDebug`; Fabric Loom honours Gradle `--debug-jvm`.

## IDE (VS Code) run & debug

- Workspace: **`neronotes.code-workspace`** (single-root `"."`). Import the Stonecutter nodes as **static
  Eclipse projects**: `./gradlew eclipse` (live Buildship/Loom import is disabled —
  `java.import.gradle.enabled=false`). Re-run `./gradlew eclipse` after dependency changes, then reload
  VS Code. Per-node Eclipse project names are `neronotes-<loader>-<mc>`.
- **Run/Debug** a cell from `tasks.json` / `launch.json`.

## Wiki — keep `wiki/` updated

- This mod has its own **dedicated wiki** in `wiki/` at the repo root: the player- and
  contributor-facing docs for NeroNotes (features, blocks/items, machines, progression, recipes, FAQ).
- **Everything under `wiki/` publishes to a public GitHub wiki via `wiki.yml` and there is no CI guard**
  — treat every word there as public. No private references, no player data, ever.
- **Whenever you add, change, or remove a feature, update `wiki/` in the same change** — treat the
  wiki as part of "done"; code without a matching wiki update is incomplete.
- One page per topic; keep `wiki/Home.md` as the index that links every page, with relative links
  between pages. Validate Markdown via the gradle MCP `markdown_check` (honours `.markdownlint.json`).
- The wiki is **per-mod** — document only NeroNotes here.

## DO NOT

- Commit or push automatically — leave changes staged for the developer.
- Hard-code absolute machine paths in committed files.
- Add loader-specific code to `common/` — use the platform seams.
- Register payloads into Core's `CoreNetwork`, resolve services lazily, or call `openMenu` outside
  `MenuOpener`.

## Translation workflow

English is the source language for new and changed text. Community translations are intended to be contributed through Weblate; other-language translations are not required when implementing a feature. Preserve existing translations. This supersedes older instructions that require translating every change.
