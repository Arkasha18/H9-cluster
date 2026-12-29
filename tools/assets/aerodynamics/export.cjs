'use strict';
// H9 Aerodynamics III. Generate only the text-free optical surfaces and their
// projected paths. Android supplies all telemetry, markers, labels and light.
const {createCanvas, Path2D}=require('@napi-rs/canvas');
const fs=require('node:fs'), path=require('node:path');
const project=path.resolve(__dirname,'../../..');
const dst=path.join(project,'app/src/main/assets/dashboard/skins/aerodynamics');
fs.mkdirSync(dst,{recursive:true});
const save=(name,buf)=>fs.writeFileSync(path.join(dst,name),buf);
fs.copyFileSync(path.join(project,'docs/H9_Cluster_Neutral_Design_Template_1920x720/04_yandex_map_black_gradient_rgba.png'),path.join(dst,'map_black_gradient.png'));

const W=1920,H=720,{PI,sin,cos,abs,sqrt,max,min,hypot,exp,round,floor,ceil}=Math,T=2*PI;
const sat=x=>min(1,max(x,0)),mix=(a,b,t)=>a+(b-a)*t,frac=x=>x-floor(x),noise=x=>frac(13378*sin(2.42+x*7.31)),rad=x=>x*PI/180;
const alpha=(c,a)=>c.slice(0,7)+round(255*sat(a)).toString(16).padStart(2,'0');
const tint=(a,b,t)=>'#'+[1,3,5].map(i=>round(mix(parseInt(a.slice(i,i+2),16),parseInt(b.slice(i,i+2),16),sat(t))).toString(16).padStart(2,'0')).join('');
const side=(r,x)=>r?1920-x:x;
const d={m:'#b1c1d5',points:[[193,611],[146,532],[130,420],[169,319],[260,260],[358,226],[488,210],[601,179]]};

