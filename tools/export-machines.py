"""Export the original editable Blockbench machines to cached runtime meshes and inventory models."""
from pathlib import Path
import json, base64, copy

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / 'src/main/resources'
ASSETS = RES / 'assets/cobbleserverutils'
FACES = [('north',[0,1,2,3],[0,0,-1]),('south',[5,4,7,6],[0,0,1]),
         ('west',[4,0,3,7],[-1,0,0]),('east',[1,5,6,2],[1,0,0]),
         ('up',[3,2,6,7],[0,1,0]),('down',[4,5,1,0],[0,-1,0])]

def subtract(rect, cut):
    a,b,A,B = rect; c,d,C,D = cut
    c,d,C,D = max(a,c),max(b,d),min(A,C),min(B,D)
    if C-c <= 1e-7 or D-d <= 1e-7: return [rect]
    return [r for r in [(a,b,c,B),(C,b,A,B),(c,b,C,d),(c,D,C,B)]
            if r[2]-r[0] > 1e-7 and r[3]-r[1] > 1e-7]

def exposed_faces(geometry, index, corners, normal, vertices, uv):
    """Clip buried and coplanar faces once at export, without changing the rig.

    Only pieces with identical animation transforms can occlude one another.
    At coincident outward surfaces, later decorative pieces own the overlap.
    """
    cube = geometry[index]
    axis = next(i for i,n in enumerate(normal) if n)
    axes = [i for i in range(3) if i != axis]
    p = vertices[corners[0]][axis]
    rects = [(cube['a'][axes[0]],cube['a'][axes[1]],cube['b'][axes[0]],cube['b'][axes[1]])]
    for j,other in enumerate(geometry):
        if j == index or other['group'] != cube['group'] or other['mat'] == 'glass': continue
        lo,hi = other['a'][axis],other['b'][axis]
        outside = p + normal[axis]*1e-6
        buried = lo < outside < hi
        coincident = abs(p - (hi if normal[axis] > 0 else lo)) < 1e-7 and j > index
        if not (buried or coincident): continue
        cut = (other['a'][axes[0]],other['a'][axes[1]],other['b'][axes[0]],other['b'][axes[1]])
        rects = [piece for rect in rects for piece in subtract(rect,cut)]
    original = [vertices[i] for i in corners]
    u,v,U,V = uv
    original_uv = [(U,V),(u,V),(u,v),(U,v)] if normal[1] == 0 else [(u,V),(U,V),(U,v),(u,v)]
    # UV interpolation follows the original quad, including flipped face axes.
    result = []
    for a,b,A,B in rects:
        points = []
        for point in original:
            q = list(point)
            q[axes[0]] = a if point[axes[0]] == cube['a'][axes[0]] else A
            q[axes[1]] = b if point[axes[1]] == cube['a'][axes[1]] else B
            points.append(q)
        tex = []
        e1 = [original[1][k]-original[0][k] for k in range(3)]
        e2 = [original[3][k]-original[0][k] for k in range(3)]
        for q in points:
            t = sum((q[k]-original[0][k])*e1[k] for k in range(3))/sum(x*x for x in e1)
            s = sum((q[k]-original[0][k])*e2[k] for k in range(3))/sum(x*x for x in e2)
            tex.extend([original_uv[0][k]+t*(original_uv[1][k]-original_uv[0][k])+s*(original_uv[3][k]-original_uv[0][k]) for k in range(2)])
        result.append({'vertices':[n/16 for q in points for n in q], 'uv':[n/1024 for n in tex], 'normal':normal})
    return result

def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, separators=(',', ':')), encoding='utf-8')

