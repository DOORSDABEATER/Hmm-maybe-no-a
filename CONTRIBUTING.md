# Contributing to Axiomobile

Thanks for helping build Axiomobile!

## Workflow
1. Fork the repository or create a feature branch.
2. Keep each pull request focused on one feature or fix.
3. Run the Gradle build before opening a pull request.
4. Include screenshots or a short recording for UI changes.
5. Test desktop behavior and, where possible, Android launcher behavior.

## Architecture rules
- Keep game-independent editor models in `editor`.
- Keep Minecraft client UI and input adapters in `client`.
- Do not put Minecraft client classes in common source files.
- Use logical GUI coordinates and `UiScale` helpers for all screen geometry.
- Keep actions reversible through `EditorOperation` before adding them to history.
- Avoid hard-coded display resolutions and fixed panel positions.

## Compatibility
The initial build target is Minecraft Java 26.2, Fabric Loader 0.20.1+, Java 25.
