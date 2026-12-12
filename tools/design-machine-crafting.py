"""Authored pixel texture, exact crafting recipes and original procedural arcade audio."""
from pathlib import Path
from PIL import Image, ImageDraw
import numpy as np
import json, wave, subprocess, shutil, tempfile

ROOT=Path(__file__).resolve().parents[1]
RES=ROOT/'src/main/resources'
ART=RES/'assets/cobbleserverutils'

def write(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,indent=2)+'\n',encoding='utf-8')

def board():
    im=Image.new('RGBA',(64,64));d=ImageDraw.Draw(im)
    d.rectangle((17,5,46,58),fill='#112e2c')
    d.rectangle((18,6,45,57),fill='#246546')
    d.rectangle((19,7,44,56),fill='#39845b')
    d.line((19,7,44,7),fill='#72b081');d.line((19,7,19,56),fill='#579969')
    d.rectangle((21,13,42,53),fill='#2a704e')
    # Twenty plated edge contacts on either side, like a Pico board.
    for y in range(13,53,2):
        for x in (15,45):
            d.rectangle((x,y,x+3,y),fill='#b8a46c');d.point((x,y),fill='#f3dda0')
        d.line((19,y,21,y),fill='#82a16c');d.line((42,y,44,y),fill='#82a16c')
    # USB socket, dark opening and metal shell.
    d.rectangle((25,3,38,12),fill='#24353e');d.rectangle((25,3,38,5),fill='#e1e6e2')
    d.rectangle((26,6,37,11),fill='#9caeb2');d.rectangle((27,4,36,7),fill='#465b65')
    d.line((28,5,35,5),fill='#172630');d.line((26,11,37,11),fill='#e3e9df')
    # Copper traces stay aligned to the pixel grid.
    for points in [[(22,17),(27,17),(27,21)],[(40,17),(36,17),(36,21)],[(22,43),(26,43),(26,38)],[(41,44),(37,44),(37,38)],[(22,48),(30,48),(30,44)],[(41,23),(39,23),(39,27)]]:
        d.line(points,fill='#65a477',width=1)
    # Main controller, its contacts and highlight bevel.
    for n in range(26,38,2):
        d.line((23,n,25,n),fill='#c4ccbd');d.line((38,n,40,n),fill='#c4ccbd')
        d.line((n,23,n,25),fill='#c4ccbd');d.line((n,38,n,40),fill='#c4ccbd')
    d.rectangle((25,25,38,38),fill='#16242b');d.rectangle((26,26,37,37),fill='#303d43')
    d.line((26,26,37,26),fill='#536066');d.point((28,28),fill='#c4d5c9')
    d.line((29,33,34,33),fill='#81938b');d.line((29,35,32,35),fill='#60736e')
    # Crystal, passive components, BOOTSEL switch and a small power LED.
    d.rectangle((29,43,36,46),fill='#b5c4bf');d.line((30,43,35,43),fill='#e5e8db')
    d.rectangle((22,19,24,23),fill='#c3c3a2');d.rectangle((40,18,42,21),fill='#d0caa7')
    d.rectangle((28,15,35,19),fill='#b8c7bd');d.rectangle((30,15,33,18),fill='#30413b')
    d.rectangle((40,49,42,51),fill='#a8ef8e');d.point((40,49),fill='#e3ffd3')
    # Four plated mounting holes, with actual transparent centers.
    for x,y in [(21,9),(42,9),(21,54),(42,54)]:
        d.rectangle((x-1,y-1,x+1,y+1),fill='#d4c58c');d.point((x,y),fill=(0,0,0,0))
    path=ART/'textures/item/raspberry_pi_pico_board.png';path.parent.mkdir(parents=True,exist_ok=True);im.save(path)
    preview=ROOT/'output/pico-board-preview.png';preview.parent.mkdir(exist_ok=True)
    bg=Image.new('RGBA',(256,256),'#142332');bg.alpha_composite(im.resize((256,256),Image.Resampling.NEAREST));bg.save(preview)
    write(ART/'models/item/raspberry_pi_pico_board.json',{'parent':'minecraft:item/generated','textures':{'layer0':'cobbleserverutils:item/raspberry_pi_pico_board'}})

