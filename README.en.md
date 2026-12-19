# Borya — a cat companion for Minecraft (Fabric 1.21.1)

> Русская версия: [README.md](README.md)

## What this is

A Fabric mod for **Minecraft 1.21.1 (Java 21)**. The original mod was made by
**DoNila**; this repository is a community reverse-engineering, cleanup and
porting effort. `fabric.mod.json`: id `mcfriend`, version **1.5.35**, name
**Borya** (`Боря` in Russian). License: **All-Rights-Reserved**, but the author
allowed the community to extend and port the mod for free — see
`docs/AUTHOR_PERMISSION.md`.

The mod adds a companion (`BoryaEntity`) who follows the player, learns from
them, talks (built-in lines or an OpenAI-compatible model), helps dig, build and
chop trees, sleeps in a bed, fights mobs and develops skill trees for combat,
mining and building.

**Languages:** the interface and Borya's dialogue switch automatically to the
language of the game client (Russian or English). The English dialogue is in
`assets/mcfriend/lines_en/`; the Russian originals stay in
`assets/mcfriend/lines/`.

## Building (new mechanic)

Borya knows three blueprints: **farm** (`/строй фарма` / `/build farm`),
**house** (`/строй дом`) and **trade post** (`/строй торг`). The owner writes the
command in chat; a chest or barrel with materials must stand next to the player —
Borya takes blocks from it.

- `/строй <фарма|дом|торг>` — order a build on a 4-block plot in front of you;
- `/строй стоп` — cancel the current order.

The build is saved in Borya's NBT and survives a relog. Borya marks the blocks he
placed in `mcfriend_placed`, so he does not dismantle them later. Every finished
build awards a **building point**, spent in the new **Building** skill branch
(`K` → Building tab).

Branch nodes, in order: `Builder` → `Speed` → **`Self-mining`** → `Storage` →
`Trader`. Without **`Self-mining`** Borya asks for materials and waits; with it he
gathers dirt, cobblestone, logs and seeds nearby, turns logs into planks and
searches nearby chests for the rest. `Storage` increases the chest search radius;
`Trader` moves a villager into a finished trade post.

Honest limitation: complex items (glass, chests, barrels, lanterns, carpets,
buckets) are still taken from the chest — self-mining covers only basic blocks.

## Mining orders

**Shift + right-click Borya** opens the "Mining order" window: put a sample block
into the slot (or hold a block — it fills in automatically) and press "Mine".
Borya looks for such blocks within **48** blocks (without touching your house or
builds), walks to them, breaks them and puts the drops **into his bag**; the
excess is later sorted into a chest. The default order is **64** blocks; "Cancel"
removes it. The order is saved in Borya's NBT and survives a relog.

## How the sources were produced

1. Resources were extracted from the JAR: dialogue `.md` files, languages,
   models, shaders, mixin configs → `assets/`.
2. `intermediary → named` remap was performed (see below).
3. All `.class` files were decompiled with **CFR 0.152** for **Java 21** →
   readable `.java` sources (CFR merges inner classes).
4. All `\uXXXX` escapes were replaced with real Cyrillic.

### Remap

The original JAR was built with Loom and uses **intermediary** names
(`class_1792`, `method_9247`). It was remapped to **Yarn named** mappings
(`1.21.1+build.3`) with `tiny-remapper 0.15.0`:

- Mojang client.jar 1.21.1 → intermediary (Fabric Intermediary `1.21.1.tiny`) to
  get a classpath with Minecraft classes;
- the mod → named with that classpath and the `--mixin` flag (it renames mixin
  annotation string targets, not just bytecode).

The result: `src/` contains readable `ServerPlayerEntity`, `BedBlock`,
`CommandManager.literal`, `SleepManager.canResetTime`, etc. Only a few Fabric API
calls remain unnamed — they are absent from Yarn mappings by definition.

For reproducibility: `bash remap.sh original-mcfriend-1.0.0.jar` (requires Java 21
and curl) rebuilds the remapped JAR and the decompiled source; the derived copies
are not committed.

## Structure (`src/net/donila/friend/`)

