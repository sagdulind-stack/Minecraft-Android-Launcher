# Development status

## Implemented in source
- Android Java project configuration, app manifest and launcher icon resources.
- Modern navigation shell with light/dark theme switch.
- Persistent server profile metadata and create/delete UI.
- Per-server explicit Minecraft Java EULA consent dialog and launch-time consent gate.
- Isolated server directory layout: world, plugins, mods, resource_packs, behavior_packs, datapacks, config, logs, runtime and downloads.
- Server-specific add-on import action using Android Storage Access Framework; imports .mcpack and nested .mcaddon archives.
- ZIP extraction protections: canonical path validation, entry limit, expanded-size limit and manifest requirement.
- Runtime ABI detection and conservative Java compatibility hints.
- Modrinth public API search UI, version compatibility filtering and SHA-256 verified file installation for supported project types.
- CurseForge official Minecraft search/files API UI, encrypted Android Keystore API-key storage, exact game-version filtering and SHA-1 verified download flow. Requires the owner to obtain an approved CurseForge API key; API/CDN access is not usable until configured.
- Official Mojang Vanilla metadata, PaperMC Paper/Folia and Purpur artifact adapters.
- Initial core installation action for Vanilla, Paper, Folia and Purpur.
- HTTPS download with optional publisher SHA-1/SHA-256 verification and temporary-file finalization.
- Best-effort RAM, CPU busy percentage and Android thermal-status telemetry.
- Server process manager contract that refuses to start without an executable compatible runtime and installed server JAR.
- Marketplace file-import experiment is exposed through Android's system picker. The app cannot verify ownership or transfer rights; it does not decrypt protected content or bypass DRM, and the user remains responsible for ensuring the selected archive is transferable.

## Not complete / blocked
- No audited Android/Bionic Java runtime package is selected, licensed, bundled or installed.
- Server process manager is not connected to a persistent foreground service, log console or start/stop UI.
- Vanilla/Paper/Purpur installation has not been tested on Android hardware.
- Fabric, Forge, NeoForge, Quilt and Spigot need their own installer workflows.
- Official Bedrock Dedicated Server Android compatibility is not established; third-party engines need compatibility tests.
- CurseForge official API client/UI is present in source, but requires a separately approved API key and device/API verification before it can be considered production-ready.
- Microsoft OAuth requires a registered application/client configuration and approved scopes.
- Marketplace entitlement/library access cannot be promised; no undocumented API or DRM bypass is used.
- Resource-pack/behavior-pack import has no in-app preview or manifest compatibility UI.
- Full production UI polish, accessibility, localization, database migration and automated tests remain.

## Build constraint
No Gradle build, compilation, APK/AAB or release has been run. Wait for explicit owner authorization.
