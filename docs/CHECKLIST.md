# Conversion checklist: tailwind-merge-dotnet → tailwind-merge-java

Reference: `docs/references/tailwind-merge-dotnet/` (≈3,800 lines of C# in `src/`, ≈2,900 in `tests/`; `TwMergeConfig.cs` alone is ≈2,700).

**How to work through it**

- Read the [development guide](DEVELOPMENT.md) first (build, conventions, C# → Java notes).
- One step = one branch/commit series. Do not start a step before the previous one builds and its tests pass (`mvn clean verify`).
- Port each C# class together with its tests (same cases, same expected strings).
- When a step is done, tick its boxes here and record any deviation under [Decisions](#decisions).

Legend: `[x]` done · `[ ]` pending

---

## Step 0 — Project base ✅

Goal: a minimal, publishable library to prove it can be consumed from another project via JitPack.

- [x] Maven project, Java 8 baseline, JUnit 5 (`pom.xml`)
- [x] Coordinates `com.github.DdxAiLab:tailwind-merge-java`
- [x] Source jar attached to the build
- [x] `jitpack.yml`
- [x] Minimal utility: `TwMerge.merge(String...)` (joins class names, normalizes whitespace) + tests
- [x] `README.md` (based on the reference), `AGENTS.md`, `.gitignore`, `LICENSE` (MIT, same as the reference)
- [x] `docs/DEVELOPMENT.md` development guide, referenced from `README.md` and `AGENTS.md`
- [x] Builds and passes tests on JDK 8, 11 and 17
- [x] Consumed from a separate local Maven project (`mvn install` + dependency) — works
- [x] First commit and push to GitHub
- [x] Tag `v0.1.0` and confirm the build is green on https://jitpack.io/#DdxAiLab/tailwind-merge-java
- [x] Consume `v0.1.0` from the real target project through JitPack

## Step 1 — Models and constants ✅

Reference: `src/Common/Constants.cs`, `src/Models/*`

- [x] `Constants` → `Constants.java` (package-private, root package)
- [x] `ClassValidator` (class ID + validator pair) → `ClassValidator.java`; the validator itself is a `Predicate<String>`
- [x] `ClassGroup` → `model/ClassGroup.java` (public; `ClassGroup.of(...)` / `ClassGroup.withBase(base, ...)`)
- [x] `ClassModifiersInfo` → `ClassModifiersInfo.java` (immutable, replaces the C# record struct)
- [x] `ClassNameNode` → `ClassNameNode.java` (trie node used by the class map)
- [x] `ExtendedConfig` → `model/ExtendedConfig.java` (public POJO with getters/setters)
- [x] Unit tests: `ClassNameNodeTest`, `model/ClassGroupTest`

## Step 2 — Validators ✅

Reference: `src/Common/Validators.cs` (246 lines), `tests/ValidatorsTests.cs` (518 lines)

- [x] Translate every regex (`Regex` → `java.util.regex.Pattern`, precompiled `static final`); check .NET vs Java regex differences (named groups, `\d`, `\w`, RegexOptions)
- [x] `common/Validators.java` (public, `Predicate<String>` constants: `IS_NUMBER`, `IS_FRACTION`, `IS_ARBITRARY_*`, `IS_TSHIRT_SIZE`, `IS_PERCENT`, …)
- [x] `common/ValidatorsTest.java` — all 222 cases ported (plus Java-specific extras)

## Step 3 — Theme keys and theme getter ✅

Reference: `src/Common/ThemeKeys.cs`, `src/Common/ThemeGetter.cs`, `tests/ThemeTests.cs`

- [x] `common/ThemeKeys.java` (19 keys, e.g. `ThemeKeys.FONT_WEIGHT`)
- [x] `common/ThemeGetter.java` (functional interface) and `common/ThemeUtility.fromTheme(...)`
- [x] `common/ThemeUtilityTest.java` — tests for `fromTheme` and the key values
- [x] `ThemeKeys_MatchDefaultThemeKeys` ported in Step 4.1 as `ThemeTest.themeKeysMatchDefaultThemeKeys` (the default theme already exists there)
- [x] The three `Merge_With*Theme*` theories of `ThemeTests.cs` were ported in Step 8 into `ThemeTest.java`

## Step 4 — Default configuration (`TwMergeConfig`) ✅

Reference: `src/TwMergeConfig.cs` (2,729 lines). Split in sub-steps; check each section against the reference before moving on.

- [x] 4.1 Skeleton: fields (`cacheSize` default 500, `prefix`, `theme`, `classGroups`, `conflictingClassGroups`, `conflictingClassGroupModifiers`, `postfixLookupClassGroups`, `orderSensitiveModifiers`), constructor, theme getters and helper scales (lines 1–285) — `TwMergeConfig.java` (public; default theme with its 19 keys, the other maps/sets start empty), `DefaultConfigScales.java` (package-private: theme getters + shared scales), tests `TwMergeConfigTest`, `ThemeTest`
- [x] 4.2 Class groups: Layout (≈285–520) — 37 groups in `LayoutClassGroups.java` (package-private, `addTo(Map)` called from the `TwMergeConfig` constructor; IDs and order checked against the C# source), test `LayoutClassGroupsTest`
- [x] 4.3 Class groups: Flexbox and Grid (≈520–832) — 56 groups (flex/grid, alignment, padding, margin, space) in `FlexboxGridClassGroups.java`; IDs and order checked against the C# source; test `FlexboxGridClassGroupsTest`
- [x] 4.4 Class groups: Sizing (≈832–917) — 13 groups in `SizingClassGroups.java`; IDs and order checked against the C# source; test `SizingClassGroupsTest`
- [x] 4.5 Class groups: Typography (≈917–1173) — 37 groups in `TypographyClassGroups.java`; IDs and order checked against the C# source; test `TypographyClassGroupsTest`
- [x] 4.6 Class groups: Backgrounds (≈1173–1269) — 14 groups in `BackgroundsClassGroups.java`; IDs and order checked against the C# source; test `BackgroundsClassGroupsTest`
- [x] 4.7 Class groups: Borders (≈1269–1523) — 48 groups in `BordersClassGroups.java`; IDs and order checked against the C# source (base class name and scale also compared for the 41 `id/base/scale` groups); test `BordersClassGroupsTest`
- [x] 4.8 Class groups: Effects (≈1523–1740) — 67 groups (shadows, rings, opacity, blend modes, masks) in `EffectsClassGroups.java`; IDs and order checked against the C# source (base class name and scale also compared for the 49 single-scale groups); test `EffectsClassGroupsTest`
- [x] 4.9 Class groups: Filters (≈1740–1896) — 21 groups in `FiltersClassGroups.java`; IDs and order checked against the C# source; test `FiltersClassGroupsTest` (every group is asserted by shape: number, bare + number, blur scale, none + arbitrary, drop shadow)
- [x] 4.10 Class groups: Tables, Transitions and Animation, Transforms (≈1896–2128) — 36 groups (6 + 6 + 24) in `TablesTransitionsTransformsClassGroups.java`, one private method per section; IDs and order checked against the C# source (base class name and scale also compared for the 20 single-scale groups); test `TablesTransitionsTransformsClassGroupsTest`
- [x] 4.11 Class groups: Interactivity (≈2128–2411) — 45 groups in `InteractivityClassGroups.java`; IDs and order checked against the C# source (base class name and scale also compared for the 26 single-scale groups, and the 36 `cursor` values); test `InteractivityClassGroupsTest`
- [x] 4.12 Class groups: SVG, Accessibility (≈2411–2600) — 4 groups in `SvgAccessibilityClassGroups.java`; test `SvgAccessibilityClassGroupsTest`. With this step the default config holds all 378 class groups (`TwMergeConfigTest.defaultConfigHasAllTheReferenceClassGroups`); the 378 IDs were also compared against the C# initializer
- [x] 4.13 Conflicting class groups, conflicting class group modifiers, postfix lookup groups, order-sensitive modifiers — `DefaultConflicts.java` (49 conflicting class groups, 1 conflicting modifier, `container-type` postfix lookup, 12 order-sensitive modifiers); the 49 entries were generated from the C# initializer and compared against it, and the 12 modifiers too; test `DefaultConflictsTest` (also checks that every referenced ID is a real class group)
- [x] 4.14 Verify the number of groups/keys against the C# config (count them in both) — a missing group is a silent bug. Counts (C# = Java): 19 theme keys, 378 class groups, 49 conflicting class groups, 1 conflicting modifier, 1 postfix lookup group, 12 order-sensitive modifiers, `CacheSize` 500; pinned in `TwMergeConfigTest.defaultConfigMatchesTheReferenceCounts`. Beyond the counts, the whole config was compared definition by definition: the C# constructor was parsed (scales and `..` spreads expanded) and the Java config dumped, both to the same normalized text (451 lines: base class names, nested groups, validators, theme getters and order), and the two dumps are identical; three mutated copies of the Java dump were each flagged by the diff. The comparison is kept as a reusable tool: `tools/config-check/` (`bash tools/config-check/verify-default-config.sh`, see its `README.md`)
- [x] Tip: split the Java config into several package-private helper classes (one per section) to avoid a 2,700-line file and the JVM 64 KB method limit in the constructor — done: `TwMergeConfig` only builds the theme and calls `LayoutClassGroups`, `FlexboxGridClassGroups`, `SizingClassGroups`, `TypographyClassGroups`, `BackgroundsClassGroups`, `BordersClassGroups`, `EffectsClassGroups`, `FiltersClassGroups`, `TablesTransitionsTransformsClassGroups`, `InteractivityClassGroups`, `SvgAccessibilityClassGroups` and `DefaultConflicts`

## Step 5 — Class map factory ✅

Reference: `src/TwMergeMapFactory.cs`, `tests/ClassMapFactoryTests.cs` (399 lines)

- [x] `TwMergeMapFactory.create(config)` → builds the `ClassNameNode` trie — `TwMergeMapFactory.java` (package-private; string, validator (`Predicate`), `ThemeGetter` and nested `ClassGroup` definitions, same as the reference; root map sized 168)
- [x] `ClassMapFactoryTest.java` — the 168 first-node entries of the reference were generated from the C# test (not retyped) and match, plus the root checks (no group id, only the `container-named` validator)

## Step 6 — Context (modifier splitting and group lookup) ✅

Reference: `src/TwMergeContext.cs` (263 lines)

- [x] `TwMergeContext.java` (package-private): copies what it needs from the config (class map, prefix, conflicts, postfix lookup groups, order-sensitive modifiers), so later changes to the config have no effect
- [x] `getClassGroupId(className)`
- [x] `getConflictingClassGroupIds(classGroupId, hasPostfixModifier)`
- [x] `isPostfixLookupClassGroup(classGroupId)`
- [x] `splitModifiers(className)` (variants, `!` important modifier (trailing and legacy leading), postfix `/`, arbitrary values with brackets and parentheses, prefix handling → `isExternal`)
- [x] `sortModifiers(modifiers)` (respects order-sensitive modifiers)
- [x] `TwMergeContextTest` — 37 unit tests of the context itself (group lookup incl. negative values and arbitrary properties, conflicts, splitting, prefix, sorting)
- [x] Deferred to Step 7 and done there: `ModifiersTest`, `ImportantModifierTest`, `ArbitraryVariantsTest`, `PseudoVariantsTest` (the `Extend`/`Override` cases of `ModifiersTests` wait for Step 8)

## Step 7 — Merge engine and cache ✅

Reference: `src/TwMerge.cs` (166 lines)

- [x] Thread-safe LRU cache without dependencies — `LruCache.java` (package-private; access-ordered `LinkedHashMap` guarded by a lock; capacity < 1 disables it); `LruCacheTest` (4 tests)
- [x] `TwMerge(TwMergeConfig)` constructor + default constructor (the config is copied into a `TwMergeContext`; the cache size is read once)
- [x] Real `merge(String...)`: whitespace split (Unicode-aware), reverse iteration, conflict detection, modifier sorting, result assembly
- [x] Replaced the scaffold implementation and rewrote `TwMergeTest` (reference cases + null/blank handling, cache eviction, cache disabled, config changed after creation, concurrent use from 8 threads)
- [x] Core tests: `NonConflictingClassesTest`, `NonTailwindClassesTest`, `WonkyInputsTest`, `StandaloneClassesTest`, `ImportantModifierTest`, `ArbitraryVariantsTest`, `PseudoVariantsTest`, `ModifiersTest` (default-config cases)
- [x] The Step 8 cases deferred from here (`Extend`/`Override` theories of `ModifiersTest`, `ConfigExtendedAfterCreation`, `PostfixLookupClassGroupsExtendedAfterCreation`) were ported in Step 8

## Step 8 — Configuration extension ✅

Reference: `TwMergeConfig.cs` lines ≈2600–2729 (extend/override), `src/Models/ExtendedConfig.cs`

- [x] `TwMergeConfig.extend(ExtendedConfig)`: theme, conflicting class groups and modifier conflicts append to an existing key (or add it); class groups with the same base class name merge their definitions, with different base class names they are nested (`ClassGroup.of(existing, added)`); postfix lookup groups and order-sensitive modifiers are added to the existing sets
- [x] `TwMergeConfig.override(ExtendedConfig)`: the same sections replace by key; postfix lookup groups and order-sensitive modifiers replace the whole set when given (an empty list clears it). Both return `this` to allow chaining
- [x] Public API to configure `TwMerge`: `new TwMerge(TwMergeConfig)` (the config object replaces `IOptions<TwMergeConfig>`; no builder or `Consumer` overload is needed)
- [x] Tests: `ExtendTest`, `PrefixTest`, `ThemeTest` (extension cases), the `Extend`/`Override` cases of `ModifiersTest` and `TwMergeTest`, plus `TwMergeConfigExtensionTest` (unit tests of the semantics on the config itself); `TestData` holds the map/list helpers used to write the C# collection initializers in Java 8

## Step 9 — Behavior tests (remaining) ✅

Reference: `tests/*.cs`. Ported with a Node script, kept as `tools/port-tests/` (see its `README.md`), that reads the `[InlineData]` of each C# theory and writes the Java `@MethodSource` provider, so no case was retyped; the number of generated cases was compared with the number of `InlineData` of each file (they match). `null` expected values become `""` (see Decisions).

- [x] `ArbitraryPropertiesTest` (10 cases)
- [x] `ArbitraryValuesTest` (53)
- [x] `ClassGroupsTest` (58)
- [x] `ColorsClassesTest` (19)
- [x] `ContentUtilitiesTest` (1)
- [x] `NegativeValueTest` (6)
- [x] `PerSideBorderColorsTest` (4)
- [x] `TailwindCssVersionsTest` (174)
- [x] `TwMergeTests` — already ported in Step 7/8 as `TwMergeTest`
- [x] Fix every discrepancy found against the reference — none found: all 325 generated cases passed on the first run (JDK 8 and 17)

## Step 10 — Integration and documentation ✅

- [x] Dependency-injection integration: `TwMerge.getDefault()` (lazily created shared instance, holder idiom) and `TwMergeConfig.createDefault()` (the C# `Default()`). No Spring/CDI adapter: the library stays dependency-free and `docs/configuration.md` shows how to register an instance as a Spring bean
- [x] Docs ported to `docs/` with Java examples: `what-is-it-for.md`, `features.md`, `limitations.md`, `configuration.md`, `api-reference.md` and the index `docs/README.md`. Every code example of features, limitations, configuration and the README is asserted in `DocumentationExamplesTest`, so the docs cannot drift from the behavior
- [x] `CONTRIBUTING.md` and `CODE_OF_CONDUCT.md` adapted from the reference (Maven/JDK instead of .NET SDK, plus the Java-8 and faithful-port rules)
- [x] Javadoc for the whole public API: `javadoc -Xdoclint:all` reports no warning on JDK 8 and 17; `package-info.java` added to the three packages; `maven-javadoc-plugin` attaches `*-javadoc.jar` to `mvn verify`
- [x] `README.md` updated: the "work in progress" note and the "planned"/"coming soon" markers are gone, with a real usage example and links to the docs
- [x] Concurrency: `TwMergeTest.mergeIsThreadSafe` (8 threads, a cache small enough to evict while they run) and `LruCacheTest`
- [ ] Optional, not done: a small benchmark vs. the C# numbers

## Step 11 — Release

- [x] `mvn clean verify` green on JDK 8, 11 and 17 (901 tests and the javadoc jar on each; JDK 11.0.24 and 17.0.12 from `C:\Java`, 8u202 from Program Files)
- [x] Tag `v0.2.0` and push (`pom.xml` version bumped to match; `v1.0.0` was left for later, the API names added beyond the reference may still change)
- [x] JitPack build green for `v0.2.0` (`BUILD SUCCESS`, exit code 0, 1 min 19 s); the log lists the jar, `-sources.jar`, `-javadoc.jar` and the pom
- [x] Verified from a clean consumer project: `v0.2.0` was added by the maintainer to another project and its behavior confirmed there (build tool not recorded). Before that, the pre-release check done locally: the artifact installed into an isolated Maven repository and consumed from a clean Maven project (Java 8 target, run on JDK 8 and 17), and again from JitPack with a fresh local repository (JDK 8, 17 and 18). Gradle was not tested by the assistant (not installed on the development machine)
- [x] Release `0.3.0` (adds the legacy `bg-opacity-*` support, see Decisions): `pom.xml` bumped, 936 tests green on JDK 8, 11 and 17, `main` and tag `v0.3.0` pushed. JitPack build green (`BUILD SUCCESS`, 29 s; jar, sources, javadoc and pom published) and the artifact consumed from a clean Maven project with a fresh local repository on JDK 8 and 17: `bg-red-300 bg-opacity-50` → `bg-red-300/50`, `bg-opacity-50 bg-red-300 bg-blue-500` → `bg-blue-500/50`, `bg-red-300 hover:bg-opacity-50` unchanged, and `setLegacyBgOpacity(false)` gives the reference behavior
- [x] Release `0.4.0` (adds `TwMerge.parse`, see Decisions): `pom.xml` bumped, 1041 tests green on JDK 8, 11 and 17, `main` and tag `v0.4.0` pushed
- [ ] JitPack build of `v0.4.0` confirmed and the artifact consumed from a clean Maven project
- [x] Release `0.5.0` (rewrites the leading `!` and renamed classes, supports the other legacy opacity classes, fixes the class group of a leading `!` with a postfix modifier, see Decisions): `pom.xml` bumped, 1176 tests green on JDK 8, 11 and 17, `main` and tag `v0.5.0` pushed
- [x] JitPack build of `v0.5.0` confirmed (`BUILD SUCCESS`, 1 min 34 s; jar, sources, javadoc and pom published) and the artifact consumed from a clean Maven project (Java 8 target) with a fresh local repository, run on JDK 8 and 17: 24 checks of the merge, `parse` and the options turned off, no failure

---

## Decisions

| Topic | Decision | Reason |
|---|---|---|
| Build tool | Maven | Simplest for JitPack; `mvn` available locally |
| Java baseline | Java 8 (`--release 8` enforced on JDK 9+) | Maximum compatibility with legacy consumer projects; JDK 8 is the default `JAVA_HOME` here |
| Package | `com.github.ddxailab.tailwindmerge` | Mirrors the JitPack groupId |
| Dependencies | None at runtime; JUnit 5 for tests | C# uses `Planetarium.LruCacheNet` and `Microsoft.Extensions.Options`; neither is needed in Java |
| `null` results | `merge` returns `""` instead of `null` | Idiomatic Java; avoids NPEs in consumers (C# returns `null`) |
| Internals visibility | Package-private classes + tests in the same package | Replaces C# `InternalsVisibleTo` |
| Theme scale type | `Map<String, List<Object>>` | C# uses `Dictionary<string, object[]>` |
| Internal types | `ClassNameNode`, `ClassModifiersInfo`, `ClassValidator`, `Constants` (and later `TwMergeContext`, `TwMergeMapFactory`) live package-private in the root package | C# `internal` spans several namespaces; Java package-private cannot span sub-packages. Only public API types go in sub-packages (`model`, `common`) |
| Class group definitions | `Object` varargs: `String`, `Predicate<String>`, theme getter or nested `ClassGroup` | Same heterogeneous model as the C# `object[]`. Lambdas/method refs cannot be passed as `Object`, so validators are exposed as `static final Predicate<String>` constants (Step 2) |
| Collections | `List`/`Map`/`Set` instead of arrays/`Dictionary`/`HashSet`; `ClassGroup.getDefinitions()` is unmodifiable | Idiomatic Java; theme scales are `Map<String, List<Object>>` |
| Cache | In-house thread-safe LRU | Keep the library dependency-free |
| Regex flags | Every `Pattern` uses `UNIX_LINES` + `UNICODE_CHARACTER_CLASS` (+ `CASE_INSENSITIVE`/`UNICODE_CASE` where C# has `IgnoreCase`); matching uses `find()` | Mirrors .NET: only `\n` is a line terminator (`$`, `.`), and `\d`/`\w`/`\b` are Unicode-aware |
| Number parsing | Own parser (regex + `Double.valueOf`) instead of `Double.parseDouble` directly | `parseDouble` accepts `1d`, `1f`, `0x1p3`; .NET `double.TryParse(NumberStyles.Float, Invariant)` does not. `NaN` is not recognized (never accepted by `IS_NUMBER`/`IS_INTEGER` anyway); `Infinity` is a number but not an integer, as in C# |
| Validator naming | `Validators.IS_*` constants (`IsAny` → `IS_ANY`) | Follows the constants-as-`Predicate` decision above |
| Default config layout | `TwMergeConfig` (public) builds the theme and delegates to package-private section helpers; the shared theme getters and scales live in `DefaultConfigScales` as `static final Object[]` / `ThemeGetter` constants, and `DefaultConfigScales.concat(...)` replaces the C# spread `[.. scale]` | They are immutable and stateless, so one shared copy is enough; each section class stays well under the 64 KB method limit. A scale passed next to other arguments would be nested, hence `concat` |
| Config collections | `postfixLookupClassGroups` and `orderSensitiveModifiers` are `Set<String>`; `conflictingClassGroups(Modifiers)` are `Map<String, List<String>>`; maps keep insertion order (`LinkedHashMap`/`LinkedHashSet`) | `HashSet<string>` / `string[]` in C#; ordering mirrors `Dictionary` enumeration |
| Config verification tool | `tools/config-check/` (Bash + Python 3 + a small Java dumper) is kept in the repository; it is not part of the artifact and Maven does not build it. `.gitattributes` forces LF on `*.sh` | The default config has ~450 entries that cannot be compared by eye; the tool dumps both configurations to one normalized format and diffs them, so a future change or a reference update is checked in seconds. Python is only needed by maintainers, never by consumers (the runtime stays dependency-free) |
| `ThemeGetter` type | Dedicated `@FunctionalInterface` (`List<Object> apply(Map<String, List<Object>>)`) instead of `Function` | Class group definitions are `Object`s; the map factory must tell a theme getter from a `Predicate` validator (C# uses `is ThemeGetter`) |
| Context results | `TwMergeContext.getClassGroupId` returns `null` for "no group" (like `ClassNameNode`); `getConflictingClassGroupIds` returns an empty list instead of `null`; `sortModifiers` always returns a new `List` | Internal API; an empty list avoids the null checks and covers the C# spread of a `null` conflicts array (`hasPostfixModifier` with modifier conflicts but no regular conflicts), which would throw there |
| Arbitrary property without colon | `[foo]` resolves to no class group | The C# `arbitraryPropertyClassName[..IndexOf(':')]` throws `ArgumentOutOfRangeException` when there is no `:`; upstream tailwind-merge (JS) yields no group |
| Config extension API | `extend`/`override` are instance methods on `TwMergeConfig` that mutate it and return `this`; `TwMerge` takes the config in its constructor, with no builder or `Consumer` overload | Mirrors the C# `Extend`/`Override` and `IOptions` usage one to one; an overload taking a `Consumer` would make `new TwMerge(null)` ambiguous and adds nothing |
| Shared default instance | `TwMerge.getDefault()` returns one lazily created instance with the default configuration; `TwMergeConfig.createDefault()` mirrors `Default()` | Stands in for the singleton registration of `ServiceCollectionExtensions` without adding a dependency. Customized instances are created by the caller and shared by whatever container it uses |
| Javadoc artifact | `maven-javadoc-plugin` runs in `verify` (and so in the JitPack `install`) and attaches the javadoc jar | IDEs show the API documentation of the dependency |
| Legacy `bg-opacity-*` | Addition to the reference, on by default (`TwMergeConfig.legacyBgOpacity`, `false` gives the reference behavior). Handled in `TwMerge.merge`, not with a class group: `bg-opacity-<number|[arbitrary]|(variable)>` gets the synthetic group `bg-opacity` so it does not conflict with `bg-color`; after the conflicts are resolved its value is appended to the surviving `bg-color` class with the same modifiers (before a trailing `!`) and the `bg-opacity` class is dropped. A color that already has `/value` keeps it; without a matching color the class is kept | The reference (Tailwind CSS v4) has no `bg-opacity-*`, so `bg-opacity-50` was taken for a color called `opacity-50` and removed the real color. Keeping it out of the default class groups leaves the default config identical to the reference (`config-check`) and every reference test unchanged. Only `bg-opacity` was requested in 0.3.0; see *Legacy color opacity* for the others |
| Class name parsing API | Addition to the reference: `TwMerge.parse(String)` returns a `ParsedClass` (`ArbitraryValue` in `common`). It shares the modifier splitting and the class group resolution (`TwMerge.resolve`) with `merge`, whose behavior is unchanged. Invalid input (`null`, blank, several classes) throws `IllegalArgumentException`; absent parts are `""` or an empty `Optional`. A `/` is part of the value when the group declares `IS_FRACTION` or a literal for it. The off-by-one of a leading `!` plus postfix modifier was kept up to 0.4.0 (fixed in 0.5.0, see below) | Other tools can read a class exactly as the library does, without a second parser |
| Postfix position after a leading `!` | Deviation from the reference: `splitModifiers` makes the postfix position relative to the base class name without the leading `!` | The reference counts the `!`, so `!text-lg/7` was a `text-color` and `text-lg/7!` a `font-size`. Both forms must be classified alike |
| Legacy important modifier | Addition to the reference, on by default (`TwMergeConfig.rewriteLegacyImportantModifier`, `false` keeps the class as written): `merge` writes the kept Tailwind classes with a leading `!` in the v4 form (`hover:!p-4` → `hover:p-4!`). Unrecognized and external classes are untouched; `parse` rewrites nothing. The reference tests with `!` run with the option off, so their expected values are unchanged | Updating old syntax to the current one is a feature of the library, as with `bg-opacity-*`. Changes the result of `merge` with the default configuration |
| Legacy color opacity | `text-`, `border-`, `ring-` and `divide-opacity-*` work like `bg-opacity-*` (package-private `LegacyOpacity`), under their own option, `TwMergeConfig.legacyColorOpacity` (on by default). A `border-opacity-*` goes into every surviving border color, whatever its side. `placeholder-opacity-*` is not handled | They were taken for colors and removed the real one. In v3 the border opacity applies to the colors of every side. `placeholder-opacity-*` would need to change the variant as well |
| Renamed classes | Addition to the reference, on by default (`TwMergeConfig.rewriteLegacyClassNames`): `bg-gradient-to-*`, `decoration-slice/clone`, `flex-grow*`, `flex-shrink*`, `overflow-ellipsis` and `order-none` are resolved with their current name and written with it (package-private `LegacyClassNames`, no change to the default config). `parse` reports them as written, with the group of the current name | Some were taken for colors and removed the real one, others were not recognized. Only renames with the same CSS and no newer Tailwind CSS required. Names whose meaning changed (`shadow-sm`, `rounded`, `outline-none`, ...) must never be rewritten. `break-words`, `bg-left-top` and `start-*`/`end-*` are pending: their new names need Tailwind CSS 4.1 or 4.2 |
| Merge cache | `LruCache` is a synchronized access-ordered `LinkedHashMap`; `cacheSize` < 1 disables caching instead of throwing; the key is the arguments joined with a space, as in C# | Dependency-free and simple; a lock per access is negligible next to a merge. A disabled cache is friendlier than an exception |
| Whitespace handling | Blank arguments are detected with Unicode whitespace and the class list is split with `\s+` + `UNICODE_CHARACTER_CLASS`; empty parts are skipped | .NET `IsNullOrWhiteSpace`/`\s` are Unicode-aware; Java's default `\s` is ASCII only |
| Modifier sort order | Natural `String` order (UTF-16) instead of the culture-sensitive `List<string>.Sort()` | The sorted modifiers are only used to build a conflict key, so any deterministic order gives the same merge result; matches upstream JS `sort()` |
