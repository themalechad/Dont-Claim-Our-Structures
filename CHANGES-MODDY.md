# moddy4: 2.0.0-opac033-moddy4, one short red denial and friendly structure names

Output jar: `build/libs/dont_touch_our_structures-1.21.1-NeoForge-2.0.0-opac033-moddy4.jar` (`mod_version` in `gradle.properties` is now `2.0.0-opac033-moddy4`).

**Compatibility: no key renames.** Every upstream, moddy2 and moddy3 key keeps its path, type and default. One key is added to `[messages]`. Old files get it with its default (empty) on first boot.

## New config key
| Key | Type | Default | Meaning |
|---|---|---|---|
| `messages.structure_display_names` | list of `id=Name` | `[]` (empty) | Name players see for a structure, replacing the automatic one. Same style as `padding.custom_structure_padding`. A missing namespace means `minecraft`. Names are 1 to 64 characters with no formatting codes. Invalid entries are dropped by the validator, and a WARN is logged for duplicates (the last one wins) and for unknown structure ids. Live reload. |

Example: `structure_display_names = ["minecraft:village_plains=village", "iceandfire:fire_dragon_cave=fire dragon cave"]`

## Friendly structure names (`protection/StructureNames.java`, `StructureInfo.getDisplayName()`)
`{structure_name}` and the auto-generated message now use a short name instead of `path.replace("_", " ")`. The name is chosen in this order:
1. an override from `messages.structure_display_names`
2. a translation loaded on the server (`structure.<namespace>.<path>` or `<namespace>.structure.<path>`); a missing key is never shown raw
3. a cleaned name from the id: variant families are merged (`village_*` becomes "village", and the same for `ruined_portal*`, `shipwreck*`, `ocean_ruin_*`, `mineshaft*`, plus pillager outpost, trail ruins, ancient city, trial chambers, bastion remnant, nether fossil and end city), known vanilla ids get their common name (mansion becomes "woodland mansion", monument "ocean monument", fortress "nether fortress", jungle/desert pyramid "jungle/desert temple", swamp_hut "witch hut"), and trailing biome/variant words and numbers are dropped. No namespace or underscores are shown.

`minecraft:village_plains` used to show as "village plains" and now shows as "village".

## One red line per refused claim or drag (`protection/DenialMessages.java`, `DenialDedupe.java`)
- Every denial is sent through one helper. It is `ChatFormatting.RED` and limited to one line per player per server tick.
- Before this, FTB Chunks sent one line per chunk of a drag, and the OPAC fallback listener sent one line per chunk inside its 32x32 region loop. Both now send a single line.
- An OPAC mixin refusal and a claim-event refusal in the same tick also collapse into one line. Console and command-block sources share a single key.
- The OPAC mixin still returns `ClaimResult.Type.ADDON_FORBIDS`, and FTB Chunks still gets `ClaimResult.customProblem(message)`. Neither adds a second chat line from this mod.

## Shorter auto-generated message (`custom_denial_message` empty, which is still the default)
| Case | Before | After |
|---|---|---|
| Structure chunk (defaults) | `Cannot claim this chunk: Contains protected surface structure (village plains)` | `Can't claim here: this chunk has a protected village.` |
| Padding (defaults) | `Cannot claim this chunk: Within padding zone of protected structure (village plains)` | `Can't claim here: too close to a protected village.` |
| `include_structure_name = false` | `Cannot claim this chunk: Contains protected surface structure` | `Can't claim here: this chunk has a protected surface structure.` |
| `include_coordinates = true` | `... [Chunk: 3, -5]` | `... a protected village (chunk 3, -5).` |

- `include_structure_type` now only applies when the name is hidden, because the name already says what the structure is. Its comment and tooltip say so.
- In a custom message, `{structure_name}` with no structure now gives "structure" instead of "unknown".
- No mod names appear in any player-facing text, and a test checks this. The `/dtos` op commands and the server logs keep their technical ids.

## Tests
- New `StructureNamesTest` (14 tests): villages, portals, shipwrecks, ocean ruins, trail ruins, outposts, mineshafts, vanilla renames, namespaced ids, unknown ids, override precedence, translation present or missing, and name validation.
- New `DenialMessageTest` (5 tests): the auto-message wording and variants, the custom template with the friendly name, no mod names or line breaks, and the per-player, per-tick dedupe.
- `ModConfigSpecTest` (12 tests, was 9): pins the new key and its default, checks that a moddy3 file gains only the new key, that valid entries need no correction and invalid ones are corrected, and covers parsing (missing namespace, trimming, first `=`, too long, `§` codes, later entries winning).
- 42 tests in total, all passing with `gradlew.bat test build` on JDK 21.

