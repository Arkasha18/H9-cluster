'use strict';
// A coaxial face with a vanishing point behind the outer compressor. For any
// ring z is constant: both coordinates get the same scale, no tilt or shear.
// The slots on the rear shroud provide parallax independently of the face.
function mount(side,pan=0,inspect=false){
 const s=side?-1:1,view=Math.max(-1,Math.min(1,pan/18));
 const F=1150,scale=inspect?1.595:.825;
 const depth=(view+1)*.5;
 const x0=inspect?480-175*depth:238,cy=inspect?349+36*depth:337;
 const cx=side?1920-x0:x0;
 const px=inspect?.93*depth:.805+s*.085*view,py=inspect?.398*depth:.722+s*.066*view;
 function toView(x,y,z,casing=false){
  const k=scale*F/(F-z),back=casing?Math.max(0,-z-15):0;
  const X=x+px*back,Y=y-py*back;
  return [cx+s*X*k,cy+Y*k,z,s*X,Y,z];
 }
 return {s,cx,cy,F,px,py,scale,toView};
}
function angleAt(d,t){return (d.startDeg+d.travelDeg*t)*Math.PI/180}
function buildPod(eng,side,phase,lit){
 const {s,cx,cy,F,px,py,scale}=mount(side);
 const R=!!side;
 const {abs,sin,cos,min,max,sqrt,exp,PI:pi}=Math,tau=2*pi;
 const {vertex,mesh}=eng;
 const spin=s*phase*tau/11,load=.11,t=0;
 let casing=true;
 function V(i,x,y,z,m,l=0,occ=1,u=0,v=0,warm=0){
  const k=scale*F/(F-z),back=casing?max(0,-z-15):0;
  const X=x+px*back,Y=y-py*back;
  vertex(i,cx+s*X*k,cy+Y*k,z,s*X,Y,z,m,l,occ,u,v,warm);
 }
 function polar(i,a,r,z,m,l=0,occ=1,u=0,v=0,warm=0){
  V(i,cos(a)*r,sin(a)*r,z,m,l,occ,u,v,warm);
 }
 function ring(rows,n=122,a0=0,span=tau,tag=0){
  mesh(n,rows.length-1,(i,u,v,j,k)=>{
   const [r,z,m,l,o,w]=rows[k],a=a0+u*span;
   polar(i,a,r,z,m,l,o,0,0,w);
  },tag);
 }
 function pad(a,r,z,R,Z,span,m=3,l=0,n=7,shine=1,tag=0){
  const rows=[[r,z-1.0,0,0,.4],[r+.47,z+.31,m,l*.56,shine],[r+(R-r)*.34,z+(Z-z)*.34+.42,m,l,shine],
   [R-.45,Z+.4,m,l,shine],[R,Z-.09,2,l*.35,shine],[R+.05,Z-1.6,1,0,.42]];
  mesh(n,rows.length-1,(i,u,v,k,j)=>{
   const [r,z,m,c,o]=rows[j];
   let h=k===0||k===n?-.75:0;
   polar(i,a+(u-.5)*span,r,z+h,m,c,o);
  },tag);
 }
 // Receding barrel. All the bands share an axis, so through the slots
 // between the stop rings the moving drive drum and its bearings are visible.
 ring([[1,-312,1],[144,-312,1],[150,-310,2],[155,-304,3],[155,-299,1],[155,-286,2],
  [153,-282,9],[149,-281,4],[147,-278,0],[143,-278,2],[143,-246,1,0,.4],
  [137,-241,0],[135,-231,1],[135,-195,3,0,.5],[143,-193,2],[147,-166,1],
  [141,-158,1],[141,-143,2],[142,-68,0],[146,-56,2],[126,-95,0],[120,-117,1],[1,-124,0,0,.26]],154);
 ring([[142,-275,2],[144,-272,0],[144,-270,6,.86],[144,-263,6,1.48],[144,-260,6,.3],[142,-258,1],
  [142,-254,9],[146,-253,1],[146,-248,3],[144,-247,1]],148);
 // Individual cooling ribs in the outer shell.
 for(let j=0;j<68;j++){
  const a=j*tau/68;
  if(cos(a+.59)<-.36)continue;
  const rows=[[0,.10,1,.4],[.056,.55,2,.75],[.12,.96,4,.9],[.16,1,5,1],
    [.24,.97,4,.95],[.81,.69,2,.67],[1,0,0,.33]];
  mesh(6,rows.length-1,(i,u,v,l,k)=>{
   const [shift,h,m,o]=rows[k],w=sin(pi*u);
   polar(i,a+u*.098+shift*.082,135+h*(13+w*7),-246+u*54,m,0,o*(.35+.65*w),0,0,(1-w)*.48);
  });
 }
 ring([[138,-206,0],[143,-204,2],[145,-202,6,1.14],[146,-199,6,1.45],[147,-196,6,.3],[147,-193,0],[152,-191,9],
  [153,-186,4],[153,-181,5],[153,-171,5],[152,-168,4],[151,-167,1],[150,-164,9],
  [150,-162,1],[150,-158,2],[148,-155,0],[146,-154,3],[143,-150,1],[141,-146,0]],148);
 // Exposed axial compressor behind the front bell.
 for(let j=0;j<44;j++){
  const a=(j/44)*tau+spin;
  if(cos(a+.5)<-.54)continue;
  const steps=[[0,.13,1,0],[.22,.39,2,0],[.42,.61,2,.035],[.78,.85,3,.12],[.87,1,5,.03],[.914,1,9,.02],[.94,.97,4,.04],[.997,.15,0,0]];
  mesh(12,steps.length-1,(i,u,v,n,k)=>{
   const [f,h,m,l]=steps[k];
   const r=139+(13+7*u)*h*(.86+.14*sin(pi*u));
   const e=j%4===0&&f>.78?1.27:0;
   polar(i,a+u*.289+f*tau/44,r,-156+u*102,m,l+e,.38+.54*sin(pi*u),0,0,.14+.54*u);
  });
 }
 ring([[144,-150,2],[150,-149,6,.88],[154,-146,6,1.5],[154,-143,6,.45],[154,-141,1],[155,-138,3],[155,-134,1],[154,-133,0]],144);
 ring([[149,-86,1],[158,-82,9],[160,-81,1],[161,-76,2],[161,-74,9],[161,-70,0],[159,-69,1],
  [161,-66,6,1.63],[162,-61,6,1.3],[162,-59,6,.35],[163,-57,0],[164,-53,9],[165,-49,3],[166,-44,4],
  [168,-36,5],[170,-31,5],[171,-29,3],[171,-27,9],[171,-26,1],[171,-21,1],[172,-20,3],[173,-19,0]],170);
 // Interrupted external locking ribs bridge the rotating annulus.
 for(let j=0;j<13;j++){
  const a=j*tau/13-.08;
  if(cos(a+.52)<-.47)continue;
  const levels=[[0,0,1],[.045,.74,2],[.092,.98,9],[.145,1,4],[.22,.95,3],[.255,.92,3],
   [.29,.88,2],[.73,.88,2],[.78,.95,4],[.84,1,3],[.924,1,3],[.97,.87,9],[1,0,1]];
  mesh(10,levels.length-1,(i,u,v,n,k)=>{
   const [f,h,m]=levels[k];
   const w=.43+.57*Math.sin(pi*u);
   polar(i,a+f*(.17-.045*w)-.09*u,143+8*u+(11+4*u)*h,-192+u*108,m,0,.57+.42*w);
  });
 }
 casing=false;
 // Machined shell and stepped white ceramic front annulus.
 ring([[166,-21,1],[171,-20,2],[174,-18,3],[175,-16,9],[175,-15,2],[175,-10,1],[176,-9,3],
   [177,-8,0],[177,-6,9],[178,-4,4],[179,0,5],[180,5,5],[180,10,5],[179.8,14,4],[179.2,15,9],
   [178,16,5],[176.7,16.75,5],[173.7,16.75,5],[172.9,16.1,3],[172.25,15.2,9],[171.9,12.4,1],
   [171,11.8,0],[170,12.5,2],[169,13.2,4],[167.9,14.4,9],[166.6,15,3],[164,14.5,2],
   [163.7,13,1],[163,10,0],[161,9,1],[160,8.5,9],[159.6,6,0],[159,-9,1],[153,-12,0]],206);
 for(let j=0;j<12;j++){
  const a=tau*(j+.41)/12;
  pad(a,172,16.2,179,15.8,.019,1,0,4,.82);
  pad(a,172.5,17,178,16.4,.007,9,0,3,.85);
 }
 // The ribbed stator is part of the impeller, leaving a hollow opening.
 ring([[151,-7,1],[146,-27,2,0,.59],[122,-38,0,0,.54],[112,-44,1,.02,.22],[109,-56,0],
   [109,-66,2,.02,.87],[105,-72,9,.12,.84],[103,-78,0,0,.56],[101,-86,6,.88,.86],
   [99,-89,6,1.67,.88],[98,-97,1,.11,.52],[95,-100,0],[48,-104,1,0,.33]],142);
 // The inner row spins inside the stationary guide blades.
 for(let j=0;j<23;j++){
  const a=tau*(j-s*phase)/23;
  const profile=[[0,0,0,0],[.25,5,1,.03],[.57,9,1,0],[.73,13,2,0],[.85,15.3,3,.18],[.91,16,9,.24],[.96,15,3,0],[1,0,1,0]];
  mesh(10,profile.length-1,(i,u,v,n,k)=>{
   let [f,h,m,hot]=profile[k];
   const r=48+53*u,z=-32+u*11+h*(.36+.99*sin(pi*u));
   polar(i,a+.65*u+f*tau/23,r,z,m,(hot+(f>.88&&f<.96?(.52+.34*cos(a*3)):0)),.52+.51*sin(pi*u),0,0,.128+.26*u);
  });
 }

 // Every graduation is the raised terminal of one vane. The numeral is a
 // UV engraving on that same surface, including its rounding and axial slope.
 const count=R?44:33,ticks=R?32:24,da=s*tau/count;
 const validIndex=j=>j>=0&&j<=ticks;
 const major=j=>validIndex(j)&&j%4===0;
 const arc=abs(da);
 function toothAngle(j){return (R?40.90909091:139.09090909)*pi/180+da*j}
 for(let j=0;j<count;j++){
  const isGauge=validIndex(j),isMajor=major(j),a=toothAngle(j);
  const under=isGauge&&lit?1:0,red=R&&j>=24,flare=0;
  const lift=under*2.35+flare*3.1;
  const block=j>ticks;
  let half=isMajor?(R?1.12:.945):(block?.479:.464);
  let left=isMajor?half:major((j-1+count)%count)?1-(R?1.12:.945):.48;
  let right=isMajor?half:major((j+1)%count)?1-(R?1.12:.945):.48;
  if(R&&isMajor)left=right=.85;
  if(R&&!isMajor){left=major((j-1+count)%count)?.125:.48;right=major((j+1)%count)?.125:.48}
  function angle(u,q){return a+da*((u-.5)*.98*(1-q)+(-left+(left+right)*u)*q)}
  // The throat, bent aerofoil, edge chamfer and raised shoe are continuous.
  const spanA=[[-2,98,-42,1],[0,98,-29,3],[.08,99,-24,9],[.16,101,-22,2],[.39,104,-20,3],
    [.65,112,-15,2],[.79,116,-8,3],[.92,119,-4,4],[1,121,.9,2]];
  const blade=[[0,-9,0,.25],[.032,-3,1,.6],[.26,1,2,.81],[.57,3.8,3,.94],
   [.702,6,3,.88],[.77,7.5,2,.96],[.82,8.5,3,1],[.89,10,4,1.04],[.932,10.4,9,1],[.96,9.3,4,1],[1,-7,0,.32]];
  mesh(spanA.length-1,blade.length-1,(i,u,v,n,k)=>{
   const [prog,r,z,w]=spanA[n],p=max(0,prog),[f,h,m,k1]=blade[k];
   const alpha=angle(f,p*p)+s*(.193+.053*load)*(1-p);
   const heat=(under*1.02+red*.58)*(f>.775&&f<=.96?.63:.085)*(.14+p)+flare*.48;
   const hh=(1-.93*p*p)*(.68+under*.40+flare*.17);
   polar(i,alpha,r,z+h*hh+lift*p,n===0?0:m,heat*1.92,k1*(.25+.58*p),0,0,.12+under*.74);
  },isGauge?2:0);
  const shoe=[[117,-7,0,.5],[119,.5,2,.8],[120,2,4,1],[121.5,1,9,.95],[122,.65,1,.67],
   [124,1.45,1,.96],[129,2.4,1,1],[136,3.3,1,1],[142,4.35,1,1],[148,5.75,1,1],
   [150,6.1,2,.9],[151,6.7,9,1],[152,7.8,4,1],[154,7.8,3,1],[157,7,2,.97],
   [157.9,5,1,.85],[158,-9,0,.4]];
  const cap=[[0,-6,0],[.018,-1.23,1],[.045,-.1,9],[.062,0,2],[.24,.45,-1],[.5,.57,-1],
    [.76,.45,-1],[.938,0,2],[.955,-.1,9],[.982,-1.23,1],[1,-6,0]];
  mesh(shoe.length-1,cap.length-1,(i,u,v,n,k)=>{
   let [r,z,m,ao]=shoe[n],[f,b,side]=cap[k];
   const mid=angle(f,1),x=cos(mid)*r,y=sin(mid)*r;
   let mat=side<0?m:side;
   if(!isGauge)mat=side<0?2:mat;
   V(i,x,y,z+lift+b,mat,0,ao,0,0,(red?.48:0)+under*.23+flare*.46);
  });
  if(isGauge){
   const head=red?1.14:under*1.54;
   const width=arc*(isMajor?.51:.252);
   const r1=isMajor?149.5:142;
   pad(a,r1,7.1+lift,157.5,8.1+lift,width,head>.01?6:4,head+flare*.8,6,1,2);
   pad(a,118,-.12+lift,122.25,2.5+lift,width*2.07,head>.01?6:3,head*1.18+flare*.65,5,1,2);
  }else if(j%2===1){
   pad(a,125,2.4,146,6.8,.019,9,.02,4,.65);
  }
 }
 // Raised enamel markers, cut into the cylindrical running surface.
 for(let k=0;k<12;k++){
  const a=(k+.91)*tau/12;
  const h=.14+.54*load+.22*cos(t*.97+k*.9);
  ring([[163.8,11,0],[164.3,14,1],[164.78,15.2,6,.26+h],[165.41,15.4,6,.63+h],[166.02,14.4,1]],11,a-.156,.312);
 }
 // The lower bearing carries weight in the unused quadrant.
 for(let q=0;q<7;q++){
  const a=pi*.50+(q-3)*.131;
  pad(a,114,-2,119,2,.039,4,.03);
 }
 ring([[1,-73,0],[49,-73,1],[57,-62,3],[61,-55,9],[62,-47,0],[62,-32,2],[64,-25,0],[64,-23,6,.85],
  [65,-17,6,1.3],[65,-12,0],[68,-7,2],[71,3,9],[72,12,1],[74,17,3],[75,20,5],
  [75,25,4],[74,27,9],[73,27,2],[72,23,1],[71,23,0],[70,28,5],[69,29,9],[67,29,2],
  [66,27,1],[64,23,1],[60,20,0],[3,15,0]],122);
 ring([[65,25,1],[59,26,0],[.01,28,1]]);
}
