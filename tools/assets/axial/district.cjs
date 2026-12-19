'use strict';
// Fictional district projected in perspective. Display test only, never part of the skin.
const {createCanvas,Path2D}=require('@napi-rs/canvas');
module.exports=function map(style,panelKit){
 const S=2,c=createCanvas(1920*S,720*S).getContext('2d');c.scale(S,S);c.lineJoin='round';
 const {line,box,text,path,lin,grad,orb}=panelKit(c,Path2D);
 const day=style==='light',tone=(a,b)=>day?b:a;
 let seed=48849;const random=()=>{seed=(Math.imul(seed,1664525)+1013904223)>>>0;return seed/4294967296};
 const smooth=t=>t<=0?0:t>=1?1:t*t*(3-2*t);
 function route(z){return 175*smooth((z-165)/360)-255*smooth((z-845)/460)+47*smooth((z-1380)/390)}
 const river=z=>-237-101*Math.sin(z*.0042+.6)-76*smooth((z-400)/245);
 const size=z=>1/(1+z/1170),pt=(x,z,h=0)=>[960+x*size(z),-214+(793-h*.79)*size(z)];
 const chain=(arr,fill,stroke,w=1)=>{
  c.beginPath();for(const p of arr)c.lineTo(p[0],p[1]);if(fill){c.closePath();c.fillStyle=fill;c.fill();}
  if(stroke){c.lineWidth=w;c.strokeStyle=stroke;c.stroke();}
 };
 const curve=(x,a,b,d=0,h=0)=>{let r=[];const n=Math.ceil(Math.abs(b-a)/15);for(let i=0;i<=n;i++){let z=a+(b-a)*i/n;r.push(pt(x(z)+d,z,h))}return r};
 const band=(fn,w,col,a=-485,b=2440)=>chain(curve(fn,a,b,-w/2).concat(curve(fn,b,a,w/2)),col);
 const asphalt=tone('#16202e','#eceade');
 const road=tone('#364453','#fffef7'),edge=tone('#101925','#d1d1c7'),land=tone('#101924','#e5e4d8'),park=tone('#142e2b','#bfdaaa');
 box(0,0,1920,720,land);
 function column(i,z){
  if(i<-2)return river(z)-78+(i+3)*156;
  if(i===-2)return river(z)+81;
  if(i===-1)return (river(z)+64+route(z))*.47;
  if(i===0)return route(z);
  return route(z)+i*161+35*Math.sin(.0029*z+i);
 }
 function crossing(x,n){return levels[n]+x*(.065*Math.sin(n*1.94)-.036)}
 const levels=[-445,-217,-37,169,352,554,718,918,1068,1303,1510,1661,1888,2108,2440];
 const blocks=[];
 function zone(i,j,px,py,h=0) {
  let z=levels[j]+(levels[j+1]-levels[j])*py;
  let x=column(i,z)*(1-px)+column(i+1,z)*px;
  z+=x*((crossing(1,j)-levels[j])*(1-py)+(crossing(1,j+1)-levels[j+1])*py);
  x=column(i,z)*(1-px)+column(i+1,z)*px;
  return pt(x,z,h);
 }
 for(let j=levels.length-2;j>=0;j--)for(let i=-9;i<9;i++){
  if(i===-3)continue;
  const P=(u,v,h=0)=>zone(i,j,u,v,h);
  const corners=(x0,y0,x1,y1,h=0)=>[P(x0,y0,h),P(x1,y0,h),P(x1,y1,h),P(x0,y1,h)];
  let green=(i===1&&j===3)||(i===-1&&j===5)||(i===-5&&j===3)||(i===0&&j===7)||(i===-4&&j===6)||(i===-2&&j===9);
  chain(corners(.01,.01,.99,.99),green?park:asphalt);
  const dx=column(i+1,levels[j])-column(i,levels[j]);if(dx<75)continue;
  if(green){
   chain([P(.12,.06),P(.55,.53),P(.9,.91)],null,tone('#235052','#f4f4d0'),2);
   chain([P(.1,.92),P(.55,.53),P(.84,.24)],null,tone('#235052','#f4f4d0'),2);
   for(let b=0;b<48;b++){let [x,y]=P(.13+random()*.72,.12+random()*.76);c.fillStyle=tone('#205143a1','#7fbc804d');c.beginPath();c.ellipse(x,y,5,3,0,0,6.284);c.fill();}
   continue;
  }
  let nx=dx>200?3:2,ny=2+Math.floor(random()*2);
  for(let m=0;m<nx;m++)for(let n=0;n<ny;n++){
   if(random()<.18)continue;
   const a=(i<1?.14:.10)+m*.77/nx,b=.13+n*.79/ny,bx=(.48+random()*.23)/nx,by=(.49+random()*.21)/ny;
   const h=(8+Math.pow(random(),1.9)*42)*(i===-1||!i?.66:1);
   const v1=corners(a,b,a+bx,b+by),v2=corners(a,b,a+bx,b+by,h);
   const roof=(day?['#d5d0c0','#d3cfc5','#d8d1c4','#d2cbc1']:['#232f40','#1e2b39','#202d3f','#253241'])[Math.floor(random()*4)];
   const y=v1[0][1];if(y<60||y>845||v1[0][0]<160||v1[0][0]>1750)continue;
   blocks.push({v1,v2,h,roof,y});
  }
 }
 for(let i=-8;i<=9;i++){
  if(i===0)continue;
  const fn=z=>column(i,z),w=i===-2||i===-3?17:11;
  band(fn,w+4,edge);band(fn,w,road);
 }
 band(river,117,tone('#0e2638','#7fb7cd'));band(river,115,tone('#144564','#b9dee9'));band(river,109,tone('#0f334c','#9acde5'));
 for(let i=0;i<34;i++){
  let a=random()*1800-220;let poly=curve(river,a,a+60+random()*135,random()*100-50);chain(poly,null,tone('#2569864d','#ffffff4f'),1);
 }
 for(let j=1;j<levels.length-1;j++){
  const z=levels[j],w=[2,5,8,11].includes(j)?26:12;
  const west=river(z),a=w>15?-1140:west+78,b=1140;
  function cross(x1,x2,v,col){
   let p=[pt(x1,crossing(x1,j)-v/2),pt(x2,crossing(x2,j)-v/2),pt(x2,crossing(x2,j)+v/2),pt(x1,crossing(x1,j)+v/2)];chain(p,col);
  }
  if(w>15)cross(west-100,west+105,w+13,edge);
  cross(a,b,w+4,edge);cross(a,b,w,road);
  if(w>15)cross(a,b,1.3,tone('#657285','#cccbc3'));
  else cross(-1140,west-79,w,road);
 }
 const routeBand=(fn,w,col)=>band(fn,w,col,-350,2260);
 routeBand(route,45,edge);routeBand(route,39,tone('#566375','#fdfbe8'));
 blocks.sort((a,b)=>a.y-b.y);
 for(let {v1:p,v2:q,roof,col,h} of blocks){
  chain(p.map(([x,y])=>[x+h*.24,y+h*.08]),tone('#060b1296','#8c877837'));
  const i=p[0][0]<960?1:3,u=(i+1)%4;
  chain([p[i],p[u],q[u],q[i]],tone('#131d2b','#b8b29e'));
  chain([p[0],p[1],q[1],q[0]],tone('#0c1522','#c6bdab'));
  chain(q,roof,tone('#2d3f53','#e4dfd1'),.86);
  if(h>30){for(let j of [.3,.64]){
   let a=p[0][1]*(1-j)+q[0][1]*j,b=p[1][1]*(1-j)+q[1][1]*j;
   line(p[0][0]+2,a,p[1][0]-2,b,tone('#31455c7a','#a7a8944d'),.95);
  }}
 }
 // Blue route with raised shoulders, edge light and two small chevrons.
 routeBand(route,25,tone('#082144','#3769a0'));routeBand(route,19,tone('#2054ca','#2862d9'));
 routeBand(route,12,tone('#3c98ff','#338fff'));routeBand(route,5.6,tone('#5cbaff','#4398ff'));
 chain(curve(route,-350,2130,-9.6),null,'#81d6ff',1.25);
 for(const z of [115,643,1210]){
  let [x,y]=pt(route(z),z);const [x1,y1]=pt(route(z+5),z+5);c.save();c.translate(x,y);c.rotate(Math.atan2(y1-y,x1-x)+Math.PI/2);c.scale(size(z),size(z));
  path('M-6 4 L0 -3 6 4',null,'#bcdcfa',2.4);c.restore();
 }
 const roadText=tone('#acbdcf','#6f726d'),water=tone('#6aa4c0','#296681');
 function street(s,x,y,r,font,col){
  c.save();c.translate(x,y);c.rotate(r);
  c.textAlign='center';c.font=font+'px "Noto Sans"';c.lineWidth=4;c.strokeStyle=tone('#111c28db','#edf0e3c9');c.strokeText(s,0,0);
  c.fillStyle=col;c.fillText(s,0,0);c.restore();
 }
 street('Северный проспект',1192,318,-.072,15,roadText);
 street('Садовая улица',774,420,-.15,15,roadText);
 street('ПАРК',1207,471,.06,14,tone('#86cdb1','#519556'));
 street('Мостовая улица',1136,604,.028,17,roadText);
 street('РЕКА',706,374,.28,13,water);
 street('Набережная',858,523,.046,14,roadText);
 box(0,0,1920,265,lin(0,70,0,265,tone('#06101bf5','#bccedac7'),tone('#0917257d','#d5dce655'),'#10263a00'));
 c.save();c.translate(960,539);
 orb(0,2,70,54,'14,121,255',.5);c.beginPath();c.ellipse(0,12,43,32,0,0,Math.PI*2);c.fillStyle='#19459b53';c.fill();c.strokeStyle='#66bbff88';c.lineWidth=1.5;c.stroke();
 path('M0 -34 L31 33 L0 21 L-31 33Z','#040f27b8');
 path('M0 -41 L29 23 Q31 28 26 26 L0 15 L-26 26 Q-31 28 -29 23Z',lin(-27,-5,24,17,'#ffff94','#ffe329','#ffc210'),'#ffed97',1.65);
 path('M0 -38 L28 25 L0 13Z','#ffae09');
 path('M0 -36 L0 13 L-27 25Z','#ffdf1e');line(-.5,-35,-.5,10,'#fffa8a',1.25);c.restore();
 return c.canvas;
};
