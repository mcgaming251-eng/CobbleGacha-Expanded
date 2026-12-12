"""Hand-drawn atlas panels and block-built ornaments, separate from recolour generation."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import json,io,base64,copy,uuid,math
R=Path(__file__).resolve().parents[1]
catalog=json.loads((R/'art/machines/variants.json').read_text())
font=ImageFont.truetype('C:/Windows/Fonts/consolab.ttf',12)
small=ImageFont.truetype('C:/Windows/Fonts/consolab.ttf',8)
themes={
 'neon':('ARCADE','INSERT / PLAY','#102a37','#66f1e0','#f1a4df'),
 'solar':('SUN TEMPLE','SOLAR RESERVE','#572719','#ffcf65','#ffefb1'),
 'lunar':('MOONLIGHT','MIDNIGHT CLUB','#25233e','#c6b4ff','#f6eacc'),
 'verdant':('BOTANICA','GROW / DISCOVER','#173a2b','#80cb74','#f1df96'),
 'glacial':('POLAR','ICE STATION','#173b58','#87e5f1','#e6faff'),
 'rose':('SAKURA','BLOOM / WISH','#562e48','#f5a7c4','#fff0d7'),
 'crimson':('CHERRY POP','FRESH PICKS','#4d1c32','#ef4665','#a5d77d'),
 'obsidian':('ORBIT','DEEP SPACE 07','#101526','#8f9ce9','#f6dc94'),
 'copper':('CLOCKWORK','CAPSULE WORKS','#223c3b','#df9a5b','#f3deb4'),
}

def emblem(key,size=48):
 im=Image.new('RGBA',(48,48));d=ImageDraw.Draw(im)
 _,_,bg,accent,light=themes[key]
 if key=='crimson':
  d.line([(13,28),(21,10),(34,26)],fill=light,width=3)
  d.polygon([(21,11),(28,5),(37,7),(29,13)],fill='#76af62')
  for x,y in [(12,31),(33,32)]:
   d.ellipse((x-8,y-8,x+8,y+8),fill='#a51e42');d.ellipse((x-7,y-8,x+6,y+5),fill=accent)
   d.rectangle((x-4,y-5,x-2,y-2),fill='#ffd7d8')
 elif key=='obsidian':
  d.ellipse((12,13,35,36),fill=accent);d.arc((15,15,32,34),190,280,fill=light,width=2)
  d.line([(3,33),(15,32),(34,22),(44,14)],fill=light,width=3)
  for x,y in [(7,9),(39,37),(35,6)]:d.line((x-2,y,x+2,y),fill=light);d.line((x,y-2,x,y+2),fill=light)
 elif key=='lunar':
  d.ellipse((7,6,38,39),fill=light);d.ellipse((19,3,43,31),fill=bg)
  d.polygon([(35,24),(37,29),(42,31),(37,33),(35,38),(33,33),(28,31),(33,29)],fill=accent)
 elif key=='solar':
  for i in range(8):
   a=i*math.pi/4;d.line((24+15*math.cos(a),24+15*math.sin(a),24+21*math.cos(a),24+21*math.sin(a)),fill=light,width=3)
  d.ellipse((12,12,36,36),fill=accent);d.ellipse((17,17,31,31),outline=bg,width=2)
 elif key=='verdant':
  d.line((23,41,23,9),fill=light,width=3)
  for y in [15,26]:
   d.polygon([(22,y+8),(7,y+3),(5,y-5),(16,y-3)],fill=accent)
   d.polygon([(25,y+5),(39,y-1),(42,y-9),(30,y-6)],fill='#b6e58c')
 elif key=='glacial':
  for i in range(6):
   a=i*math.pi/3;x=24+20*math.cos(a);y=24+20*math.sin(a);d.line((24,24,x,y),fill=light,width=2)
   for s in [-1,1]:
    bx=24+12*math.cos(a);by=24+12*math.sin(a);d.line((bx,by,bx+7*math.cos(a+s*.7),by+7*math.sin(a+s*.7)),fill=accent,width=2)
  d.rectangle((21,21,27,27),fill=light)
 elif key=='rose':
  # Five individually notched petals; a cluster of stamens instead of a dark eye.
  for i in range(5):
   a=i*math.pi*2/5-math.pi/2
   def point(rad,tan):return (24+rad*math.cos(a)-tan*math.sin(a),24+rad*math.sin(a)+tan*math.cos(a))
   d.polygon([point(2,0),point(9,-7),point(17,-8),point(21,-4),point(17,0),point(21,4),point(17,8),point(9,7)],fill=accent)
   d.line([point(6,0),point(13,-2)],fill='#ffd4e5',width=2)
   d.line([point(1,0),point(7,0)],fill='#f7dd94',width=1)
   x,y=point(7,0);d.rectangle((x-1,y-1,x+1,y+1),fill='#fff0b7')
  d.rectangle((22,22,25,25),fill='#edc66c')
 elif key=='copper':
  for i in range(8):
   a=i*math.pi/4;x=24+16*math.cos(a);y=24+16*math.sin(a);d.rectangle((x-4,y-4,x+4,y+4),fill=accent)
  d.ellipse((9,9,39,39),fill=accent);d.ellipse((15,15,33,33),fill=bg);d.ellipse((21,21,27,27),fill=light)
 else:
  # An arcade joystick and two buttons, with a sturdy sloped control deck.
  d.polygon([(7,29),(34,29),(43,36),(43,42),(5,42),(5,35)],fill='#217f8c')
  d.polygon([(7,29),(34,29),(43,36),(5,36)],fill=accent)
  d.rectangle((5,37,42,39),fill='#c7fff3')
  d.ellipse((10,29,23,34),fill=bg)
  d.rectangle((15,16,18,30),fill='#e1fff7')
  d.ellipse((10,6,23,19),fill='#ea70ac')
  d.rectangle((12,8,16,10),fill='#ffe1f0')
  d.ellipse((27,29,32,32),fill='#f6d77b');d.ellipse((34,32,39,35),fill='#f59dca')
 return im.resize((size,size),Image.Resampling.NEAREST)

for spec in catalog:
 name=spec['variant'];key=name.removeprefix('claw_')
 if name in ['classic','neon','claw']:continue
 title,subtitle,bg,accent,light=themes[key]
 p=R/'art/machines'/name;bb=json.loads((p/'model.bbmodel').read_text());geom=json.loads((p/'geometry.json').read_text())
 atlas=Image.open(io.BytesIO(base64.b64decode(bb['textures'][0]['source'].split(',')[1]))).convert('RGBA')
 # Unused strip below original UV islands; no atlas expansion and no capsule edits.
 side=Image.new('RGBA',(128,96),bg);d=ImageDraw.Draw(side)
 d.rectangle((2,2,125,93),outline=accent,width=2);d.rectangle((6,6,121,89),outline=light)
 if key=='obsidian':
  for i in range(24):
   x=(i*37+11)%114+7;y=(i*19+7)%72+7;d.point((x,y),fill=light)
  d.line([(13,23),(30,12),(42,24),(60,15)],fill=accent,width=1)
 elif key=='crimson':
  for x in range(8,121,8):d.rectangle((x,78,x+3,83),fill=light)
 elif key=='verdant':
  for x in [10,117]:d.line((x,12,x,76),fill=accent,width=2)
 elif key=='glacial':
  d.polygon([(8,75),(29,53),(40,65),(63,42),(94,76),(120,57),(120,86),(8,86)],fill='#43738c')
 elif key=='rose':
  d.line([(10,69),(26,52),(88,23),(116,14)],fill=light,width=2)
 elif key=='copper':
  for x in [11,116]:
   for y in [11,84]:d.rectangle((x-2,y-2,x+2,y+2),fill=light)
 elif key=='solar':
  for y in [16,77]:d.line((10,y,118,y),fill=accent,width=2)
 elif key=='lunar':d.arc((10,10,118,83),0,180,fill=accent,width=2)
 else:
  for x in range(10,120,12):d.line((x,77,x,85-(x%3)),fill=accent,width=3)
 side.alpha_composite(emblem(key,56),(36,7 if key=='neon' else 13));d.text((64,64 if key=='neon' else 72),title,font=font,fill=light,anchor='mm')
 atlas.paste(side,(0,924))
 sign=Image.new('RGBA',(192,24),bg);ds=ImageDraw.Draw(sign);ds.rectangle((0,0,191,23),outline=accent,width=2);ds.text((96,12),title,font=font,fill=light,anchor='mm');atlas.paste(sign,(132,924))
 # Seamless LCD strip: duplicate one period so the renderer can slide a UV window.
 lcd=Image.new('RGBA',(192,24),bg)
 art=emblem(key,22)
 art.putalpha(art.getchannel('A').point(lambda a:int(a*.40)))
 for x in [4,45,126,166]:lcd.alpha_composite(art,(x,1))
 ld=ImageDraw.Draw(lcd)
 for y in range(3,23,3):ld.line((0,y,191,y),fill=(*Image.new('RGB',(1,1),bg).getpixel((0,0)),255),width=1)
 ld.text((97,13),title,font=font,fill='#07131e',anchor='mm',stroke_width=1)
 ld.text((96,12),title,font=font,fill=light,anchor='mm')
 ld.line((0,0,191,0),fill=accent);ld.line((0,23,191,23),fill=accent)
 strip=Image.new('RGBA',(384,24));strip.paste(lcd,(0,0));strip.paste(lcd,(192,0))
 lcdpath=R/'src/main/resources/assets/cobbleserverutils/textures/block'/('lcd_'+name+'.png')
 lcdpath.parent.mkdir(parents=True,exist_ok=True);strip.save(lcdpath)
 panel=Image.new('RGBA',(192,24),bg);dp=ImageDraw.Draw(panel);dp.text((96,12),subtitle,font=small,fill=light,anchor='mm');atlas.paste(panel,(132,952))
 # Palette squares for raised emblems and cabinet additions.
 palette=[bg,accent,light,'#79b96a','#b5284b','#ff637a','#d4ecff']
 for i,c in enumerate(palette):ImageDraw.Draw(atlas).rectangle((340+i*8,924,347+i*8,931),fill=c)
 by={e['uuid']:e for e in bb['elements']};sample=next(iter(by.values()));body=next(g for g in bb['groups'] if g['name']=='body')
 def remove(names):
  ids={g['uuid'] for g in geom if any(n in g['name'] for n in names)}
  geom[:]=[g for g in geom if g['uuid'] not in ids];bb['elements'][:]=[e for e in bb['elements'] if e['uuid'] not in ids]
  def prune(node):
   if isinstance(node,dict):node['children']=[n for n in node['children'] if not isinstance(n,str) or n not in ids];[prune(n) for n in node['children']]
  for node in bb['outliner']:prune(node)
 def add(n,a,b,c=1,uv=None,art_face=None):
  uid=str(uuid.uuid4());e=copy.deepcopy(sample);e.update(name=n,uuid=uid,origin=[0,0,0],**{'from':a,'to':b})
  for side_name,face in e['faces'].items():face['uv']=uv if uv and (art_face is None or side_name == art_face) else [340+c*8,924,347+c*8,931]
  bb['elements'].append(e);geom.append(dict(name=n,a=a,b=b,mat='theme',group='body',uuid=uid))
  def insert(node):
   if isinstance(node,dict):
    if node['uuid']==body['uuid']:node['children'].append(uid);return True
    return any(insert(ch) for ch in node['children'])
   return False
  for node in bb['outliner']:
   if insert(node):break
 remove(['Sign ','Star horizontal','Star vertical','Crown light','Crown jewel'])
 add(title+' marquee',[-12,40.4,-15.7],[12,43.4,-15.35],uv=[132,924,324,948],art_face='north')
 for s in [-1,1]:
  # Raised side artwork is outside the cabinet surface, with a visible frame.
  a,b=sorted([s*15.0,s*15.5]);add(title+' side plaque',[a,4,-10],[b,17,10],0)
  a,b=sorted([s*15.45,s*15.85]);add(title+' illustrated side',[a,4.5,-8],[b,16.5,8],uv=[0,924,128,1020],art_face='west' if s<0 else 'east')
 add('Collection theme badge',[-7,3.0,-14.9],[7,4.4,-14.65],uv=[132,952,324,976])
 # A raised, pixel-stepped crest changes the roof silhouette (row runs keep face count modest).
 logo=emblem(key,18);pixels=logo.load()
 for y in range(18):
  x=0
  while x<18:
   col=pixels[x,y]
   if col[3]==0:x+=1;continue
   end=x+1
   while end<18 and pixels[end,y]==col:end+=1
   # Each colour has a tiny reserved atlas swatch.
   hexcol='#%02x%02x%02x'%col[:3]
   if hexcol not in palette:
    palette.append(hexcol);i=len(palette)-1;ImageDraw.Draw(atlas).rectangle((340+i*8,924,347+i*8,931),fill=hexcol)
   add(title+' roof crest',[(x-9)*.27,43.1+(17-y)*.27,-8],[(end-9)*.27,43.1+(18-y)*.27,-6.8],palette.index(hexcol));x=end
 # Recessed chamber lamps and segmented marquee trim, clear of the moving gantry.
 for side in [-1,1]:
  add('Illuminated chamber strip',[side*11.9-.18,24,-13.6],[side*11.9+.18,36,-13.2],2)
 for i in range(8):
  add('Marquee chase light '+str(i),[-11.5+i*3,39.8,-15.8],[-10.2+i*3,40.1,-15.4],1)
 # Physical theme-specific trim, all within the original 2 x 2 x 3 footprint.
 if key=='crimson':
  for i in range(10):add('Candy striped canopy',[-15+i*3,39.3,-16.12],[-12+i*3,40.35,-16.02],2 if i%2 else 5)
 elif key=='obsidian':
  for s in [-1,1]:
   add('Orbital fin',[s*11-1,43,-9],[s*11+1,47,4],1)
   add('Thruster housing',[s*12-1,3,-15.8],[s*12+1,8,-14.7],0)
   add('Thruster light',[s*12-.6,3.5,-15.9],[s*12+.6,6,-15.8],6)
 elif key=='verdant':
  for s in [-1,1]:
   for i in range(4):add('Climbing leaf',[s*13-.7,23+i*3.4,-14.5],[s*13+.7,24.6+i*3.4,-14.2],3)
   add('Roof planter',[s*10-2,44,3],[s*10+2,45.3,7],0)
   for i in range(3):add('Sprout',[s*10-1.6+i,45.3,4],[s*10-1+i,46.5+i*.5,6],3)
 elif key=='glacial':
  for i,h in enumerate([1,2.3,1.6,3,1.4,2.5]):add('Hanging icicle',[-11+i*4,39-h,-14.8],[-10+i*4,39,-14.1],6)
 elif key=='solar':
  for s in [-1,1]:
   for i in range(3):add('Temple roof steps',[s*10-2,43+i*.8,-5+i],[s*10+2,43.8+i*.8,6-i],1 if i%2==0 else 2)
 elif key=='lunar':
  for s in [-1,1]:
   add('Observatory pedestal',[s*11-2,43,0],[s*11+2,44.2,4],0)
   add('Moon lantern',[s*11-1,44.2,1],[s*11+1,46.6,3],2)
 elif key=='rose':
  for s in [-1,1]:
   add('Ribbon upright',[s*13-.4,21,-14.4],[s*13+.4,38,-14.1],1)
   for i in range(3):add('Petal roof trim',[s*10-2.5+i,44+i*.4,1+i],[s*10+2.5-i,44.8+i*.4,6-i],1 if i!=1 else 2)
 elif key=='copper':
  for s in [-1,1]:
   add('Copper exhaust',[s*11-1,43,3],[s*11+1,47,5],1)
   add('Exhaust cap',[s*11-1.4,46.5,2.6],[s*11+1.4,47.3,5.4],0)
   for y in [22,27,32,37]:add('Riveted pillar band',[s*13-1.1,y,-14.4],[s*13+1.1,y+.7,-14.05],1)
 else:
  for s in [-1,1]:add('Arcade light tower',[s*11-1,43,2],[s*11+1,47,4],1)
 buf=io.BytesIO();atlas.save(buf,format='PNG');bb['textures'][0]['source']='data:image/png;base64,'+base64.b64encode(buf.getvalue()).decode()
 for file,data in [('model.bbmodel',bb),('geometry.json',geom)]:(p/file).write_text(json.dumps(data))
 print(name,title,len(geom),'cuboids')
