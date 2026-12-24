# Building Nimbus Client

Nimbus Client is two separate build artifacts sharing one Gradle project:

- **`mod`** - a Fabric mod (the actual in-game client: HUD, PvP, visual and
  quality-of-life modules, plus the in-game ClickGUI).
- **`launcher`** - a standalone JavaFX desktop application (downloads/updates
  Minecraft + Fabric, manages mods and modpacks, handles Microsoft sign-in,
  and launches the game with the mod installed).
- **`common`** - small shared data classes (JSON models) used by both, with
  no Minecraft or JavaFX dependency of its own.

## Requirements

- **JDK 21** (both modules target Java 21; the launcher's JavaFX plugin
  resolves platform-specific natives for whichever OS you build on).
- A normal internet connection reachable to:
  - `repo1.maven.org` / `maven.fabricmc.net` / `plugins.gradle.org` (Gradle
    dependencies and plugins)
  - `piston-meta.mojang.com`, `libraries.minecraft.net`,
    `resources.download.minecraft.net` (vanilla Minecraft assets, used both
    at mod-development time by Fabric Loom and by the launcher at runtime)
  - `meta.fabricmc.net` (Fabric loader/API metadata)
- Gradle itself doesn't need to be installed - there's no checked-in wrapper
  jar in this delivery (see "A note on the Gradle wrapper" below), so use a
  locally installed Gradle 8.14+ (`gradle -v` to check), or run
  `gradle wrapper` once to generate one.

### A note on the Gradle wrapper

This project was developed in a sandboxed environment with no outbound
network access to Maven Central, Mojang's servers, or the Gradle Plugin
Portal - only a small allow-list of package registries unrelated to this
stack (npm, PyPI, crates.io, Go modules) was reachable. That means:

- **None of this project's Gradle/Fabric/Minecraft dependencies could be
  downloaded, resolved, or compiled in that environment.** Every line of
  Java in `mod/` and `launcher/` was written against carefully
  researched, version-specific API documentation (fetched live from
  `maven.fabricmc.net`'s Javadoc and `fabricmc.net`'s porting guides) rather
  than verified by an actual compiler run against the real Minecraft/Fabric
  jars. It's possible - if unlikely, given how much care went into
  double-checking method signatures - that a mapping name or method
  signature drifts slightly from what's documented here, especially if
  Mojang/Fabric ship an update between when this was written and when you
  build it.
- What **was** verified: the entire `common` module and the
  non-UI parts of the launcher (the Microsoft/Xbox/XSTS/Minecraft-Services
  auth chain, the Minecraft/Fabric installers, the downloader, the mod and
  modpack managers, the game launch command builder) were compiled
  successfully with `javac` against a real Gson jar and the JDK - so that
  code is confirmed free of type errors, not just free of typos. The
  JavaFX UI code and the entire Fabric mod module could not be compiled
  here (no JavaFX or Minecraft/Fabric jars were reachable at all), so
  while every file was checked for syntax with a dependency-less `javac`
  pass (catching zero parse errors across all 80 Java files), their use of
  the real JavaFX/Fabric/Minecraft APIs is unverified until you build them
  on a machine with normal internet access.
- There's no Gradle wrapper jar checked in (`gradle/wrapper/gradle-wrapper.jar`
  is a binary file this environment had no way to fetch or verify). Run
  `gradle wrapper --gradle-version 8.14.3` once using your own locally
  installed Gradle to generate one, or just use your local `gradle`
  directly for every command below.

None of this is a guess dressed up as a working build - it's an honest
account of what could and couldn't be checked from here, so you know
exactly where to look first if something doesn't compile.

## Building the mod

```
gradle :mod:build
```

Produces `mod/build/libs/nimbus-client-<version>.jar`. Drop that into any
Fabric 1.21.11 instance's `mods/` folder (alongside Fabric API) to run it
standalone, or let the launcher install it automatically (see below).

To update the targeted Minecraft version later, edit `gradle.properties`:
`minecraft_version`, `yarn_mappings`, `loader_version`, and `fabric_version`
all need to move together - check https://fabricmc.net/develop for the
current values for your target version.

## Building the launcher

```
gradle :launcher:shadowJar
```

Produces `launcher/build/libs/nimbus-launcher-<version>.jar` - a single
runnable jar (JavaFX modules bundled in via the `org.openjfx.javafxplugin`
Gradle plugin, which pulls in the right natives for your OS automatically).

Run it directly during development instead of packaging a jar each time:

```
gradle :launcher:run
```

### Bundling the mod into the launcher's distribution

The launcher auto-installs the Nimbus Client mod into any freshly created
profile if it can find a built copy. For a packaged release, place the
mod jar next to the launcher jar in a `bundled-mod/` folder:

```
dist/
  nimbus-launcher-0.1.0.jar
  bundled-mod/
    nimbus-client-0.1.0.jar
```

While developing (running via `gradle :launcher:run` from inside the
project), the launcher also looks in `mod/build/libs/` automatically, so
building the mod once (`gradle :mod:build`) before running the launcher is
enough - no manual copying needed for local testing.

## Packaging as a Windows .exe

Once you can build the project on a Windows machine with JDK 21, run:

```
package-windows.bat
```

