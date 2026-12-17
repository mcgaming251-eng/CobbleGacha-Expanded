"""Build the Fabric admin preview against the verified Alpha59 baseline."""
import argparse
import hashlib
import json
import re
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile

VERSION = "5.0.0-alpha.82"
BASELINE_HASH = "6a113e9de0dd0c79ca50a7bcd274835f0989cf60c9982036bdd45335a69188b2"
BASELINE_NAME = "CobbleGacha-Expanded-2.1.0-alpha.59+mc1.21.1.jar"
ROOT = Path(__file__).resolve().parents[1]
ECONOMY = Path("src/main/java/com/cobbleserverutils/economy")
PROFILE = 'com.cobbleserverutils.mode.GachaProfiles'
USES_POKEMON = PROFILE + '.usesPokemon()'



def build(args):
    baseline = args.fabric.resolve()
    dependencies = args.dependencies.resolve()
    cache = dependencies / ".cache"
    original = baseline / "build" / BASELINE_NAME
    if hashlib.sha256(original.read_bytes()).hexdigest() != BASELINE_HASH:
        raise ValueError("The Fabric Alpha59 JAR does not match the tested baseline")
    javac = args.java_home / "bin" / ("javac.exe" if os.name == "nt" else "javac")
    version = args.version
    jar_path = args.output.resolve() / f"CobbleGacha-Expanded-Fabric-{version}.jar"
    jar_path.parent.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory(dir=jar_path.parent) as tmp:
        overlay = Path(tmp)
        (overlay / ECONOMY).mkdir(parents=True)
        for name in ("Economy67.java", "BankServer52.java", "WishTypes27.java"):
            shutil.copyfile(baseline / ECONOMY / name, overlay / ECONOMY / name)
        subprocess.run([os.sys.executable, str(ROOT / "tools/sync-admin-fabric.py"), str(overlay)], check=True)
        subprocess.run([os.sys.executable, str(ROOT / "tools/patch-settings-sources.py"), str(overlay), "--fabric"], check=True)
        # The overlay replaces the baseline class that previously had routing injected.
        # Route reads AND writes before startup migration can archive root-level files.
        shutil.copyfile(ROOT / "src/main/java/com/cobbleserverutils/ConfigFiles56.java",
                        overlay / "src/main/java/com/cobbleserverutils/ConfigFiles56.java")
        bank_source = overlay / ECONOMY / "BankServer52.java"
        code = bank_source.read_text(encoding="utf-8")
        old = "validate(r);Rankings58.allow(r.admin,"
        if code.count(old)!=1: raise ValueError("Missing bank permission boundary")
        bank_source.write_text(code.replace(old,"validate(r);ModPermissions.bankRequest(p,r);Rankings58.allow(r.admin,"),encoding="utf-8")
        economy_source = overlay / ECONOMY / "Economy67.java"
        source = economy_source.read_text(encoding="utf-8")
        for config_name in ("cobblegacha-shop.json", "cobblegacha-auto-shop.json", "cobblegacha-potential-prism.json"):
            before = f'FabricLoader.getInstance().getConfigDir().resolve("{config_name}")'
            if source.count(before) != 1: raise ValueError("Missing Fabric config route: " + config_name)
            source = source.replace(before, f'com.cobbleserverutils.ConfigFiles56.relocate({before})')
        stats = "private static final Stats[] STATS={Stats.HP,Stats.ATTACK,Stats.DEFENCE,Stats.SPECIAL_ATTACK,Stats.SPECIAL_DEFENCE,Stats.SPEED};"
        if source.count(stats) != 1:
            raise ValueError("Missing Fabric Potential Prism stat definitions")
        source = source.replace(stats, "").replace("import com.cobblemon.mod.common.api.pokemon.stats.Stats;", "")
        source = source.replace(
            'chosen.setIV(STATS[stat],cfg.targetIv);changed.add(STATS[stat].name()',
            'PrismPokemonStats.set(chosen,stat,cfg.targetIv);changed.add(PrismPokemonStats.name(stat)',
        ).replace(
            'chosen.setIV(STATS[stat],before[stat])',
            'PrismPokemonStats.set(chosen,stat,before[stat])',
        ).replace('pokemon.getIvs().get(STATS[i])', 'PrismPokemonStats.get(pokemon,i)')
        if "STATS[" in source:
            raise ValueError("Unmigrated Fabric Potential Prism stat access")
        shutil.copyfile(ROOT / ECONOMY / "PrismPokemonStats.java", overlay / ECONOMY / "PrismPokemonStats.java")
        source = source.replace(
            'if(mode.equals("IV"))for', f'if(mode.equals("IV") && {USES_POKEMON})for'
        ).replace(
            'case "IV" -> {usePotentialPrism', f'case "IV" -> {{if(!{USES_POKEMON})throw new IllegalArgumentException("Potential Prisms require Cobblemon.");usePotentialPrism'
        ).replace(
            '.filter(o->Pity28.offerEnabled(Pity28.settings(),o)).toList()',
            f'.filter(o->Pity28.offerEnabled(Pity28.settings(),o)).filter(o->{USES_POKEMON}||o.kind.equals("ITEM")).toList()'
        )
        source = source.replace("State s=new State();long now=", f"State s=new State();s.pokemonAvailable={USES_POKEMON};long now=")
        economy_source.write_text(source, encoding="utf-8")
        wishes = overlay / ECONOMY / "WishTypes27.java"
        source = wishes.read_text(encoding="utf-8")
        source = source.replace('public boolean admin;public boolean rankingsEnabled',
                                'public boolean admin;public String mode="COBBLEMON";public boolean needsSetup;public boolean rankingsEnabled')
        source = source.replace('Snapshot s=new Snapshot();Properties cfg=properties();',
                                f'Snapshot s=new Snapshot();s.mode={PROFILE}.current().name();s.needsSetup=p.method_5687(2)&&!{PROFILE}.configured();Properties cfg=properties();')
        source = source.replace('var background=Backgrounds39.read(cfg,b.id);s.backgrounds',
                                f'var background=Backgrounds39.read(cfg,b.id);background.animation={PROFILE}.animation(background.animation);s.backgrounds')
        view = "Pity28.view(PlayerDataStore.INSTANCE.get(p))"
        if source.count(view) != 1: raise ValueError("Missing Fabric pity view call")
        source = source.replace(view, "Pity28.view(PlayerDataStore.INSTANCE.get(p),p.method_5667())")
        wishes.write_text(source, encoding="utf-8")

        client = Path("src/main/java/com/cobbleserverutils/client")
        (overlay / client).mkdir(parents=True, exist_ok=True)
        shutil.copyfile(baseline / client / "BankScreen52.java", overlay / client / "BankScreen52.java")
        for name in ("BannerToolbar26.java", "BannerToolbarBridge26.java"):
            shutil.copyfile(ROOT / client / name, overlay / client / name)
        subprocess.run([os.sys.executable, str(ROOT / "tools/patch-status-sources.py"), str(overlay), "--fabric"], check=True)
        banner = Path("src/main/java/com/cobbleserverutils/banner")
        (overlay / banner).mkdir(parents=True)
        for name in ("AutoRotationHooks.java", "AutoSchedulerSettings.java"):
            shutil.copyfile(ROOT / banner / name, overlay / banner / name)
        policy = Path("src/main/java/com/cobbleserverutils/machine")
        (overlay / policy).mkdir(parents=True, exist_ok=True)
        for name in ("SchedulePolicy.java", "SchedulePlan.java"):
            shutil.copyfile(ROOT / policy / name, overlay / policy / name)
        for folder, names in (
            (ECONOMY, ("ShopScreen67.java",)),
            (Path("src/main/java/com/cobbleserverutils/loot"), ("ChestLootServer55.java",)),
            (client, ("AnimatedWishClient.java", "UiStyle36.java", "WishClient27.java")),
        ):
            for name in names:
                shutil.copyfile(baseline / folder / name, overlay / folder / name)
        wish_client = overlay / client / "WishClient27.java"
        source = wish_client.read_text(encoding="utf-8")
        source = source.replace('    private static WishKind27 draft', '    private static boolean promptedForSetup;\n    private static WishKind27 draft')
        source = source.replace('state=incoming;if(before', 'state=incoming;if(state.needsSetup&&!promptedForSetup&&c.client().field_1755 instanceof com.cobbleserverutils.GachaScreen){promptedForSetup=true;com.cobbleserverutils.machine.client.GachaProfileScreen.open();}if(before')
        source = source.replace('state=new WishTypes27.Snapshot();draft=', 'state=new WishTypes27.Snapshot();promptedForSetup=false;draft=')
        source = source.replace("    public static void newDraft()", """    public static String alternateAnimation() {
        return switch (state.mode) {
            case "ITEM" -> "FORGE";
            case "WAIFU" -> "CONSTELLATION";
            default -> "COSMIC";
        };
    }
    public static boolean mixedMode() { return "MIXED".equals(state.mode); }
    public static boolean companionMode() { return mixedMode() || "WAIFU".equals(state.mode); }
    public static boolean pokemonMode() {
        return mixedMode() || "COBBLEMON".equals(state.mode);
    }
    public static void newDraft()""")
        for old, new in (("b[1]+252", "b[1]+BannerBuilderSkin41.wishRow()+8"),
                         ("b[1]+244", "b[1]+BannerBuilderSkin41.wishRow()"),
                         ("b[1]+248", "b[1]+BannerBuilderSkin41.wishRow()+4"),
                         ('draft.label.toUpperCase()+" / CHANGE"', 'draft.label'),
                         ("GACHA WISH / REGULAR ONLY", "Gacha Wish")):
            source = source.replace(old, new)
        wish_client.write_text(source, encoding="utf-8")
        shop_defaults = overlay / ECONOMY / "ShopDefaults86.java"
        defaults_source = shop_defaults.read_text(encoding="utf-8").replace("Bottle oâ€™ Enchanting", "Bottle o’ Enchanting")
        shop_defaults.write_text(defaults_source.replace(
            'ServerUtils.hasCobblemon()',
            USES_POKEMON,
        ), encoding="utf-8")
        shop_screen = overlay / ECONOMY / "ShopScreen67.java"
        source = shop_screen.read_text(encoding="utf-8")
        for name in ("bannerPokemonEnabled", "bannerPokemonMaxIvs", "bannerPokemonShiny"):
            before = "()->{autoDraft."+name+"=!autoDraft."+name+";confirmReset=false;method_25426();}"
            if source.count(before) != 1: raise ValueError("Missing Auto Shop price capture: " + name)
            source = source.replace(before,"()->{if(captureAutoPrice()){autoDraft."+name+"=!autoDraft."+name+";confirmReset=false;method_25426();}}")
        source = source.replace('        action(40,324,512,28,"REWARD:', '        if (state.pokemonAvailable) action(40,324,512,28,"REWARD:')
        source = source.replace('        action(40,324,245,28,"REWARD:', '        if (state.pokemonAvailable) action(40,324,245,28,"REWARD:')
        for start, end in (
            ('        action(140,150,620,28,autoDraft.bannerPokemonEnabled', '        action(140,462,360,28,'),
            ('                title(g,autoDraft.bannerPokemonEnabled', '                title(g,"GLOBAL WEEKLY'),
        ):
            begin = source.index(start)
            finish = source.index(end, begin)
            indent = start[:len(start)-len(start.lstrip())]
            source = source[:begin] + indent + 'if (state.pokemonAvailable) {\n' + ''.join(
                '    ' + line for line in source[begin:finish].splitlines(keepends=True)
            ) + indent + '}\n' + source[finish:]
        source = source.replace('private boolean captureAutoPrice(){try{',
                                'private boolean captureAutoPrice(){if(!state.pokemonAvailable)return true;try{')
        shop_screen.write_text(source,encoding="utf-8")
        api = overlay / "fabric-api"
        api.mkdir()
        with zipfile.ZipFile(cache / "fabric-api.jar") as api_jar:
            for name in api_jar.namelist():
                if name.endswith(".jar"):
                    (api / Path(name).name).write_bytes(api_jar.read(name))
        classpath = [
            original, baseline / "build/minecraft-intermediary.jar", dependencies / "vendor/cobblemon18.jar",
            *api.glob("*.jar"),
            *(p for p in cache.glob("*.jar") if p.name not in {
                "minecraft-official.jar", "intermediary.jar", "tiny-remapper.jar", "fabric-api.jar"
            }),
        ]
        classes = overlay / "classes"
        classes.mkdir()
        from build_machines_fabric import machine_overlay
        machine_files = machine_overlay(ROOT, baseline, dependencies, args.java_home, overlay / "machines")
        for name in list(machine_files):
            if name.startswith(("com/cobbleserverutils/banner/BannerPack46", "com/cobbleserverutils/banner/BannerPoolServerNet",
                                "com/cobbleserverutils/banner/ConfigPathHooks", "com/cobbleserverutils/banner/BannerCustomRewardHooks",
                                "com/cobbleserverutils/GachaLogic", "com/cobbleserverutils/PlayerData.class", "com/cobbleserverutils/economy/Pity28", "com/cobbleserverutils/mode/",
                                "com/cobbleserverutils/machine/", "com/cobbleserverutils/quest/", "com/cobbleserverutils/client/Gallery32",
                                "com/cobbleserverutils/client/BannerBuilderSkin41", "com/cobbleserverutils/client/BannerItemEditor",
                                "com/cobbleserverutils/banner/BannerItemStacks",
                                "com/cobbleserverutils/client/NeonEditor", "com/cobbleserverutils/client/NeonSkin")):
                path = classes / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(machine_files.pop(name))
        classpath.insert(0, classes)
        command = ["--release", "21", "-encoding", "UTF-8", "-proc:none",
                   "-cp", os.pathsep.join(map(str, classpath)), "-d", str(classes),
                   *map(str, (overlay / "src/main/java").rglob("*.java"))]
        argfile = overlay / "compile.args"
        argfile.write_text("\n".join('"' + arg.replace("\\", "/") + '"' for arg in command), encoding="utf-8")
        subprocess.run([str(javac), "@" + str(argfile)], check=True)
        asm = cache / "tiny-remapper.jar"
        subprocess.run([str(javac), "-cp", str(asm), "-d", str(overlay),
                        str(ROOT / "tools/PatchFabricSettings.java")], check=True)
        java = javac.with_name("java.exe" if os.name == "nt" else "java")
        subprocess.run([str(java), "-cp", os.pathsep.join(map(str, (overlay, asm))),
                        "PatchFabricSettings", str(original), str(classes)], check=True)

        # PatchBannerItems copies the Alpha59 BannerPoolServerNet over ours; keep the current sync code.
        # PatchBannerItems copies the Alpha59 classes over ours; our sources already include its item changes, so keep ours.
        own_pool = {p: p.read_bytes() for pattern in ("BannerPoolServerNet*.class", "BannerCustomRewardHooks*.class")
                    for p in (classes / "com/cobbleserverutils/banner").glob(pattern)}
        item_patch = baseline / "tools/PatchBannerItems.java"
        subprocess.run([str(javac), "-cp", str(asm), "-d", str(overlay), str(item_patch)], check=True)
        subprocess.run([str(java), "-cp", os.pathsep.join(map(str, (overlay, asm))),
                        "PatchBannerItems", str(original), str(classes)], check=True)
        for path, data in own_pool.items(): path.write_bytes(data)
        subprocess.run([str(javac), "-cp", str(asm), "-d", str(overlay),
                        str(ROOT / "tools/PatchNetworkSync.java")], check=True)
        subprocess.run([str(java), "-cp", os.pathsep.join(map(str, (overlay, asm))),
                        "PatchNetworkSync", str(original), str(classes)], check=True)

        updated = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob("*.class")}
        resources = overlay / "src/main/resources"
        updated.update({p.relative_to(resources).as_posix(): p.read_bytes() for p in resources.rglob("*") if p.is_file()})
        # Both loaders draw wishes with the shared WishModels; its files replace the first animated wish.
        resource_dir = ROOT / "src/main/resources"
        wish_dir = resource_dir / "assets/cobbleserverutils"
        for file in (*wish_dir.glob("wish/*.bin"), *wish_dir.glob("textures/item/wish_flat_*.png"), wish_dir / "textures/misc/wish_glow.png", wish_dir / "textures/gui/banner_standard.png", *wish_dir.glob("textures/gui/banners/*.png"),
                     *(wish_dir / f"models/item/{name}.json" for name in ("desejo_de_arceus", "solar_wish", "lunar_wish", "verdant_wish"))):
            updated[file.relative_to(resource_dir).as_posix()] = file.read_bytes()
        retired = re.compile(r"assets/cobbleserverutils/(models/item/wish_motion/|textures/item/(wish_orbit_palette|wish_cosmic_|wish_flat_|desejo_de_arceus))|com/cobbleserverutils/client/AnimatedWishClient")
        updated = {name: data for name, data in updated.items() if not name.startswith("com/cobbleserverutils/client/AnimatedWishClient")}

        def gone(name):
            """Whether the baseline has a class or a menu picture of the old menus, which the shared sources no longer have."""
            if name.startswith("com/cobbleserverutils/GachaScreen$"): return True
            if name.startswith("com/cobbleserverutils/") and name.endswith(".class") and "/PokeVial" not in name:
                source = ROOT / "src/main/java" / name[:-6]
                return not any(Path(str(source)[:end] + ".java").is_file() for end in (len(str(source)), *(i for i, c in enumerate(str(source)) if c == "$")))
            return name.startswith("assets/cobbleserverutils/textures/gui/") and not name.endswith("/") and not (resource_dir / name).is_file()
        with zipfile.ZipFile(original) as before, zipfile.ZipFile(jar_path, "w", zipfile.ZIP_DEFLATED) as after:
            metadata = json.loads(before.read("fabric.mod.json"))
            metadata["version"] = version
            metadata["name"] = "CobbleGacha Expanded"
            metadata["description"] = "A themed gacha, wish exchange and banner editor for Item, Cobblemon, Waifu and Mixed modes."
            metadata["suggests"]["cobblemon"] = metadata["depends"].pop("cobblemon")
            mixin = "cobbleserverutils.mixins.json"
            mixin_config = json.loads(before.read(mixin))
            mixin_config["plugin"] = "com.cobbleserverutils.mixin.OptionalCobblemonMixins"
            mixin_config["mixins"].extend(["CompanionUseMixin", "CompanionSpawnMixin", "CompanionTickMixin", "CompanionStarsMixin", "CompanionInteractMixin", "ServerPacketInMixin", "ServerPacketOutMixin", "QuestStatMixin"])
            mixin_config.setdefault("client", []).extend(["CompanionArmorRenderMixin", "CompanionArmorSlotMixin", "AstralScrollMixin", "MenuClickMixin"])
            updated[mixin] = json.dumps(mixin_config, indent=2).encode()
            plugin = "com/cobbleserverutils/mixin/OptionalCobblemonMixins.class"
            updated[plugin] = (ROOT / "build/classes/java/main" / plugin).read_bytes()
            for recipe in ("poke_vial", "poke_vial_repair"):
                name = f"data/cobbleserverutils/recipe/{recipe}.json"
                data = json.loads(before.read(name))
                data["fabric:load_conditions"] = [{"condition": "fabric:all_mods_loaded", "values": ["cobblemon"]}]
                updated[name] = json.dumps(data, indent=2).encode()
            for file in ("item-banners.properties", "banner-sets.txt", "older-banners.txt"):
                updated["defaults/cobblegacha/" + file] = (ROOT / "src/main/resources/defaults/cobblegacha" / file).read_bytes()
            metadata["entrypoints"].setdefault("main", []).append("com.cobbleserverutils.machine.fabric.FabricMachines")
            metadata["entrypoints"]["client"] = [entry for entry in metadata["entrypoints"]["client"] if entry != "com.cobbleserverutils.client.AnimatedWishClient"]
            metadata["entrypoints"]["client"].append("com.cobbleserverutils.machine.fabric.FabricMachineClient")
            # Preserve Fabric's original translation set while adding the machine names and help.
            language = json.loads(before.read("assets/cobbleserverutils/lang/en_us.json"))
            language.update({k:v for k,v in json.loads((ROOT / "src/main/resources/assets/cobbleserverutils/lang/en_us.json").read_text(encoding="utf-8")).items() if "wish_machine" in k or "raspberry_pi_pico_board" in k or "star_fragment" in k or "star_goggles" in k or "universal_star" in k or k.startswith("subtitles.cobbleserverutils.machine.")})
            updated["assets/cobbleserverutils/lang/en_us.json"] = json.dumps(language).encode()
            sounds=json.loads(before.read("assets/cobbleserverutils/sounds.json"))
            sounds.update({k:v for k,v in json.loads((ROOT / "src/main/resources/assets/cobbleserverutils/sounds.json").read_text(encoding="utf-8")).items() if k.startswith(("machine.", "wish.pack_"))})
            updated["assets/cobbleserverutils/sounds.json"]=json.dumps(sounds).encode()
            updated.update(machine_files)
            updated["fabric.mod.json"] = json.dumps(metadata, indent=2).encode()
            for item in before.infolist():
                if item.filename not in updated and not retired.match(item.filename) and not gone(item.filename):
                    after.writestr(item, before.read(item))
            for name, data in sorted(updated.items()):
                after.writestr(name, data)
        with zipfile.ZipFile(jar_path) as result:
            if result.testzip() is not None:
                raise ValueError("Fabric preview archive verification failed")
    print(jar_path)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--fabric", type=Path, required=True)
    parser.add_argument("--dependencies", type=Path, required=True)
    parser.add_argument("--java-home", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--version", default=VERSION)
    build(parser.parse_args())
