'use strict';
// H9 Tourbillon. Generate only the text-free optical surfaces and their
// projected paths. Android supplies all telemetry, markers, labels and light.
const {createCanvas, Path2D}=require('@napi-rs/canvas');
const fs=require('node:fs'), path=require('node:path');
const project=path.resolve(__dirname,'../../..');
const dst=path.join(project,'app/src/main/assets/dashboard/skins/tourbillon');
fs.mkdirSync(dst,{recursive:true});
const save=(name,buf)=>fs.writeFileSync(path.join(dst,name),buf);
fs.copyFileSync(path.join(project,'docs/H9_Cluster_Neutral_Design_Template_1920x720/04_yandex_map_black_gradient_rgba.png'),path.join(dst,'map_black_gradient.png'));

const W=1920,H=720,{PI,sin,cos,abs,sqrt,max,min,hypot,exp,round,floor,ceil}=Math,T=2*PI;
const sat=x=>min(1,max(x,0)),mix=(a,b,t)=>a+(b-a)*t,frac=x=>x-floor(x),noise=x=>frac(13378*sin(2.42+x*7.31)),rad=x=>x*PI/180;
const alpha=(c,a)=>c.slice(0,7)+round(255*sat(a)).toString(16).padStart(2,'0');
const tint=(a,b,t)=>'#'+[1,3,5].map(i=>round(mix(parseInt(a.slice(i,i+2),16),parseInt(b.slice(i,i+2),16),sat(t))).toString(16).padStart(2,'0')).join('');
const d={m:'#f4d5aa',a:'#efb676',b:'#ef553e'};
function buildRail(right) {
 const cx=374,cy=363;
 const curve=t=>{const a=rad((right?147:148)+200*t);return [cx+177*cos(a),cy+177*sin(a)]};
 const data=Array.from({length:1001},(_,i)=>{
   const u=i/1000,t=u+(right ? .025 : 0)*u*(1-u),[x,y]=curve(t),a=curve(t-.0014),b=curve(t+.0014),l=hypot(b[0]-a[0],b[1]-a[1]);
   const width=1;
   return [x,y,(a[1]-b[1])/l,(b[0]-a[0])/l,width]
 });
 return (u,w=0,z=0,skew=0)=>{
   const i=min(999,max(0,floor(1000*u))),v=1000*u-i,a=data[i],b=data[i+1],zoom=760/(760-z*mix(a[4],b[4],sat(v)));
   const nx=mix(a[2],b[2],sat(v)),ny=mix(a[3],b[3],sat(v));
   return [cx+(mix(a[0],b[0],v)+nx*w+ny*skew-cx)*zoom,cy+(mix(a[1],b[1],v)+ny*w-nx*skew-cy)*zoom]
 }
}
const rails=[buildRail(false),buildRail(true)];
const railFor=(d,r)=>rails[+r];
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
 function flare(u,h,z,k,col,w){
  const [x,y]=p(u,h,z),b=p(u+.006,h,z);
  flash(x,y,min(w,663-x,489-y>12?489-y:w),col,k,atan2(b[1]-y,b[0]-x))
 }
 return {sweep,skin,trace,billet,flare}
}
function backdrop(c,d){
 const {m}=d,{both,lin,disk,poly,path,fade,glow,rect,box,line,oval,steel}=brush(c);
 both(r=>{
   const limit=r?685:666;
   c.save();c.beginPath();c.rect(0,0,limit,H);c.clip();
   rect(0,0,limit,H,lin(0,0,0,H,'#040609','#0d1118','#010104','#07090d'));
   glow(262,264,436,305,'#35291e',.8,-.29);
   {
    const cx=373,cy=362;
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
 both(()=>{path('M0 0H600 L334 130 Q196 184 0 198Z',lin(0,0,0,172,'#13100e','#221c17','#090706'));for(let j=0;j<3;j++)fade(81,140+j*3,411,40+j*3,m,1,.55)});
}
function casting(c,d,r){
 const {m}=d,p=railFor(d,r);
 const {glow,line,path,lin,disk,poly,steel,rect,oval,arc,fade}=brush(c),{trace,skin,billet}=mesh(c,p);
 const chrome=(n=0,k=1)=>steel(67+n,468-n,525+n,61-n,m,k);
 function rim(l,h,z,k,lo=-.026,hi=1.022,power=.97){
  skin(lo,hi,l,z,h,k,chrome(l*.84,power));trace(lo,hi,l,z,chrome(l*.5,1),1.65);trace(lo,hi,h,k,'#010206',1.7)
 }
 function finer(lo,hi,w,z,n,step=1.7){for(let j=0;j<n;j++)trace(lo,hi,w+j*step,z,alpha(m,.079+.18*noise(j)),.78)}
 const cx=374,cy=363;
  skin(-.033,1.037,-58,43,61,-27,disk(cx,cy,252,'#050509','#121214','#0e0d0e','#494234','#0d0905'));
 rim(-54,-45,59,64,-.025,1.018,.86);
 for(let j=-2;j<=154;j++)billet(j/152,.0019,-43,-27,42,6,'#604631','#f7dfbf',.0007);
 rim(-25,-20,51,14,-.024,1.022);
 skin(-.02,1.027,-19,11,45,-24,disk(cx-12,cy+16,246,'#0a0c0e','#090a0b','#14161b','#221c1b','#0e0b0b','#43372c'));
 for(let j=0;j<19;j++)trace(-.003,1.008,24+j*1.36,-19,alpha(m,.044),.87);
 rim(41,47,-22,-12,.006,.994,.84);
 skin(.01,.99,48,-15,76,-16,lin(150,315,489,258,'#493931','#08090b','#070b0d','#332722'));
 trace(.023,.989,58,-24,'#b3946c',1.3);finer(.012,.986,53,-23,8,2)

}

function ticks(c,r){
 const p=rails[+r], {poly}=brush(c),{billet,trace}=mesh(c,p);
 const n=r?32:44;
 for(let j=0;j<=n;j++){
  const t=j/n,major=j%4===0,half=j%2===0,red=r&&j>=24,col=red?'#ff6c56':'#f5f8fb';
  if(major)billet(t,.0024,-15,2,0,4,red?'#f14736':d.m,col);
  else poly([p(t,-15),p(t,mix(-15,2,half?.71:.4))],null,alpha(col,half?.93:.75),half?1.79:1.26);
 }
 if(r)trace(.75,1,-4,0,'#ff4b39',2.55);
}
function surface(name,w,h,render){
 const canvas=createCanvas(w,h),c=canvas.getContext('2d');
 c.lineJoin='round';
 render(c);
 save(name+'.png',canvas.toBuffer('image/png'));
}
surface('housing',W,H,c=>{
 backdrop(c,d);
 brush(c).both(r=>{casting(c,d,r);ticks(c,r)});
});
surface('needle',336,84,c=>{
 const {poly,lin,glow,line}=brush(c);
 c.scale(3,3);c.translate(6,14);
 const lit=.58;
  const shape=[[-1,-7.7],[2,-8.5],[89.2,-1.24],[90.2,0],[89.2,1.24],[2,8.5],[-1,7.7]];
  c.save(); c.translate(1,3.5);
  poly(shape,'#000000b8','#00000050',3); c.restore();
  glow(66,0,37,10,'#ff3615',.21);
  poly(shape,lin(0,-8,0,9,'#b0743a','#fbd491','#f9e1bd','#94502b','#492114'),'#170909',1.05);
  poly([[1,-7],[87.4,0],[.7,.25]],lin(0,-7,67,1,'#ff3a20','#ff8260','#ff491c','#ce1208'));
  poly([[.7,.25],[87.4,0],[1,7]],lin(0,3,79,0,'#810506','#bc0507','#e32412','#8d0001'));
  poly([[1,7],[1,-7],[5,-5.8],[5,5.6]],'#d02c19');
  line(1,-7.2,88,-.33,alpha('#fff1c4',.65+.35*lit),.78);
  line(2,0,87.6,0,alpha('#ffce89',.4+.55*lit),1.1);
  poly([[80,-.86],[89,-1.29],[89,1.3]],'#fff4d2');
});
function bezel(c,r,flavour=0){
  const {oval,disk,lin,arc,glow}=brush(c),edge=flavour===2?2.6:3.4;
  oval(0,1,r+edge+1,r+edge+1,'#030305','#010102',1.14);
  oval(0,0,r+edge,r+edge,lin(-r,-r*.46,r,r*.61,'#655550','#f0ce95','#fff3df','#886951',
    '#201f22','#7b6656','#d6b889','#fff1d6','#503623'));
  oval(0,0,r+1.1,r+1.1,'#05070a','#221d1c',.94);
  oval(0,0,r-.64,r-.64,disk(-r*.04,-r*.04,r*1.18,'#101015','#101116','#101116','#06070b','#1e1815'));
  arc(0,0,r-2.3,0,360,'#cca26753',.64);

  glow(-r*.31,-r*.54,r*.82,r*.27,'#eac798',.128,-.43);
}

const champagne='#ffe5bf',paper='#fcfaf7';
function instrument(c,r){
 const colour=r?d.b:d.a;
 const {line,oval,path,rect,arc}=brush(c);
 c.translate(72,72);
 bezel(c,61);
 arc(0,0,54,135,405,'#020307',8);
 arc(0,0,54,135,405,'#594e48',4);
  for(let j=0;j<=20;j++){
    const angle=(135+270*j/20)*PI/180;
    const x=cos(angle),y=sin(angle),a=j%5?47.8:43.8;
    line(x*a,y*a,x*51.3,y*51.3,j%5?champagne:paper,j%5?.98:2.1);
  }
  c.save();c.translate(0,39);c.scale(.7,.7);
  if(r){
    path('M-3 1V-9Q-3 -12 0 -12Q3 -12 3 -9 V1M3 -7H8 M3 -3H7 M-12 6Q-9 3 -5 6T3 6T11 6 M-12 11Q-9 8 -5 11T3 11T11 11',null,colour,1.9);
    oval(0,2,4,4,colour);
  }else{
    path('M-10 10 H4 M-8 9V-8Q-8 -10 -6 -10 H1Q3 -10 3 -8 V9 M3 0Q6 -1 6 3 V6Q6 9 9 8Q11 8 11 5V-4L7 -8',null,colour,2.1);
    rect(-5,-7,5,3,colour);
  }

 c.restore();
}
surface('tank',144,144,c=>instrument(c,false));
surface('coolant',144,144,c=>instrument(c,true));
surface('watch',76,76,c=>{
 const {line}=brush(c);
 c.translate(38,38);
 bezel(c,33,2);
  for(let j=0;j<60;j++){
    const t=T*j/60,b=j%5?29.3:24.6;
    line(sin(t)*b,-cos(t)*b,sin(t)*31.2,-cos(t)*31.2,j%5?'#8c8278':champagne,j%5?.7:1.8);
  }

});
surface('wheel',104,104,c=>{
 const {arc,line}=brush(c);
 c.translate(52,52);
 bezel(c,46,2);
 arc(0,0,42.7,127,412,'#443e39',3.5);
  for(let i=0;i<=7;i++){
    const a=(127+285*i/7)*PI/180;
    line(38*cos(a),38*sin(a),40*cos(a),40*sin(a),'#d1af86',.85);
  }

});