// Resample a Catmull-Rom spline by arc length. The fraction used in Android
// is proportional to distance along the dial, even through the sharp bend.
function spline(points){
 const raw=t=>{const i=min(points.length-2,max(0,floor(t))),v=t-i,[a,b,c,d]=[-1,0,1,2].map(j=>points[min(points.length-1,max(0,i+j))]);
 return [0,1].map(k=>b[k]+v*.5*((c[k]-a[k])+v*(2*a[k]-5*b[k]+4*c[k]-d[k]+v*(3*(b[k]-c[k])+d[k]-a[k]))))};
 const src=[],lens=[0],lut=[];let length=0;
 for(let i=0;i<=420;i++){let a=raw((points.length-1)*i/420);src.push(a);if(i){let b=src[i-1];length+=hypot(a[0]-b[0],a[1]-b[1]);lens.push(length)}}
 let j=1;for(let i=0;i<=800;i++){const z=length*i/800;while(j<420&&lens[j]<z)j++;let u=(z-lens[j-1])/(lens[j]-lens[j-1]);lut.push([0,1].map(k=>mix(src[j-1][k],src[j][k],u)))}
 return t=>{let i=max(0,min(799,floor(t*800)));return [mix(lut[i][0],lut[i+1][0],800*t-i),mix(lut[i][1],lut[i+1][1],800*t-i)]}
}
// Each section describes 3D vertices of the swept rim. The dial surface is the z=0 focal plane.
function buildRail(d,r){
 const cx=374,cy=363,curve=spline(d.points);
 const data=Array.from({length:1001},(_,i)=>{
 const u=i/1000,t=u-(r?.07:0)*u*(1-u),[x,y]=curve(t),a=curve(t-.0014),b=curve(t+.0014),l=hypot(b[0]-a[0],b[1]-a[1]);
 const width=.8+.34*sin(u*PI);
   return [x,y,(a[1]-b[1])/l,(b[0]-a[0])/l,width]
 });
 return (u,w=0,z=0,skew=0)=>{
   const i=min(999,max(0,floor(1000*u))),v=1000*u-i,a=data[i],b=data[i+1],zoom=760/(760-z*mix(a[4],b[4],sat(v)));
   const nx=mix(a[2],b[2],sat(v)),ny=mix(a[3],b[3],sat(v));
   return [cx+(mix(a[0],b[0],v)+nx*w+ny*skew-cx)*zoom,cy+(mix(a[1],b[1],v)+ny*w-nx*skew-cy)*zoom]
 }
}
const curves=[buildRail(d,false),buildRail(d,true)];
const railFor=(d,r)=>curves[+r];
function brush(c){
 const stops=(g,v)=>{v.forEach((x,i)=>Array.isArray(x)?g.addColorStop(...x):g.addColorStop(i/(v.length-1),x));return g};
 const lin=(x,y,a,b,...v)=>stops(c.createLinearGradient(x,y,a,b),v),disk=(x,y,r,...v)=>stops(c.createRadialGradient(x,y,0,x,y,r),v);
 function rect(x,y,w,h,f){c.fillStyle=f;c.fillRect(x,y,w,h)}
 function path(q,f,s,l=1){if(typeof q==='string')q=new Path2D(q);if(f){c.fillStyle=f;c.fill(q)}if(s){c.strokeStyle=s;c.lineWidth=l;c.stroke(q)}}
 function poly(q,f,s,w=1){if(!q.length)return;c.beginPath();c.moveTo(...q[0]);for(let i=1;i<q.length;i++)c.lineTo(...q[i]);if(f){c.closePath();c.fillStyle=f;c.fill()}if(s){c.strokeStyle=s;c.lineWidth=w;c.stroke()}}
 const line=(x,y,a,b,f,w=1)=>poly([[x,y],[a,b]],null,f,w);
 const fade=(x,y,a,b,col,w=1,k=1)=>line(x,y,a,b,lin(x,y,a,b,alpha(col,0),alpha(col,k),alpha(col,0)),w);
 const arc=(x,y,r,lo,hi,f,w=1)=>{if(hi<=lo||r<=0)return;c.beginPath();c.arc(x,y,r,rad(lo),rad(hi));c.strokeStyle=f;c.lineWidth=w;c.stroke()};
 function oval(x,y,r,h,col,s,w=1){c.beginPath();c.ellipse(x,y,r,h,0,0,T);if(col){c.fillStyle=col;c.fill()}if(s){c.lineWidth=w;c.strokeStyle=s;c.stroke()}}
 function glow(x,y,w,h,col,k=1,angle=0){
  c.save();c.globalAlpha*=sat(k);c.translate(x,y);c.rotate(angle);c.scale(1,h/w);rect(-w,-w,2*w,2*w,disk(0,0,w,col,alpha(col,.51),alpha(col,.14),alpha(col,0)));c.restore()
 }
 function both(fn){for(let r of [false,true]){c.save();if(r){c.translate(W,0);c.scale(-1,1)}fn(r);c.restore()}}
 const steel=(x,y,u,v,m='#b3c5d8',s=1)=>lin(x,y,u,v,...['#141924',m,'#f9faff','#434c59','#090a10','#303b49',m,'#4a5360','#121621',m,'#ffffff','#3c4351'].map(v=>tint('#05070b',v,s)));
 return {rect,lin,disk,poly,path,line,fade,arc,oval,glow,both,steel}
}
const along=(p,u,h,z=0,t=0)=>p(u,...[h,z,t].map(a=>typeof a==='function'?a(u):a));
function mesh(c,p){
 const {poly}=brush(c);
 const sweep=(lo,hi,w,z=0)=>{let n=ceil(154*abs(hi-lo))+1;return Array.from({length:n+1},(_,j)=>along(p,mix(lo,hi,j/n),w,z))};
 const skin=(lo,hi,w,z,v,k,f,s,l)=>{if(hi>lo)poly(sweep(lo,hi,w,z).concat(sweep(hi,lo,v,k)),f,s,l)};
 const trace=(lo,hi,w,z,f,l=1)=>{if(hi>lo)poly(sweep(lo,hi,w,z),null,f,l)};
return {sweep,skin,trace}
}
function backdrop(c){
 const {m}=d,{both,lin,disk,path,glow,rect}=brush(c);
 both(r=>{
 const limit=r?679:666;
   c.save();c.beginPath();c.rect(0,0,limit,H);c.clip();
   rect(0,0,limit,H,lin(0,0,0,H,'#040609','#0d1118','#010104','#07090d'));
   glow(262,264,436,305,'#233352',.8,-.29);
    for(let j=0;j<11;j++)path('M-10 '+(720-j*9)+' Q173 '+(430-j*6)+' 701 '+(305-j*12),null,alpha(m,.033+j*.009),j%4===0?3:1)
   c.globalCompositeOperation='destination-out';
   if(!r){
    rect(233,268,429,230,disk(442,406,148,[0,'#000000'],[.52,'#000000'],[.73,'#00000075'],[1,'#00000000']));
    rect(0,414,676,233,lin(0,417,0,645,[0,'#00000000'],[.32,'#000000'],[1,'#000000']));
    rect(0,644,672,76,lin(0,644,0,685,'#000000','#00000035','#00000000'))
   }
   rect(limit-138,0,141,H,lin(limit-138,0,limit-2,0,'#00000000','#0000001e','#00000091','#000000ee','#000000'));
   c.restore();
   if(!r){glow(124,587,102,118,'#020408',.96);glow(420,298,189,71,'#040506',.91)}
 });
 // Soft backing behind the white readouts on light navigation tiles.
 // Distances are evaluated only when the instrument housing changes.
 const ramp=x=>{x=sat(x);return x*x*(3-2*x)};
 const face=c.getImageData(152,80,520,640),pix=face.data;
 const clear=(x,y,l,t,r,b)=>{const dx=max(0,l-1-x,x-r),dy=max(0,t-1-y,y-b);return sqrt(dx*dx+dy*dy)};
 for(let y=80,i=0;y<720;y++)for(let x=152;x<672;x++,i+=4){
   if(pix[i+3]>246)continue;
   const dist=min(clear(x,y,387,373,498,442),clear(x,y,230,494,396,555),clear(x,y,273,554,548,642));
   const lateral=ramp((x-531)/63),height=1-ramp((y-287)/160)+ramp((y-630)/54);
   const dim=.81*ramp(dist/(64-lateral*28))*ramp((671-x)/(41+31*ramp((y-175)/75)))*ramp((x-152)/74)*(.29+.71*max(lateral,height));
   const curr=pix[i+3]/255,added=(1-curr)*dim;
   if(added<.002)continue;
   const op=curr+added;
   for(let j=0;j<3;j++)pix[i+j]=(pix[i+j]*curr+added*(4+j*3))/op;
   pix[i+3]=round(op*255)
 }
 c.putImageData(face,152,80);
 c.save();c.globalCompositeOperation='destination-over';
 rect(1160,80,211,640,lin(1160,0,1371,0,'#04070900','#04070940','#040709bd','#040709e0','#04070900'));
 c.restore();
 // The shoulder and the top bridge are specific to each cockpit.
 rect(0,0,W,80,lin(0,0,W,0,[0,'#01030900'],[.225,'#01030900'],[.34,'#030509'],[.66,'#030509'],[.775,'#01030900'],[1,'#01030900']));
 both(()=>{
  path('M0 0H584 Q151 65 0 250Z',lin(30,0,107,160,'#152135','#080f1b','#101928','#172435'));
  for(let j=0;j<16;j++)path('M0 '+(42+j*11)+' Q158 '+(38+j*2)+' 551 0',null,alpha(m,.035),.68);
 })
}
function casting(c,d,r){
 const m=d.m,p=railFor(d,r);
 const {lin,steel}=brush(c),{trace,skin}=mesh(c,p);

 const chrome=(n=0,k=1)=>steel(67+n,468-n,525+n,61-n,m,k);
 function rim(l,h,z,k,lo=-.026,hi=1.022,power=.97){
  skin(lo,hi,l,z,h,k,chrome(l*.84,power));trace(lo,hi,l,z,chrome(l*.5,1),1.65);trace(lo,hi,h,k,'#010206',1.7)
 }
 function finer(lo,hi,w,z,n,step=1.7){for(let j=0;j<n;j++)trace(lo,hi,w+j*step,z,alpha(m,.079+.18*noise(j)),.78)}
  skin(-.034,1.025,-78,34,4,0,lin(130,520,512,96,'#162337','#343e4c','#18212c','#080b13'));
  for(let i=0;i<15;i++){
   const height=53+i*.48;
   trace(-.046,1.027,t=>-76+2.73*i+11*sin(t*PI*1.6+.2*i),height,chrome(-i*3,.59),1.33);
  }
  rim(-43,-38,49,27,-.034,1.03);
  skin(-.017,1.016,-38,27,-21,9,lin(92,549,179,294,'#0b1019','#1a2637','#080b10','#192433','#080c13'));
  finer(.04,.46,-38,25,6,2.25);
  aeroSocket(c,d,r);aeroBlocks(c,d,r,null);
}
// V3. All heights are projected along the existing rail. Looking straight down
// on a division, the pointer tip and both bevels use the same longitudinal u.
const aeroMaterials=[
 {body:'#138bea',inside:'#093d86',edge:'#7ae5ff',glass:'#5dcbff',pearl:'#e2f9ff',deep:'#031731'},
 {body:'#ed143c',inside:'#8e0c2d',edge:'#ff7f91',glass:'#ff385e',pearl:'#ffe0e4',deep:'#360517'}
];
function dialFacePoint(p,t,w,z=0){
 // Cancel the longitudinal component of perspective shear on the lifted glass.
 // Its projected depth remains visible across the sides of the groove.
 const a=p(t),f=p(t,1);
 const shift=((a[0]-374)*(f[1]-a[1])-(a[1]-363)*(f[0]-a[0]))*z/760;
 return p(t,w,z,-shift)
}
function aeroProfile(d,r){
 const path=railFor(d,r);
 return (t,w=0,z=0,skew=0)=>{
  // Taper the cross-section where the factory lamp band moves inward.
  // The centreline and the landmark anchors are exactly those of V2.
  const s=t-(r?.07:0)*t*(1-t),q=exp(-((s-.245)**2)/.0204);
  const k=1-.32*q;
  return path(t,w<0?w*k:w,z*k,skew*k)
 }
}
function aeroSocket(c,d,r){
 const p=aeroProfile(d,r),{skin,trace}=mesh(c,p),{poly,steel,lin}=brush(c);
 const metal=steel(45,490,519,86,'#bacfe2',.91);
 const under=lin(91,516,440,145,'#0b131d','#233147','#070a0f','#202a39','#050913');
 skin(-.018,1.019,-39,26,2,-2,'#010307');
 skin(-.014,1.016,-39,24,-35,6,metal);
 trace(-.012,1.015,-35,6,'#0a111b',2.2);
 skin(-.013,1.013,-35,6,-1,-3,under);
 skin(-.013,1.013,-3,-3,1.8,1,metal);
 trace(-.013,1.013,-3,-3,'#00040b',1.55);
 trace(-.013,1.013,1.9,1,'#090f19',2.1);
 trace(-.013,1.013,.75,1,'#a1b4cc',.86);
 // End caps at the mechanical stops leave room for the head at 0 and full scale.
 for(const end of [0,1]){
  const dir=end?1:-1,cap=t=>end+t*dir;
  const a=p(cap(.0115),-36,9),b=p(cap(.0115),0,0);
  poly([a,b,p(cap(.002),0,0),p(cap(.002),-36,9)],lin(...a,...b,'#546479','#111b25','#1c2738','#050a10'));
  poly([a,b],null,'#b2c2d3',1.07);
  poly([p(cap(.003),-37,8),p(cap(.003),-1,0)],null,'#090f14',2)
 }
}
function aeroBlocks(c,d,r,on){
 const p=aeroProfile(d,r),f=(t,w,z)=>dialFacePoint(p,t,w,z);
 const {poly,lin}=brush(c),{trace}=mesh(c,p);
 const {body,inside,edge,glass,pearl,deep}=aeroMaterials[+r];
const n=r?32:44,u=on?1:0;
 const white='#f7fbff';
 function field(a,b,w0,w1,h=11){
  return [f(a,w0,h),f(b,w0,h),f(b,w1,h),f(a,w1,h)]
 }
 for(let j=0;j<n;j++){
  const t=(j+.5)/n,start=(j+.047)/n,end=(j+.953)/n;
  const amount=sat((u-start)/(end-start)),lit=mix(start,end,amount);
const near=0,back=0,red=r&&j>=24;
  const [a,b,e,g]=field(start,end,-31,-7),[A,B,E,G]=field(start,end,-32,-6,-6);
  const low=red?'#4a1824':'#1d2f41',face=tint(low,'#a8b9cc',.38*near+.24*back);
  const mid=red?'#240914':'#0a1420';
  // Individual sidewalls, ground occlusion and a recessed shadow in every joint.
  poly([A,B,E,G],'#000308');
  poly([a,g,G,A],red?'#521423':'#263848');
  poly([b,e,E,B],'#03080f');
  poly([g,e,E,G],lin(...g,...G,'#0a0f17',red?'#752237':'#435777','#131d2d'));
  poly([a,b,e,g],lin(...a,...g,[0,tint(face,white,.62)],[.08,tint(face,'#a4bad1',.39)],[.25,face],[.64,mid],[.86,face],[1,tint(face,white,.18)]));
  if(amount>0){
   const [x,y,z,h]=field(start,lit,-31,-7);
   const bg=tint(body,edge,.56*back+.23*near),peak=tint(edge,'#ffffff',.22+.72*near+.34*back);
   poly([h,z,f(lit,-6,-6),G],lin(...h,...G,body,inside,deep));
   poly([x,y,z,h],lin(...x,...h,[0,'#ffffff'],[.069,peak],[.19,tint(bg,edge,.52)],[.46,bg],[.69,tint(bg,inside,.50)],[.86,body],[1,peak]));
   poly([x,y],null,alpha(white,.98),1.5);
   poly([h,z],null,alpha(edge,.98),1.25);
   poly([x,h],null,alpha(edge,.65),1.35)
  }
  // A sloped reflecting face plus a fine mirror edge on the lifted crystal.
  const aa=f(start,-26,11),bb=f(end,-22,11),cc=f(start,-10,11),dd=f(end,-14,11);
  poly([a,b,bb,aa],alpha('#e1efff',.09+.35*near+.23*back));
  poly([cc,dd,e,g],alpha('#040719',.18));
  poly([b,e,f(end-.11/n,-8,11),f(end-.07/n,-28,11)],'#080d1a40');
  poly([a,b],null,alpha(red?'#ff9990':'#e6f6ff',.67+.30*near),.96);
  poly([a,g],null,alpha(white,.26+.34*near+.24*back),.91);
  poly([b,e],null,'#040914ac',.90);
  poly([E,G],null,alpha(red?'#ff614e':'#aac1d9',.47),.79);
}
 if(u>0){
  trace(0,u,-3.1,-2,glass,2.72);
  trace(0,u,-2.6,-2,edge,1.07)
 }
}
function ticks(c,r){
 const p=aeroProfile(d,r),{poly,lin}=brush(c),{trace}=mesh(c,p);
 const n=r?8:11,isRed=t=>r&&t>.74999;
  if(r){
   trace(.75,1,-36.25,11,'#b1152c',3.42);
   trace(.75,1,-35.5,10,'#ff5945',1.18);
   trace(.75,1,-.42,0,'#ff483f',2.54)
  }
  for(let j=0;j<=n*4;j++){
   const t=j/(n*4),major=j%4===0,half=j%2===0;
   const red=isRed(t),col=red?'#ff725d':'#f2f8ff';
   const f=(t,w,h)=>dialFacePoint(p,t,w,h);
   if(major){
    const foot=f(t,-38,13),nose=f(t,-24,13);
    const q=[f(t-.0028,-38,13),f(t+.0028,-38,13),f(t+.00195,-24,13),f(t-.00195,-24,13)];
    poly(q,'#030610','#061223',1.95);
    poly(q,lin(...foot,...nose,col,red?'#d02234':'#a7c3dd',col));
    poly([q[0],q[3]],null,red?'#ffb188':'#ffffff',1.13);
    poly([p(t,-5.4),p(t,2.9)],null,col,2.42);
   }else{
    poly([f(t,-36.3,10),f(t,half?-27.6:-30.1,10)],null,alpha(col,half?.99:.79),half?1.85:1.16)
   }
  }
}
const aeroRail=(()=>{
 const spine=spline([[25,186],[57,151],[114,117],[181,90],[257,68],[345,45],[433,24]]);
 const nodes=Array.from({length:601},(_,i)=>{
  const t=i/600,[x,y]=spine(t),a=spine(t-.001),b=spine(t+.001),dx=b[0]-a[0],dy=b[1]-a[1],h=hypot(dx,dy);
  return [x,y,-dy/h,dx/h,1.08-.36*t+.144*sin(PI*t)]
 });
 return (t,w=0,z=0,skew=0)=>{
  const i=min(599,max(0,floor(t*600))),k=t*600-i,lerp=j=>mix(nodes[i][j],nodes[i+1][j],k),nx=lerp(2),ny=lerp(3),r=lerp(4),s=930/(930-z*r);
  return [230+(lerp(0)+nx*r*w+ny*skew-230)*s,179+(lerp(1)+ny*r*w-nx*skew-179)*s]
 }
})();
const c=createCanvas(W,H).getContext('2d');
c.lineJoin='round';
const {rect,path:drawPath,poly,lin,disk,line,fade,arc,oval,glow,both,steel}=brush(c);
const white='#f8f9fb',cyan='#70d0ff',pink='#ff425d',frost='#c9d9ec',silver='#92a5bd';
const sc=(x,y,x2,y2,p=1)=>steel(x,y,x2,y2,'#abbed5',p);
 function fuelIcon(x,y,z,col,hot=false){
  c.save();c.translate(x,y);c.scale(z/24,z/24);
  c.lineCap='round';c.lineJoin='round';
  if(!hot){
   drawPath('M-10 10 H4 M-8 9V-8Q-8 -10 -6 -10 H1Q3 -10 3 -8 V9 M-7 -2H3 M3 0Q6 -1 6 3 V6Q6 9 9 8Q11 8 11 5V-4L7 -8',null,col,2.1);rect(-5,-7,5,3,col)
  }else{
   drawPath('M-3 1V-9Q-3 -12 0 -12Q3 -12 3 -9 V1M3 -7H8 M3 -3H7 M-12 6Q-9 3 -5 6T3 6T11 6 M-12 11Q-9 8 -5 11T3 11T11 11',null,col,1.88);oval(0,2,4,4,col)
  }
  c.restore()
 }
  function plate(x,y,w,h,cut=12,tilt=0,fill='#0d141f',border='#2d4057',lw=.9){
    const l=x-w/2,t=y-h/2,q=cut;
    const pts=[[l+q+tilt,t],[l+w-q+tilt,t],[l+w+tilt,t+q*.65],[l+w-tilt,t+h-q*.66],[l+w-q-tilt,t+h],[l+q-tilt,t+h],[l-tilt,t+h-q*.66],[l+tilt,t+q*.65]];
    poly(pts,fill,border,lw)
  }
  function inset(x,y,w,h,edge,lean=0,g=.5){
   const L=x-w/2,T0=y-h/2;
   plate(x,y+2,w,h,edge,lean,'#020307','#030508',1.8);
   plate(x,y,w,h,edge,lean,sc(L,T0,L+w,T0+h,.69),'#293540');
   plate(x,y-.5,w-3,h-4,edge-1,lean,lin(0,T0,0,T0+h,'#394859','#080e18','#050a11','#1a232f'),'#06070a',1.2);
   plate(x,y-1,w-8,h-7,edge-2,lean,lin(0,T0,0,T0+h,'#0c1321','#223047','#121928','#030508','#0a0f17'),alpha(silver,.25));
   fade(L+edge+5,T0+h-4,L+w-edge-7,T0+h-4,silver,1.12,.3)
  }
  function ring(x,y,r,col){
   oval(x,y+2,r+1,r+1,'#020308');oval(x,y,r,r,sc(x-r,y-r,x+r,y+r,.85),'#0b0d14',1);
   oval(x,y,r-2.4,r-2.4,disk(x-r*.2,y-r*.68,r*1.55,'#39485b','#131b28','#050810','#111c29'),'#04070a',1.4);
   arc(x,y,r-3.4,195,305,'#c6d4e759',.84);
   arc(x,y,r-3.4,25,147,alpha(col,.41),1.1)
  }