| Package | Purpose |
|---|---|
| `McFriend.java` | server entrypoint, registration of everything |
| `client/` | renderers, screens, HUD, keys, networking |
| `entity/` | entities: `FriendEntity`, `WalkerEntity`, `BoryaEntity`, summon, bag |
| `task/` | Borya's behaviour/tasks (digging, combat, sleep, rain, home, trees, …) |
| `debug/` | commands and debug panels/overlays |
| `move/`, `nodes/` | navigation, pathfinding, node graph |
| `home/`, `place/` | "home", beds, zones, build markers |
| `talk/` | dialogue: line loading, sounds, recording, commands |
| `mind/` | LLM client (`Llm.java`) and settings (`Settings.java`) |
| `face/`, `perception/` | "eyes"/vision, hearing, block descriptions, weather |
| `skills/` | skill-tree progress and data |
| `diary/` | diary: what/where/when Borya remembered |
| `item/` | mod items |
| `okno/` + `client/okno/` | "Borya's window" — a separate world/camera render around him |
| `wheel/` + `client/wheel/` | radial interaction menu |
| `mixin/` + `client/mixin/` | integration with vanilla systems |
| `box/`, `drop/`, `food/`, `meter/`, `note/`, `wood/` | helper systems |

## Entrypoints

- `McFriend.onInitialize()` — `ModInitializer`: entities, items, sounds,
  settings, commands (`/боря`, `/навыки`, `/mcfriend`), S2C/C2S payloads,
  mixin hooks, skill persistence.
- `McFriendClient.onInitializeClient()` — renderers, screens, speech-bubble HUD,
  keys (`K` — skills, `R` — wheel, `B` — mark; `F6`–`F9` only in dev), payload
  receivers.

## Key mechanics

### Mind and dialogue
- `mind/Llm.java` — POST to an OpenAI-compatible endpoint. The address, key and
  model come from `config/mcfriend.json` / environment variables (never embedded
  in the JAR); `enabled` and `boryaAi` in the same config toggle it. Requests run
  on a bounded daemon pool (`mcfriend-llm`, queue up to 32), so the server tick
  never blocks. Defaults are `https://anymodel.org/v1/chat/completions` and
  `am/nemotron-3-ultra-550b-a55b`.
- `mind/Settings.java` — loading/saving `config/mcfriend.json` (`enabled`,
  `boryaAi`, `ownerOnly`, `compatMods`, `lowGraphics`, timeouts).
- `talk/ChatWithBorya.java` — listens to player chat and asks `Llm` to answer
  as the player's own Borya within hearing range.
- `talk/Lines.java` + `assets/mcfriend/lines/*.md` (Russian) and
  `lines_en/*.md` (English) — ~490 / ~486 ready-made dialogue scenes with tags
  (`пауза N`, `тебе`, `храбрится`, `впервые`, etc.). The language follows the
  game client; missing English files fall back to Russian.
- `face/Eyes.java`, `perception/Descriptions.java` — what Borya "sees": blocks
  and creatures around, distance, light.

### Behaviour
- `BoryaEntity` (extends `WalkerEntity`, implements `Faced`, `Speaks`) — entity
  memory via `TrackedData` (FACE, SAYS, VEIN, LIE, HUNT…), wellbeing
  (hunger/attention/energy via `Meters`), tiredness, grudges, sleep, combat,
  reactions to the player.
- `task/Tasks.java` — task scheduler; `task/` contains the implementations:
  `Follow`, `Fight`, `Sleep`, `Burrow`, `Wood`, `RainTalk`, `Idle`, `Sights`,
  `HomeIdle` and many Russian-named tasks (`Шахта`, `Цветы`, `УчитсяКопать`, …).
- `move/`, `nodes/` — custom pathfinding: graph building, obstacle avoidance,
  debug path renderers (`PathDebugRenderer`, `RouteDebugRenderer`).
- `home/` — detects the "home" from placed blocks (`Placed`), beds (`BoryaBeds`,
  `BoryaBedSync`) and zones.

### Skills
- `skills/WorldSkills.java` — world-persistent progress (`mcfriend_skills`):
  combat/mining points, levels and XP, unlocked nodes, seen hints.
- `client/skills/SkillsScreen.java`, `FightScreen`, `MineScreen`, `SkillArt`,
  `BranchScreen` — interactive animated skill trees.

### "Borya's window"
`client/okno/` + `okno/` — a separate scene/camera, a copy of the world
(`МирКопия`), creature and particle rendering, and the shader
`assets/mcfriend/shaders/core/okno_mir.json`. Essentially a window into Borya's
world.

