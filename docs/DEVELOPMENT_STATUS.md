# Development status

## Implemented in source
- Android Java project configuration and launcher resources.
- Modern navigation shell with light/dark theme switch.
- Persistent server profile metadata.
- Create/delete server profile UI.
- Isolated server directory layout: world, plugins, mods, resource_packs, behavior_packs, config, logs, runtime and downloads.
- Runtime ABI detection and conservative Java compatibility hints.
- Modrinth public search and project-version metadata client.
- Official Mojang vanilla, PaperMC Paper/Folia and Purpur artifact metadata adapters.
- HTTPS download with optional publisher SHA-1/SHA-256 verification and temporary-file finalization.
- Initial server artifact installation coordinator for Vanilla, Paper, Folia and Purpur.
- SAF add-on import with ZIP path traversal protection, manifest check, entry limit and 512 MiB expanded-size limit.
- Best-effort RAM, CPU busy percentage and Android thermal-status telemetry.
- Server process manager contract that refuses to start without an executable compatible runtime and installed JAR.
- Marketplace import policy explicitly rejects inaccessible, encrypted/DRM-protected or non-transferable content.

## Not complete / blocked
- No audited Android/Bionic Java runtime package is selected, licensed, bundled or installed yet.
- Server process manager is not connected to a persistent foreground service, log console or stop/start UI.
- Paper/Purpur/Vanilla installers need device testing and stronger artifact metadata validation.
- Fabric, Forge, NeoForge, Quilt and Spigot require their own installer workflows.
- Official Bedrock Dedicated Server Android compatibility is not established; PowerNukkitX and other third-party engines require compatibility tests.
- Modrinth search UI, compatibility selection and one-tap install are not connected.
- SourceForge discovery/verification integration is not implemented.
- Microsoft OAuth requires a registered application/client configuration and approved scopes.
- Marketplace entitlement/library access cannot be promised; no undocumented API or DRM bypass is used.
- Full production UI polish, accessibility, localization, database migration and automated tests remain.

## Build constraint
No Gradle build, compilation, APK/AAB or release has been run. Wait for explicit owner authorization.
