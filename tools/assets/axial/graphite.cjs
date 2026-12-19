'use strict';
// Rebuild text-free graphite artwork from the approved 1920 x 720 geometry.
// Only materials are stored here. The map, controls, text and values belong to Android.
const fs=require('node:fs'),path=require('node:path');
const {createCanvas:surface, Path2D:PathObject}=require('@napi-rs/canvas');
const out=path.resolve(__dirname,'../../../app/src/main/assets/dashboard/skins/axial/graphite');
fs.mkdirSync(out,{recursive:true});
const W=1920,H=720,pi=Math.PI,cold='#81d2fa';
const tau = Math.PI*2;
const clip=(x,l=0,h=1)=>Math.min(h,Math.max(l,x));
const smooth=k=>(k=clip(k),k*k*(3-2*k));
function rates(speed,rpm) {
  return [speed<=0 ? 0 : 79*(1-Math.exp(-speed/139)),rpm<=0 ? 0 : 79*(1-Math.exp(-0.0789*Math.pow(rpm/750,1.52)))];
}
function spokes(surface) {
 // Surface coordinate u follows the cambered blade chord. Each normal rotates in
 // cylindrical coordinates against a fixed studio light and an axial rim light.
 const side=548, hw=side/2, R=136.8, inner=78, N=9, M=512;
 const plane=surface(side,side), c=plane.getContext('2d');
 const buf=c.createImageData(side,side), d=buf.data;
 const positions=[],waves=[],cosines=[],sines=[],gains=[],rim=[],relief=[];
 const along=new Float32Array(M),up=new Float32Array(M),cross=new Float32Array(M);
 const face=new Float32Array(M),edge=new Float32Array(M),base=new Float32Array(M);
 for (let i=0;i<M;i++) {
   let u=i/M;
   let dz=0.25+1.5*Math.pow(u,2.1)-2.38*Math.pow(smooth((u-.92)/.07),1.3);
   let X=-dz*.77,Y=-dz,Z=1;
   let len=Math.hypot(X,Y,Z);
   along[i]=X/len;cross[i]=Y/len;up[i]=Z/len;
   face[i]=Math.pow(u,.82)*(.75+.25*smooth(u*3))*(1-smooth((u-.965)*29));
   edge[i]=Math.exp(-((u-.937)**2)*1500)*.62+Math.exp(-((u-.944)**2)*52000)*.62;
   base[i]=Math.pow(u,.6)*smooth(u*7)*(1-smooth((u-.953)*24));
 }
 for(let y=0;y<side;y++)for(let x=0;x<side;x++){
   let x1=(x+.5-hw)/2,y1=(y+.5-hw)/2,r=Math.hypot(x1,y1);
   if(r<inner||r>R)continue;
   let a=Math.atan2(y1,x1),p=(r-inner)/(R-inner),dx=x1/r,dy=y1/r;
   positions.push((y*side+x)*4);
   waves.push((a*N/tau+.96*p-.29*p*p+N)*M);
   cosines.push(dx);sines.push(dy);
   gains.push((.47+.53*smooth(p/.29))*(1-.83*smooth((p-.56)/.44))*(.82-.21*dy-.11*dx));
   rim.push(2+16*Math.pow(1-p,3)+8*p*p);
   relief.push(.7+.3*Math.sin(p*3.14));
 }
 const I=Int32Array.from(positions),wavesL=Float32Array.from(waves),Cx=Float32Array.from(cosines),
  Cy=Float32Array.from(sines),ao=Float32Array.from(gains),halo=Float32Array.from(rim),sh=Float32Array.from(relief);
 const dot=(x,y,z)=>clip(-.32*x-.68*y+.657*z);
 function paint(ctx,theta){
   const phase=theta*N*M/tau;
   for(let j=0;j<I.length;j++){
    const i=I[j], w=wavesL[j]-phase+N*M,k=(w|0)&(M-1);
    const x=Cx[j],y=Cy[j],az=cross[k],rad=along[k]*sh[j];
    const nx=rad*x-az*y,ny=rad*y+az*x,nz=up[k];
    const h=dot(nx,ny,nz),h2=clip(.54*nx+.66*ny+.524*nz);
    const b=h*h, spec=b*b*b, bounce=h2*h2*h2*h2;
    const index=Math.floor(w/M)%N===0;
    const energy=ao[j]*((17+face[k]*38+base[k]*19)+(34*b+57*spec*spec+38*bounce)*base[k]+edge[k]*(65+54*h+32*bounce));
    const refl=index ? (edge[k]*73+face[k]*16)*ao[j] : 0;
    const cold=halo[j]+29*ao[j]*bounce*base[k];
    d[i]=3+energy*.71+cold*.22+refl*.47;
    d[i+1]=6+energy*.84+cold*.54+refl*.96;
    d[i+2]=9+energy*.94+cold*.94+refl*1.22;
    d[i+3]=255;
   }
   c.putImageData(buf,0,0);
   ctx.drawImage(plane,-hw*.5,-hw*.5,hw,hw);
 }
 return paint;
}

 function kit(c) {
  function stops(g,a) {a.forEach((v,i)=>Array.isArray(v)?g.addColorStop(v[0],v[1]):g.addColorStop(i/(a.length-1),v));return g;}
  const grad=(x,y,r,...st)=>stops(c.createRadialGradient(x,y,0,x,y,r),st);
  const lin=(x,y,X,Y,...st)=>stops(c.createLinearGradient(x,y,X,Y),st);
  function paint(f,s,w){if(f){c.fillStyle=f;c.fill()}if(s){c.strokeStyle=s;c.lineWidth=w;c.stroke()}}
  function disk(x,y,r,f,s,w=1){c.beginPath();c.arc(x,y,r,0,tau);paint(f,s,w)}
  function arc(x,y,r,a,b,s,w=1){c.beginPath();c.arc(x,y,r,a,b);paint(null,s,w)}
  function line(x,y,X,Y,col,w=1){c.beginPath();c.moveTo(x,y);c.lineTo(X,Y);paint(null,col,w)}
  function path(d,f,s,w=1){const obj=new PathObject(d);if(f){c.fillStyle=f;c.fill(obj)}if(s){c.strokeStyle=s;c.lineWidth=w;c.stroke(obj)}}
  const rect=(x,y,w,h,col)=>{c.fillStyle=col;c.fillRect(x,y,w,h)};
  function glow(x,y,w,h,rgb,amt) {
   c.save();c.translate(x,y);c.scale(1,h/w);
   let g=grad(0,0,w,'rgba('+rgb+','+amt+')','rgba('+rgb+','+amt*.36+')','rgba('+rgb+',0)');
   rect(-w,-w,2*w,2*w,g);c.restore();
  }
  return {lin,grad,disk,arc,line,path,rect,glow};
 }
 function flow(c) {
  const {lin,rect,line,path,glow,disk,arc,grad}=kit(c);
  rect(0,0,1920,79,lin(0,0,0,79,'#101720','#090f16','#070b11'));
  line(425,78.5,1495,78.5,lin(425,0,1495,0,'#2d435300','#62788b74','#aac3d095','#62788b74','#2d435300'));
  glow(960,70,200,9,'45,143,221',.25);
  for(let k=0;k<2;k++){
   c.save();if(k){c.translate(W,0);c.scale(-1,1)}
   c.save();c.translate(114,77);c.scale(1,.54);
   rect(-114,-143,628,657,grad(0,0,510,'#070d14',[.38,'#080e15ed'],[.72,'#03080e80'],'#060d1700'));
   c.restore();
   glow(230,260,335,111,'34,61,83',.36);
   glow(150,129,398,101,'67,99,124',.24);
   path('M-16 361 C8 202 103 150 259 129 C399 110 520 132 635 78 L-16 78Z',lin(0,78,10,223,'#09111b00','#172332b0','#14202c99','#0c151d87','#17212500'));
   path('M-12 361 C12 203 103 152 269 134 C413 118 528 126 633 79 C555 138 420 140 291 162 C140 187 42 220 0 368Z',lin(110,98,159,276,'#11212da0','#23374880','#101b2650','#07132100'));
   path('M-8 359 C17 203 111 149 264 130 C397 113 527 128 635 78',null,lin(0,30,650,0,'#2b374400','#6985999d','#9ab0b981','#65839733','#65758900'),1.8);
   path('M-6 361 C32 227 131 174 267 149 C425 121 537 140 634 79',null,lin(0,30,650,0,'#274c6200','#3880b16d','#81d8fecc','#1f62934d','#274c6200'),1.6);
   path('M-6 362 C32 227 131 174 267 149 C425 121 537 140 634 79',null,lin(0,30,650,0,'#1d577700','#2582db22','#3878c124','#32404b00'),6);
   glow(312,143,148,19,'79,155,228',.09);
   rect(0,645,596,75,lin(0,681,596,681,'#0d151e','#0f1924','#0a121bca','#0b151c00'));
   line(0,645,577,645,lin(0,0,577,0,'#42556c55','#657f9398','#9bb9d793','#617b9300'),1.6);
   c.restore();
  }
 }
 function plate(c) {
  const {grad,lin,disk,arc,path,line}=kit(c);
  disk(0,0,157,lin(0,-153,0,155,'#314251','#182532','#050a10','#273444'),lin(-92,-105,50,154,'#95aabc','#384552','#111923','#546174'),1.4);
  disk(0,0,154,'#02060a',lin(0,-152,0,150,'#111922','#010406','#161e29'),2);
  disk(0,0,151,grad(0,0,151,'#0b121d',[.67,'#030a13'],[.86,'#0b141f'],[.96,'#141f2b'],'#0b151e'));
 }
 function boss(c) {
  const {grad,lin,disk,arc,line,glow,path}=kit(c);
  disk(0,0,97,grad(0,0,97,'#01050b',[.81,'#01050bf0'],[.91,'#01050b80'],'#00030700'));
  disk(0,0,84,lin(-55,-66,46,74,'#b3c5cd','#536679','#1b2b39','#0a121d','#64758a'));
  disk(0,0,82.5,'#080e16');
  disk(0,0,80.5,lin(0,-82,0,82,'#1a2836','#101925','#090f16','#090f16','#15202b'),lin(0,-82,0,81,'#72899e','#243543','#162432','#344454'),1.2);
  arc(0,0,79,pi*1.14,pi*1.86,lin(-64,-60,64,-60,'#25323f00','#819aaa7f','#25323f00'),.9);
  glow(-10,-50,60,26,'60,84,103',.14);
 }

 const start=137*pi/180,span=266*pi/180;
 function scale(c,rpm) {
  const {lin,grad,disk,arc,line,path}=kit(c);
  disk(0,0,139,grad(0,0,139,'#01050a00',[.77,'#02091100'],[.87,'#070f19a1'],[.96,'#0a111bed'],'#0c151f'));
  arc(0,0,139,start,span+start,'#536578',1.25);
  if(rpm)arc(0,0,139,start+span*.751,span+start,'#a04d48',2.1);
  let num=rpm?8:6,nsteps=8;
  for(let i=0;i<=num*nsteps;i++){
    let big=i%nsteps===0,mid=i%(nsteps/2)===0,t=i/(num*nsteps),a=start+span*t,x=Math.cos(a),y=Math.sin(a);
    const warn=rpm&&t>.751, len=big?10:mid?6.6:3.3;
    line(x*141,y*141,x*(141+len),y*(141+len),warn?(big?'#fa9584':'#c86150'):big?'#dcebf7':mid?'#adbdcd':'#64778c',big?2.3:mid?1.8:1.3);

  }
  // The unmarked lower section allows a clear view of several blades.
  arc(0,0,141,pi*.293,pi*.707,lin(-90,133,90,133,'#34486100','#697e9079','#34486100'),1.4);
 }