### Items (`item/ModItems.java`)
Pointer (`WAND`), Marker (`MARKER`), Gauge (`GAUGE`), Chisel (`CHISEL`),
Frame (`FRAME`), Stamp (`STAMP`), Call (`CALL`), Exit (`EXIT`), Recorder
(`RECORDER`), Gaze pointer (`GAZE`).

## Commands

| Command | Description |
|---|---|
| `/боря очнись` | wake Borya up |
| `/боря mob <entity> [where] [helmet]` | spawn a mob nearby/behind/at you/in Borya's home (operators) |
| `/навыки уровень [amount]`, `/навыки сброс`, `/навыки шахта ...`, `/навыки опыт ...` | skill management (operators) |
| `/mcfriend talk`, `/mcfriend answer <line> [index]` | dialogue testing / line selection |

## Config and data

- `config/mcfriend.json` — LLM URL/model, `enabled`, hunger/energy/attention
  rates, hearing radius, pauses, idle behaviour, etc. Created on first launch.
- `<game_dir>/mcfriend-chat.html` — transcript of the model conversation.
- World: `mcfriend_skills` (progress); entities keep FACE/SAYS/VEIN/LIE/HUNT in
  entity data.
- Languages: `assets/mcfriend/lang/ru_ru.json`, `en_us.json`,
  `assets/mcfriend/lang/ui_en.json` (English UI strings).

## Networking (payloads)

C2S: `PlacedAsk`, `WheelAsk`, `WheelPick`.
S2C: `PathReport`, `RouteReport`, `HoldKeys`, `ChiselMode`, `TraceMode`,
`BoxReport`, `ВерстакПоказ`, `PlacedMarks`, `HomeZones`, `WheelShow`,
`BoryaBeds`, `ОкноШахты`.
`HoldKeys` lets the server "press" the player's keys (W/sprint/jump) — part of
the follow/control mechanic.

## Upgrades in Friendship, Gardening and Herding

Each branch now has five nodes: three stages plus two extra upgrades:
- garden — diamond hoe (faster), netherite hoe (seeds are not consumed);
- herd — golden carrot (one more pair), enchanted apple (faster);
- friendship — fourth and fifth heart (more frequent gifts, faster respect).

## New upgrades in the "Borya" tree

- **Rich catch** — Borya brings two fish per fishing trip.
- **Thick fur** — 25% less damage taken.
- **Generous** — gifts/flowers twice as often.

All are bought with skill points in the "Borya" tree.

## Low graphics for weak PCs

Key **G** toggles the built-in "low graphics" mode: blur/framebuffer in the
skills, mining and combat menus and the heavy Borya-window shader are disabled.
The `lowGraphics` setting is saved in `config/mcfriend.json`.

## Mace and long-distance travel

- Borya can fight with a **mace** (weapon tier 5, damage 12) — he takes it as the
  best weapon if the "m5" skill is unlocked.
- A long path to the player is built as **pathfinding**: `Router` finds a route,
  Borya walks between waypoints and recalculates every 10 seconds.

## Three progression stages

Gardening, Herding and Friendship now have **three stages** instead of five
nodes. Buying each node raises the stage and strengthens the effect: plots and
animals are faster, flower lines are more frequent. The stage is visible in the
skill tree and in `/отметка` (`/mark`).

## Fishing and night watch

- **Fishing** skill (Borya tree): Borya catches cod/salmon at the nearest water;
  raw fish is first cooked in a furnace and only then given to you.
- **Night watch** skill: at night he circles the house and warns you if a hostile
  mob appears nearby.

## Cooking

Borya does not give you raw meat or fish and does not eat them himself: if his
bag has raw food, he goes to a free furnace (up to 32 blocks), puts in a couple
of items, adds coal or planks and takes the cooked result. Only cooked food goes
to the player. If there is no furnace nearby, the raw food stays in the bag.

## When you are away

Borya does not stand still: he walks near the home, trains and accumulates
combat and mining skill points. When the player returns, he goes back to his
usual business.

## Bug reports

`/баг <description>` (`/bug`) collects diagnostics (version, Borya state, config
and the last 60 lines of `latest.log`), **strips the API key and tokens**, saves
a full copy to `config/mcfriend-last-bugreport.md` and opens a short GitHub
issue form in the browser. The full report does not fit into a URL, so attach
`config/mcfriend-last-bugreport.md` and `logs/latest.log` to the issue manually —
all the details are already there.

## Multiplayer

