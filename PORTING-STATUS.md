# CobbleGacha Expanded 3.0 - native NeoForge port

Release name: 3.0. This release retains the gameplay code tested below and updates build/display metadata. The historical test report and its artifact checksum remain unchanged as evidence of that original build.

Date: 2026-11-04. Version: 2.1.0-alpha.60-neoforge-test.1.
Baseline: Fabric 2.1.0-alpha.59, SHA256 6a113e9de0dd0c79ca50a7bcd274835f0989cf60c9982036bdd45335a69188b2.
Target: Minecraft 1.21.1 / NeoForge 21.1.265 / Cobblemon NeoForge 1.8.0 / Kotlin for Forge 5.10.0 / Java 21.

## Completed since checkpoint 1

- Promoted all recovered/ported gameplay, menus, editor, economy, quest, rankings, background and animation source families into src/main/java and compiled the full mod against real native dependencies.
- Replaced Fabric event, loader, packet, key, HUD, item color and tooltip boundaries with native bridges. Existing packet codecs/permission checks remain in the full native channel.
- Native deferred item, sound, creative tab and recipe registration. Native animated Wish renderer and 34 model parts. Wish item lookup now uses deferred registry values directly, avoiding the client color-registration startup null.
- Native global loot modifier for additive configured and legacy loot. Catalog discovery reads the loaded server loot registry and chest parameter sets. Successful reload refreshes both active config and catalog.
- Preview suppresses our global modifier while it fills a temporary container. Draft rules are appended to the root query only. Cobblemon's nested chest references previously received a second draft reward; that discrepancy was reproduced and fixed.
- Corrected the PokeSnack mixin player descriptor to Mojang names and marked optional RCT mixin targets pseudo. RCT native dependencies are compile-only and not bundled.
- Preserved Alpha59's all-four-wish wallets, atomic receipts, 160 conversion, ranking revision protections, admin permissions, schedules, editor functions, asset limits and separate legacy/modern framing. Porting tools record which prior source methods were bytecode-identical; historical runtime binaries are never packaged as a shortcut.

## Validation evidence

- Full Gradle build, nine JUnit tests: wallet schema/receipts, corrupt-data refusal, missing-wallet read isolation, four-type 160 conversion and rollback, config conflict archival, finite renderer curves/model resources, ranking revisions/timeouts, pack-five/cosmic-ten sizing and chest matching/validation.
- Real dedicated native server reached Done with Cobblemon and loaded 31 default banners, quest rotations and loot/shop config. Resolved Pokemon pools: rare 183, epic 50, ultra 86, legendary 20.
- Separate native client joined that server. Modern menu, animated species previews and item textures rendered. Admin editor button appeared after OP permission and state refresh; absent before OP. Quest board loaded.
- Cosmic single pull: item delivered, textured reward revealed, wish count decreased by one, pity and Wishlight advanced.
- Pack multi pull: UI showed x5, inventory decreased by five, five rewards delivered (including Pokemon), five-card stack and flip rendered.
- Automated chest harness uses a temporary FakePlayer on the isolated server, 32 runs across 27/54 slots and random/specific dungeon/desert tables. It asserts exactly one guaranteed draft Solar Wish, exactly one forced legacy Gacha Wish and unchanged inventory, including nested Cobblemon references. Legacy settings are restored after the test. Results are recorded in validation/native-test-1.json.
- Static artifact checks ensure native metadata, registered modifier resources and absence of Fabric dependencies, migration source or test harness classes in the distributable.

Logs in .port-cache are local development evidence and are not packaged as player data. Two early startup failures were fixed before the successful runs: an intermediary mixin descriptor and a client item lookup lifecycle dependency. The earlier chest duplicate failure is preserved in the historical logs; the final verification log records the corrected run.

## Testing limits

Not yet exhaustively tested: every editor save/action, all four wish types in live purchases, every quest event and completion path, rankings concurrency between multiple clients, uploaded-background server transfer, all GUI scales/resolutions, every rarity sound/reveal variant, vial/Prism flows, optional RCT/other mods, integrated singleplayer server, and migration of existing Fabric worlds. Code compilation and preservation are not claims that those cases passed live QA.

This file supersedes checkpoint-1 status; validation/checkpoint-1.json remains historical. The native first test build should be used in a separate instance with a new or backed-up world. Test server binding is 127.0.0.1:25596; normal user installations remain untouched.

## Continuation guidance

src/main is the source of truth. porting/java and migration/alpha59-mojmap are stale intermediate recovery inputs. Do not re-promote them over subsequent native fixes. Test harnesses in tools use Java attachment only to the isolated development server and are not included in the JAR. Normal builds need only source, Gradle and vendored native dependencies. Review native-test-1.json before describing coverage to users.