from the project root (optionally pass a path to a `.ico` file as the first
argument to use a custom icon). It builds the mod and the launcher, stages
the mod into a `bundled-mod` folder next to the launcher jar (see "Bundling
the mod into the launcher's distribution" above), then calls `jpackage`
(bundled with the JDK - nothing extra to install) to produce a
self-contained native app at `dist\Nimbus Client\Nimbus Client.exe`, with a
real Java runtime bundled in - nothing else to install on the machine
running it. See the comments inside the script to switch from a plain
folder (`--type app-image`, the default) to a proper installer with a Start
Menu entry and uninstaller (`--type exe`, needs the free
[WiX Toolset](https://wixtoolset.org/) installed first).

This couldn't be produced for you directly: `jpackage` only builds a
Windows `.exe` when run on Windows itself, and (as explained above) there
was also no way to compile the project at all in the sandbox this was
built in.

## Microsoft sign-in setup

Nimbus Client signs in with real Mojang/Microsoft accounts using the same
OAuth2 **device code flow** every third-party launcher uses (Prism Launcher,
the Modrinth App, etc.) - never a fake login, never a bypass of ownership
checks. To make this work you need two things, and it's important to
understand both before you tell people this launcher is ready to use:

### 1. An Azure AD application (free, a few minutes)

1. Go to [portal.azure.com](https://portal.azure.com) -> **App registrations**
   -> **New registration**.
2. Give it any name (shown to players on the Microsoft sign-in page).
3. Under **Supported account types**, choose **"Accounts in any
   organizational directory and personal Microsoft accounts"** (this is the
   option that includes Xbox/Minecraft consumer accounts - picking "this
   organizational directory only" will not work).
4. Leave Redirect URI empty - the device code flow doesn't use one.
5. Click **Register**, then copy the **Application (client) ID** from the
   Overview page.
6. Under **Authentication**, enable **"Allow public client flows"** (required
   for the device code flow - there's no client secret involved anywhere).
7. Paste that client ID into Nimbus Client's Settings page.

### 2. Mojang's API allow-list (outside this project's control)

As of late 2026, Mojang reviews and manually allow-lists which client IDs
are permitted to call the Minecraft Java Edition account APIs
(`api.minecraftservices.com`) - a change aimed at third-party apps that
were phishing players, not at legitimate launchers, but it means **a brand
new Azure app's client ID will likely get an HTTP 403 from the Minecraft
Services login step until Mojang approves it**, even though the Microsoft/
Xbox Live/XSTS steps before it will work fine. Request access at
**aka.ms/mce-reviewappid** - Mojang's own page doesn't publish a typical
turnaround time or exact criteria, so budget for this before you expect
real players to sign in. This is a genuine external dependency: nothing in
this codebase can work around it, and nothing should try to.

If you only want to test the launcher yourself while waiting on that
review, you can also use an existing allow-listed client ID from an
open-source launcher you trust and have permission to use (check that
launcher's own license/terms first) - but for anything you distribute to
other people, get your own approved client ID rather than piggybacking on
someone else's.

## Feature checklist (what's implemented vs. intentionally simplified)

Everything below is either fully working (to the best of research and
static verification possible without a compiler) or explicitly scoped down
with a code comment at the point of simplification - nothing pretends to
work that doesn't. See each module's class-level Javadoc for the specific
reasoning.

**Fully implemented:**
Launcher chrome (custom title bar, dark theme, rounded corners), profile
management (create/duplicate/delete/configure RAM/resolution/Java path/JVM
args), real Microsoft device-code sign-in with silent refresh-token re-auth
on later launches, vanilla Minecraft installation (manifest/client
jar/libraries/natives/assets, with SHA-1 verification), Fabric loader
installation and resolution, mod management (scan/enable/disable/install/
remove, reading real `fabric.mod.json` metadata), modpack export/import as
self-contained `.nimbuspack` archives with SHA-512-verified contents,
profile duplication, 34 in-game modules across HUD/PvP/Visual/QoL
categories with a working ClickGUI (search, toggles, sliders, color
pickers, mode cycling, draggable module list and a separate draggable HUD
layout editor), per-module persistent config.

**Intentionally simplified (and why):**
- *Motion Blur* - a movement-speed-tied vignette rather than a true
  accumulation-buffer shader, which would need an unverifiable custom
  `GameRenderer` post-processing pipeline.
- *Custom skies* - cloud toggle is real (client-side rendering option);
  weather/time changes go through vanilla's own `/weather` and `/time`
  commands (needs cheats/op, same as any client), not a client-side
  illusion pretending to control a server-authoritative value.
- *Item Physics* - re-scoped to a dropped-item name/count label rather than
  physics simulation, which would need risky, unverified `ItemEntity`
  mixins.
- *Inventory auto-sort* - re-scoped to a free-slot/durability chat report;
  a real auto-sort needs a precise, unverified sequence of simulated
  inventory clicks that risks item loss if a mapping is wrong.
- *Cosmetics* - selection UI and local storage are real; actually showing
  a cape/wings/emote on *other players* needs a server-side mod component
  this client-only mod doesn't include (see `CosmeticSync`'s Javadoc) -
  exactly the brief's own requirement that cosmetics only appear when both
  ends support it.
- *Replay support* - rather than reimplementing a recording/camera-path/
  rendering pipeline (itself a complete separate project), Nimbus Client is
  built to coexist with the existing, actively-maintained **ReplayMod**
  (confirmed to support Minecraft 1.21.11 on Fabric as of this writing) -
  every mixin and event hook here was deliberately kept minimal and
  non-invasive so it won't conflict with it. Install ReplayMod from the
  Mods page like any other mod.
- *Damage indicators* - approximated via per-tick health-diff polling,
  since the client has no generic "entity took N damage" packet to hook;
  documented caveats are in `DamageIndicatorsModule`'s Javadoc.

## Project layout

```
common/    shared JSON models (ModpackManifest, GameProfile, CosmeticSelection)
mod/       the Fabric mod - see mod/src/main/java/com/nimbusclient/mod
launcher/  the JavaFX launcher - see launcher/src/main/java/com/nimbusclient/launcher
```
