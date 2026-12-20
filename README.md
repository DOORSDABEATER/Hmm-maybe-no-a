# Axiomobile

A cross-platform, touch-first Minecraft Java world-editing toolkit for desktop and Android Java launchers. The interface is an original design and does not contain Axiom source code.

## Target
- Minecraft Java 26.2
- Fabric Loader 0.20.1+
- Fabric API 0.161.1+26.2
- Java 25
- Desktop and Android Java launchers (Android runtime/input compatibility still requires device testing)

## Multiplayer model

Axiomobile edits the **server's world**, not a client-side copy.

1. Install the same Axiomobile Fabric mod JAR on the client and on the Fabric server.
2. Restart the server after installing the mod.
3. Give editing access only to trusted server operators (permission level 2).
4. Join with a matching 26.2 client and open the editor with `/axiomobile`.
5. Editor actions send `/axm` requests through Minecraft's authenticated command connection. The server validates and executes each request against its authoritative world.
6. Each player has an independent selection, clipboard and undo/redo history. Different operators can work in the same world without sharing those private editor states.

The integrated single-player server also runs the same authoritative command handlers. A server without the mod installed will not understand `/axm` requests.

## Implemented server commands

All commands below require operator permission level 2:

| Command | Purpose |
|---|---|
| `/axm pos1`, `/axm pos2` | Set the two selection corners at the player's current block position |
| `/axm copy`, `/axm cut`, `/axm paste` | Clipboard operations |
| `/axm move <x> <y> <z>` | Move the selected region by an offset |
| `/axm rotate` | Rotate the selected region 90 degrees |
| `/axm set <block_id>` | Fill the selected region with a block |
| `/axm replace <from_id> <to_id>` | Replace one block type in the selected region |
| `/axm undo`, `/axm redo` | Undo/redo this player's edits |
| `/axm measure` | Report selection dimensions, volume, and min/max coordinates |
| `/axm brushcube <radius> <block> <x> <y> <z>` | Apply an undoable cube brush at the target position |\n| `/axm mask clear`, `/axm mask point <x> <z>`, `/axm mask finish <minY> <maxY>` | Build and commit a bounded polygon lasso selection |

Selections and operations are bounded to protect server performance. The current per-operation limit is 32,768 blocks. Undo/redo history is in-memory and per-player; it is not persistent across server restarts. The sphere brush uses `/axm brush paint <radius> <block> <x> <y> <z>`; the editor's Brush/ Paint tools can switch between sphere and cube shapes.

## Client editor features

- J key or `/axiomobile` opens the touch-first editor.
- Box selection supports two consecutive world taps on touchscreens; the panel also exposes explicit corner actions.\n- Lasso selection captures successive world taps as polygon vertices, rasterizes the X/Z footprint across the tapped Y range, previews exact selected-block boundaries, and supports mask-aware Fill and Replace.
- A 3D cuboid boundary and distinct Corner A / Corner B markers are rendered in the world.
- The inspector shows corner coordinates and selection dimensions; Select exposes info and measurement actions.
- Brush and Paint expose radius, material, and sphere/cube shape controls. Cube brush edits are undoable and bounded.
- Undo/redo controls always target the server's per-player history.

## Schematic formats

The importer currently parses Sponge `.schem`, classic `.schematic`, and Litematica `.litematic` into a normalized block-data model. Parsing is not the same as placement: full UI-driven import, block-state resolution, placement, and round-trip export are still in development. The classic legacy format uses a limited ID mapping.

## Build
Use JDK 25 and Gradle 9.8.2:
```sh
gradle --no-daemon clean build
```
The mod JAR is produced in `build/libs/`.

## Development status

Version 0.5.2 is an active development milestone, **not a finished Axiom replacement**. The 3D selection outline, touch-first two-tap box selection, selection measurement, sphere/cube brush painting, terrain editing, transforms, clipboard operations, and per-player server undo/redo are implemented. Schematic placement/export, full freehand drag selection, magic-wand selection, advanced block-state and block-entity preservation, robust crash recovery, and real-device desktop/Android runtime testing remain outstanding.

Please work in feature branches and open pull requests. Keep client UI/input separate from common/server editing behavior.