## Not verified
The moddy4 jar has not been booted on a server here. Still to check in game:
- a drag across a village gives one red line
- `{structure_name}` shows "village"
- whether a mod's structure translation is actually loaded on a dedicated server

---

# moddy3: 2.0.0-opac033-moddy3, separate underground structure list

Output jar: `build/libs/dont_touch_our_structures-1.21.1-NeoForge-2.0.0-opac033-moddy3.jar` (`mod_version` in `gradle.properties` is now `2.0.0-opac033-moddy3`).

**Compatibility: no key renames.** All moddy2 keys keep their paths, types and defaults. Two keys are added to `[structures]`. Old files are filled with the defaults on first boot, and NeoForge keeps a backup.

## New config keys (`config/ModConfig.java`)
| Key | Type | Default | Meaning |
|---|---|---|---|
| `structures.underground_structure_list_mode` | `WHITELIST` / `BLACKLIST` / `DISABLED` | `WHITELIST` | `WHITELIST`: only listed underground ids are protected. `BLACKLIST`: every underground structure except the listed ones is protected. `DISABLED`: the list is ignored and every underground structure is protected. |
| `structures.underground_structures` | list of structure ids | `[]` (empty) | The ids used by the mode above. Exact match, no wildcards. |

- `structure_types.protect_underground` stays the master switch (default `false`). While it is `false`, both new keys are ignored and no underground structure is protected, so **a default config behaves exactly as moddy2**.
- The 63 Boogaloo ids are **not** in the default config. They are only in the docs file (see below).

## Independent surface and underground filters
- "Surface" still means terrain adaptation ≠ `NONE`; "underground" means `NONE`. The classification is unchanged.
- Surface structures use only `protect_surface` and the global `structures.filter_mode` / `whitelist` / `blacklist`.
- Underground structures use only `protect_underground` and the new `underground_structure_list_mode` / `underground_structures`. The global lists no longer affect them, and the new list cannot affect surface structures.
- **Behaviour change (only when `protect_underground = true`):** in moddy2 underground structures also went through the global filter. With the new default (`WHITELIST`, empty list), no underground structure is protected until you fill the list. To get the old "protect all underground" result, set `underground_structure_list_mode = "DISABLED"` (or `BLACKLIST` with an empty list).
- The logic lives in the new `config/StructureFilter.java`, an immutable snapshot rebuilt on every config apply. `StructureProtectionManager` calls it, so the OPAC mixin, the OPAC fallback listener and FTB Chunks all share the same decision. Padding and the biome/dimension filters are unchanged.
- `/dtos info` now shows `Filter: protected` / `not protected` for each structure in the chunk (structure type and id filter only; `/dtos check` still gives the full verdict).

## Checks, reload and the INFO line (`config/ConfigChecks.java`)
New WARNs, one each on load and reload, never fatal and never rewriting the file:
- `underground_structures` has entries but `protect_underground = false` (the list is ignored)
- `protect_underground = true` with `WHITELIST` mode and an empty list (no underground structure is protected)
- `protect_underground = true` while the global `structures` lists are in use (they apply to surface structures only now)
- At server start and on reload while running: unknown ids in `structures.underground_structures`, and surface ids on that list (they never match there; a WARN lists them)

The global-filter empty-whitelist WARN now says "no surface structure is protected".
Both new keys are live: they apply on file save or `/dtos reload`, with the same server-thread apply and cache invalidation as moddy2.
The INFO summary line gains `undergroundFilter=<MODE>(<count>)`, for example `..., structures=BLACKLIST(0), undergroundFilter=WHITELIST(63), ...`.

## Docs
- New `UNDERGROUND-STRUCTURES.md`: how the two categories and filters work, the list modes, and a ready-to-paste Boogaloo block with the 63-id underground whitelist, plus warnings not to enable `protect_underground` without it and not to add surface ids.
- `en_us.json`: labels and tooltips for the two new keys, and updated tooltips for `protect_underground` and the global `structures` filter.

## Tests
- New `StructureFilterTest` (11 tests): defaults, each underground mode (WHITELIST, empty WHITELIST, BLACKLIST, DISABLED), the `protect_underground` / `protect_surface` switches, both directions of surface/underground independence, and ids without a namespace resolving to `minecraft`.
- `ModConfigSpecTest` (9 tests, was 7): pins the new key paths and defaults, checks that a file with the new keys needs no correction and that bad underground entries are corrected, and checks that the new keys have translation keys, labels and tooltips.
- 20 tests in total, all passing with `gradlew.bat test build` on JDK 21.

## Not verified
The moddy3 jar has not been booted on a server here. Still to check: the two new keys appear in the rewritten file, the `undergroundFilter=` INFO field, the new WARNs, and that a whitelisted underground structure blocks claims through OPAC and FTB Chunks while a non-listed one does not.

---

# moddy2: 2.0.0-opac033-moddy2, config standard

Output jar: `build/libs/dont_touch_our_structures-1.21.1-NeoForge-2.0.0-opac033-moddy2.jar` (`mod_version` in `gradle.properties` is now `2.0.0-opac033-moddy2`).

**Compatibility: no key renames. Existing config files work unchanged.** Config type (COMMON), file name (`config/dont_touch_our_structures-common.toml`), and all 30 key paths, types, defaults and number ranges are the same as upstream 2.0.0, so no migration is needed. `ModConfigSpecTest` pins them.
On the first boot NeoForge sees the new comments and rewrites the file with them. It keeps a backup copy next to the file, and every value is preserved.
Protection behaviour and the OPAC mixin are unchanged.

## Config changes (`config/ModConfig.java`)
- Every option has a new comment, following CODING-GUIDE section 3a. Each one covers:
  - what the option does, and what changing it does
  - that existing claims are never removed, since only new claims are blocked
  - the meaning of 0/empty, and `Default:` for booleans, strings, lists and enums
  - units in `[in chunks]` / `[in seconds]` form
  - `Performance:` notes (padding scan size, cache off, debug logging)
  - `Requires …` links, a copy-paste example for every list and for the padding/message formats, and the meaning of each enum value
- The first section carries a file header: COMMON, shared by all worlds, no `serverconfig/` copy, live reload, and a pointer to `/dtos check` and `/dtos debug`.
- Every section (`general`, `structure_types`, `structures`, `dimensions`, `biomes`, `padding`, `messages`, `performance`, `compat`) now has a comment and a translation key. Sections use `push`/`pop`, which gives the same key paths as the old dotted names. Options are ordered from most to least important.
- `.translation("dont_touch_our_structures.configuration.<section>.<key>")` is set on every option and section. Labels and `.tooltip` entries are in `en_us.json`, and the unused example-mod template entries were removed from it.
- The comments now document facts about the existing behaviour:
  - "surface" means terrain adaptation ≠ NONE, so temples, mansions, monuments and end cities count as "underground" and are not protected by default
  - the biome filter does not apply to padding
  - the padding scan radius is the largest padding value
  - the OPAC fallback listener (`opac_use_mixin = false`) can remove existing claims on a whole-region change
- `structure_types.terrain_adaptations_to_protect` and `structure_types.generation_steps_to_protect` were never read by the protection code, upstream or here. They are kept so existing files stay valid, documented as "not used in this version", and a WARN is logged if they differ from the default. Wiring them in would change protection behaviour, so that is left for a separate decision.
- Validators:
  - ids now also reject `""` and an empty path (`"minecraft:"`)
  - the terrain adaptation and generation step validators are built from the vanilla enums, which adds the missing `ENCAPSULATE` (trial chambers). This only loosens them.
  - padding entries are parsed without exceptions; accepted inputs are the same as before
  - number ranges are unchanged (op level 1–4, padding 0–16, cache TTL 10–3600 s, cache size 100–10000)
- `compat.opac_use_mixin` is now `.worldRestart()`. It was only honoured at server start (listener registration), but the mixin read it live, so a live edit could leave OPAC unprotected until restart. Now the value is held until restart, and a WARN says so if the file changes.

## Reload handling
- The config is applied on `ModConfigEvent.Loading` and `Reloading` only (it used to run on every `ModConfigEvent`, including Unloading), filtered to this mod's spec.
- On a file reload while a server is running, the new values are applied on the server thread (`server.execute`), so a claim check never sees half-updated values.
- **Fix:** the per-chunk `StructureCache` is now invalidated on every config apply, through a generation counter that is checked lazily on the next get/put. Before, editing the file left old results cached for up to `cache_ttl_seconds`; only `/dtos reload` cleared them.
- One INFO line with a compact effective-config summary is logged on load, reload and `/dtos reload`, for example:
  `[DTOS] Config loaded: bypassOp=level 2, singleplayer=off, surface=on, underground=off, structures=BLACKLIST(0), dimensions=DISABLED, biomes=DISABLED, padding=off, message=auto, cache=300s/1000, opac=on (mixin), ftbchunks=on, debug=off`
