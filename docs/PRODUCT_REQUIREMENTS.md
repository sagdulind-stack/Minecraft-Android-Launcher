# Consolidated product requirements

## Identity
- App: Minecraft Android Launcher
- Beta label: Minecraft Android Launcher BETA
- GitHub repository: Minecraft-Android-Launcher
- Android app written in Java
- Intended for a public beta announcement on the owner's YouTube channel

## UI
- Modern, minimal Android interface
- Full light theme and full dark theme
- Theme switch
- Main navigation: Главная, Серверы, Загрузки, Дополнения, Ресурсы, Настройки
- Dedicated pages for server profiles, downloads, add-ons and device resources

## Server management
- Android GUI, not Termux/CLI
- Java Edition and Bedrock-compatible engine support
- Separate directory and data for every server
- User chooses Minecraft version and engine
- Download from official/trusted sources only
- Java engines: Vanilla, Spigot/Bukkit, Paper, Purpur, Folia, Fabric, Forge, NeoForge, Quilt
- Bedrock-compatible engines: official Bedrock Dedicated Server where platform support permits, and compatible third-party engines such as PowerNukkitX
- Never imply Java plugins/mods work on Bedrock

## Runtime and architecture
- Detect ABI at every app start: arm64-v8a, armeabi-v7a, x86_64, x86
- Select a compatible Android/Bionic Java runtime
- Match Java runtime to Minecraft version requirements
- Some new game/runtime combinations may not support 32-bit devices
- Verify source, license and checksums where available

## Add-ons
- Modrinth public API without user API key where possible
- CurseForge official Minecraft catalogue API (game ID 432); approved API key is required and must be supplied by the app owner/user, stored encrypted with Android Keystore. Do not embed a shared secret in the public APK.
- CurseForge search through its official API or another explicitly permitted official access method; verify Minecraft game, edition, version, loader and file compatibility
- Per-server plugins/mods/add-ons folders
- Import user-selected .mcaddon/.mcpack using Android Storage Access Framework

## Marketplace experiment
- Official Microsoft OAuth only; never request or store Microsoft password
- Check ownership only through supported authorized interfaces
- Attempt the proposed official-Minecraft download → accessible file detection → permitted copy into server folder → remove temporary copy after successful verification
- This is experimental: Android scoped storage may block access; Marketplace content may be encrypted/DRM-protected or licensed only for Minecraft/Realms
- Never bypass DRM, encryption or Android sandbox restrictions
- If inaccessible, explain the limitation and provide supported file import

## Performance
- Monitor RAM, CPU and temperature where Android exposes them
- Recommend player count and concurrent server count based on measured resources and device tests
- Prevent unsafe additional launches
- Do not automatically stop existing servers just because recommended capacity is reached

## Development constraint
Do not run Gradle, compile, build APK/AAB or create a release until the owner explicitly authorizes it.


## Engineering notes added during implementation
- Initial server profile metadata is persisted locally; each profile has isolated app-private directories.
- Direct artifact installation currently exists only for Vanilla, Paper, Folia and Purpur metadata endpoints.
- Download verification uses SHA-1 for Mojang artifacts and SHA-256 where PaperMC publishes it. If the publisher does not publish a checksum, the UI must disclose that limitation.
- Add-on archive import extracts into the selected server's resource_packs or behavior_packs directory and rejects unsafe archive paths, missing manifest.json, excessive entries and excessive expanded size.
- Runtime and server execution are intentionally gated: no server process starts until a compatible Android/Bionic Java executable and a verified server JAR are supplied.
- Microsoft Marketplace content must remain within official app permissions and license terms. No private-directory scraping, decryption or DRM bypass.
