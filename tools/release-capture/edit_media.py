from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import subprocess, shutil, json

ROOT = Path(__file__).resolve().parents[2]
RAW = ROOT / 'output/release40-raw'
OUT = ROOT.parent / 'wiki40/media/release40'
OUT.mkdir(parents=True, exist_ok=True)
font_path = 'C:/Windows/Fonts/segoeui.ttf'
font = ImageFont.truetype(font_path, 25)
small = ImageFont.truetype(font_path, 19)
ffmpeg = shutil.which('ffmpeg')

def still(scene, name=None, crop=None, width=1440):
    im = Image.open(RAW / (scene + '.png')).convert('RGB')
    if crop: im = im.crop(crop)
    im.thumbnail((width, 1200), Image.Resampling.LANCZOS)
    im.save(OUT / ((name or scene) + '.png'), optimize=True)

still('hero', 'machines-collection')
for scene in ['prizes','service','supply','payment','payments','pokemon','templates','manager','rates','prices','setup','pin']:
    still(scene, crop=(150,90,1770,1010))

# Real crafting slots, enlarged with nearest-neighbour so Minecraft pixels stay crisp.
sheet = Image.new('RGB', (1200, 325), '#111827')
d = ImageDraw.Draw(sheet)
for i, (scene, title, desc) in enumerate([
    ('board','Raspberry Pi Pico Board','Glass, gold, quartz and redstone'),
    ('recipe','Classic Gacha Machine','Iron bars, lamp, glass, board, iron blocks'),
    ('dye','Dye a matching machine','Surround the machine with eight dyes')]):
    im = Image.open(RAW / (scene+'.png')).convert('RGB').crop((836,405,1080,516))
    im = im.resize((366,167), Image.Resampling.NEAREST)
    sheet.paste(im,(i*400+17,65))
    d.text((i*400+17,17),title,font=font,fill='#e8e0ff')
    d.text((i*400+17,264),desc,font=small,fill='#becbe0')
sheet.save(OUT/'crafting.png')
shutil.copy2(ROOT/'src/main/resources/assets/cobbleserverutils/textures/item/raspberry_pi_pico_board.png',OUT/'raspberry-pi-pico-board.png')

jobs = [
    ('gacha_play','gacha-animation','crop=1100:1000:410:40,scale=792:-1',6),
    ('claw_play','claw-animation','crop=1100:1000:410:40,scale=792:-1',6),
    ('prizes','prize-arcade','crop=1620:920:150:90,scale=1100:-1',5.5),
    ('supply','stock-restocking','crop=1620:920:150:90,scale=1100:-1',3.5),
    ('rates','banner-rarity-weights','crop=1770:1000:75:40,scale=1100:-1',3),
]
for scene, name, transform, duration in jobs:
    subprocess.run([ffmpeg,'-hide_banner','-loglevel','error','-y','-framerate','10','-i',str(RAW/scene/'%05d.png'),'-t',str(duration),'-filter_complex',transform+',split[a][b];[a]palettegen=max_colors=128:stats_mode=diff[p];[b][p]paletteuse=dither=bayer:bayer_scale=3','-loop','0',str(OUT/(name+'.gif'))],check=True)

# A short edited overview, using the same gameplay captures, with readable chapter cards.
chapters=[('hero','4.0 | Gacha and claw machines'),('gacha_play','Animated gacha machines'),('claw_play','Animated claw machines'),('prizes','Prize Arcade | rewards and remaining stock'),('service','Machine service panel | loot and weights'),('supply','Limited stock | manual and automatic restocking'),('pokemon','Player-stocked Pokemon machines'),('manager','Operator machine directory'),('rates','Custom banner rarity weights'),('prices','Individual rate-up Pokemon prices')]
parts=[]
for index,(scene,title) in enumerate(chapters):
    card=Image.new('RGB',(1280,80),'#111827');ImageDraw.Draw(card).text((28,20),title,font=font,fill='#ede7ff'); card_path=OUT/f'_title{index}.png';card.save(card_path)
    clip=OUT/f'_part{index}.mp4';parts.append(clip)
    subprocess.run([ffmpeg,'-hide_banner','-loglevel','error','-y','-framerate','10','-i',str(RAW/scene/'%05d.png'),'-loop','1','-i',str(card_path),'-t','3.5','-filter_complex','[0:v]scale=1280:720[v];[v][1:v]overlay=0:640:shortest=1','-c:v','libx264','-preset','fast','-crf','23','-pix_fmt','yuv420p','-an',str(clip)],check=True)
concat=OUT/'_concat.txt';concat.write_text(''.join("file '"+p.as_posix()+"'\n" for p in parts))
subprocess.run([ffmpeg,'-hide_banner','-loglevel','error','-y','-f','concat','-safe','0','-i',str(concat),'-c','copy','-movflags','+faststart',str(OUT/'overview.mp4')],check=True)
for p in list(OUT.glob('_title*'))+parts+[concat]: p.unlink()
(OUT/'manifest.json').write_text(json.dumps({'version':'4.0.0','captured':'2026-11-16','source':'Actual Minecraft NeoForge 1.21.1 framebuffer; isolated demonstration world','audio':'Silent GIFs and silent edited overview','privacy':'No desktop cursor, computer-control overlay, credentials or real player records','files':{p.name:p.stat().st_size for p in OUT.iterdir() if p.is_file() and p.name!='manifest.json'}},indent=2))
print(OUT)
