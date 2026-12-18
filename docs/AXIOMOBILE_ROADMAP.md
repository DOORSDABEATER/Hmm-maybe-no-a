# Axiomobile: mobile-first world editor roadmap

Target: Minecraft Java 26.2, Fabric, Java 25. The project is a personal building tool. Desktop mouse/keyboard and Android touch are first-class input modes.

This document records a feature inventory observed in the user's supplied Axiom 6.2.1 JAR and defines an independent implementation plan. It is not copied Axiom source code.

## Architectural decision

Do not port the desktop UI by merely shrinking it. Keep editor state and world operations platform-neutral, then provide separate input adapters:
- Desktop adapter: mouse, keyboard, scroll wheel, hover, drag, modifier keys.
- Touch adapter: tap, long-press, one-finger drag, two-finger pan/zoom, pinch, touch-sized controls, on-screen transform handles.
- Shared editor model: active tool, selection, brush settings, clipboard, history, preview, operation queue.
- Client renderer: world overlays, selection outlines, gizmos, brush preview, panel layout.
- Server authority: permission checks, region limits, operation validation, undo data, and world mutations.

Use Minecraft/Fabric rendering and input APIs that are available on Android Java launchers. Avoid a native UI dependency that requires a Linux x86-64 binary. The supplied Axiom JAR contains a custom ImGui JNI library for Linux x86-64, a universal macOS library, and Windows x86-64; it does not contain a matching Linux ARM64 ImGui JNI library. It does include ARM64 libraries for other dependencies, which does not solve the ImGui renderer/input dependency.

## Feature inventory to work toward

### Editor shell and windows
- Main menu and tool palette
- Tool options and target information
- Current block and inventory views
- Palette and clipboard/blueprint browser
- History and world properties
- Brush studio and keybind settings
- Placement controls, rotate placement, and blueprint creation
- Text annotations and image references
- Docking, resizing, floating windows, persistent layout

### Selection and region operations
- Box, freehand, lasso, and magic selection
- Expand, shrink, smooth, distort, and mask selection
- Selection transforms, duplicate, move, rotate, mirror, stack, extrude, erase, and smear
- Preview before commit and reliable undo/redo

### Brush and terrain tools
- Painter, noise painter, gradient painter, biome painter
- Sculpt draw, elevation, blend, roughen, rock, fluid simulation
- Path, ruler, annotation, and scriptable brush workflows
- Radius, falloff, masks, noise, spacing, and block palettes

### Bulk operations and blueprints
- Fill, replace, quick fill/replace, palette replace
- Analyze blocks, autoshade, noise fill, biome set
- Blueprint browser, create, place, rotate, export, import
- Sponge .schem, legacy .schematic, and Litematica .litematic import/export support with block states and supported block-entity data

## Android interaction rules

- Never require hover to discover a control.
- Every drag action must have a touch alternative and a cancel gesture.
- Transform gizmos must have large hit targets and screen-space handles.
- Provide a two-finger camera gesture that does not accidentally edit blocks.
- Keep tool options in a collapsible bottom/side sheet on narrow screens.
- Preserve a compact floating-window workspace on desktop.
- Use adaptive layouts based on actual screen dimensions, not device model names.
- Support mouse/keyboard when an Android launcher supplies them.

## Multiplayer rules

- Client previews are provisional; server validates and commits.
- Per-player selection, clipboard, active tool, and undo/redo.
- Server checks permissions, loaded chunks, world height, region protection, and per-operation size limits.
- Batch operations and progress/cancel support for large edits.
- Do not silently run commands as OP; use a dedicated, permission-checked protocol for editor actions.
- Keep the single-player integrated server on the same authoritative path.

## Current priority (user-directed)

Do not spend the next development cycle on multiplayer collaboration or blueprint/schematic import/export. Keep the existing single-player/server-authoritative command path working, but prioritize the actual building tools and Android interaction.

1. Make selection usable: crosshair targeting, selection outline/markers, box selection, freehand/lasso/magic selection, expand/shrink and selection masks.
2. Make transforms reliable: move, rotate, resize, mirror, duplicate, stack, extrude, erase and smear, with previews and correct undo/redo.
3. Complete the brush engine: radius, falloff, masks, spacing, palette, paint, noise/gradient paint and eyedropper.
4. Complete terrain editing: sculpt, raise/lower, smooth, blend, roughen, flatten and terrain preview.
5. Add utility tools: fill/replace, biome painting, path, ruler, annotations, block analysis, world properties and settings.
6. Polish the Axiom-inspired desktop workspace and touch-first Android layout, then test on the user's actual launcher.
7. Return to blueprints/schematics and expanded multiplayer collaboration only after core editing feels solid.

## Implemented foundations

- Reversible block snapshots and bounded undo/redo.
- Cuboid copy/cut/paste, fill/replace, move and 90-degree rotation.
- Duplicate and X/Z mirror operations.
- Atomic multi-copy stack operation with a single undo record and destination-overflow checks.
- Expand and shrink selection bounds; clear and inspect selection.
- Spherical block paint/replace brushes.
- Single-step terrain raise/lower and conservative six-neighbour smoothing.
- Client action panel can mark selection corners from the targeted block and invoke several server-side tools.

These are foundations, not a claim that every palette tool is finished. Selection visualization, live drag previews, advanced brush falloff/masks, and true terrain sculpting remain outstanding.

A feature is not complete until it is wired to the editor model, usable from both touch and desktop input, validated on the server, and tested in-game. A successful CI compile alone is not an in-game verification.
