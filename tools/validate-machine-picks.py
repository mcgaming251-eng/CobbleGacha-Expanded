from pathlib import Path
import json
r=Path.cwd()
catalog=json.loads((r/'art/machines/variants.json').read_text())
frames=0
for spec in catalog:
 if spec['base']!='claw':continue
 rig=json.loads((r/'art/machines'/spec['variant']/'animation-tracks.json').read_text())
 asset=json.loads((r/'src/main/resources/assets/cobbleserverutils/machines'/(spec['variant']+'.json')).read_text())
 names=list(rig['groups']);groups=dict(zip(names,asset['groups']))
 assert groups['carriage']['parent']==names.index('bridge')
 assert groups['claw']['parent']==names.index('carriage')
 geometry=json.loads((r/'art/machines'/spec['variant']/'geometry.json').read_text())
 for part in ['Moving bridge','Gantry drive motor','Rail saddle']:
  assert all(b['group']=='bridge' for b in geometry if b['name']==part)
 def sample(name,c,t,pick,default):
  keys=groups[name]['dispense'+str(pick)].get(c,[[0,default]])
  for (a,u),(b,v) in zip(keys,keys[1:]):
   if t<=b:return [u[k]+(v[k]-u[k])*max(0,(t-a)/(b-a)) for k in range(3)]
  return keys[-1][1]
 for pick in range(7):
  origin=rig['groups']['prize_'+str(pick)]['origin']
  for frame in range(361):
   t=frame/60;frames+=1
   sc=sample('cable','scale',t,pick,[1,1,1]);cy=sample('claw','position',t,pick,[0,0,0])[1]
   assert abs(36-4*sc[1]-(32+cy))<1e-6
   c=sample('carriage','position',t,pick,[0,0,0]);b=sample('bridge','position',t,pick,[0,0,0])
   assert c[2]==0 and b[0]==0 and b[1]==0
   assert abs(c[0])<=7 and abs(b[2])<=7
   for roller in ['rail_roller_0','rail_roller_1']:
    assert abs(sample(roller,'rotation',t,pick,[0,0,0])[0]+b[2]*100)<1e-6
   if 2.6<=t<=4:
    p=sample('prize_'+str(pick),'position',t,pick,[0,0,0])
    assert abs(origin[0]+p[0]-c[0])<1e-6,(pick,t,'x')
    assert abs(origin[2]+p[2]-b[2])<1e-6,(pick,t,'z')
    assert abs(origin[1]+p[1]-(29.5+cy))<1e-6,(pick,t,'y')
print('PASS:',frames,'frames across ten claw variants and seven picks: bridge, carriage, rollers, cable and gripper stay connected')
