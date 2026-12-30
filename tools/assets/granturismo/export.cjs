'use strict';
// H9 Gran Turismo. Project the two main rails, leaving all values, illumination,
// needles and optional instruments to the Android renderer.
const {createCanvas,Path2D}=require('@napi-rs/canvas');
const fs=require('node:fs'),path=require('node:path');
const project=path.resolve(__dirname,'../../..');
const dst=path.join(project,'app/src/main/assets/dashboard/skins/granturismo');
fs.mkdirSync(dst,{recursive:true});
const save=(file,data)=>fs.writeFileSync(path.join(dst,file),data);
fs.copyFileSync(path.join(project,'docs/H9_Cluster_Neutral_Design_Template_1920x720/04_yandex_map_black_gradient_rgba.png'),path.join(dst,'map_black_gradient.png'));

const W=1920,H=720,{PI,sin,cos,abs,sqrt,max,min,hypot,atan2,exp,round,floor,ceil}=Math,T=2*PI;
const sat=x=>min(1,max(x,0)),mix=(a,b,t)=>a+(b-a)*t,frac=x=>x-floor(x),noise=x=>frac(13378*sin(2.42+x*7.31)),rad=x=>x*PI/180;
const alpha=(c,a)=>c.slice(0,7)+round(255*sat(a)).toString(16).padStart(2,'0');
const tint=(a,b,t)=>'#'+[1,3,5].map(i=>round(mix(parseInt(a.slice(i,i+2),16),parseInt(b.slice(i,i+2),16),sat(t))).toString(16).padStart(2,'0')).join('');
// Shared by the painted rim and its moving specular highlights (offset, depth).
const chromeEdges=[[-39,65],[-29,63]];
const d={a:'#ff2945',m:'#bbcadd',points:[[456,683],[306,685],[225,668],[149,594],[125,493],[126,378],[172,291],[278,220],[429,170],[613,147]]};
function spline(points){
 const raw=t=>{const i=min(points.length-2,max(0,floor(t))),v=t-i,[a,b,c,d]=[-1,0,1,2].map(j=>points[min(points.length-1,max(0,i+j))]);
 return [0,1].map(k=>b[k]+v*.5*((c[k]-a[k])+v*(2*a[k]-5*b[k]+4*c[k]-d[k]+v*(3*(b[k]-c[k])+d[k]-a[k]))))};
 const src=[],lens=[0],lut=[];let length=0;
 for(let i=0;i<=420;i++){let a=raw((points.length-1)*i/420);src.push(a);if(i){let b=src[i-1];length+=hypot(a[0]-b[0],a[1]-b[1]);lens.push(length)}}
 let j=1;for(let i=0;i<=800;i++){const z=length*i/800;while(j<420&&lens[j]<z)j++;let u=(z-lens[j-1])/(lens[j]-lens[j-1]);lut.push([0,1].map(k=>mix(src[j-1][k],src[j][k],u)))}
 return t=>{let i=max(0,min(799,floor(t*800)));return [mix(lut[i][0],lut[i+1][0],800*t-i),mix(lut[i][1],lut[i+1][1],800*t-i)]}
}
// Each section describes 3D vertices of the swept rim. The dial surface is the z=0 focal plane.
function buildRail(r){
 const curve=spline(d.points),cx=374,cy=363;
 const data=Array.from({length:1001},(_,i)=>{
   const u=i/1000,t=r?.093+.907*u+.05*u*(1-u):u,[x,y]=curve(t),a=curve(t-.0014),b=curve(t+.0014),l=hypot(b[0]-a[0],b[1]-a[1]);
   const width=1;
   return [x,y,(a[1]-b[1])/l,(b[0]-a[0])/l,width]
 });
 return (u,w=0,z=0,skew=0)=>{
   const i=min(999,max(0,floor(1000*u))),v=1000*u-i,a=data[i],b=data[i+1],zoom=760/(760-z*mix(a[4],b[4],sat(v)));
   const nx=mix(a[2],b[2],sat(v)),ny=mix(a[3],b[3],sat(v));
   return [cx+(mix(a[0],b[0],v)+nx*w+ny*skew-cx)*zoom,cy+(mix(a[1],b[1],v)+ny*w-nx*skew-cy)*zoom]
 }
}
const curves=[buildRail(false),buildRail(true)];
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
 function box(x,y,w,h,r,f,s,l=1){const p=new Path2D();p.roundRect(x,y,w,h,r);path(p,f,s,l)}
 function glow(x,y,w,h,col,k=1,angle=0){
  c.save();c.globalAlpha*=sat(k);c.translate(x,y);c.rotate(angle);c.scale(1,h/w);rect(-w,-w,2*w,2*w,disk(0,0,w,col,alpha(col,.51),alpha(col,.14),alpha(col,0)));c.restore()
 }
 function flash(x,y,w,col,k=1,angle=0){
  c.save();c.translate(x,y);c.rotate(angle);c.globalAlpha*=sat(k);
  glow(0,0,w,w*.18,col,.69);glow(0,0,w*.41,w*.056,'#ffffff',.87);
  fade(-w,0,w,0,col,1.85);fade(-w*.28,0,w*.28,0,'#ffffff',1.33);c.restore()
 }
 function both(fn){for(let r of [false,true]){c.save();if(r){c.translate(W,0);c.scale(-1,1)}fn(r);c.restore()}}
 const steel=(x,y,u,v,m='#b3c5d8',s=1)=>lin(x,y,u,v,...['#141924',m,'#f9faff','#434c59','#090a10','#303b49',m,'#4a5360','#121621',m,'#ffffff','#3c4351'].map(v=>tint('#05070b',v,s)));
 return {rect,lin,disk,poly,path,line,fade,arc,oval,box,glow,flash,both,steel}
}
const along=(p,u,h,z=0,t=0)=>p(u,...[h,z,t].map(a=>typeof a==='function'?a(u):a));
function mesh(c,p){
 const {poly,line,lin,glow,flash,steel}=brush(c);
 const sweep=(lo,hi,w,z=0)=>{let n=ceil(154*abs(hi-lo))+1;return Array.from({length:n+1},(_,j)=>along(p,mix(lo,hi,j/n),w,z))};
 const skin=(lo,hi,w,z,v,k,f,s,l)=>{if(hi>lo)poly(sweep(lo,hi,w,z).concat(sweep(hi,lo,v,k)),f,s,l)};
 const trace=(lo,hi,w,z,f,l=1)=>{if(hi>lo)poly(sweep(lo,hi,w,z),null,f,l)};
 function billet(u,du,w,v,z,h,col,bevel,sk=0){
   const pts=(height,b)=>[p(u-du,w+b,height),p(u+du,w+b,height),p(u+du+sk,v-b,height),p(u-du+sk,v-b,height)];
   const [a,b,c,d]=pts(z,0),[A,B,C,D]=pts(z+h,0);
   poly([a,b,c,d],'#02040b');
   poly([A,D,d,a],tint('#030308',col,.42));poly([B,C,c,b],tint('#02050a',col,.23));poly([D,C,c,d],tint('#030409',col,.55));
   poly([A,B,C,D],lin(...A,...D,bevel,col,tint(col,'#03050a',.38),col));
   poly([A,B,C],null,alpha(bevel,.85),.93);poly([C,D],null,alpha(bevel,.94),1.15)
 }
 return {sweep,skin,trace,billet}
}
function backdrop(c,d){
 const {m,a}=d,{both,lin,disk,path,fade,glow,rect,steel}=brush(c);
 both(r=>{
   const limit=r?675:666;
   c.save();c.beginPath();c.rect(0,0,limit,H);c.clip();
   rect(0,0,limit,H,lin(0,0,0,H,'#040609','#0d1118','#010104','#07090d'));
   glow(262,264,436,305,'#3d1724',.8,-.29);
   {
    let cx=421,cy=413;
    for(let j=0;j<139;j++){
     c.beginPath();c.arc(cx,cy,96+1.84*j,1.63,5.63);
     c.strokeStyle=alpha(m,.013+.052*noise(j));c.lineWidth=.77;c.stroke()
    }
    glow(354,385,270,247,'#010204',.92);
   }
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
 both(r=>{
  path('M0 0H440 L349 76 H0Z',lin(0,0,0,78,'#222832','#040507','#0b0f16'));
  path('M0 78H302 Q371 74 407 18 Q388 79 306 83H0Z',steel(0,80,414,60,m,.9));fade(8,76,325,76,a,2);
  path('M682 0 L888 0 L916 72 H683Z',lin(711,0,869,61,'#13171e','#080b10','#040608'))
 });
}
function casting(c,d,r){
 const {m}=d,p=railFor(d,r);
 const {lin,steel}=brush(c),{trace,skin}=mesh(c,p);
 const chrome=(n=0,k=1)=>steel(67+n,468-n,525+n,61-n,m,k);
 const bed=lin(104,458,461,140,'#090d14',tint(m,'#0c1018',.81),'#04070b',tint(m,'#151a24',.83),'#080b10');
 function rim(l,h,z,k,lo=-.026,hi=1.022,power=.97){
  skin(lo,hi,l,z,h,k,chrome(l*.84,power));trace(lo,hi,l,z,chrome(l*.5,1),1.65);trace(lo,hi,h,k,'#010206',1.7)
 }
 function finer(lo,hi,w,z,n,step=1.7){for(let j=0;j<n;j++)trace(lo,hi,w+j*step,z,alpha(m,.079+.18*noise(j)),.78)}
  skin(-.026,1.032,-43,48,29,-12,lin(110,554,518,142,'#180609','#26090b','#0e1118','#2d1520','#090e13'));
  finer(-.024,1.034,-46,51,12,1.53);
  const [[outer,front],[inner,back]]=chromeEdges;
  rim(outer,inner,front,back,-.02,1.018);
  rim(inner,-28,back,11,-.02,1.018,.42);
  skin(-.01,1.01,-26,8,-2,0,bed);
  trace(0,1,-26,8,'#090a0d',5);trace(0,1,-26,8,'#b8c3d1',1.2);
  skin(-.018,1.016,-7,0,4,0,lin(101,477,429,168,'#47121b','#922236','#3f131c','#811b29'));
  trace(-.018,1.016,2,0,'#b95456',1.25);
  trace(0,1,6,-12,'#3e080e',3);
  rim(39,42,-9,1,.44,.89,.42);
}
function rimDetails(c,r){
 const {lin,poly}=brush(c),p=railFor(d,r),{skin:face,trace:edge,billet}=mesh(c,p);
  // Diamond-cut shoulder and dark chrome groove.
  edge(-.016,1.014,-40,64,'#eef7ff66',.92);
  edge(-.016,1.014,-38,64,'#f4fcff88',.62);
  edge(-.016,1.014,-30,63,'#171923b3',1.16);
  for(let j=0;j<7;j++)edge(-.015,1.013,-38+j*1.26,64,'#17202b22',.46);
  // Unlit body of the ruby light guide. This track remains continuous when the car is at rest.
  face(-.015,1.014,-7.6,0,5,0,lin(118,605,330,170,'#18050c','#56131f','#2b060e','#651827'));
  face(-.015,1.014,-7,0,-4,4,lin(111,644,405,130,'#6b1323','#ad2c43','#53202d','#ae3246'));
  face(-.015,1.014,-4,4,1.6,4,'#580d1d');
  face(-.015,1.014,1.6,4,5,0,'#24060d');
  edge(-.015,1.014,-5,4,'#ff789065',.98);edge(-.015,1.014,3,2,'#f2445558',.9);
  // Knurling in the back wall of the two chrome arcs.
  for(let j=0;j<225;j++){
    const u=j/224,a=p(u,-28,28),b=p(u+.0012,-27,47);
    poly([a,b],null,j%5?'#a3c1d126':'#c8e2ff48',j%5?.8:1.05);
  }
 const n=r?8:11;
 for(let j=0;j<=4*n;j++){
   const u=j/(4*n),hot=r&&u>=.75,ink=hot?'#ff6c56':'#f5f8fb',half=j%2===0;
   if(j%4===0)billet(u,.0024,-22,-8,0,4,hot?'#f14736':d.m,ink);
   else poly([p(u,-22),p(u,mix(-22,-8,half?.71:.4))],null,alpha(ink,half?.93:.75),half?1.79:1.26);
 }
 if(r)edge(.75,1,-4,0,'#ff4b39',2.55);
}
function vessel(c){
 const {lin,path}=brush(c);
  // Tall auxiliary binnacle, bevel front, amber/ice instrument cut-out.
  path('M528 192L637 178L616 410Q600 490 534 489L508 451L520 337Z',
    lin(510,224,620,428,'#48505a','#191c27','#080911','#0d111a','#29323c','#090b10'),
    lin(514,207,605,484,'#d9e4f3','#555f71','#080c14','#b4becd','#e5ebf6','#293545'),1.65);
  path('M531 195L634 181L613 410Q599 485 535 486L511 450L523 337Z',null,'#a4b4ce42',1);
  path('M537 203L624 186L605 410Q590 469 528 469L515 432Z',
    lin(522,335,614,350,'#020407','#0c0f17','#111423','#060913','#010206'),'#06070c',1.7);
  path('M537 203L624 186L605 410Q590 469 528 469',null,'#768397a1',1.17);
  path('M518 424L537 205L624 186L618 256L534 352Z',
    lin(538,207,607,317,'#797e961c','#4d546913','#7085ae00'));
}
function surface(name,w,h,draw){
 const canvas=createCanvas(w,h),c=canvas.getContext('2d');
 c.lineJoin='round';draw(c);save(name+'.png',canvas.toBuffer('image/png'));
}
surface('housing',W,H,c=>{
 backdrop(c,d);
 brush(c).both(r=>{casting(c,d,r);rimDetails(c,r)});
});
surface('vessel',142,324,c=>{c.translate(-502,-172);vessel(c)});
const rails=curves.map(p=>{
 const rows=[];
 // 352 sections put each of the 45 speed and 33 rpm ticks on an exact vertex.
 for(let i=0;i<=352;i++){
   const u=i/352,[x,y]=p(u),[a,b]=p(u,1);
   const row=[x,y,a-x,b-y,...p(u,...chromeEdges[0]),...p(u,...chromeEdges[1])];
   if(!row.every(Number.isFinite))throw Error('Invalid rail section '+i);
   rows.push(...row.map(v=>+v.toFixed(5)));
 }
 return rows;
});
save('tracks.json',JSON.stringify(rails)+'\n');
