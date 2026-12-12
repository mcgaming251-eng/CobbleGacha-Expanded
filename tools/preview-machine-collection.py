from pathlib import Path
import json,io,base64
import numpy as np
from PIL import Image,ImageDraw,ImageFont
R=Path(__file__).resolve().parents[1]
namespace={'__file__':str(R/'tools/preview-claw-machine.py')}
source=(R/'tools/preview-claw-machine.py').read_text();exec(source[:source.index('frames=[]')],namespace)
variants=json.loads((R/'art/machines/variants.json').read_text())
canvas=Image.new('RGB',(1500,1600),'#101c2c');draw=ImageDraw.Draw(canvas)
font=ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf',18)
for i,spec in enumerate(variants):
 d=R/'art/machines'/spec['variant'];bb=json.loads((d/'model.bbmodel').read_text());rig=json.loads((d/'animation-tracks.json').read_text())
 atlas=Image.open(io.BytesIO(base64.b64decode(bb['textures'][0]['source'].split(',')[1]))).convert('RGBA')
 fi={}
 for j,e in enumerate(bb['elements']):
  for side,f in e['faces'].items():
   x,y,X,Y=f['uv'];fi[j,side]=(x,y,X-x,Y-y)
 namespace.update(boxes=json.loads((d/'geometry.json').read_text()),groups=rig['groups'],tracks=rig['tracks'],atlas=atlas,tex=np.array(atlas),faceinfo=fi)
 im=namespace['render']((300,360),az=20,el=10,scale=6,origin=(150,332))
 x=(i%5)*300;y=(i//5)*400;canvas.paste(im,(x,y),im)
 draw.text((x+150,y+370),spec['label'],anchor='mm',font=font,fill='#e9dcb4')
 canvas.save(R.parent.parent/'output/machine-collection-preview.png')
print('Rendered all 20 machines')