def recipes():
    root=RES/'data/cobbleserverutils/recipe'
    def shaped(name,pattern,keys,result):
        write(root/(name+'.json'),{'type':'minecraft:crafting_shaped','category':'redstone','pattern':pattern,'key':{k:{'item':v} for k,v in keys.items()},'result':{'id':'cobbleserverutils:'+result,'count':1}})
    shaped('raspberry_pi_pico_board',['GGG','AQA','RRR'],{'G':'minecraft:glass','A':'minecraft:gold_ingot','Q':'minecraft:quartz','R':'minecraft:redstone'},'raspberry_pi_pico_board')
    shaped('wish_machine',['BLB','GPG','III'],{'B':'minecraft:iron_bars','L':'minecraft:redstone_lamp','G':'minecraft:glass','P':'cobbleserverutils:raspberry_pi_pico_board','I':'minecraft:iron_block'},'wish_machine')
    write(root/'machine_crafting.json',{'type':'cobbleserverutils:machine_crafting','category':'redstone'})
    for name,ingredient in [('raspberry_pi_pico_board','minecraft:quartz'),('wish_machine','cobbleserverutils:raspberry_pi_pico_board')]:
        write(RES/f'data/cobbleserverutils/advancement/recipes/redstone/{name}.json',{'parent':'minecraft:recipes/root','criteria':{'has_ingredient':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':ingredient}]}},'has_the_recipe':{'trigger':'minecraft:recipe_unlocked','conditions':{'recipe':'cobbleserverutils:'+name}}},'requirements':[['has_ingredient','has_the_recipe']],'rewards':{'recipes':['cobbleserverutils:'+name]}})

def audio():
    rate=24000;rng=np.random.default_rng(3501)
    def tone(f,duration,amp=.3):
        t=np.arange(int(rate*duration))/rate;env=np.minimum(t/.008,1)*np.minimum((duration-t)/.035,1)
        return np.sin(2*np.pi*f*t)*env*amp
    def sequence(notes,gap=.025):
        return np.concatenate([np.concatenate([tone(f,d,.23),np.zeros(int(rate*gap))]) for f,d in notes])
    t=np.arange(int(rate*.72))/rate
    motor=(np.sin(2*np.pi*(105*t+35*t*t))*.10+np.sin(2*np.pi*210*t)*.045+rng.normal(0,.018,t.size))*(np.sin(np.pi*np.arange(t.size)/t.size)**.5)
    tdrop=np.arange(int(rate*.33))/rate
    drop=(np.sin(2*np.pi*(150*tdrop-95*tdrop**2))*.32+rng.normal(0,.065,tdrop.size))*np.exp(-tdrop*15)
    token=sequence([(1400,.035),(1900,.045)],.012)
    ready=sequence([(523.25,.09),(659.25,.09),(783.99,.16)])
    collect=sequence([(783.99,.055),(1046.5,.12)])
    directory=ART/'sounds/machine';directory.mkdir(parents=True,exist_ok=True)
    ffmpeg=shutil.which('ffmpeg');assert ffmpeg,'FFmpeg is required to encode OGG audio'
    for name,data in [('token',token),('motor',motor),('drop',drop),('ready',ready),('collect',collect)]:
        data=np.clip(data,-.8,.8)
        with tempfile.TemporaryDirectory(dir=ROOT/'output') as tmp:
            wav=Path(tmp)/'sound.wav'
            with wave.open(str(wav),'wb') as f:f.setnchannels(1);f.setsampwidth(2);f.setframerate(rate);f.writeframes((data*32767).astype('<i2').tobytes())
            subprocess.run([ffmpeg,'-y','-loglevel','error','-i',str(wav),'-c:a','libvorbis','-q:a','4',str(directory/(name+'.ogg'))],check=True)
    path=ART/'sounds.json';sounds=json.loads(path.read_text())
    for name in ['token','motor','drop','ready','collect']:
        sounds['machine.'+name]={'subtitle':'subtitles.cobbleserverutils.machine.'+name,'sounds':[{'name':'cobbleserverutils:machine/'+name,'stream':False}]}
    write(path,sounds)

if __name__=='__main__':
    board();recipes();audio()
    language=ART/'lang/en_us.json';data=json.loads(language.read_text(encoding='utf-8'))
    data['item.cobbleserverutils.raspberry_pi_pico_board']='Raspberry Pi Pico Board'
    for key,label in [('token','Machine token clicks'),('motor','Machine motor whirs'),('drop','Prize drops'),('ready','Machine prize ready'),('collect','Machine prize collected')]:data['subtitles.cobbleserverutils.machine.'+key]=label
    write(language,data)
    print('Created board texture, recipes and five original machine sound cues.')
