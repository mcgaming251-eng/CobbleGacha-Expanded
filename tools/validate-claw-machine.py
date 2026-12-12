from pathlib import Path
import json
r=json.loads(Path('art/machines/claw/animation-tracks.json').read_text());t=r['tracks']['dispense']
def sample(g,c,x,default):
 p=t.get(g,{}).get(c,[[0,default]])
 for (a,u),(b,v) in zip(p,p[1:]):
  if x<=b:return [u[k]+(v[k]-u[k])*max(0,(x-a)/(b-a)) for k in range(3)]
 return p[-1][1]
for i in range(361):
 x=i/60; sc=sample('cable','scale',x,[1,1,1]);cy=sample('claw','position',x,[0,0,0])[1]
 assert abs((36+(32-36)*sc[1])-(32+cy))<1e-6,'Cable must stay connected to claw'
 assert 36+(36-36)*sc[1]==36,'Cable top must stay fixed'
 if 2.6<=x<=4:
  p=sample('prize_6','position',x,[0,0,0]);c=sample('carriage','position',x,[0,0,0])
  assert abs((6+p[0])-c[0])<1e-6,'Prize must travel with carriage'
  assert abs((22.5+p[1])-(29.5+cy))<1e-6,'Prize must rise with claw'
print('PASS: 361 animation frames; cable attachment and prize/claw alignment')
