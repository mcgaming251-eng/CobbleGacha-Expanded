from pathlib import Path
import json,copy,io,base64,numpy as np
from PIL import Image,ImageDraw,ImageFont
R=Path.cwd();ns={'__file__':str(R/'tools/preview-claw-machine.py')};s=(R/'tools/preview-claw-machine.py').read_text();exec(s[:s.index('frames=[]')],ns)
rig=json.loads((R/'art/machines/claw/animation-tracks.json').read_text());runtime=json.loads((R/'src/main/resources/assets/cobbleserverutils/machines/claw.json').read_text());names=list(rig['groups']);frames=[];font=ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf',16)
for frame in range(49):
 im=Image.new('RGB',(900,440),'#101c2c');d=ImageDraw.Draw(im)
 for column,pick in enumerate([0,2,4]):
  ns['tracks']={'idle':rig['tracks']['idle'],'dispense':{n:g['dispense'+str(pick)] for n,g in zip(names,runtime['groups'])}}
  render=ns['render']((300,400),az=25,el=16,scale=6.8,origin=(150,380),clip='dispense',t=frame/8,cutaway=True)
  im.paste(render,(column*300,0),render);d.text((column*300+150,420),'Claw target '+str(pick+1),anchor='mm',font=font,fill='#e9dcb4')
 frames.append(im)
frames[0].save(R.parent.parent/'output/claw-gantry-preview.gif',save_all=True,append_images=frames[1:],duration=125,loop=0)
print('Rendered three different pickup routes')
