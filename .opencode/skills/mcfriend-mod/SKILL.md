---
name: McFriend (Боря) mod workflow
description: Build, debug, reverse-engineer, port and release the mcfriend «Боря» Minecraft mod in this repository. Use when asked to fix, improve, port, package or investigate this mod.
---

# McFriend («Боря»)

Fabric/Forge/NeoForge Minecraft mod, reverse-engineered from a compiled JAR.
Root: `/home/serjey/Загрузки/mcfriend-remake`.

## Read first

- `README.md` — what the mod is and how the source was obtained.
- `FIXES.md` — chronological list of bugs fixed and why.
- `DESLOP.md` — known structural problems and which ones were addressed.
- `LORE.md` — character/backstory sources.
- `PORT_PLAN.md` — why a single JAR cannot cover several MC versions.
- `SERVER.md` — dedicated-server notes.
- `LAUNCHER_SETUP.md` — current JVM/launcher state (crash history and reverts).

## Hard rules

1. **Never replace the JAR in `mods/` while the game is running.** It causes
   `ZipException: invalid LOC header` / `Failed to load class ...`. Check with
   `ps -eo args | grep -E '[j]ava.*(KnotClient|net\.minecraft\.client\.main\.Main)'`
   before copying. Always back up the old JAR first and verify with `unzip -t`.
2. Do not claim a port is complete unless the build succeeds AND the JAR
   contains the real mod classes (check `unzip -l ... | grep -c '\.class'`).
   Stub JARs with 1–13 classes are not a port.
3. Keep root `src/`, `assets/`, `build.gradle`, `settings.gradle` intact when
   working in `neoforge/` or `forge/`; agent tasks must not overlap.
4. Be honest with the community: Forge/NeoForge ports and 1.21.x support have
   real gaps. Never disguise incomplete work as a finished release.

## Build & check

```bash
./gradlew build                       # Fabric 1.21.1
python3 tools/check_code.py           # full compile + CFR-artifact scan
bash make_release.sh                  # per-loader release ZIPs
bash make_source_zip.sh               # clean source ZIP for developers
bash make_universal_release.sh        # one ZIP per loader, version subfolders
```

`tools/check_code.py` writes `reports/check-report.txt` and is the fastest way
to see ALL compile errors at once. Fix errors, re-run it, then build.

Multi-version Fabric build (separate JAR per MC version, needs Java 25/Gradle 9.8
for 1.21.11; see `PORT_PLAN.md`):

```bash
./gradlew build -PmcVersion=1.21.11 -PyarnVersion=1.21.11+build.6 \
  -PfabricApiVersion=0.141.6+1.21.11 -PloaderVersion=0.20.1
```

## Porting approach (important)

`neoforge/` uses a **bytecode-remap + shim** strategy: compile the original
Fabric logic, remap Yarn names to Mojang names with `tiny-remapper`, and provide
thin `net.fabricmc.*` shims on top of NeoForge API. This preserves the full
gameplay code instead of rewriting ~394 files. Reuse this for Forge.

Why not one JAR for 1.21.1–1.21.11: MC minor versions change mappings, data
components and registries; a 1.21.1 build crashes with `NoSuchMethodError` on
1.21.11. Ship one JAR per version, grouped in one ZIP per loader.

## Known environment traps

- Dev runs (`runClient`/`runServer`) fail with `UrlConversionException` for
  Cyrillic class names (`Enemies$Голос.class`) and the Cyrillic project path.
  This is a Loom/Fabric dev issue, not a production-JAR bug.
- Several JVM SIGSEGV crashes were investigated (G1 oop iteration, ZGC barrier,
  C2-compiled `ThreadExecutor.runTasks`). See `LAUNCHER_SETUP.md`; the current
  launcher uses Java 25 + G1 + `-XX:TieredStopAtLevel=1` and a minimal mod set.
- System JDK 21 has a CDS-related SIGSEGV; add `-Xshare:off` for Gradle/JVM args.
- `BoryaEntity.onDeath()` does not kill the entity: it sets `погиб=true` at 1 HP.
  Revive with `/боря очнись`.

## Mod facts

- Entrypoints: `McFriend` (common), `McFriendClient` (client only).
- Task scheduler: `task/Tasks.java` + registry `task/TaskRegistry.java`.
- Single safe movement entrypoint: `WalkTo(BlockPos[, PlayerEntity])`.
- Dialogue: `assets/mcfriend/lines/*.md` + `talk/Lines.java`; `talk/Bubble.java`
  owns the speech queue (TTL 200 ticks, max 4 lines).
- Farming: `task/Земледелие.java`; breeding: `task/Животноводство.java`.
- AI/LLM is kept: `mind/Llm.java` is an OpenAI-compatible client;
  `mind/Settings.java` holds the config. The API key is never embedded —
  `config/mcfriend.json` and `MCFRIEND_LLM_*` env vars provide endpoint/key/model.
- Build with JDK 21 (`release 21`). Gradle 8.14.2 cannot run on JDK 27
  (`Unsupported class file major version 71`); use JDK 21 (21.0.5+11 is known
  to work with the NeoForm runtime; 21.0.13.1 crashed in picocli reflection).