function top(r,z){
 const col=r?pink:cyan,hue=r?'#e02043':'#208cf3',mid=r?'#ff7980':'#7be6ff';
   // Each cell has an extruded base, a bevel, and a recessed illuminated face.
   const curve=aeroRail;
   const {skin,trace,sweep}=mesh(c,curve);
   c.save();if(r){c.translate(1920,0);c.scale(-1,1)}
   skin(-.012,1.015,-24,-8,26,-7,lin(17,172,405,10,'#010305','#192432','#060d1c','#04050b'));
   skin(-.01,1.011,18,5,26,-7,sc(19,177,438,11,.68));
   skin(-.01,1.011,-22,6,20,6,sc(50,141,430,41,.95));
   skin(-.008,1.009,-19,7,17,7,lin(63,102,404,58,'#101820','#00040b','#334456','#010309','#172535'));
   trace(-.006,1.007,-19,6,'#080d15',1.5);
   trace(-.006,1.007,19,6,'#b2cadd9d',1.18);
   skin(-.005,1.005,-15,2,15,2,'#030711');
   const rows=32;
   for(let j=0;j<rows;j++){
    const u=(j+.5)/rows,lit=sat(z*rows-j);
   const hot=0,k2=0;
    const wt=.448/rows,sl=.0012;
    const pt=(v,o,e,t=0)=>curve(v,o,e,t);
    const corners=(a,b,y0,y1,height)=>[pt(a,y0,height),pt(b,y0,height),pt(b+sl,y1,height),pt(a+sl,y1,height)];
    const base=corners(u-wt,u+wt,-12,13,-5),top=corners(u-wt,u+wt,-10,10,10);
    const [v0,v1,v2,v3]=top;
    poly([base[0],...top,base[3]],'#03050b');
    poly([v2,v3,base[3],base[2]],tint('#17202b',hue,lit*.69));
    poly([v1,v2,base[2],base[1]],'#00040b');
    const dark=tint('#243649','#8296ac',.46*k2+.25*hot);
    poly(top,lin(...v0,...v3,tint(dark,white,.36),dark,'#10161e','#243446',dark));
    poly([v3,v0,v1],null,'#72869b88',.94);
    if(lit>0){
     const pts=lit===1?top:corners(u-wt,u-wt+2*wt*lit,-10,10,10);
     const c0=tint(hue,mid,.35+hot*.55),c1=tint(mid,white,.14+hot*.68);
     poly(pts,lin(...v0,...v3,[0,c1],[.17,c0],[.48,hue],[.76,tint(hue,'#050910',.23)],[.88,c0],[1,c1]));
     poly([pts[0],pts[1]],null,'#ffffffbf',1.02);
     poly([pts[0],pts[3]],null,alpha('#ffffff',.25+.43*hot),1.08)
    }
    const f0=curve(u-wt+.003,-6,10),f1=curve(u+wt-.003,-6,10),f2=curve(u+wt+sl-.003,7,10);
    poly([v0,v1,f1,f0],alpha('#ecfcff',.11+.40*hot));
    poly([v1,v2,f2,f1],alpha('#080d17',.33-.22*k2));
    poly([v3,v2,f2],alpha('#020510',.36));
    poly([v0,v3],null,alpha('#cdeaff',.25+.52*hot),.76)
   }
   if(z>0)trace(0,z,14,2,col,2.8);
   for(let i=0;i<=16;i++){
    const u=i/16,d0=i%4===0;
    poly([curve(u,-16,7),curve(u,d0?-9:-13,7)],null,d0?white:'#bbcde3',d0?2.05:1.25)
   }
 c.restore();
 const x=side(r,48);
 ring(x,46,28,col);fuelIcon(x,45,28,col,r);
}
function meter(x,y,w,h){
 const L=x-w/2,R=x+w/2,T=y-h/2,B=y+h/2;
   const lip=(dy,dx)=>'M'+(L+dx)+' '+(y+7)+' Q'+(L+dx+2)+' '+(T+dy+4)+' '+(L+dx+21)+' '+(T+dy+3)+' Q'+x+' '+(T+dy-2)+' '+(R-dx-15)+' '+(T+dy+4)+' L'+(R-dx)+' '+(T+dy+13)+' L'+(R-dx-6)+' '+(B-dy-13)+' Q'+(R-dx-8)+' '+(B-dy-5)+' '+(R-dx-19)+' '+(B-dy-4)+' Q'+x+' '+(B-dy+1)+' '+(L+dx+13)+' '+(B-dy-4)+' L'+(L+dx)+' '+(B-dy-14)+'Z';
   const chrome=sc(L+5,T,R-8,B,.88);
   c.save();c.translate(0,3);drawPath(lip(.6,1),'#00040a','#020307',1.5);c.restore();
   drawPath(lip(0,0),chrome,'#080c13',1.13);
   drawPath(lip(2,2),lin(x,T,x,B,'#56677a','#182331','#070a13','#101927','#2a3849'),'#0c111d',1.4);
   drawPath(lip(5,5),disk(x,T-24,h+47,'#354256','#19222f','#080b11','#03070d'),'#04080f',1);
   const span=w*.76,lo=x-span/2,yy=B-14;
   const point=t=>[lo+span*t,yy-6*sin(t*PI)];
   const curve=t=>Array.from({length:23},(_,j)=>point(j*t/22));
   poly(curve(1),null,sc(lo,yy,lo+span,yy+6,.81),10);poly(curve(1),null,'#02050a',7);
   for(let j=0;j<=12;j++){
    const [xx,yy]=point(j/12);
    line(xx,yy+3.8,xx,yy+4+(j%3?1:2.6),j%3?'#3e4d63':frost,1)
   }
}
function lens(x,y){
   const r=52,ringShade=sc(x-20,y-r,x+14,y+r,.95);
   oval(x,y+4,r+2,r+1,'#020305');oval(x,y,r+1,r+1,ringShade,'#05060a',1);
   oval(x,y,r-2,r-2,'#02050b','#293845',1.23);
   oval(x,y,r-5,r-5,disk(x-7,y-27,69,'#2b394b','#172230','#070a11','#142032'));
}
  function steering(x,y){
   ring(x,y,30,pink);
   c.save();c.translate(x,y);c.rotate(0);
   arc(0,0,21,0,360,'#020408',7);arc(0,0,21,0,360,sc(-14,-19,18,21),4.75);
   for(let t of [-165,-15,90]){
     c.save();c.rotate(rad(t));poly([[3,-5],[20,-2],[20,3],[4,6]],lin(0,-4,0,5,'#e4efff','#4a5973','#070a10'));c.restore()
   }
   oval(0,0,9,9,sc(-5,-8,5,8));oval(0,0,7,7,'#111a28');arc(0,0,21,260,280,pink,4.85);c.restore();
}
backdrop(c);
both(r=>{casting(c,d,r);ticks(c,r)});
save('housing.png',c.canvas.toBuffer('image/png'));

