# Release readiness audit — 2026-12-06

This document records the source-only review. It is not a build or a claim that the APK has been tested.

## Implemented in source
- Android Java application shell, theme toggle and navigation.
- Per-server profile metadata and isolated private directory structure.
- Mojang Vanilla, Paper/Folia (PaperMC Fill API v3), and Purpur metadata/download paths.
- Modrinth public API search, version/loader matching and SHA-256-gated installation.
- CurseForge official Minecraft catalogue client and UI, API-key encryption using Android Keystore, exact game-version/loader filtering, SHA-1-gated file installation.
- User-selected Bedrock pack archive import with manifest routing and ZIP path/size/entry protections.
- Device ABI detection and best-effort RAM/CPU/thermal telemetry.
- Explicit Java EULA consent gate.
- Basic process manager with graceful console stop attempt (not connected to the UI/service).

## Release blockers — do not label this a working server launcher yet
1. **Java runtime execution:** no runtime is bundled or installed. Android 10+ prevents ordinary execution of an app-private bin/java via exec; an embedded JNI_CreateJavaVM bridge is required. The current ProcessBuilder manager is therefore not a validated Android runtime strategy.
2. **Persistent server lifecycle:** no foreground service, notification, process recovery, live console, or user-facing start/stop controls. No device background-lifecycle tests.
3. **CurseForge credential:** the official API and download CDN require an approved API key. The repository intentionally contains no shared secret. The owner must apply for and configure a valid key; until then CurseForge cannot perform live searches/downloads.
4. **Engine installers:** direct installation exists only for Vanilla, Paper, Folia and Purpur. Fabric, Forge, NeoForge, Quilt, Spigot/BuildTools and PowerNukkitX need their own tested installation/launch recipes.
5. **Bedrock:** official Bedrock Dedicated Server is not enabled for Android; third-party engine and imported pack compatibility is not validated.
6. **Marketplace:** no official public entitlement/library workflow is available in this app. The picker imports readable user-selected archives only; ownership and transfer rights are not verified. No private-storage scanning, decryption or DRM bypass.
7. **Source quality checks:** no automated unit/instrumentation tests are configured. No Gradle build, Java compilation, lint, APK/AAB or on-device test has been run, per owner instruction.

## Static review checklist
Five source-only review passes were performed; this is not equivalent to compiler, lint or runtime verification.

1. Repository inventory: all 40 tracked files, 22 Java sources, manifest and Gradle configuration checked; no tests, wrapper or CI workflow exists.
2. Structural source scan: all 22 Java files were fetched and checked for balanced braces, brackets, parentheses, comments and string/character literals.
3. Security review: HTTPS endpoints, redirect handling, host allowlists, file size caps, publisher checksums, encrypted API-key storage and archive extraction limits reviewed.
4. Integration review: activity registration, navigation actions, API model fields, loader filters, per-server paths and installer call chains reviewed.
5. Lifecycle/release review: runtime execution constraints, process supervision gaps, engine coverage and docs/source consistency reviewed.

- Project tree and manifest/Gradle configuration reviewed.
- Java source structure, imports, Android API level assumptions and method call sites reviewed.
- Network trust boundaries, HTTPS redirects, download size caps, checksums and API-key handling reviewed.
- ZIP extraction paths, extraction limits, per-server paths and deletion behavior reviewed.
- UI-to-service integration and lifecycle gaps reviewed.
- Documentation compared against source status and blockers.

## Required before release
- Obtain/configure CurseForge API key and verify against the official API.
- Implement and validate embedded Android/Bionic Java runtime loading for supported ABI/API levels.
- Implement a foreground service and console input/output lifecycle.
- Complete engine-specific installers or hide unsupported choices from install actions.
- Add unit/instrumentation tests and run at least one full Android build/lint/test cycle after explicit build authorization.
- Test on the target phone and at least one additional arm64 device; verify server start, join, plugin/mod installation, graceful stop, background operation, thermal and memory behavior.

## Build authorization
No build or compile was started. Wait for explicit owner approval before any Gradle task or APK/AAB creation.
