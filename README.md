# Axiomobile

A cross-platform, touch-first Minecraft Java world-editing toolkit inspired by the broad workflow of desktop creative editors. This is an original implementation; it does not contain Axiom source code.

## Target
- Minecraft Java 26.2
- Fabric Loader 0.20.1+
- Fabric API 0.161.1+26.2
- Java 25
- Desktop and Android Java launchers, subject to launcher compatibility testing

## Current milestone: 0.1.0 foundation
- Fabric 26.2 project and split client/common source sets
- Responsive logical-pixel layout helpers
- Initial editor screen shell with tool tiles, selection state and scrolling
- `/axiomobile` client command to open the editor shell
- GitHub Actions build + artifact publishing

## Build
Use JDK 25 and Gradle 9.8.2:
```sh
gradle build
```
The mod jar is produced in `build/libs/`.

## Collaboration
Please work in feature branches and open pull requests. Keep UI geometry in `client/ui`, editor behavior in separate packages, and game-world operations behind small interfaces so mobile and desktop input remain independent.

## Roadmap
1. Input abstraction and editor open/close controls
2. Selection engine (box, polygon, freehand)
3. Transform engine (move, rotate, resize)
4. Clipboard and duplication
5. Block palettes and replace/paint operations
6. Terrain tools
7. Schematic save/load
8. Undo/redo command history
9. Touch gesture and desktop pointer adapters
10. Device testing, performance profiling and accessibility passes

## Important
The 0.1.0 editor is a foundation preview, not a completed world editor. World-editing operations and Android device validation are still in development.
