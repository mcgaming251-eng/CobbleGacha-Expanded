from pathlib import Path
import json,math,io,base64,sys
import numpy as np
from PIL import Image,ImageDraw,ImageFont
ROOT=Path(__file__).resolve().parents[1]
F=[('north',[0,1,2,3],np.array([0,0,-1])),('south',[5,4,7,6],np.array([0,0,1])),('west',[4,0,3,7],np.array([-1,0,0])),('east',[1,5,6,2],np.array([1,0,0])),('up',[3,2,6,7],np.array([0,1,0])),('down',[4,5,1,0],np.array([0,-1,0]))]
def vertices(b):
 x,y,z=b['a'];X,Y,Z=b['b'];return [(x,y,z),(X,y,z),(X,Y,z),(x,Y,z),(x,y,Z),(X,y,Z),(X,Y,Z),(x,Y,Z)]
OUT=ROOT.parent.parent/'output/claw-machine';OUT.mkdir(exist_ok=True)
bb=json.loads((ROOT/'art/machines/claw/model.bbmodel').read_text())
boxes=json.loads((ROOT/'art/machines/claw/geometry.json').read_text())
rig=json.loads((ROOT/'art/machines/claw/animation-tracks.json').read_text());groups=rig['groups'];tracks=rig['tracks']
atlas=Image.open(io.BytesIO(base64.b64decode(bb['textures'][0]['source'].split(',')[1])))
faceinfo={}
for i,e in enumerate(bb['elements']):
 for side,f in e['faces'].items():
  x,y,X,Y=f['uv'];faceinfo[i,side]=(x,y,X-x,Y-y)
def sample(points,t,default):
    if not points:return np.array(default,dtype=float)
    if t<=points[0][0]:return np.array(points[0][1],dtype=float)
    for (a,x),(b,y) in zip(points,points[1:]):
        if t<=b:return np.array(x)+(np.array(y)-x)*(t-a)/(b-a)
    return np.array(points[-1][1],dtype=float)
def matrices(clip,t):
    result={}
    for g,info in groups.items():
        ch=tracks.get(clip,{}).get(g,{})
        pos=sample(ch.get('position'),t,[0,0,0]);rot=np.radians(sample(ch.get('rotation'),t,[0,0,0]));sc=sample(ch.get('scale'),t,[1,1,1])
        x,y,z=rot;cx,sx=math.cos(x),math.sin(x);cy,sy=math.cos(y),math.sin(y);cz,sz=math.cos(z),math.sin(z)
        rx=np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]]);ry=np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]]);rz=np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])
        m=np.eye(4);m[:3,:3]=rz@ry@rx@np.diag(sc);p=np.array(info['origin']);m[:3,3]=p+pos-m[:3,:3]@p
        if info['parent']:m=result[info['parent']]@m
        result[g]=m
    return result
tex=np.array(atlas)
def render(size=(1000,1000),az=24,el=12,scale=17,origin=(500,900),clip='idle',t=0,cutaway=False):
    a=math.radians(az);e=math.radians(el)
    cam=np.array((math.sin(a)*math.cos(e),math.sin(e),-math.cos(a)*math.cos(e)))
    right=np.array((-math.cos(a),0,-math.sin(a)));up=np.array((-math.sin(a)*math.sin(e),math.cos(e),math.cos(a)*math.sin(e)))
    transforms=matrices(clip,t);polygons=[]
    for bi,b in enumerate(boxes):
        if cutaway and b['group']=='body' and (b['name'] in ('Front glazing','Side glazing','Glass glint','Upright capital') or b['a'][1]>=39 or b['a'][1]<20):continue
        m=transforms[b['group']];vs=np.array(vertices(b))@m[:3,:3].T+m[:3,3]
        for side,face,n in F:
            normal=m[:3,:3]@n;normal=normal/np.linalg.norm(normal)
            if normal@cam<=1e-7:continue
            pts=vs[face];x,y,w,h=faceinfo[(bi,side)];uv=([(x+w,y+h),(x,y+h),(x,y),(x+w,y)] if side not in ('up','down') else [(x,y+h),(x+w,y+h),(x+w,y),(x,y)])
            proj=[(origin[0]+scale*(p@right),origin[1]-scale*(p@up),p@cam,*q) for p,q in zip(pts,uv)]
            shade=1 if b['mat'].startswith('neon') else .8+max(0,normal@np.array((-.35,.8,-.5)))*.23
            polygons.append((b['mat']=='glass',sum(p[2] for p in proj)/4,proj,shade,(x,y,w,h)))
    pixels=np.zeros((size[1],size[0],4),dtype=np.float32);zbuf=np.full((size[1],size[0]),-np.inf)
    for glass,_,pts,shade,rect in sorted(polygons,key=lambda p:(p[0],p[1])):
        for indices in [(0,1,2),(0,2,3)]:
            a,b,c=[pts[j] for j in indices];x0=max(0,int(min(a[0],b[0],c[0])));x1=min(size[0],math.ceil(max(a[0],b[0],c[0])))
            y0=max(0,int(min(a[1],b[1],c[1])));y1=min(size[1],math.ceil(max(a[1],b[1],c[1])))
            if x1<=x0 or y1<=y0:continue
            yy,xx=np.mgrid[y0:y1,x0:x1];xx=xx+.5;yy=yy+.5;den=(b[1]-c[1])*(a[0]-c[0])+(c[0]-b[0])*(a[1]-c[1])
            if abs(den)<1e-9:continue
            u=((b[1]-c[1])*(xx-c[0])+(c[0]-b[0])*(yy-c[1]))/den;v=((c[1]-a[1])*(xx-c[0])+(a[0]-c[0])*(yy-c[1]))/den;w=1-u-v;z=u*a[2]+v*b[2]+w*c[2]
            zb=zbuf[y0:y1,x0:x1];pb=pixels[y0:y1,x0:x1];mask=(u>=0)&(v>=0)&(w>=0)&(z>zb+1e-6)
            tx=np.clip((u*a[3]+v*b[3]+w*c[3]).astype(int),rect[0],rect[0]+rect[2]-1);ty=np.clip((u*a[4]+v*b[4]+w*c[4]).astype(int),rect[1],rect[1]+rect[3]-1)
            col=tex[ty[mask],tx[mask]].astype(float);col[:,:3]*=shade
            if glass:
                alpha=col[:,3:4]/255;old=pb[mask];oa=old[:,3:4]/255;outa=alpha+oa*(1-alpha)
                old[:,:3]=(col[:,:3]*alpha+old[:,:3]*oa*(1-alpha))/np.maximum(outa,1e-8);old[:,3]=outa[:,0]*255;pb[mask]=old
            else:pb[mask]=col;zb[mask]=z[mask]
    return Image.fromarray(np.clip(pixels,0,255).astype(np.uint8))

frames=[]
for i in range(61):
 im=Image.new('RGBA',(700,800),'#101c2c')
 im.alpha_composite(render((700,800),az=18,el=9,scale=14,origin=(350,735),clip='dispense',t=i/10))
 frames.append(im.convert('RGB'))
frames[0].save(OUT/'claw-machine-preview.png')
frames[28].save(OUT/'claw-machine-grab.png')
frames[0].save(OUT/'claw-machine-animation.gif',save_all=True,append_images=frames[1:],duration=100,loop=0)
print(OUT)