- Live: everything except `compat.opac_use_mixin` (restart). `compat.opac_enabled` is live with the mixin; in listener mode it needs a restart, as documented.

## Cross-field WARN checks (`config/ConfigChecks.java`)
Each problem logs one WARN on load and reload. Nothing crashes and the file is never rewritten for these.
- `protect_surface` and `protect_underground` are both false, so nothing is protected
- `structures`/`dimensions`/`biomes` in WHITELIST mode with an empty whitelist, stating the effect for each
- the same id in both the whitelist and the blacklist of a section
- padding enabled, with `default_chunks = 0` and no custom entry above 0
- `custom_structure_padding` entries while padding is disabled
- duplicate structures in `custom_structure_padding` (the last one wins)
- `terrain_adaptations_to_protect` / `generation_steps_to_protect` changed from the default (they have no effect)
- unknown `{placeholders}` in `custom_denial_message`
- no active integration (OPAC/FTB Chunks both missing or disabled)
- `opac_use_mixin` changed in the file while running (it needs a restart)
- At server start, and on reload while running: unknown ids, checked against the server registries or level list, with one WARN per list, in:
  - `structures.whitelist` and `structures.blacklist`
  - `padding.custom_structure_padding`
  - `biomes.whitelist` and `biomes.blacklist`
  - `dimensions.whitelist` and `dimensions.blacklist`

  Padding values above 16 are already dropped by the NeoForge element validator, which logs its own correction.

## Build and tests
- `build.gradle` adds `mavenCentral()`, JUnit 5.10.2, and a test classpath that reuses main's (plain JUnit, no FML boot).
- `src/test/.../config/ModConfigSpecTest.java` (7 tests) checks:
  - exact key paths, defaults and ranges against upstream 2.0.0
  - that only `opac_use_mixin` is restart-only
  - that a typical existing server file needs no value correction
  - that garbage entries are rejected
  - that every option and section has a translation key, label and tooltip

## Not verified
The new jar has not been booted on a server here. Still to check: the first-boot comment rewrite and backup, the INFO summary line, and that the WARNs fire as expected.

---

# Don't Claim Our Structures 2.0.0 — OPAC 0.33.0 patch (moddy)

Base: branch `1.21.1`, commit `fa683b3` ("2.0 rewrite"), stock 2.0.0. Version, mod id and all other dependencies are unchanged.

Output jar: `build/libs/dont_touch_our_structures-1.21.1-NeoForge-2.0.0-opac033-moddy.jar`
(byte-identical copy of `build/libs/dont_touch_our_structures-1.21.1-NeoForge-2.0.0.jar`, SHA-1 `44bbda115a858fe7462bdbe646ce592c626f949f`).

Targets: NeoForge 1.21.1 (tested compile against 21.1.123; server 21.1.267), Open Parties and Claims NeoForge 1.21.1 **0.33.0**, Java 21. Server-side only.

## Changes

### 1. `build.gradle`: OPAC dependency
- `implementation "curse.maven:open-parties-and-claims-636608:6476205"` (OPAC 0.24.2)
  → `compileOnly "curse.maven:open-parties-and-claims-636608:9221991"` (OPAC NeoForge 1.21.1 0.33.0).
- The resolved jar's SHA-1 is `6075cf36ac8d70bd1fd870e0eb9ac84685388df7`, which matches the official 0.33.0 jar.
- FTB Chunks / FTB Library / FTB Teams / Architectury coordinates are unchanged.

### 2. `src/main/java/.../mixin/opac/ServerClaimsManagerMixin.java`: rewritten for the 0.33.0 API
- **Crash 1 (`getServer` visibility):** removed the private reflection helper `getServer()`. It was treated as an implicit overwrite of OPAC's new public `getServer()`. It is replaced by:
  `@Shadow public abstract MinecraftServer getServer();`
  The `java.lang.reflect.Field` import is gone.
