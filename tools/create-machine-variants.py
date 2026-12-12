from pathlib import Path
import json,copy,base64,io
import numpy as np
from PIL import Image
R=Path(__file__).resolve().parents[1]
# Cabinet palettes retain the existing texture shading and leave prize colours intact.
themes=[('classic','Classic','#e8e7df','#263e59','#bd9450'),('neon','Neon Tech','#d4e4e9','#233345','#6be6e0'),('solar','Solar','#f3e1b1','#6b3729','#efb74c'),('lunar','Lunar','#ded9ef','#393450','#a69bd7'),('verdant','Verdant','#dce8cf','#24483e','#79ba7c'),('glacial','Glacial','#e5f2f4','#294c6a','#77cce8'),('rose','Rose','#f4dce2','#66384d','#d991ae'),('crimson','Crimson','#ddd4d0','#642e35','#d65d62'),('obsidian','Obsidian','#9da6b2','#1e2430','#b6a16c'),('copper','Copper','#e6d6bd','#354c4c','#c98c59')]
manifest=[]
for claw in [False,True]:
 for key,label,pearl,navy,gold in themes:
  name=('claw' if key=='classic' else 'claw_'+key) if claw else key
  block=('wish_machine_claw' if key=='classic' else 'wish_machine_claw_'+key) if claw else ('wish_machine' if key=='classic' else 'wish_machine_'+key)
  source='claw' if claw else ('neon' if key=='neon' else 'classic')
  manifest.append(dict(variant=name,block=block,label=label+(' Claw Machine' if claw else ' Wish Machine'),base=source))
  if name in ['classic','neon','claw']:continue
  d=R/'art/machines'/source;out=R/'art/machines'/name;out.mkdir(exist_ok=True)
  bb=json.loads((d/'model.bbmodel').read_text());geom=json.loads((d/'geometry.json').read_text());rig=json.loads((d/'animation-tracks.json').read_text())
  im=Image.open(io.BytesIO(base64.b64decode(bb['textures'][0]['source'].split(',')[1]))).convert('RGBA');a=np.array(im);original=a.copy(); by={e['uuid']:e for e in bb['elements']}
  colors={'pearl':pearl,'white':pearl,'navy':navy,'dark':navy,'gold':gold,'lightgold':gold,'panel':pearl,'steel':gold}
  # Avoid recolouring shared capsule UVs in the claw source.
  protected=np.zeros(a.shape[:2],bool)
  for b in geom:
   if b['group'].startswith(('prize_','capsule_')) or b['group']=='delivery_capsule':
    for f in by[b['uuid']]['faces'].values():
     x,y,X,Y=map(int,f['uv']);protected[y:Y,x:X]=True
  for b in geom:
   if b['group'].startswith(('prize_','capsule_')) or b['group']=='delivery_capsule' or b['mat'] not in colors:continue
   rgb=np.array([int(colors[b['mat']][i:i+2],16) for i in (1,3,5)])
   for f in by[b['uuid']]['faces'].values():
    x,y,X,Y=map(int,f['uv']);tile=original[y:Y,x:X,:3].astype(float);shade=tile.mean(axis=2);shade-=np.median(shade)
    result=np.clip(rgb+shade[:,:,None],0,255).astype('uint8');mask=~protected[y:Y,x:X];a[y:Y,x:X,:3][mask]=result[mask]
  buf=io.BytesIO();Image.fromarray(a).save(buf,format='PNG');bb['textures'][0]['source']='data:image/png;base64,'+base64.b64encode(buf.getvalue()).decode();bb['name']=manifest[-1]['label']
  for f,v in [('model.bbmodel',bb),('geometry.json',geom),('animation-tracks.json',rig)]:(out/f).write_text(json.dumps(v))
(R/'art/machines/variants.json').write_text(json.dumps(manifest,indent=2))
# Shared loader catalog keeps IDs and counts identical.
rows=',\n        '.join('new Variant("'+v['block']+'", "'+v['variant']+'", '+str(v['base']=='claw').lower()+')' for v in manifest)
(R/'src/main/java/com/cobbleserverutils/machine/MachineVariants.java').write_text('''package com.cobbleserverutils.machine;
public final class MachineVariants {
    public record Variant(String id, String model, boolean claw) {}
    public static final Variant[] ALL = {
        '''+rows+'''
    };
    public static Variant find(String id) {
        for (Variant v : ALL) if (v.id().equals(id)) return v;
        return ALL[0];
    }
    private MachineVariants() {}
}
''')
print('Prepared',len(manifest),'machine finishes')
