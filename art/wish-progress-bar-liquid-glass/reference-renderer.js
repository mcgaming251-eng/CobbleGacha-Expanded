const $=id=>document.getElementById(id),reduced=matchMedia('(prefers-reduced-motion: reduce)');
let enabled=!reduced.matches,progress=.62,color='violet',worldTime=0,demo=null;
const load=async src=>{const im=new Image();im.src=src;await im.decode();return im};
const group=async obj=>Object.fromEntries(await Promise.all(Object.entries(obj).map(async ([k,v])=>[k,await load(v)])));
const canvases=[...document.querySelectorAll('canvas')];
function resize(){
 for(const canvas of canvases){
  const bounds=canvas.getBoundingClientRect();const scale=Math.max(2,devicePixelRatio||1);
  canvas.width=Math.round(bounds.width*scale);canvas.height=Math.round(bounds.height*scale);
 }
}
Promise.all([load(assets.frame),load(assets.glass),group(assets.sheets)]).then(([housing,glass,liquids])=>{
 const tileBuffers=Object.fromEntries(Object.keys(liquids).map(k=>[k,{frame:-1,canvas:Object.assign(document.createElement('canvas'),{width:192,height:32})}]));
 const fluidCanvases=new WeakMap();
 const rgba=(hex,a)=>'rgba('+hex.slice(1).match(/../g).map(v=>parseInt(v,16)).join(',')+','+a+')';
 let last=performance.now(),layout=0,rendered='';
 function housingSlice(g,w,h){
  const cap=Math.min(Math.round(h*62/40),Math.floor(w/2));
  for(const [sx,sw,x,width] of [[0,62,0,cap],[62,132,cap,w-cap*2],[194,62,w-cap,cap]])if(width>0)
   g.drawImage(housing,sx,0,sw,40,x,0,width,h);
 }
 function paint(canvas,f){
  const g=canvas.getContext('2d'),w=canvas.width,h=canvas.height;
  const p=canvas.dataset.value===undefined?progress:Number(canvas.dataset.value),key=canvas.dataset.rarity||color;
  const left=Math.min(w/3,h*.83),top=h*.235,iw=w-left*2,ih=h-top*2,fill=iw*p;
  g.clearRect(0,0,w,h);g.imageSmoothingEnabled=true;g.imageSmoothingQuality='high';
  if(iw<=0||ih<=0)return;
  const fluid=liquids[key],sampleY=f*32;
  g.save();
  g.beginPath();g.roundRect(left,top,iw,ih,ih/2);g.clip();
  g.fillStyle='rgba(10,23,43,.35)';g.fillRect(left,top,iw,ih);
  if(fill>0){
   const layer=fluidCanvases.get(canvas)||document.createElement('canvas');
   if(layer.width!==w||layer.height!==h){layer.width=w;layer.height=h}
   fluidCanvases.set(canvas,layer);
   const lg=layer.getContext('2d'),fx=left+fill,phase=f/32,full=p>=.999;
   lg.clearRect(0,0,w,h);lg.imageSmoothingEnabled=true;lg.imageSmoothingQuality='high';
   const tile=Math.max(ih*7,48),buffer=tileBuffers[key];
   if(buffer.frame!==f){
    const b=buffer.canvas.getContext('2d');
    b.clearRect(0,0,192,32);b.drawImage(fluid,0,sampleY,192,32,0,0,192,32);
    buffer.frame=f;
   }
   const liquid=lg.createPattern(buffer.canvas,'repeat-x');
   liquid.setTransform(new DOMMatrix().translate(left,top).scale(tile/192,ih/32));
   lg.fillStyle=liquid;

   // Match the round cap's upper tangent to the wave arriving at its base.
   let radius=ih*.46;
   const toU=x=>(((x-left)/tile)%1+1)%1;
   const surfaceY=x=>{
    const u=toU(x);
    return top+ih*(1.5+.72*Math.sin(2*Math.PI*(u*3-phase))+.36*Math.sin(2*Math.PI*(u*2+phase*2)))/32;
   };
   for(let i=0;i<4;i++)radius=(top+ih-surfaceY(fx-radius))/2;
   const neck=fx-radius,cy=top+ih-radius;
   const column=Math.floor(toU(neck)*192);
   if(full){
    lg.fillRect(left,top,iw,ih);
   }else{
    if(neck>left)lg.fillRect(left,top,neck-left,ih);
    lg.save();
    lg.beginPath();lg.rect(left,top,fill,ih);lg.clip();
    lg.beginPath();lg.arc(neck,cy,radius,-Math.PI/2,Math.PI/2);lg.closePath();lg.clip();
    // Stretch one seam column over the cap so the surface cannot jump at the join.
    lg.drawImage(buffer.canvas,column,0,1,32,neck,top,radius+1,ih);
    lg.strokeStyle=rgba(palette[key].specular,.48);
    lg.lineWidth=Math.max(.6,ih*.045);
    lg.beginPath();lg.arc(neck,cy,Math.max(.01,radius-lg.lineWidth*.65),-Math.PI/2,Math.PI/2);lg.stroke();
    lg.restore();
   }

   const {depth,mid,surface}=palette[key];
   const amount=.17+.14*p;
   const gl=lg.createLinearGradient(left,0,Math.max(left+1,fx),0);
   gl.addColorStop(0,rgba(depth,amount*.83));
   gl.addColorStop(.43,rgba(mid,amount*.16));
   gl.addColorStop(1,rgba(surface,amount));
   lg.globalCompositeOperation='source-atop';
   lg.fillStyle=gl;lg.fillRect(left,top,fill,ih);
   lg.globalCompositeOperation='source-over';
   g.drawImage(layer,0,0);
  }
  g.drawImage(glass,left,top,iw,ih);
  g.strokeStyle='rgba(188,229,254,.40)';g.lineWidth=Math.max(.7,h/45);
  g.beginPath();g.roundRect(left,top,iw,ih,ih/2);g.stroke();
  g.restore();
  housingSlice(g,w,h);
 }
 function render(f){for(const canvas of canvases)paint(canvas,f);$('percent').textContent=Math.round(progress*100)+'%'}
 function mark(){const b=$('motion');b.textContent=enabled?'Pause effects':'Play effects';b.setAttribute('aria-pressed',String(!enabled))}
 function tick(now){
  if(enabled)worldTime+=Math.min(64,now-last);
  last=now;
  if(demo!==null){
   const t=Math.min(1,(now-demo)/2250);progress=t*t*(3-2*t);$('fill').value=Math.round(progress*100);
   if(t===1)demo=null;
  }
  const frame=Math.floor(worldTime/65)%32,key=frame+':'+progress+':'+color+':'+layout;
  if(key!==rendered){render(frame);rendered=key}
  requestAnimationFrame(tick);
 }
 $('fill').oninput=e=>{demo=null;progress=Number(e.target.value)/100};
 $('motion').onclick=()=>{enabled=!enabled;mark()};
 $('charge').onclick=()=>{demo=performance.now()};
 $('glasscheck').onclick=e=>{
  const active=document.body.classList.toggle('bright');
  e.currentTarget.setAttribute('aria-pressed',String(active));
 };
 for(const b of document.querySelectorAll('[data-color]'))b.onclick=()=>{
  color=b.dataset.color;
  for(const button of document.querySelectorAll('[data-color]'))button.setAttribute('aria-pressed',String(b===button));
 };
 reduced.addEventListener('change',e=>{enabled=!e.matches;mark()});
 new ResizeObserver(()=>{resize();layout++}).observe(document.querySelector('main'));
 resize();mark();render(0);window.ready=true;requestAnimationFrame(tick);
});
