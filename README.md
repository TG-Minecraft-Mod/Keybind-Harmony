# Keybind Harmony

Put several actions on one key. Hold it, scroll to the action you want, then let go to run it.

A client-side Minecraft mod for Fabric, Quilt, Forge and NeoForge, from 1.12.2 to 26.4.1.

## Screenshots

![Scroll to choose](docs/images/gallery-3-scroll.png)
*Scroll to choose — the mouse wheel moves through the list while the hotbar stays put.*

![Share one key](docs/images/gallery-1-share-key.png)
*Share one key — several actions set to G in the normal Key Binds screen.*

![Hold the key](docs/images/gallery-2-hold.png)
*Hold the key — the list of actions opens beside the crosshair.*

![Let go to run it](docs/images/gallery-4-release.png)
*Let go to run it — Toggle Perspective was picked, so the camera moved to third person.*

![Make it yours](docs/images/gallery-5-settings.png)
*Make it yours — size, opacity and colours, with a live preview.*

![Put it anywhere](docs/images/gallery-6-move.png)
*Put it anywhere — drag the list to its new place and scroll to resize it.*

## Install

1. Download the JAR that matches your loader and Minecraft version from [Releases](../../releases).
2. Put that one JAR in your client's `mods` folder.

| Your loader | Minecraft | File name contains |
|---|---|---|
| Fabric or Quilt | 26.1 to 26.4.1 | `fabric-quilt` and `mc26.1-26.4.1` |
| Fabric or Quilt | 1.14 to 1.21.11 | `fabric-quilt` and `mc1.14-1.21.11` |
| NeoForge | 1.20.2 to 26.4.1 | `neoforge` |
| Forge | 1.20.6 to 26.4.1 | `forge` and `mc1.20.6-26.4.1` |
| Forge | 1.17.1 to 1.20.4 | `forge` and `mc1.17.1-1.20.4` |
| Forge | 1.15.2 to 1.16.5 | `forge` and `mc1.15.2-1.16.5` |
| Forge | 1.12.2 | `forge` and `mc1.12.2` |

Fabric API and QSL are not needed. Servers do not need the mod. On Fabric and Quilt, [Mod Menu](https://modrinth.com/mod/modmenu) adds the settings button.

## Use

1. In **Options → Controls → Key Binds**, assign two or more actions to the same key.
2. Hold that key in a world and turn the mouse wheel.
3. Release the key to run the highlighted action.

A quick tap repeats your last pick. Right click, or opening any screen, closes the list without running anything. Keys with one action work as usual.

## Settings

Open them from Mod Menu (Fabric, Quilt) or the **Config** button in the mod list (Forge, NeoForge). Changes apply at once and are saved in `config/keybind_harmony.properties`:

| Setting | Default | What it does |
|---|---|---|
| `enabled` | `true` | Turns the mod on or off |
| `hudPosition` | `auto` | `auto` = beside the crosshair, `custom` = at `hudX`, `hudY` |
| `hudX`, `hudY` | `0.5` | Place on the screen: 0 = left or top edge, 1 = right or bottom edge |
| `scale` | `1.0` | Size of the list, 0.5 to 2 |
| `opacity` | `1.0` | Opacity of the whole list, 0.2 to 1 |
| `backgroundColor` | `0xD8141820` | List background (alpha, red, green, blue) |
| `highlightColor` | `0xFFFFD24A` | Highlighted action |
| `textColor` | `0xFFE6ECF5` | Text |
| `rightClickCancels` | `true` | Right click closes the open list |
| `tapRunsLastPick` | `true` | A quick tap repeats your last pick |
| `invertScroll` | `false` | Reverses the scroll direction |
| `ignoredKeys` | W, A, S, D, Space, Left Shift, Left Ctrl, Tab, Esc | Keys that never open the list, written like `key.keyboard.r` or `key.mouse.middle` |
| `advancedSettings` | `false` | Opens the settings screen on Advanced |

If you edit the file by hand, restart Minecraft afterwards.

## Modpacks

You can include Keybind Harmony in any modpack, public or private, on any site. No need to ask. To ship your own defaults, add `config/keybind_harmony.properties` to the pack.

## For client and mod makers

The MIT License lets you bundle the JAR in your client, for example with Fabric's jar-in-jar. Everything you need is in one class, `dev.guardians.keybindharmony.KeybindHarmonyApi`. Its methods keep their names and meaning between versions. Call them on the game thread once `isReady()` is true.

Show the settings screen from your own menu:

```java
Object screen = KeybindHarmonyApi.createSettingsScreen(parentScreen); // a Screen (GuiScreen on 1.12.2)
```

Draw the list in your own HUD:

```java
// Once: while your HUD element is on, Keybind Harmony draws nothing itself.
KeybindHarmonyApi.setExternalRenderer(() -> myHud.isEnabled());

// Every frame. "true" also shows an example list, for your HUD editor.
KeybindHarmonyApi.render(graphics, x, y, scale, editing);
```

| Method | What it does |
|---|---|
| `width()`, `height()` | Size of the list at scale 1 |
| `isOpen()` | The player is holding a shared key |
| `isEnabled()`, `setEnabled(boolean)` | On or off |
| `scale()`, `setScale(float)` | 0.5 to 2 |
| `opacity()`, `setOpacity(float)` | 0.2 to 1 |
| `setPosition(x, y)`, `resetPosition()` | 0 to 1 across the screen, or back beside the crosshair |

`graphics` is what the game draws with: `GuiGraphicsExtractor` (26.1 and newer), `GuiGraphics` (1.20 to 1.21.11), `PoseStack` (1.16 to 1.19.4) or `null` (1.15.2 and older).

**OneConfig:** nothing to do. On 26.x (Fabric), Keybind Harmony appears in OneConfig's HUD editor by itself.

## Known limits

- The chosen action gets a quick press, not a hold. Keep hold-to-use actions, such as zoom, on their own key.
- Last picks are forgotten when the game closes.
- There is no file for Forge 1.13.2 or 1.14.4.

## Build from source

You need JDK 25 (Eclipse Temurin). It builds the files for older Java versions too. On Windows:

```powershell
.\gw.ps1 jars
```

This writes all seven JARs to `jars/`, then checks each one against every Minecraft release it supports.

| Folder | Contents |
|---|---|
| `core/` | Shared logic, settings screen and API, without any Minecraft code |
| `mc/` | One small adapter for each group of Minecraft versions |
| `loaders/` | Entry points and metadata for each loader, and the OneConfig HUD |
| `stubs/` | Empty stand-ins for optional mods, used only while compiling |
| `tools/` | The build itself: downloads, renaming and checks |

## Help

Found a bug or have an idea? [Open an issue](../../issues/new/choose).

## Credits and license

Made by TG. The shared-key idea was inspired by [Keybinds Galore](https://www.curseforge.com/minecraft/mc-mods/keybinds) by Cael (LGPLv3). Keybind Harmony uses its own scroll list.

Released under the [MIT License](LICENSE).

NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT
