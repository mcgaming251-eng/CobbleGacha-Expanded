# CobbleGacha Expanded 3.0 - NeoForge

Version: 3.0. Baseline: Fabric Alpha59.
Target: Minecraft 1.21.1, Java 21, NeoForge 21.1.265, Cobblemon NeoForge 1.8.0, Kotlin for Forge 5.10.0.

## Install for testing

Use a separate NeoForge test instance and a new world or backup copy. Put the test JAR in both client and server mods folders for multiplayer, alongside the NeoForge build of Cobblemon and Kotlin for Forge. Remove the Fabric CobbleGacha JAR from this test instance. Connector, Fabric API and Forgified Fabric API are not required by this port. Press G to open the menu. OP level 2 unlocks the editor and administrative actions.

Existing item IDs, wallet fields and consolidated config paths are retained. Cross-loader world migration has not been validated: do not use your only copy of an existing world. Mod settings live under config/cobblegacha; player/world data remains with the world.

## Included systems

Native registration and networking now connect the Alpha59 systems: all four wish types, 160 Wishstone conversion, shops, Potential Prism, pity sharing, history, rankings/admin banks, quests and rewards, schedules, chest loot and simulation, uploaded backgrounds, banner editors, legacy/new menus, cosmic and five-card pack animations. Existing models, textures, fonts, music, sound effects and bundled defaults are retained. Optional RCT hooks compile against native NeoForge dependencies but have not been tested with RCT installed.

The native boundary uses NeoForge deferred registries, event buses, payload handlers, item renderer hooks and a global loot modifier. No historical CobbleGacha JAR, Fabric runtime or game API stub is used to build or run it.

## Verified and still to test

The complete source builds; nine regression tests pass. A dedicated server starts with real Cobblemon. A separate native client connected and displayed the modern gacha menu, animated Pokemon previews, admin permission gating and the quest board. A cosmic single pull delivered its item, displayed its item texture, spent one wish and updated pity/Wishlight. A pack pull spent five wishes, granted five rewards including a Pokemon and displayed the stacked card flip reveal. Automated real-server chest simulations verify that draft rewards apply once across nested Cobblemon tables and do not alter the player inventory.

Release 3.0 uses the tested native port with updated release branding. Exhaustive editor transactions, every quest objective, optional integrations, uploaded-image transfer, singleplayer, cross-loader migration and the full GUI-scale/resolution matrix are not covered by the recorded development checks. See PORTING-STATUS.md and validation/native-test-1.json for exact evidence and limitations.

## Build and continue development

Install JDK 21. On Windows, open PowerShell in this repository and run:

```powershell
powershell -ExecutionPolicy Bypass -File tools/Get-BuildDependencies.ps1
.\gradlew.bat build
```

The dependency helper downloads the exact official Modrinth files and verifies their SHA-256 hashes against `migration/dependencies.json`. Third-party dependency JARs are not stored in this repository. RCT is a compile-only integration dependency; it is not required to play the mod. Gradle downloads the remaining NeoForge/Kotlin dependencies. The result is in `build/libs`.

On other operating systems, download these three files into `vendor/` with the local filenames below (or run the helper with PowerShell 7), then run `chmod +x gradlew` and `./gradlew build`:

| Local filename | Official download |
| --- | --- |
| `cobblemon-neoforge-1.8.0.jar` | [Cobblemon NeoForge 1.8.0](https://cdn.modrinth.com/data/MdwFAVRL/versions/2oL01rSF/Cobblemon-neoforge-1.8.0%2B1.21.1.jar) |
| `rctapi-neoforge-1.21.1-0.15.2-beta.jar` | [RCT API 0.15.2](https://cdn.modrinth.com/data/CBfM2yw7/versions/zpphgptV/rctapi-neoforge-1.21.1-0.15.2-beta.jar) |
| `rctmod-neoforge-1.21.1-0.18.1-beta.jar` | [RCT Mod 0.18.1](https://cdn.modrinth.com/data/lRwTUnD7/versions/qyxrdzND/rctmod-neoforge-1.21.1-0.18.1-beta.jar) |

Only src/main/java and src/main/resources are production inputs. src/test contains regression checks. The migration directory records provenance and dependency hashes; it is excluded from the build. No baseline binary, remapper or decompiler is needed for ordinary builds.

For isolated development use `gradlew.bat runServer` (`run/`) and `gradlew.bat runClient` (`run-client/`). Configure the development server to bind to 127.0.0.1 and use a separate port before launching it. Never point development runs at an installed instance or original worlds. Stop all test processes when finished.

## Source version

This tree is the source for **release 3.0**, tagged `3.0`. Gameplay source and assets are unchanged from the tested native port; the build version and mod display metadata now use the release branding. See `SOURCE-MANIFEST.json` for per-file hashes. The historical `validation/native-test-1.json` records the original test build's name, checksum and checks; its checksum does not describe a rebuilt 3.0 JAR. The original test-source tag remains available. This is the native NeoForge source, not the source of earlier Fabric releases.

MPL-2.0 and retained asset license/credit files apply. Original item namespace: cobbleserverutils.
