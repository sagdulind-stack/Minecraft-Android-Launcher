# Minecraft Android Launcher BETA

Universal Android GUI for managing Minecraft Java Edition and Bedrock-compatible server engines.

## Status
Initial Android source scaffold. **No Gradle build, compilation, APK or AAB has been run.**

## Product
- App name: Minecraft Android Launcher
- Beta label: Minecraft Android Launcher BETA
- Java-based Android application
- Light and dark themes
- Server profiles isolated by directory
- Java Edition and Bedrock-compatible engine catalog
- Runtime/ABI-aware installation planning
- Plugin, mod and add-on management
- Resource monitoring and safe launch admission

## Planned Java engines
Vanilla, Spigot/Bukkit, Paper, Purpur, Folia, Fabric, Forge, NeoForge and Quilt.

## Bedrock-compatible engines
Official Bedrock Dedicated Server only where the platform and architecture are supported; third-party compatible engines such as PowerNukkitX. Java plugins/mods are not interchangeable with Bedrock add-ons.

## Security and source policy
- Prefer official project APIs and release endpoints.
- Verify checksums/signatures where publishers provide them.
- Detect Android ABI at runtime and select only compatible runtimes.
- Never assume every Minecraft version supports every ABI or Android device.
- Microsoft sign-in must use an official authorized OAuth flow; never collect Microsoft passwords.
- Marketplace ownership does not bypass DRM, encryption, app sandboxing or content-license restrictions.
- Use Android's Storage Access Framework for user-selected files.
- Resource limits should prevent unsafe new launches, not unexpectedly terminate already-running servers.

## Development rule
Do not run builds or compile until the project owner explicitly authorizes it.