Every player has their own Borya: on join he is bound to the player and gets the
name "Borya · Nick" with a personal colour, so he is not confused with someone
else's. The wheel, following, feeding, gifts and chat work **only with your own
Borya** — you cannot control another player's cat on a server. On old worlds a
stray Borya nearby automatically becomes yours. Ownership is stored in the world
save, so reconnecting does not create a second Borya even if the first one is in
an unloaded chunk. If Borya really disappears, the stale ownership record is
cleared as soon as the egg is used or the player joins (`OwnLoading` tells a
live Borya in an unloaded chunk apart from a deleted one). The egg only works in
the Overworld and is not consumed if summoning fails; in the Nether, the End or
after Borya has left forever it explains why.

In singleplayer, and on a server with only one Borya, the owner suffix is hidden:
the cat's nameplate is not shown at all. The suffix appears when a second owner
joins and is recalculated on join/leave.

## Ranged combat

- Borya can shoot a **crossbow** (the "Crossbow" skill in the Combat tree, after
  "Bow").
- The "Accuracy" skill makes arrows hit harder.
- Ranged combat levels up with shots: 20 shots = +1 level, up to 10 levels. Each
  level gives +0.25 damage; values are visible in `/отметка`.

## Storage sorting

Borya picks a chest by the item's contents: ore and ingots go to one chest,
seeds and food to another, wood to a third, tools separately. Empty chests are
used last. This keeps wheat seeds out of the diamond chest.

## Relationships and dungeons

- Borya has **grudge, respect, trust** (0–10 each) and an overall relationship
  score. Grudge grows when he is hit; respect grows from gifts; trust grows when
  he feeds you. Values are saved and visible in `/отметка`.
- With a bad relationship he **will not give food to a hungry player**, will not
  hand over ore and will not accept a gift. With a good one he tends the home
  garden even when the player is away.
- In a dungeon the wheel gains **"Loot the dungeon and bring the loot"**: Borya
  searches the nearest chest, takes the loot and brings it to you without
  touching his own things.

## Activity-based progression

- **HP** grows from fighting (30 seconds of combat = +2 max health).
- **Endurance** grows from running and chopping trees; it slows energy use.
- **Food endurance** grows when Borya eats; it slows hunger use.
- Levels and progress are visible in `/отметка`; on level-up Borya says a new
  line.

## Request via the wheel

Press the mouse wheel while looking at a block — a **"Go to this block"** option
appears. Borya walks to the block and stands next to it without breaking or
touching it. Useful for leading Borya away without hitting him or leaving
yourself.

## Gaze and boredom

- If the player looks in one direction for a second or two (including **at the
  sky**), Borya repeats the gaze — previously a sky ray did not hit a block and
  the mechanic stayed silent.
- Borya has a boredom meter (0–100%, grows when idle, drops from activity). Above
  60% he paces, zones out (and stops noticing blocks and items) or trips. The
  value is visible in `/отметка` as "boredom N%".

## AI chat replies

Borya replies to normal player chat via any OpenAI-compatible model. The
address, key and model are **not embedded in the JAR**: the pack owner sets them
in `config/mcfriend.json` (`url`, `apiKey`, `model`) or via the
`MCFRIEND_LLM_URL`, `MCFRIEND_LLM_KEY`, `MCFRIEND_LLM_MODEL` environment
variables. Toggle with `enabled` and `boryaAi` in the same config.

In game the settings are changed with a client command:

- `/ии` — show the address, model and whether a key is set;
- `/ии адрес https://openrouter.ai/api/v1/chat/completions` — change the endpoint;
- `/ии модель <name>` — change the model;
- `/ии ключ <key>` — save a key (no argument removes it);
- `/ии проверь` — send a test request.

Any OpenAI-compatible server works: OpenRouter, anymodel, Ollama, LM Studio,
llama.cpp, vLLM. A local server needs no key — an address like
`http://localhost:11434/v1/chat/completions` is enough. Requests run on a
separate thread, the server tick is not blocked; the pause between replies is
`aiPauseSeconds`.

**No key is stored in the repository.** Do not commit `config/mcfriend.json`
with a key; `BugReport` strips `sk-…` from reports.

## Gameplay-affecting upgrades

- **Borya** (`и1..и5`, `бой`, `шахта`, `добыча`) — tools, fighting, mining,
  crafting.
- **Mining** (`к1..к5`, `сам`, `удача1..удача4`, `находки`) — pickaxes,
  independent trips, double drops and rare finds (book/apple/music disc).
