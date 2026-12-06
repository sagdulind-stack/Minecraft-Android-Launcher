# Engine and runtime compatibility plan

| Engine | Edition | Current state | Notes |
|---|---|---|---|
| Vanilla | Java | Official metadata + server JAR download | Runtime still required |
| Paper | Java | Official metadata + build download | Runtime still required |
| Folia | Java | Official metadata + build download | Runtime still required |
| Purpur | Java | Official metadata + build download | Runtime still required |
| Spigot/Bukkit | Java | Catalog only | BuildTools workflow required; no arbitrary mirrors |
| Fabric | Java | Catalog only | Installer and loader-specific server launch profile required |
| Forge | Java | Catalog only | Installer workflow required |
| NeoForge | Java | Catalog only | Installer workflow required |
| Quilt | Java | Catalog only | Installer workflow required |
| Bedrock Dedicated Server | Bedrock | Not enabled | Official binaries are platform-specific; Android compatibility must be established |
| PowerNukkitX | Bedrock-compatible | Catalog only | Java runtime and device-specific validation required |

## Runtime policy
- ABI is detected from Android at app startup.
- A runtime must be Android/Bionic-compatible, not merely a desktop Linux or Windows JRE.
- Java major version is selected from the chosen Minecraft/loader requirements.
- No runtime archive is bundled until its publisher, license, checksum/signature and supported ABI are verified.
- Newer game/runtime combinations may not support 32-bit Android.

## Process lifecycle
- The current process manager is a low-level execution contract, not a production service.
- A production launcher needs a foreground service, persistent notification, process output capture, graceful stop command, crash recovery and Android-version-specific background execution tests.
- Do not claim server uptime after the app process is killed until those components exist.

## EULA
The launcher does not silently accept the Minecraft Java server EULA. Each server profile requires an explicit user confirmation before process launch; the consent is stored in that profile's eula.txt.
\n## Add-on catalogue availability\n- Modrinth: public API integration is implemented in source.\n- CurseForge: official API integration is implemented in source, but it requires a separately approved API key. CurseForge requires the `x-api-key` header for API access; the public APK must not contain a shared private key. Search and download availability cannot be claimed until a valid approved key is configured.\n