function tip(c,red){
  const {path,glow}=kit(c),ink=red?'#ff8b76':cold;
  glow(143,0,17,14,red?'236,72,48':'61,189,255',.83);
  path('M154 -4 L138 -3 L130 0 L138 3 L154 4 Z',ink);
  path('M153 -1.6 L133 0 L153 1.6Z','#f8fdff');
  lineCut();
  function lineCut(){c.beginPath();c.moveTo(153,-3.3);c.lineTo(153,3.3);c.lineWidth=2;c.strokeStyle='#ecfaff';c.stroke()}

}
function save(name,canvas){fs.writeFileSync(path.join(out,name+'.png'),canvas.toBuffer('image/png'))}
function anti(c,w,h,draw){
 const s=surface(w*2,h*2),hi=s.getContext('2d');hi.scale(2,2);
 draw(hi);c.drawImage(s,0,0,w,h);
}
const shell=surface(W,H),body=shell.getContext('2d');
flow(body);
for(const x of [233,1687]){
 body.save();body.translate(x-160,170);
 anti(body,320,320,c=>{c.translate(160,160);plate(c)});
 body.restore();
}
save('surround',shell);
const faces=surface(640,320),face=faces.getContext('2d');
for(let i=0;i<2;i++){
 face.save();face.translate(i*320,0);
 anti(face,320,320,c=>{c.translate(160,160);scale(c,i);boss(c)});
 face.restore();
}
save('faces',faces);
const pointer=surface(80,40),arrows=pointer.getContext('2d');
for(let i=0;i<2;i++){
 arrows.save();arrows.translate(i*40,0);
 anti(arrows,40,40,c=>{c.translate(-122,20);tip(c,i)});
 arrows.restore();
}
save('pointer',pointer);
// Sixteen lighting samples for a full turn. Android rotates each to its
// exact angle and interpolates reflections between the two adjacent poses.
const blades=spokes(surface), poses=surface(4*276,4*276),atlas=poses.getContext('2d');
for(let i=0;i<16;i++){
 atlas.save();atlas.translate((i%4)*276+138,Math.floor(i/4)*276+138);
 blades(atlas,tau*i/16);atlas.restore();
}
save('blades',poses);