catalog = json.loads((ROOT/'art/machines/variants.json').read_text())
for spec in catalog:
    variant, block = spec['variant'], spec['block']
    source = ROOT / 'art/machines' / variant
    bb = json.loads((source/'model.bbmodel').read_text(encoding='utf-8'))
    geometry = json.loads((source/'geometry.json').read_text(encoding='utf-8'))
    rig = json.loads((source/'animation-tracks.json').read_text(encoding='utf-8'))
    clips = []
    for pick in range(7):
        clip = copy.deepcopy(rig['tracks']['dispense'])
        if spec['base'] == 'claw':
            target = rig['groups']['prize_'+str(pick)]['origin']
            motion = copy.deepcopy(clip['prize_6'])
            for t, pos in motion['position']:
                blend = max(0,min(1,(t-3.4)/.6))
                pos[0] += (6-target[0])*blend
                pos[2] += -target[2]*blend
            clip['prize_6'] = {}
            clip['prize_'+str(pick)] = motion
            for t,pos in clip['carriage']['position']:
                if 1 <= t <= 3.4: pos[0],pos[2] = target[0],target[2]
            # Bridge handles depth; the carriage remains attached and handles width.
            clip['bridge'] = {'position': [[t,[0,0,pos[2]]] for t,pos in clip['carriage']['position']]}
            for roller in ['rail_roller_0','rail_roller_1']:
                clip[roller] = {'rotation': [[t,[-pos[2]*100,0,0]] for t,pos in clip['carriage']['position']]}
            clip['carriage_roller'] = {'rotation': [[t,[0,0,-pos[0]*100]] for t,pos in clip['carriage']['position']]}
            for t,pos in clip['carriage']['position']: pos[2] = 0
        clips.append(clip)
    groups = list(rig['groups']); indices = {name:i for i,name in enumerate(groups)}
    runtime = {'groups':[], 'cubes':[]}
    for name in groups:
        group = rig['groups'][name]
        runtime['groups'].append({'parent':indices.get(group['parent'],-1),
            'pivot':[v/16 for v in group['origin']], 'idle':rig['tracks']['idle'].get(name,{}),
            **{'dispense'+str(i):clips[i].get(name,{}) for i in range(7)}})
    elements = {e['uuid']:e for e in bb['elements']}
    inventory = []
    delivery = [c for c in geometry if c['group']=='delivery_capsule']
    prizes = [[c for c in geometry if c['group']=='capsule_'+str(i).zfill(2)] for i in range(7)]
    for index,cube in enumerate(geometry):
        element = elements[cube['uuid']]
        x,y,z = cube['a']; X,Y,Z = cube['b']
        vertices = [(x,y,z),(X,y,z),(X,Y,z),(x,Y,z),(x,y,Z),(X,y,Z),(X,Y,Z),(x,Y,Z)]
        faces = []
        for side, corners, normal in FACES:
            u,v,U,V = element['faces'][side]['uv']
            pieces = exposed_faces(geometry,index,corners,normal,vertices,[u,v,U,V])
            if cube['name'].endswith(' marquee') and side == 'north':
                for piece in pieces: piece['lcd'] = True
            if cube['group'] == 'delivery_capsule':
                slot = delivery.index(cube)
                for piece in pieces:
                    piece['uvChoices'] = []
                    for candidates in prizes:
                        alt = elements[candidates[slot]['uuid']]['faces'][side]['uv']
                        mapped = []
                        for k in range(0,len(piece['uv']),2):
                            tu=(piece['uv'][k]*1024-u)/(U-u); tv=(piece['uv'][k+1]*1024-v)/(V-v)
                            mapped.extend([(alt[0]+tu*(alt[2]-alt[0]))/1024,(alt[1]+tv*(alt[3]-alt[1]))/1024])
                        piece['uvChoices'].append(mapped)
            faces.extend(pieces)
            # Use the same exposed mesh for baked inventory items, too.
            if cube['mat'] != 'glass':
                for face in pieces:
                    points = [face['vertices'][k:k+3] for k in range(0,12,3)]
                    low = [min(q[k] for q in points)*8+(8 if k != 1 else 0) for k in range(3)]
                    high = [max(q[k] for q in points)*8+(8 if k != 1 else 0) for k in range(3)]
                    us,vs = face['uv'][::2],face['uv'][1::2]
                    inventory.append({'from':low,'to':high,'faces':{side:{'texture':'#machine',
                        'uv':[n*16 for n in [min(us),min(vs),max(us),max(vs)]]}}})
        runtime['cubes'].append({'group':indices[cube['group']], 'glass':cube['mat']=='glass',
                                 'emissive':(cube['mat'].startswith('neon') or any(word in cube['name'].lower() for word in ('marquee','lantern','light','illuminated','sign '))), 'faces':faces})
    write(ASSETS/'machines'/f'{variant}.json', runtime)
    texture = ASSETS/'textures/block'/f'{block}.png'; texture.parent.mkdir(parents=True,exist_ok=True)
    texture.write_bytes(base64.b64decode(bb['textures'][0]['source'].split(',',1)[1]))
    write(ASSETS/'models/item'/f'{block}.json', {'textures':{'machine':f'cobbleserverutils:block/{block}', 'particle':f'cobbleserverutils:block/{block}'},
        'elements':inventory, 'display':{'gui':{'rotation':[25,225,0],'translation':[0,-3,0],'scale':[.7,.7,.7]},
        'ground':{'translation':[0,3,0],'scale':[.35,.35,.35]},
        'fixed':{'translation':[0,-3,0],'scale':[.55,.55,.55]},
        'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,2.5,0],'scale':[.25,.25,.25]},
        'firstperson_righthand':{'rotation':[0,45,0],'translation':[0,0,0],'scale':[.4,.4,.4]}}})
    write(ASSETS/'models/block'/f'{block}.json', {'textures':{'particle':f'cobbleserverutils:block/{block}'},'elements':[]})
    write(ASSETS/'blockstates'/f'{block}.json', {'variants':{'':{'model':f'cobbleserverutils:block/{block}'}}})
    write(RES/'data/cobbleserverutils/loot_table/blocks'/f'{block}.json', {
        'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':f'cobbleserverutils:{block}'}],
        'conditions':[{'condition':'minecraft:survives_explosion'}, {'condition':'minecraft:block_state_property',
        'block':f'cobbleserverutils:{block}','properties':{'part':'0'}}]}]})

lang = ASSETS/'lang/en_us.json'
values = json.loads(lang.read_text(encoding='utf-8'))
values.update({'block.cobbleserverutils.wish_machine_claw':'Claw Wish Machine','block.cobbleserverutils.wish_machine':'Classic Wish Machine',
               'block.cobbleserverutils.wish_machine_neon':'Neon Tech Wish Machine',
               'tooltip.cobbleserverutils.wish_machine.space':'Requires a clear 2 x 2 area, 3 blocks tall.',
               'tooltip.cobbleserverutils.wish_machine.preview':'Rear lower vent: setup/service. Front: play/collect. Sneak-use: rewards and rates.'})
values.update({'block.cobbleserverutils.'+v['block']:v['label'] for v in catalog})
write(lang,values)
print('Exported all twenty machines, textures, item models and anchor-only loot. No crafting recipes.')
