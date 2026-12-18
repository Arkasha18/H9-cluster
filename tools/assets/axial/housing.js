'use strict';
function mountFrame(eng,data){
 const {vertex,mesh}=eng;
 const {PI,sin,cos,min,max,hypot}=Math;
 // Structural castings are deliberately set back from the moving parts.
 const profiles={
 cradle:[[-.5,-25,0,.4],[-.46,-7,1,.48],[-.42,-3,3,.62],[-.354,0,2,.61],[-.27,0,1,.6],[-.25,4,2,.64],
   [-.204,6,3,.78],[-.194,6,1,.8],[-.14,4,0,.74],[-.06,5,1,.72],[.29,5,1,.76],[.32,4,2,.7],[.34,4,4,.65],[.42,0,1,.7],[.5,-14,0,.36]],
 flute:[[-.5,-10,0,.33],[-.36,-1,2,.6],[-.30,1,3,.55],[-.21,1,2,.77],[.11,1,1,.6],[.26,0,0,.42],[.35,-4,0,.24],[.5,-6,0,.2]],
 trail:[[-.5,-11,0,.4],[-.4,-5,2,.6],[-.29,-3,3,.7],[-.22,-7,0,.6],[-.12,-6,6,.86,.55],[.07,-5,6,1,1.3],[.18,-5,6,.87,.96],
  [.24,-5,0,.45],[.28,-2,3,.55],[.35,0,4,.72],[.45,0,2,.6],[.5,-7,1,.35]]
 };
 for(const s of [0,1]){
  const D=s?-1:1,view=(data.pan||0)*D/18;
  function plot(i,x,y,z,m,e=0,k=1){
   const X=s?1920-x:x;
   vertex(i,X,y,z,X,y,z,m,e,k,0,0,.046);
  }
  function strut(p,q,w,name,depth=-510,emission=1){
   const [x,y]=p,dx=q[0]-x,dy=q[1]-y,d=hypot(dx,dy),nx=-dy/d,ny=dx/d,shape=profiles[name];
   mesh(max(7,Math.ceil(d/7)),shape.length-1,(i,u,v,n,k)=>{
    const [a,z,m,o,l=0]=shape[k],tw=w*a,h=sin(u*PI),gap=min(1,h*4);
    plot(i,x+dx*u+tw*nx,y+dy*u+tw*ny,depth+z+h*4,m,l*emission*(.21+.79*h),o*(.32+.42*gap));
   });
  }
  function rivet(x,y,r,z){
   const section=[[0,1,0],[.31,1,1],[.39,3,3],[.49,4,2],[.54,4,3],[.59,3.8,9],[.68,1,1],[.76,1,0],[.82,2,2],[1,0,0]];
   mesh(24,section.length-1,(i,u,v,n,k)=>{
    const [p,h,m]=section[k],a=PI*2*u;
    plot(i,x+cos(a)*p*r,y+sin(a)*p*r,z+h,m,0,.78);
   });
  }
  function bow(p,w,type,z,gain=1){
   const rail=profiles[type];
   mesh(110,rail.length-1,(i,u,v,n,k)=>{
    const a=1-u,b=u*u,t=a*a;
    const p0=p[0],p1=p[1],p2=p[2],p3=p[3];
    let x=p0[0]*t*a+3*p1[0]*t*u+3*p2[0]*b*a+p3[0]*b*u;
    let y=p0[1]*t*a+3*p1[1]*t*u+3*p2[1]*b*a+p3[1]*b*u;
    let dx=(p1[0]-p0[0])*t+2*a*u*(p2[0]-p1[0])+(p3[0]-p2[0])*b;
    let dy=(p1[1]-p0[1])*t+2*a*u*(p2[1]-p1[1])+(p3[1]-p2[1])*b;
    const [f,d,m,sh,l=0]=rail[k],inv=w/hypot(dx,dy),h=.39+.61*sin(pi*u);
    plot(i,x-f*dy*inv,y+f*dx*inv,z+d,m,l*gain*h,sh*h*.96);
   });
  }
  const pi=PI;
  // One wishbone captures the turbine from above, the other anchors it at the sill.
  bow([[-20,383],[42,196],[150,142],[434,76]],86,'cradle',-594);
  bow([[-22,350],[59,126],[198,136],[396,75]],28,'flute',-556);
  bow([[-18,247],[81,133],[112,138],[325,82]],16,'trail',-537,.78);
  strut([-14,80],[390,56],59,'cradle',-573);
  bow([[-18,301],[30,192],[160,142],[407,84]],12,'flute',-428);
  const a=402+view*15,b=162-view*14;
  bow([[339,4],[425,77],[a+124,b-115],[a+26,b+54]],53,'cradle',-535);
  bow([[399,43],[422,105],[a+114,b-88],[a+21,b+59]],12,'trail',-510,1.05);
  for(let n=0;n<12;n++){
   const k=n*15;
   strut([k-38,216-k*.43],[k+22,88],13,'flute',-572,.38);
  }
  bow([[38,211],[6,301],[27,494],[46,611]],65,'cradle',-558);
  bow([[19,209],[3,317],[12,427],[23,566]],10,'trail',-496,.77);
  bow([[106,167],[31,264],[14,437],[126,497]],50,'cradle',-525);
  bow([[112,170],[21,280],[17,436],[133,496]],11,'trail',-475,.57);
  strut([92,464],[23,607],32,'flute',-525);
  strut([103,439],[188,515],43,'cradle',-515);
  if(s){
   strut([15,467],[444,516],49,'cradle',-552);
   strut([189,398],[503,518],57,'cradle',-555);
   bow([[201,407],[345,452],[365,480],[473,511]],12,'trail',-496,.83);
   strut([13,625],[497,656],40,'cradle',-541);
  }else{
   strut([18,646],[190,592],25,'flute',-551);
   strut([43,493],[183,490],14,'trail',-509,.87);
   strut([4,567],[202,561],19,'cradle',-451);
   strut([12,650],[243,643],21,'cradle',-523);
  }
  strut([533,655],[2,656],22,'cradle',-505);
  strut([2,713],[508,713],18,'flute',-504);
  // The return screw runs in a window between two fixed guides. Its shallow
  // flutes recede behind the upper and lower lips of the casting.
  strut([532,39],[916,39],70,'cradle',-501);
  strut([319,32],[637,32],56,'cradle',-453);
  const land=[[0,0,0],[.09,.12,0],[.31,.91,2],[.44,1,3],[.58,1,2],[.72,.89,1],[.96,0,0],[1,0,0]];
  for(let j=-2;j<24;j++){
   mesh(15,land.length-1,(i,u,v,n,k)=>{
    const [p,d,m]=land[k],a=(u-.5)*2.21;
    const x=385+(j+p+(data.phase||0))*13.5-a*9;
    const r=18+d*4;
    const shade=Math.max(0,Math.min(1,(x-384)/24,(638-x)/25));
    plot(i,Math.max(384,Math.min(638,x)),34.5+Math.sin(a)*r,-412+Math.cos(a)*r,
       m,0,.16+shade*(.4+.12*d));
   });
  }
  strut([362,13],[641,12],9,'trail',-338,1);
  strut([360,56],[646,57],10,'flute',-334);
  rivet(24,212,9,-311);rivet(33,442,8,-316);rivet(133,143,9,-323);
  rivet(437,89,9,-306);rivet(99,477,8,-340);
 }
}
function bed(c,g){
 const {orb,lin,path,box,line}=g;
 box(0,0,1920,78,lin(0,2,0,78,'#1c2633','#0e131d','#03070b','#080c10','#05080da0'));
 for(let s=0;s<2;s++){
  c.save();if(s){c.translate(1920,0);c.scale(-1,1)}
  path('M0 0 H471 C528 51 547 122 540 241 C480 271 382 354 329 399 C247 466 170 486 199 519 L211 589 L245 645 H0Z',
   lin(0,86,392,330,'#11161d','#0b0e13','#070d15','#040710','#03070a00'));
  path('M0 65 H424 Q492 96 521 174 L71 385 L0 324Z',lin(0,61,340,355,'#070d14','#080d15','#04060b','#0000'));
  orb(220,263,231,124,'207,62,20',.15,-.618);
  orb(92,185,158,80,'59,79,99',.34,-.53);orb(49,413,39,101,'255,59,9',.14,.11);
  orb(162,320,126,207,'24,36,47',.3,.52);
  orb(219,219,124,83,'255,108,32',.155,-.49);
  orb(366,237,182,71,'4,7,10',.91,-.36);
  orb(304,347,159,41,'3,6,8',.8,-.52);
  orb(224,146,153,19,'255,95,16',.19,-.32);
  orb(127,121,144,36,'64,82,92',.26,-.32);
  orb(64,479,123,12,'255,91,25',.18,.08);
  if(s){
   path('M0 423 L396 450 Q523 464 554 530 L550 676 H0Z',lin(0,460,539,486,'#080d15','#040810','#01030800'));
   orb(234,497,132,27,'255,72,21',.14,-.07);
  }
  path('M0 644 H514 Q554 647 554 681 Q554 720 514 720 H0Z',lin(0,646,0,723,'#0e1114','#070c12','#02050a'));
  c.restore();
 }
}
