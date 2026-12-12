"""Build disposable placement tests, separate from player-facing mod JARs."""
from pathlib import Path
import subprocess, os, zipfile, json
R=Path(__file__).resolve().parents[1]
W=R/'build/machine-tests'; W.mkdir(parents=True,exist_ok=True)
J=Path('C:/Program Files/Eclipse Adoptium/jdk-21.0.11.10-hotspot/bin')
cp=(R/'build/machines/compile-classpath.txt').read_text()
args=['--release','21','-encoding','UTF-8','-proc:none','-cp',os.pathsep.join([
    cp,str(R/'build/classes/java/main'),str(R/'build/machines/fabric-api-mojmap.jar'),
    str(R.parent/'ui43/dependencies/.cache/fabric-loader.jar')]),'-d',str(W/'classes'),
    *map(str,(R/'tools/machine-tests').glob('*.java'))]
af=W/'compile.args';af.write_text('\n'.join('"'+s.replace('\\','/')+'"' for s in args))
subprocess.run([str(J/'javac.exe'),'@'+str(af)],check=True)
with zipfile.ZipFile(W/'neoforge-machine-test.jar','w') as z:
    for name in ['MachineProbe','MachineGameplayProbe','MachineCraftProbe','MachineUiProbe','NeoMachineTest','ComponentProbe','EditorLayoutProbe','HotfixProbe','TierGameplayProbe','PermissionProbe','LuckPermsProbe','EventSimulationProbe','ScheduleProbe']:z.write(W/f'classes/machinetest/{name}.class',f'machinetest/{name}.class')
    for pattern in ['PermissionProbe$*.class','EventSimulationProbe$*.class']:
        for extra in (W/'classes/machinetest').glob(pattern):z.write(extra,'machinetest/'+extra.name)
    z.writestr('META-INF/neoforge.mods.toml','modLoader="javafml"\nloaderVersion="[4,)"\nlicense="MPL-2.0"\n[[mods]]\nmodId="machinetest"\nversion="1"\ndisplayName="Isolated Machine Tests"\n')
with zipfile.ZipFile(W/'fabric-test-mojmap.jar','w') as z:
    for name in ['MachineProbe','MachineGameplayProbe','MachineCraftProbe','FabricMachineTest','ComponentProbe','HotfixProbe','TierGameplayProbe','PermissionProbe','LuckPermsProbe','EventSimulationProbe','ScheduleProbe']:z.write(W/f'classes/machinetest/{name}.class',f'machinetest/{name}.class')
    for pattern in ['PermissionProbe$*.class','EventSimulationProbe$*.class']:
        for extra in (W/'classes/machinetest').glob(pattern):z.write(extra,'machinetest/'+extra.name)
    z.writestr('fabric.mod.json',json.dumps({'schemaVersion':1,'id':'machinetest','version':'1','entrypoints':{'main':['machinetest.FabricMachineTest']}}))
subprocess.run([str(J/'java.exe'),'-jar',str(R.parent/'ui43/dependencies/.cache/tiny-remapper.jar'),
    str(W/'fabric-test-mojmap.jar'),str(W/'fabric-machine-test.jar'),str(R.parent/'neoforge60/.port-cache/joined.tiny'),
    'mojmap','intermediary',str(R/'build/machines/minecraft-mojmap.jar'),str(R/'build/machines/fabric-api-mojmap.jar'),str(R/'build/classes/java/main')],check=True)
print('Created isolated test mods in', W)
