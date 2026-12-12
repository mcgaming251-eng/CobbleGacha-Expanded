from pathlib import Path
import json,copy,uuid
R=Path.cwd(); out=R/'art/machines/claw';out.mkdir(exist_ok=True)
bb=json.loads((R/'art/machines/classic/model.bbmodel').read_text()); old=json.loads((R/'art/machines/classic/geometry.json').read_text()); rig=json.loads((R/'art/machines/classic/animation-tracks.json').read_text())
by={e['uuid']:e for e in bb['elements']}; samples={b['mat']:by[b['uuid']] for b in old}; boxes=[]; elems=[]; groups={};tracks={'idle':{},'dispense':{}}
def group(n,p=(0,0,0),parent=None):groups[n]={'name':n,'origin':list(p),'parent':parent,'uuid':str(uuid.uuid4())}
def add(n,a,b,mat='pearl',g='body',source=None):
 u=str(uuid.uuid4());boxes.append(dict(name=n,a=a,b=b,mat=mat,group=g,uuid=u));e=copy.deepcopy(source or samples[mat]);e.update(name=n,uuid=u,origin=groups[g]['origin'],**{'from':a,'to':b});elems.append(e)
def track(g,c,keys,clip='dispense'):tracks[clip].setdefault(g,{})[c]=keys
group('body')
for b in old:
 if b['group']=='body' and not any(s in b['name'].lower() for s in ['hopper','chute inspection']):add(b['name'],b['a'],b['b'],b['mat'],source=by[b['uuid']])
for n in ['button','hatch','lamp_0','lamp_1','lamp_2']:
 group(n,rig['groups'][n]['origin'])
 for b in old:
  if b['group']==n:add(b['name'],b['a'],b['b'],b['mat'],n,by[b['uuid']])
 for clip in tracks:tracks[clip][n]=copy.deepcopy(rig['tracks'][clip].get(n,{}))
track('hatch','position',[[0,[0,0,0]],[4,[0,0,0]],[4.4,[0,6,0]],[5.7,[0,6,0]],[6,[0,0,0]]])
# Prize platform preserves the centre chute opening.
for a,b in [([-12,20,-12],[-3,20.6,12]),([3,20,-12],[12,20.6,12]),([-3,20,-12],[3,20.6,-3]),([-3,20,3],[3,20.6,12])]:add('Prize bed',a,b,'dark')
for x in [-10.5,10.5]:
 add('Gantry guide rail',[x,36.6,-10.5],[x+.8,37.4,10.5],'gold')
 add('Rail mount',[x-.3,37.4,-9],[x+1.1,38.5,-7],'dark')
group('bridge')
add('Moving bridge',[-11,36,-1],[11.5,36.6,1],'pearl','bridge')
add('Bridge runner',[-9,36.6,-.45],[9,37,.45],'gold','bridge')
for i,x in enumerate([-10.1,10.9]):
 add('Rail saddle',[x-1,37.4,-1.5],[x+1,38.1,1.5],'dark','bridge')
 add('Saddle hanger',[x-.5,36.3,-1.4],[x+.5,37.5,-1.05],'gold','bridge')
 n='rail_roller_'+str(i);group(n,(x,37,0),'bridge')
 add('Rail roller',[x-.7,36.5,-.5],[x+.7,37.5,.5],'steel',n)
 add('Roller hub stripe',[x-.74,36.85,-.52],[x+.74,37.15,.52],'gold',n)
 add('Fixed drive belt',[x-.16,37.5,-10],[x+.16,37.7,10],'dark')
add('Gantry drive motor',[-11,37.15,2],[-8.6,38.65,4.7],'navy','bridge')
add('Gantry motor end cap',[-8.6,37.35,2.2],[-8.25,38.45,4.5],'gold','bridge')
for z in [2.5,3.3,4.1]:add('Motor cooling rib',[-11.1,37.4,z-.12],[-11,38.4,z+.12],'steel','bridge')
add('Drive motor bracket',[-10.8,37.5,1.2],[-9.4,38,2.1],'gold','bridge')
group('carriage',parent='bridge'); group('claw',(0,32,0),'carriage');group('cable',(0,36,0),'carriage')
add('Carriage top saddle',[-2.2,37,-1.1],[2.2,37.5,1.1],'dark','carriage')
for z in [-1.3,1.3]:add('Carriage rail clamp',[-1.5,35.8,z-.2],[1.5,37.2,z+.2],'gold','carriage')
group('carriage_roller',(0,36.8,-.9),'carriage')
add('Carriage drive roller',[-.55,36.25,-1.25],[.55,37.35,-.55],'steel','carriage_roller')
add('Carriage drive stripe',[-.16,36.24,-1.3],[.16,37.36,-1.25],'gold','carriage_roller')
add('Motor housing',[-2,35,-1.8],[2,36.5,1.8],'dark','carriage');add('Motor trim',[-1.7,35.2,-1.9],[1.7,36.1,-1.8],'gold','carriage')
add('Hoist cable',[-.22,32,-.22],[.22,36,.22],'dark','cable')
add('Claw hub',[-1.7,31.4,-1.7],[1.7,33,1.7],'gold','claw');add('Hub cap',[-1.2,33,-1.2],[1.2,33.5,1.2],'pearl','claw')
for s in [-1,1]:
 n='finger_'+str(s);group(n,(s*1.4,32,0),'claw')
 x=s*2.4;add('Articulated jaw',[x-.45,28.6,-.55],[x+.45,32,.55],'pearl',n)
 add('Grip tip',[min(x,s*1.3)-.3,28.4,-.65],[max(x,s*1.3)+.3,29.1,.65],'gold',n)
 track(n,'rotation',[[0,[0,0,s*20]],[1,[0,0,s*20]],[2.2,[0,0,s*20]],[2.6,[0,0,-s*12]],[4,[0,0,-s*12]],[4.25,[0,0,s*20]],[6,[0,0,s*20]]])
 track(n,'rotation',[[0,[0,0,s*20]],[12,[0,0,s*20]]],'idle')