- **Combat** (`м1..м5`, armour, bow, shield, etc.) — weapons and techniques.
- **Gardening**, **Herding**, **Friendship** — now not just menus: they speed up
  plots and animal feeding, increase radius and action count, and Friendship
  makes flower lines more frequent. Levels are saved in the world.

Dialogue files: `assets/mcfriend/lines/*.md` (Russian) and
`assets/mcfriend/lines_en/*.md` (English); the format and tags are described in
`FIXES.md`.

## Ports and versions

The working build is **Fabric, Minecraft 1.21.1**
(`build/libs/mcfriend-1.5.35.jar`). **NeoForge 1.21.1** and **Forge 1.21.1**
ports are built from renamed bytecode in `neoforge/` and `forge/`; see their
`PORT_REPORT.md` files for current build results and gaps. The port plan for
1.21.11 is in `PORT_PLAN.md`.

## Create compatibility

The mod does not depend on the Create API: items and blocks are recognised by
the `create` namespace and reflection, so nothing changes without Create, and
`"compatMods": false` in `config/mcfriend.json` disables the whole layer.

- **Items:** the potato cannon (`create:potato_cannon`) counts as a weapon:
  Borya keeps it in the sword slot, holds it and fights with it. Create gear
  (wrench, goggles, backtanks, diving suit, blueprints, controllers, etc.) is
  not thrown away as junk. Rare `refined_radiance`, `shadow_steel` and
  `chromatic_compound` get their own valuable-gift lines.
- **Blocks:** Borya never breaks or overwrites Create blocks while building,
  dismantling, placing a furnace or digging a burrow; `create:item_vault`
  works as a regular chest for unloading, building and material search.
- **Safety:** dangerous Create machinery (`crushing_wheel`, `mechanical_saw`,
  `mechanical_drill`, etc.) is treated as hazardous — Borya routes around it
  and does not stand on it.
- **Lines:** nearby machines, a belt underfoot, the owner riding a Create
  train/contraption, dangerous machines, Create gear and the refusal to break
  Create blocks; RU/EN files in `assets/mcfriend/lines*/mod_create_*.md`.

## SmartNpc compatibility

As with Create, the mod does not depend on the SmartNpc API: classes, mods
and blocks are recognised via reflection and the `smart_npc` namespace; without
SmartNpc nothing changes, and `"compatMods": false` disables the whole layer.

- **Neutral NPCs:** a `PlayerNpcEntity` (namespace `smart_npc`) is a neighbour,
  not a monster. Borya does not treat it as an enemy, attack it, hit back or
  fear it as a threat.
- **Home, chest and bed:** an NPC's home area
  (`PlayerNpcHomeUtil.getHome`: `origin`..`+width-1`/`+depth-1`, height
  `origin.y..origin.y+6`), its owned chest (`getOwnedChestPos`, including the
  other half of a double chest) and the bed a sleeping NPC occupies are treated
  as someone else's. Borya never breaks them, places blocks in them, takes from
  them, opens or uses them (building, dismantling, furnace, chests, beds, mines,
  farm, wood, burrow, etc.).
- **Lines:** neighbour greeting, refusal to touch an NPC's chest and home/bed;
  RU/EN files in `assets/mcfriend/lines*/mod_smart_npc_*.md`.
- **Verification:** the reflection was checked against the SmartNpc 2.0.8 JARs
  for NeoForge and Fabric; a NeoForge 1.21.1 dedicated server starts with the
  real SmartNpc 2.0.8 (+ Architectury 13.0.12) without errors and `Compat`
  detects `smart_npc`. In-game scenarios with an NPC (home/chest/bed) have not
  been played through on a live SmartNpc yet.

## Authors and license

The mod author is **DoNila** (`net.donila.friend`). Base rights are fixed in the
root `LICENSE` file.

In a separate public statement the author **allowed the community to extend and
port the mod** — "do whatever you want with Borya" — with a single condition:
**no monetisation**. Basis: `docs/AUTHOR_PERMISSION.md`; workflow:
`docs/CONTRIBUTING.md`.

In practice: ports, sources and builds here may be freely improved and published
for free, but there will be no paid access, mod sales or in-build advertising in
this repository. Contributions are recorded in git history.

No API key is stored in the repository: `mind/Llm.java` reads the address, key
and model from `config/mcfriend.json` and environment variables. Each user sets
their own key with `/ии ключ …` or in the config.
