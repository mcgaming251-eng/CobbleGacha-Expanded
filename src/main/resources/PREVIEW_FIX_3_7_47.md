# CobbleGacha Expanded 3.7.47

The blank Pokemon previews were traced inside the actual NeoForge 1.8.0 / Sinytra
client. Species.create(10) threw `Unknown MovesetBuilder id: cobblemon:wild` during
Pokemon initialization. This happened before the renderer was reached. Earlier
render-only compatibility tests did not exercise this failing creation path.

The fix builds PokemonItem stacks directly from Species and aspect strings, and
constructs RenderablePokemon directly from Species, aspects and ItemStack.EMPTY.
It does not initialize a gameplay Pokemon, assign moves, spawn entities, or alter
the client's moveset registries. The Pokemon Settings preview factory uses this
same path, including regional form aspects. When a preview stack changes, the
renderer reads its species/aspects directly instead of calling asPokemon.

The 3.7.46 GUI buffer flushing and 1.7.3 profile-transform corrections are retained.
No reward generation, odds, costs, pools, IVs, schedules or network formats change.

## Installation

Close Minecraft. Replace the old CobbleGacha JAR with
`CobbleGacha-Expanded-1.7.0-alpha.3.7.47+mc1.21.1.jar` in the CLIENT mods folder.
Keep only one CobbleGacha version. Keep existing configs and other dependencies.
Use the same version on the server for consistency; this specific fix is in the
client's preview code. The JAR is a Fabric mod also intended for your existing
Sinytra Connector setup with native NeoForge Cobblemon.

Check rate-up cards, editor rows, Pokemon Settings, and single/ten-pull previews.

## Build and tests

Requires JDK 21 on PATH and the original supplied 3.7.45 JAR. This is a patch
workspace, not the entire original mod source.

```powershell
.\build.ps1 -BaseJar 'C:\path\to\CobbleGacha-Expanded-1.7.0-alpha.3.7.45+mc1.21.1.jar'
```

The base JAR hash is verified before building. Only two preview helpers and the
client preview factory method in PokemonEntrySettingsHooks are changed, plus
version metadata and this note. All other base entries are copied unchanged.

The regression harness includes an unavailable wild moveset builder. The old
factory fails; the corrected factory succeeds. It also checks normal/regional
previews, changed stack aspects, renderer dispatch, buffer order, matrix recovery,
and cache bounds using real Cobblemon renderer-overload bytecode with a test GPU
backend. Cases cover Fabric and NeoForge 1.7.3/1.8.0 and Fabric named GUI aliases.
See VALIDATION.md for the final runtime validation results and remaining limits.
