"""Build the shared machine implementation for Fabric without maintaining a second gameplay copy.

Prerequisite: gradlew compileJava writeMachineClasspath. Mojang/Fabric joined mappings are
the same Minecraft 1.21.1 mapping set used by the existing native port tools.
"""
from pathlib import Path
import os, subprocess, zipfile

def machine_overlay(root, fabric, dependencies, java_home, work):
    work.mkdir(parents=True)
    cache = dependencies / '.cache'
    java = java_home / 'bin/java.exe'; javac = java_home / 'bin/javac.exe'
    mappings = root.parent / 'neoforge60/.port-cache/joined.tiny'
    # A source archive can supply this file under tools instead of the development sibling.
    if not mappings.exists(): mappings = root / 'tools/machine-mappings.tiny'
    remapper = cache / 'tiny-remapper.jar'
    cp = (root/'build/machines/compile-classpath.txt').read_text().split(os.pathsep)
    def remap(before, after, source, target, classpath):
        subprocess.run([str(java),'-jar',str(remapper),str(before),str(after),str(mappings),source,target,*map(str,classpath)],check=True)
    api_input = work/'api-intermediary.jar'
    with zipfile.ZipFile(cache/'fabric-api.jar') as api, zipfile.ZipFile(api_input,'w') as out:
        import io
        seen = set()
        for file in api.namelist():
            if any(name in file for name in ('fabric-command-api-v2-', 'fabric-item-api-v1-', 'fabric-item-group-api-v1-', 'fabric-rendering-v1-', 'fabric-api-base-', 'fabric-lifecycle-events-v1-', 'fabric-object-builder-api-v1-', 'fabric-networking-api-v1-', 'fabric-events-interaction-v0-', 'fabric-entity-events-v1-', 'fabric-message-api-v1-')) and file.endswith('.jar'):
                with zipfile.ZipFile(io.BytesIO(api.read(file))) as inner:
                    for name in inner.namelist():
                        if name.endswith('.class') and name not in seen:
                            out.writestr(name,inner.read(name));seen.add(name)
    api_mapped = work/'api-mojmap.jar'
    remap(api_input, api_mapped, 'intermediary','mojmap',[fabric/'build/minecraft-intermediary.jar'])
    import shutil
    shutil.copyfile(api_mapped, root/'build/machines/fabric-api-mojmap.jar')
    vanilla = root/'build/machines/minecraft-mojmap.jar'
    if not vanilla.exists(): remap(cache/'minecraft-official.jar',vanilla,'official','mojmap',[])
    # Compile the shared implementation again against vanilla; NeoForge adds API methods
    # which must never accidentally become runtime dependencies in the Fabric artifact.
    libraries = [p for p in cp if not Path(p).name.startswith(('neoforge-', 'rct'))]
    classes = work/'classes'; classes.mkdir()
    shared_gameplay = [
        'GachaLogic.java', 'PlayerData.java', 'economy/Pity28.java', 'banner/BannerPack46.java', 'banner/BannerCustomRewardHooks.java',
        'banner/ConfigPathHooks.java', 'banner/BannerPoolServerNet.java',
        'quest/QuestCatalog12.java', 'quest/QuestStarterPack17.java', 'mixin/QuestStatMixin.java', 'quest/QuestDefinition67.java', 'quest/QuestEditorRules11.java', 'quest/QuestFilters.java', 'quest/QuestGoals.java', 'quest/QuestFilterLists.java', 'quest/QuestFilterOptions13.java', 'quest/QuestIcons12.java', 'quest/QuestBudget18.java', 'quest/QuestWish52.java', 'quest/QuestCycleManager.java',
        'quest/QuestBootstrap.java', 'quest/QuestTestService67.java', 'quest/QuestEvents12.java', 'quest/CobblemonQuestEvents.java',
        'mode/GachaProfiles.java', 'mode/BannerSetFile.java', 'mode/BannerSetPlan.java', 'mode/BannerSets.java', 'client/BannerSetScenes.java', 'mode/ModeRules.java', 'mode/CardCollection.java', 'mode/CollectionRules.java', 'quest/QuestEditorLayout11.java', 'loot/ChestLoot55.java', 'mode/CompatibleMods.java', 'banner/Backgrounds39.java', 'banner/BannerEditorHooks.java',
        'client/AnimationScreen45.java', 'client/PictureImport.java', 'client/WishModels.java', 'client/WishMotion.java', 'client/PackClient46.java',
        'client/PackOpening45.java', 'client/PackStage.java', 'client/PackTable.java', 'client/PackShow.java', 'client/PouchRenderer.java', 'client/FoilPouch.java', 'client/PrismArt.java', 'client/PrismPen.java', 'client/PrismType.java', 'client/PrismCard.java', 'client/PrismRadar.java', 'client/CardFace.java', 'client/PackReveal46.java', 'client/PackScene46.java', 'client/PackCard47.java', 'client/PackDeck48.java', 'client/DeckAudio48.java',
        'GachaScreen.java', 'animation/PokemonCardSupport.java', 'banner/BannerDirectHooks.java', 'client/AstralPull65.java', 'client/CardDex.java', 'client/CardGallery.java', 'client/Cosmic33.java',
        'client/EditorBounds43.java', 'client/MenuEffects.java', 'client/PackBurst49.java', 'client/QuestWishClient52.java', 'economy/ShopClient67.java', 'quest/QuestViewport38.java',
        'client/ModeReveal.java',
        'client/WishHud30.java', 'client/ResonanceArt.java', 'client/BannerArt.java', 'client/BannerPen.java', 'client/BannerScenes.java', 'client/ResonanceKit.java', 'client/ResonanceMenu.java', 'client/ResonancePages.java', 'client/ResonanceStage.java', 'client/ResonanceStats.java', 'client/ResonanceText.java', 'client/ResonanceUpcoming.java', 'client/MainUiButtons.java', 'client/UiStyle36.java', 'client/GachaOptions.java', 'client/GachaOptionsScreen.java', 'client/ConstellationScreen.java', 'client/GogglesHud.java', 'client/MenuMusic.java', 'client/WishAudio63.java', 'mixin/MenuClickMixin.java', 'client/ScheduleSkin.java', 'client/EditorSkin43.java', 'client/Gallery32.java', 'client/RewardModelPreview.java', 'client/ProgressClient28.java', 'client/ProgressPage71.java', 'client/RewardStatsPage.java', 'client/StatRadar.java', 'client/ModelBounds.java', 'client/RewardStatsMon.java', 'client/LiquidBar.java',
        'compat/FittedPokemonPreview.java', 'compat/ModelHull.java', 'compat/PokemonPreviewCompat.java',
        'mode/CompanionRewards.java', 'mixin/CompanionUseMixin.java', 'mixin/CompanionSpawnMixin.java', 'mixin/CompanionTickMixin.java', 'mixin/CompanionStarsMixin.java', 'mixin/CompanionInteractMixin.java', 'mixin/ServerPacketInMixin.java', 'mixin/ServerPacketOutMixin.java',
        'client/CompanionEquipmentLayers.java', 'client/ArmourersSkinLayer.java', 'compat/ArmourersSkins.java', 'client/CompanionArmorVisuals.java',
        'mixin/CompanionArmorRenderMixin.java', 'mixin/CompanionArmorSlotMixin.java',
        'economy/CurrencyTextures18.java', 'client/UpcomingPage70.java', 'client/WishFrames.java', 'client/CelestialSkin31.java', 'client/AstralLoom.java', 'client/AstralAudio.java', 'client/AstralScene.java', 'client/AstralGfx.java', 'client/AstralDeck.java', 'client/AstralFx.java', 'client/AstralModelFx.java', 'client/AstralFrames.java', 'client/CosmicGl.java', 'client/CosmicCanvas.java', 'client/CosmicMeteor.java', 'client/CosmicCrater.java', 'client/CosmicStage.java', 'mixin/AstralScrollMixin.java', 'machine/client/ArmourersLogo.java',
        # Editor (neon) and player menu (celestial) kits with the screens drawn by them.
        'banner/PokemonSettingsUi375.java', 'client/BackgroundScreen39.java', 'client/BankScreen52.java', 'client/BannerToolbar26.java', 'client/CelestialKit.java', 'client/ChestLootScreen55.java', 'client/NeonEditor.java', 'client/NeonSkin.java', 'client/PityScreen28.java', 'economy/ShopLayout37.java', 'economy/ShopPicker68.java', 'economy/ShopPreview69.java', 'economy/ShopScreen67.java', 'economy/ShopSettingsPicker70.java', 'quest/QuestBudgetScreen18.java', 'quest/QuestClient67.java', 'quest/QuestRows44.java', 'quest/QuestThemes14.java',
    ]
    source_dir = root / 'src/main/java/com/cobbleserverutils'
    mode_sources = []
    for relative in shared_gameplay:
        staged = work / 'gameplay' / relative
        staged.parent.mkdir(parents=True, exist_ok=True)
        source = (source_dir / relative).read_text(encoding='utf-8')
        source = source.replace("com.cobbleserverutils.platform.networking.v1.", "net.fabricmc.fabric.api.networking.v1.")
        source = source.replace("com.cobbleserverutils.platform.client.networking.v1.", "net.fabricmc.fabric.api.client.networking.v1.")
        source = source.replace("com.cobbleserverutils.platform.client.rendering.v1.", "net.fabricmc.fabric.api.client.rendering.v1.")
        source = source.replace("com.cobbleserverutils.platform.loader.ClientModInitializer", "net.fabricmc.api.ClientModInitializer")
        source = source.replace("com.cobbleserverutils.platform.client.event.", "net.fabricmc.fabric.api.client.event.")
        source = source.replace("com.cobbleserverutils.platform.client.item.", "net.fabricmc.fabric.api.client.item.")
        source = source.replace("com.cobbleserverutils.platform.event.", "net.fabricmc.fabric.api.event.")
        source = source.replace("com.cobbleserverutils.platform.entity.event.", "net.fabricmc.fabric.api.entity.event.")
        source = source.replace("com.cobbleserverutils.platform.command.", "net.fabricmc.fabric.api.command.")
        source = source.replace("com.cobbleserverutils.platform.loader.ModInitializer", "net.fabricmc.api.ModInitializer")
        source = source.replace("com.cobbleserverutils.platform.loader.PlatformLoader.getInstance()", "net.fabricmc.loader.api.FabricLoader.getInstance()")
        if relative == 'mixin/CompanionUseMixin.java':
            source = source.replace('method = "useItemOn"', 'method = "method_14262"').replace('method = "useItem"', 'method = "method_14256"')
        if relative == 'mixin/CompanionSpawnMixin.java':
            source = source.replace('method = "addEntity"', 'method = "method_14175"')
        if relative == 'mixin/CompanionTickMixin.java':
            source = source.replace('method = "tickNonPassenger"', 'method = "method_18762"').replace('method = "tickPassenger"', 'method = "method_18763"')
        if relative == 'mixin/CompanionStarsMixin.java':
            source = source.replace('method = "hurt"', 'method = "method_5643"').replace('method = "checkTotemDeathProtection"', 'method = "method_6095"').replace('method = "die"', 'method = "method_6078"').replace('method = "dropAllDeathLoot"', 'method = "method_16080"').replace('method = "remove"', 'method = "method_5650"').replace('method = "addAdditionalSaveData"', 'method = "method_5652"').replace('method = "readAdditionalSaveData"', 'method = "method_5749"')
        if relative == 'mixin/CompanionInteractMixin.java':
            source = source.replace('method = "interactOn"', 'method = "method_7287"')
        if relative == 'mixin/ServerPacketInMixin.java':
            source = source.replace('method = "genericsFtw"', 'method = "method_10759"')
        if relative == 'mixin/ServerPacketOutMixin.java':
            source = source.replace('method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V"', 'method = "method_52391"')
        if relative == 'mixin/QuestStatMixin.java':
            source = source.replace('method = "awardStat"', 'method = "method_7342"')
        if relative == 'mixin/CompanionArmorRenderMixin.java':
            source = source.replace('method = "render"', 'method = "method_3954"')
        if relative == 'mixin/AstralScrollMixin.java':
            source = source.replace('method = "onScroll"', 'method = "method_1598"')
        if relative == 'mixin/MenuClickMixin.java':
            source = source.replace('method = "playDownSound"', 'method = "method_25354"')
        if relative == 'mixin/CompanionArmorSlotMixin.java':
            source = source.replace('method = "getItemBySlot"', 'method = "method_6118"')
        staged.write_text(source, encoding='utf-8')
        mode_sources.append(staged)
    args = ['--release','21','-encoding','UTF-8','-proc:none','-cp',os.pathsep.join([
        str(vanilla),str(api_mapped),str(cache/'fabric-loader.jar'),str(root/'build/classes/java/main'),*libraries]),
        '-d',str(classes),*map(str,mode_sources),*map(str,(root/'fabric-machines').rglob('*.java')),
        *(str(p) for p in (root/'src/main/java/com/cobbleserverutils/machine').rglob('*.java') if p.name != 'ArmourersLogo.java'),
        *[str(root/'src/main/java/com/cobbleserverutils'/name) for name in ['banner/BannerItemStacks.java','client/BannerItemEditor.java','client/BannerBuilderSkin41.java','client/BannerToolbarBridge26.java','client/ResponsiveUi66.java']]]
    argfile = work/'compile.args'
    argfile.write_text('\n'.join('"'+s.replace('\\','/')+'"' for s in args),encoding='utf-8')
    subprocess.run([str(javac),'@'+str(argfile)],check=True)
    incoming = work/'machines-mojmap.jar'
    with zipfile.ZipFile(incoming,'w') as out:
        for folder in [classes]:
            for file in (folder/'com/cobbleserverutils/machine').rglob('*.class'):
                out.write(file,file.relative_to(folder).as_posix())
            for relative in [*(str(Path(rel).with_suffix('')) for rel in shared_gameplay),'banner/BannerItemStacks','client/BannerItemEditor','client/BannerBuilderSkin41','client/BannerToolbarBridge26','client/ResponsiveUi66']:
                for file in (folder/'com/cobbleserverutils'/str(Path(relative).parent)).glob(Path(relative).name+'*.class'):
                    out.write(file,file.relative_to(folder).as_posix())
    remapped = work/'machines-intermediary.jar'
    gecko = next((Path(p) for p in libraries if Path(p).name.startswith('geckolib-neoforge-')), None)
    remap(incoming,remapped,'mojmap','intermediary',[api_mapped,vanilla,root/'vendor/cobblemon-neoforge-1.8.0.jar',*([gecko] if gecko else [])])
    with zipfile.ZipFile(remapped) as archive:
        result = {name:archive.read(name) for name in archive.namelist() if name.endswith('.class')}
    res = root/'src/main/resources'
    for file in res.rglob('*'):
        if not file.is_file(): continue
        name = file.relative_to(res).as_posix()
        if name=='assets/cobbleserverutils/icon.png' or '/textures/gui/celestial31/' in name or name.endswith('/textures/item/iv_prism.png') or '/font/schedule_' in name or '/textures/gui/main_ui/' in name or '/textures/gui/admin_hub/' in name or '/textures/gui/gacha_modes/' in name or '/skin/profiles/' in name or '/textures/gui/currency/' in name or '/textures/gui/upcoming/' in name or '/textures/gui/switch/' in name or '/textures/gui/celestial31/icon52_' in name or '/textures/gui/frames/' in name or '/textures/gui/constellations/' in name or name.startswith('assets/cobbleserverutils/resonance/') or name.startswith('assets/cobblegacha_astral/') or name.endswith(('/textures/item/wishstone.png','/textures/item/wishlight.png','/textures/item/wishlight.png.mcmeta','/textures/item/wishprism.png','/textures/item/wishprism.png.mcmeta')) or '/machines/' in name or 'wish_machine' in file.name or file.name.startswith('lcd_') or 'raspberry_pi_pico_board' in name or 'star_fragment' in name or 'star_goggles' in name or 'universal_star' in name or '/sounds/machine/' in name or '/cardpack/' in name or '/sounds/wishpack/' in name or '/textures/gui/celestial31/pop_' in name or '/textures/gui/celestial31/prism_' in name or file.name=='machine_crafting.json': result[name]=file.read_bytes()
    # Validate display dependencies in the actual overlay, not only the source tree.
    import json
    for name, data in list(result.items()):
        if not name.startswith('assets/cobbleserverutils/machines/') or not name.endswith('.json'): continue
        model = json.loads(data)
        if any(f.get('lcd') for c in model['cubes'] for f in c['faces']):
            texture = 'assets/cobbleserverutils/textures/block/lcd_' + Path(name).stem + '.png'
            if texture not in result: raise RuntimeError('Missing LCD texture: ' + texture)
    return result
