# Minecraft Android Launcher BETA

Android GUI project for managing Minecraft Java Edition servers and Bedrock-compatible server engines.

## Current implementation
- Java Android app shell with light/dark theme switch.
- Home, Servers, Downloads, Add-ons, Resources and Settings sections.
- Persistent server profile metadata, create/delete UI, isolated private folders and explicit per-server EULA consent.
- Modrinth public API search and compatibility-filtered add-on installation.
- CurseForge official Minecraft catalogue client and UI; requires a separately approved CurseForge API key, stored encrypted with Android Keystore.
- User-selected .mcpack/.mcaddon Bedrock pack import with nested archive extraction, manifest routing, ZIP path traversal and size protections.
- Experimental Marketplace file picker for content already exported and accessible to Android.
- Device ABI detection and conservative runtime compatibility hints.
- Best-effort RAM/CPU/thermal telemetry.
- Official Mojang Vanilla, current PaperMC Fill API v3 Paper/Folia and Purpur metadata adapters.
- HTTPS downloads with SHA-1/SHA-256 verification when publishers provide hashes.
- Initial server artifact installation for Vanilla, Paper, Folia and Purpur.
- Experimental Java process manager contract requiring an installed Android/Bionic runtime and verified server JAR.

## Supported direct server artifact installers at this stage
- Vanilla server JAR from official Mojang version metadata.
- Paper and Folia builds from official PaperMC API.
- Purpur builds from official Purpur API.

Spigot/BuildTools, Fabric, Forge, NeoForge, Quilt and Bedrock engines require separate installer workflows and platform checks. They are catalogued but not falsely presented as ready-to-install.

## Official download APIs
- Mojang Java server metadata: `piston-meta.mojang.com` version manifest.
- Paper/Folia: current PaperMC Fill API v3 (`fill.papermc.io`); the retired PaperMC v2 endpoint is not used.
- Purpur: official `api.purpurmc.org` v2 API.

## Important limitations
- Not release-ready; no compatible Android Java runtime is bundled.
- A downloaded server JAR cannot start until a compatible runtime is installed and selected.
- Persistent foreground process supervision, logs and start/stop UI remain to be implemented.
- Android may restrict long-running server processes.
- Official Bedrock Dedicated Server binaries are not assumed to run on Android.
- Marketplace content is not extracted from Minecraft private storage. The importer accepts readable archives explicitly selected through Android's document picker; it cannot verify Marketplace ownership or transfer rights. Encrypted archives are not decrypted and DRM is not bypassed; the user must ensure the file is legally transferable.
- CurseForge official API search/download client and UI are present in source; it requires a separately approved API key and has not yet been device-tested. Microsoft OAuth registration/flow is not implemented.
- Thermal sensor readings vary by device; Android may provide a thermal status rather than degrees Celsius.

## Build status
**No Gradle build, compilation, APK or AAB has been run.** Build only after the project owner explicitly authorizes it.
