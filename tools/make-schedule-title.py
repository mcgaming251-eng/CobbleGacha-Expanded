"""Build the original five-by-seven engraved gold title alphabet. No external art assets."""
from pathlib import Path
from PIL import Image
import json

ROOT=Path(__file__).resolve().parents[1]/'src/main/resources/assets/cobbleserverutils'
PATTERNS={
'A':'01110 10001 10001 11111 10001 10001 10001',
'B':'11110 10001 10001 11110 10001 10001 11110',
'C':'01111 10000 10000 10000 10000 10000 01111',
'D':'11110 10001 10001 10001 10001 10001 11110',
'E':'11111 10000 10000 11110 10000 10000 11111',
'F':'11111 10000 10000 11110 10000 10000 10000',
'G':'01111 10000 10000 10111 10001 10001 01110',
'H':'10001 10001 10001 11111 10001 10001 10001',
'I':'111 010 010 010 010 010 111',
'J':'00111 00010 00010 00010 10010 10010 01100',
'K':'10001 10010 10100 11000 10100 10010 10001',
'L':'10000 10000 10000 10000 10000 10000 11111',
'M':'10001 11011 10101 10101 10001 10001 10001',
'N':'10001 11001 10101 10011 10001 10001 10001',
'O':'01110 10001 10001 10001 10001 10001 01110',
'P':'11110 10001 10001 11110 10000 10000 10000',
'Q':'01110 10001 10001 10001 10101 10010 01101',
'R':'11110 10001 10001 11110 10100 10010 10001',
'S':'01111 10000 10000 01110 00001 00001 11110',
'T':'11111 00100 00100 00100 00100 00100 00100',
'U':'10001 10001 10001 10001 10001 10001 01110',
'V':'10001 10001 10001 10001 10001 01010 00100',
'W':'10001 10001 10001 10101 10101 11011 10001',
'X':'10001 10001 01010 00100 01010 10001 10001',
'Y':'10001 10001 01010 00100 00100 00100 00100',
'Z':'11111 00001 00010 00100 01000 10000 11111',
}
SCALE=4;CELL_W=8*SCALE;CELL_H=10*SCALE
atlas=Image.new('RGBA',(16*CELL_W,6*CELL_H))
for code in range(32,127):
    char=chr(code);rows=PATTERNS.get(char.upper())
    if not rows:continue
    rows=rows.split();glyph=Image.new('1',(CELL_W,CELL_H))
    for row,bits in enumerate(rows):
        for col,bit in enumerate(bits):
            if bit=='1':
                for dy in range(SCALE):
                    for dx in range(SCALE):glyph.putpixel((col*SCALE+dx,(row+1)*SCALE+dy),1)
    ox=((code-32)%16)*CELL_W;oy=((code-32)//16)*CELL_H
    for y in range(CELL_H):
        for x in range(CELL_W):
            if not glyph.getpixel((x,y)):continue
            upper=y==0 or not glyph.getpixel((x,y-1));lower=y==CELL_H-1 or not glyph.getpixel((x,y+1))
            shade=[(250,233,177),(238,211,141),(223,183,105),(202,155,78)][min(3,max(0,(y-4)*4//28))]
            if upper:shade=(255,243,200)
            elif lower:shade=(143,106,56)
            grain=((x*17+y*31+code*7)%11)-5
            atlas.putpixel((ox+x,oy+y),tuple(max(0,min(255,c+grain)) for c in shade)+(255,))
texture=ROOT/'textures/font/schedule_gold.png';texture.parent.mkdir(parents=True,exist_ok=True);atlas.save(texture)
chars=[''.join(chr(c) if c<127 else '\0' for c in range(32+r*16,48+r*16)) for r in range(6)]
font=ROOT/'font/schedule_title.json';font.parent.mkdir(exist_ok=True)
font.write_text(json.dumps({'providers':[{'type':'space','advances':{' ':4}},{'type':'bitmap','file':'cobbleserverutils:font/schedule_gold.png','ascent':8,'height':10,'chars':chars},{'type':'reference','id':'minecraft:default'}]},indent=2),encoding='utf-8')
print(texture)