group('finger_back',(0,32,1.4),'claw')
add('Rear articulated jaw',[-.55,28.6,1.95],[.55,32,2.85],'pearl','finger_back')
add('Rear grip tip',[-.65,28.4,1.0],[.65,29.1,2.7],'gold','finger_back')
track('finger_back','rotation',[[0,[-20,0,0]],[2.2,[-20,0,0]],[2.6,[12,0,0]],[4,[12,0,0]],[4.25,[-20,0,0]],[6,[-20,0,0]]])
track('finger_back','rotation',[[0,[-20,0,0]],[12,[-20,0,0]]],'idle')
track('carriage','position',[[0,[-6,0,0]],[1,[6,0,0]],[3.4,[6,0,0]],[4,[0,0,0]],[4.7,[0,0,0]],[6,[-6,0,0]]])
track('carriage','position',[[0,[-6,0,0]],[6,[-5,0,0]],[12,[-6,0,0]]],'idle')
for clip in tracks:
 track('bridge','position',[[0,[0,0,0]],[12 if clip=='idle' else 6,[0,0,0]]],clip)
 for n in ['rail_roller_0','rail_roller_1']:track(n,'rotation',[[0,[0,0,0]]],clip)
 track('carriage_roller','rotation',[[t,[0,0,-v[0]*100]] for t,v in tracks[clip]['carriage']['position']],clip)
track('claw','position',[[0,[0,0,0]],[1,[0,0,0]],[2,[0,-7,0]],[2.6,[0,-7,0]],[3.4,[0,0,0]],[6,[0,0,0]]])
track('cable','scale',[[0,[1,1,1]],[1,[1,1,1]],[2,[1,2.75,1]],[2.6,[1,2.75,1]],[3.4,[1,1,1]],[6,[1,1,1]]])
for i,pos in enumerate([(-7,22.5,-7),(0,22.5,-7),(7,22.5,-7),(-7,22.5,6),(0,22.5,7),(7,22.5,6),(6,22.5,0)]):
 n='prize_'+str(i);group(n,pos); src='capsule_'+str(i).zfill(2);origin=rig['groups'][src]['origin'];d=[pos[k]-origin[k] for k in range(3)]
 for b in old:
  if b['group']==src:add('Prize '+b['name'],[b['a'][k]+d[k] for k in range(3)],[b['b'][k]+d[k] for k in range(3)],b['mat'],n,by[b['uuid']])
 if i==6:track(n,'position',[[0,[0,0,0]],[2.6,[0,0,0]],[3.4,[0,7,0]],[4,[-6,7,0]],[4.25,[-6,7,0]],[4.75,[-6,-15.7,0]],[5.2,[-6,-15.7,-12]],[5.75,[-6,-15.7,-12]],[5.76,[-6,-15.7,-12]],[6,[-6,-15.7,-12]]])
# Distinct joystick and claw emblem on the retained fascia.
add('Joystick stem',[-6.3,14.5,-17],[-5.7,16.5,-16],'dark');add('Joystick knob',[-7,16,-17.7],[-5,17.5,-15.7],'gold')
def outline(n):return {'uuid':groups[n]['uuid'],'children':[b['uuid'] for b in boxes if b['group']==n]+[outline(g) for g in groups if groups[g]['parent']==n]}
animations=[]
for clip in tracks:
 anim={}
 for g,chs in tracks[clip].items():
  keys=[{'channel':c,'time':t,'interpolation':'linear','data_points':[dict(zip(('x','y','z'),map(str,v)))],'uuid':str(uuid.uuid4())} for c,points in chs.items() for t,v in points]
  anim[groups[g]['uuid']]={'name':g,'type':'bone','keyframes':keys}
 animations.append({'name':'animation.wish_claw.'+clip,'uuid':str(uuid.uuid4()),'loop':'loop' if clip=='idle' else 'hold','length':12 if clip=='idle' else 6,'animators':anim})
bb.update(name='Claw Wish Machine',elements=elems,groups=[{k:v for k,v in g.items() if k!='parent'} for g in groups.values()],outliner=[outline(g) for g in groups if groups[g]['parent'] is None],animations=animations)
for f,obj in [('model.bbmodel',bb),('geometry.json',boxes),('animation-tracks.json',dict(groups=groups,tracks=tracks))]:(out/f).write_text(json.dumps(obj,indent=2))
print('Claw:',len(boxes),'cuboids')