// Record independent assets. A disabled instrument never leaves an empty case.
const parts=[];
function part(name,render){
 c.clearRect(0,0,W,H);c.save();render();c.restore();
 const data=c.getImageData(0,0,W,H).data;
 let l=W,t=H,r=-1,b=-1;
 for(let y=0;y<H;y++)for(let x=0;x<W;x++){
  if(data[(y*W+x)*4+3]===0)continue;
  l=min(l,x);t=min(t,y);r=max(r,x);b=max(b,y)
 }
 if(l>r)throw Error('Empty '+name);
 const w=r+1-l,h=b+1-t;
 parts.push({name,l,t,w,h,pix:c.getImageData(l,t,w,h)});
}
for(const right of [false,true]){
 part(right?'rpm':'speed',()=>{
  if(right){c.translate(W,0);c.scale(-1,1)}
  aeroBlocks(c,d,right,true);ticks(c,right)
 });
 for(const z of [0,1])part((right?'heat':'fuel')+z,()=>top(right,z));
}
for(const [id,x,y,w,h] of [['instant',290,438,174,94],['average',469,494,134,91],
 ['range',600,461,119,88],['atf',1335,434,145,88],['torque',1592,450,180,90]]){
 part(id,()=>meter(x,y,w,h))
}
for(const [id,...args] of [['distance',310,680,615,64,21,6],['volts',1317,682,183,62,17,5],
 ['environment',1725,682,378,64,21,6],['odo',789,38,249,69,23,6],['time',1134,38,160,69,16,4]]){
 part(id,()=>inset(...args))
}
part('wheel',()=>lens(1280,540));
part('steering',()=>steering(1584,682));
const layout={parts:{},rails:[]};
parts.sort((a,b)=>b.h-a.h);
const width=1984;
let x=2,y=2,row=0;
for(const item of parts){
 if(x+item.w+2>width){y+=row+4;x=2;row=0}
 layout.parts[item.name]=[x,y,item.w,item.h,item.l,item.t];
 x+=item.w+4;row=max(row,item.h)
}
const sheet=createCanvas(width,y+row+2),g=sheet.getContext('2d');
for(const item of parts){
 const [x,y]=layout.parts[item.name];g.putImageData(item.pix,x,y)
}
save('instruments.png',sheet.toBuffer('image/png'));
// Each section contains: outer/inner limits of the glass, cursor endpoints,
// metal rim and reflected-light path. The same projection drives every layer.
for(let dial=0;dial<4;dial++){
 const r=!!(dial%2),small=dial>1;
 const count=small?96:r?128:176;
 const p=small?aeroRail:aeroProfile(d,r),rim=railFor(d,r);
 const samples=[];
 for(let j=0;j<=count;j++){
  const t=j/count,f=(w,z=0)=>dialFacePoint(p,t,w,z);
  const section=small?
    [p(t,-17,7),p(t,18,4),p(t,-17,11),p(t+.004,21,7),p(t,19,6),p(t,-19,6)]:
    [f(-34,12),p(t,1),f(-37.2,13),p(t,7),rim(t,-41,42),p(t,-35,9)];
  for(const [x,y] of section)samples.push(side(r,x),y);
 }
 const labels=[];
 if(!small)for(let i=0;i<=(r?8:11);i++){
  const [x,y]=p(i/(r?8:11),22);labels.push(side(r,x),y)
 }
 layout.rails.push({samples,labels})
}
save('layout.json',JSON.stringify(layout,(k,v)=>typeof v==='number'?Number(v.toFixed(3)):v));
// Demo's overlay sits above the renderer. Keep the example navigation inside
// the clear corridor so it cannot cover the small instruments when enabled.
function exampleMap(){
 const {GlobalFonts}=require('@napi-rs/canvas');
 GlobalFonts.registerFromPath(path.join(project,'tools/assets/fonts/NotoSans.ttf'),'Noto Sans');
 const district=require('../axial/district.cjs');
 const canvas=createCanvas(W,H),ctx=canvas.getContext('2d');
 ctx.imageSmoothingQuality='high';
 ctx.drawImage(district('dark',surface=>{
  const b=brush(surface);
  return {...b,box:b.rect,grad:b.disk,orb:(x,y,w,h,rgb,opacity,angle)=>{
   const hex='#'+rgb.split(',').map(k=>Number(k).toString(16).padStart(2,'0')).join('');
   b.glow(x,y,w,h,hex,opacity,angle)
  }}
 }),0,0,W,H);
 ctx.globalCompositeOperation='destination-in';
 ctx.fillStyle=brush(ctx).lin(0,0,W,0,[0,'#0000'],[662/W,'#0000'],[729/W,'#000'],[1095/W,'#000'],[1223/W,'#0000'],[1,'#0000']);
 ctx.fillRect(0,0,W,H);
 ctx.globalCompositeOperation='source-over';
 ctx.clearRect(0,0,W,80);
 if(ctx.getImageData(960,540,1,1).data[3]!==255)throw Error('Map projection');
 fs.writeFileSync(path.join(project,'app/src/demo/res/drawable-nodpi/aero_demo_map.png'),canvas.toBuffer('image/png'));
}
exampleMap();
