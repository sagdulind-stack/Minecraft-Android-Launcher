# Minecraft Android Launcher BETA

Android GUI project for managing Minecraft Java Edition servers and Bedrock-compatible server engines.

## Current implementation
- Java Android app shell with light/dark theme switch.
- Main sections: Home, Servers, Downloads, Add-ons, Resources, Settings.
- Persistent server profile metadata in app-private SharedPreferences.
- Per-server private folders for worlds, plugins, mods, packs, config, logs and downloads.
- Server profile creation and deletion UI.
- User-selected Bedrock pack archive import with path traversal and expanded-size limits.
- Device ABI detection and runtime compatibility hints.
- Device RAM/CPU/thermal telemetry (best effort).
- Modrinth public API search/version metadata client.
- Official Mojang Vanilla metadata, PaperMC Paper/Folia and Purpur artifact metadata adapters.
- HTTPS downloader with SHA-1/SHA-256 verification when publisher hashes are available.
- Experimental Java process manager contract; it requires a compatible Android/Bionic runtime and verified server JAR.

## Supported direct server artifact installers at this stage
- Vanilla server JAR from official Mojang version metadata.
- Paper and Folia builds from official PaperMC API.
- Purpur builds from official Purpur API.

Other catalogued engines (Spigot/BuildTools, Fabric, Forge, NeoForge, Quilt and Bedrock engines) need engine-specific installers or platform compatibility work before installation is enabled. The app intentionally does not download an arbitrary JAR for those entries.

## Important limitations
- This is not yet a release-ready launcher. A compatible Android Java runtime distribution is not bundled.
- A downloaded server JAR cannot start until a compatible runtime is installed and selected.
- Android may restrict long-running server processes; process supervision/foreground service and device-specific testing remain.
- Official Bedrock Dedicated Server binaries are not assumed to run on Android. Third-party Bedrock-compatible engines must be checked individually.
- Marketplace content is not extracted from Minecraft private storage. Only user-selected, readable and legally transferable archives may be imported. DRM/encryption is not bypassed.
- SourceForge catalog integration, Microsoft OAuth registration/flow and Marketplace entitlement APIs are not implemented.
- Thermal sensor readings vary by device; Android may provide only a thermal status rather than degrees Celsius.

## Build status
**No Gradle build, compilation, APK or AAB has been run.** Build only after the project owner explicitly authorizes it.