- **Crash 2 (`ClaimsManager$Action` missing):** replaced `xaero.pac.common.claims.ClaimsManager.Action` with `xaero.pac.common.claims.action.api.ClaimingAction`. The action check is now `action != ClaimingAction.CLAIM` instead of `toString().equals("CLAIM")`, so UNCLAIM, FORCELOAD, ANCHOR and the other actions are never blocked.
- **`tryToClaimTyped` inject:** the descriptor and handler parameters now match 0.33.0:
  `(ResourceLocation, UUID, int, ResourceLocation fromDimension, int fromX, int fromZ, int x, int z, boolean force, boolean ignoreAnchors, ClaimResult.Type claimingPermissionResult) -> ClaimResult`.
  A protected chunk returns `new ClaimResult<>(null, ClaimResult.Type.ADDON_FORBIDS)`. Stock returned `ALREADY_CLAIMED`.
- **`tryClaimActionOverArea` inject:** now targets the long worker overload, with the full JVM descriptor:
  `(...ILnet/minecraft/resources/ResourceLocation;IIIIIILxaero/pac/common/claims/action/api/ClaimingAction;ZILjava/util/function/Predicate;Lxaero/pac/common/claims/result/api/ClaimResult$Type;Ljava/util/function/Consumer;)V`.
  The short overload and `tryToClaimArea` both funnel into this method. The method is `void`, so the handler takes a `CallbackInfo`. On a blocked area it:
  - sends the player the denial message, as before
  - calls `listener.accept(new AreaClaimResult(blockedResults, new HashSet<>(), dimension, left, top, right, bottom))`, using the new 7-argument constructor
  - calls `ci.cancel()`
- **Robustness:**
  - Both injectors keep `require = 0`, and `defaultRequire: 0` stays in the mixin json, so a descriptor mismatch on another OPAC version skips the injection instead of crashing boot.
  - Handler bodies catch `LinkageError` and fail open.
  - The dimension helper is now `@Unique dtos$dimensionToResourceKey`.
  - Kept from stock: the `ModConfig.opacEnabled` / `opacUseMixin` early return, the chunk loop over `left..right` × `top..bottom`, and the ops bypass inside `StructureProtectionManager.checkProtection`.
  - Note: `@Shadow getServer()` requires OPAC ≥ 0.27.5, where that method exists. That is fine for 0.33.0.
- All three target descriptors and the `AreaClaimResult` constructor were checked with `javap -s` against the 0.33.0 jar.

### 3. `src/main/resources/dont_touch_our_structures.mixins.json`: refmap warning
- Removed `"refmap": "dont_touch_our_structures.refmap.json"`. The build never generated that file, and the only mixin is `remap = false`, so no refmap is needed. This removes the "Reference map ... could not be read" warning.
- The mixin entry `opac.ServerClaimsManagerMixin` and the `[[mixins]]` block in `neoforge.mods.toml` are kept.

### Not changed
- `compat/OPaC/OPaCCompat.java`: the listener fallback compiles unchanged against 0.33.0.
- `compat/FTBChunks/FTBChunksCompat.java`, `gradle.properties` (version 2.0.0, neo_version 21.1.123), the Gradle wrapper (8.8), and all other sources.
- No client mixins were added.

### Build environment note
The machine's only JDK is Java 25, and Gradle 8.8 cannot run on it ("Unsupported class file major version 69"). Temurin JDK 21 was downloaded into `~/.gradle/jdks/` (Gradle's own auto-provision location), and the build was run with `JAVA_HOME` pointing at it. To rebuild:

```bash
JAVA_HOME="$HOME/.gradle/jdks/jdk-21.0.13.1+2" ./gradlew.bat build
```

## Recommended config (`dont_touch_our_structures` common/server config)

| Key | Value | Why |
|---|---|---|
| `compat.opac_enabled` | `true` | Turns on OPAC protection. |
| `compat.opac_use_mixin` | `true` | **Recommended.** Claims are denied before they are made, with no flicker. Log line: `OPaC mixin-based protection active`. |

Fallback: if the mixin path misbehaves on a future OPAC version, set `compat.opac_use_mixin = false` with `compat.opac_enabled = true`. The mixin still attaches harmlessly, and the claims-manager listener unclaims protected chunks after the fact (a brief flicker is expected). Log line: `OPaC fallback listener registered (mixin disabled)`.

## Not yet verified
The jar compiles against 0.33.0, but it has **not** been booted on a server here. Still to check on the live server:
- boot logs are clean (no mixin errors, no refmap warning)
- a non-op claim on a village chunk is denied, while wilderness chunks can still be claimed
- the fallback path works with `opac_use_mixin=false`
