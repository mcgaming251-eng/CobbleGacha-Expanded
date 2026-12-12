"""Build the isolated Minecraft 1.21.1 Item Gacha prototype for both loaders."""
import argparse
import json
import os
from pathlib import Path
import subprocess
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parents[1]
VERSION = "5.0.0-alpha.1"
MOD_ID = "general_gacha_alpha"


def build(java_home, out):
    work = ROOT / "build/general-alpha"
    work.mkdir(parents=True, exist_ok=True)
    out.mkdir(parents=True, exist_ok=True)
    base = ROOT / "build/machines"
    cache = ROOT.parent / "ui43/dependencies/.cache"
    neo_classpath = (base / "compile-classpath.txt").read_text().strip().split(os.pathsep)
    fabric_api = base / "fabric-api-mojmap.jar"
    vanilla = base / "minecraft-mojmap.jar"
    java = java_home / "bin/java.exe"
    javac = java_home / "bin/javac.exe"
    for loader in ("neoforge", "fabric"):
        classes = work / loader
        classes.mkdir(exist_ok=True)
        classpath = neo_classpath
        if loader == "fabric":
            libraries = [path for path in neo_classpath if not Path(path).name.startswith(("neoforge-", "rct", "cobblemon-"))]
            classpath = [str(vanilla), str(fabric_api), str(cache / "fabric-loader.jar"), *libraries]
        sources = sorted((ROOT / "alpha/common").rglob("*.java")) + sorted((ROOT / f"alpha/{loader}").rglob("*.java"))
        args = work / f"{loader}.args"
        values = ["--release", "21", "-encoding", "UTF-8", "-proc:none", "-cp", os.pathsep.join(classpath), "-d", str(classes), *map(str, sources)]
        args.write_text("\n".join(f'"{value.replace(chr(92), "/")}"' for value in values), encoding="utf-8")
        subprocess.run([javac, f"@{args}"], check=True)
        name = "NeoForge" if loader == "neoforge" else "Fabric"
        target = out / f"General-Gacha-{name}-{VERSION}.jar"
        intermediate = target if loader == "neoforge" else work / "fabric-mojmap.jar"
        with ZipFile(intermediate, "w", ZIP_DEFLATED) as jar:
            for path in sorted(classes.rglob("*.class")):
                jar.write(path, path.relative_to(classes).as_posix())
            jar.write(ROOT / "LICENSE", "LICENSE")
            if loader == "fabric":
                jar.writestr("fabric.mod.json", json.dumps({
                    "schemaVersion": 1, "id": MOD_ID, "version": VERSION,
                    "name": "General Gacha Alpha", "license": "MPL-2.0",
                    "entrypoints": {"main": ["com.cobbleserverutils.alpha.FabricAlpha"]},
                    "depends": {"minecraft": "1.21.1", "java": ">=21", "fabricloader": ">=0.16.0", "fabric-command-api-v2": "*"},
                    "breaks": {"cobbleserverutils": "*"},
                }))
            else:
                jar.writestr("META-INF/neoforge.mods.toml", f'''modLoader="javafml"
loaderVersion="[4,)"
license="MPL-2.0"
[[mods]]
modId="{MOD_ID}"
version="{VERSION}"
displayName="General Gacha Alpha"
[[dependencies.{MOD_ID}]]
modId="minecraft"
type="required"
versionRange="[1.21.1]"
[[dependencies.{MOD_ID}]]
modId="cobbleserverutils"
type="incompatible"
versionRange="[0,)"
''')
        if loader == "fabric":
            subprocess.run([java, "-jar", cache / "tiny-remapper.jar", intermediate, target,
                ROOT.parent / "neoforge60/.port-cache/joined.tiny", "mojmap", "intermediary", vanilla, fabric_api], check=True)
        with ZipFile(target) as jar:
            if jar.testzip() is not None:
                raise RuntimeError(f"Corrupt archive: {target}")
        print(target)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--java-home", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    options = parser.parse_args()
    build(options.java_home, options.output.resolve())
