'use strict';
function boreBanks(eng,data){
 const {sin,cos,PI:pi,min,max,abs}=Math,tau=2*pi;
 const {mesh,vertex}=eng;
 // A cycle is one tooth pitch. All circular profiles below close at phase 1.
 // The Android renderer gives each region its own angular displacement.
 const pan=(data.pan||0)/18,phase=data.phase||0;
 // Each bank runs on a real horizontal spindle. In section the back half of each
 // drum meets an end plate, a shaft, a knurled bearing and a curved display.
 function bank(x0,x1,y,R,tilt,depth=0){
  const k=tilt+pan*.036,mid=(x0+x1)/2;
  const local=(i,x,a,r,m,e=0,occ=1,u=0,v=0,warm=0)=>{
   const dz=r*cos(a),dx=R-dz,dy=r*sin(a),wx=x+k*dx,wy=y+dy,wz=depth+dz-(x-mid)*k;
   vertex(i,wx,wy,wz,wx,wy,wz,m,e,occ,u,v,warm);
  };
  function revolve(rows,n=60,start=-pi,span=tau,tag=0,pic=null){
   mesh(rows.length-1,n,(i,u,v,j,l)=>{
    const [x,r,m,e,occ=1,warm=0]=rows[j];
    const a=start+v*span;
    local(i,x,a,R*r,m,e,occ,u,v,warm);
   },tag,pic);
  }
  revolve([[x0-6,.01,1],[x0-6,.48,2],[x0,.57,1],[x1,.57,1],[x1+6,.48,2],[x1+6,.01,1]]);
  function knurl(x,w,amount=.98,teeth=24,bright=1){
   // Ground herringbone teeth. The chevron is cut into the flank of each
   // tooth, so its highlights travel round the spindle with changing depth.
   const seq=[[0,.864,0],[.14,.875,1],[.29,.975,3],[.34,1,5],[.45,1,3],[.65,.99,2],[.76,.965,9],[.9,.87,0],[1,.864,0]];
   const pitch=tau/teeth;
   for(let j=0;j<teeth;j++){
    const a=(j+phase)*pitch;
    mesh(10,seq.length-1,(i,u,v,q,p)=>{
     const [t0,rr,m]=seq[p],tip=Math.abs(u-.5)*2;
     const edge=q===0||q===10,spine=q===5;
     local(i,x+w*u,a+(t0-.47*tip)*pitch,R*amount*rr*(edge?.94:spine?.966:1),
           spine&&m?10:m,0,bright*(edge?.49:1),0,0,spine?.42:.03);
    });
   }
  }
  // Cut scallops through the bronze race, leave two continuous steel rims.
  // Alternating facets have different normals and cast shadows on the cage.
  function race(x,w,outer,teeth,lit){
   const rows=[[0,.00,0],[.10,.04,1],[.17,.69,9],[.24,1,4],[.41,1,3],
               [.64,.96,10],[.73,.77,2],[.79,.13,1],[.93,.00,0],[1,.00,0]];
   const pitch=tau/teeth;
   for(let j=0;j<teeth;j++){
    mesh(4,rows.length-1,(i,u,v,q,p)=>{
     const [t,h,m]=rows[p];
     const edge=q===0||q===4,tip=!edge&&p>=3&&p<=5;
     const a=(j+phase+t+.19*u)*pitch;
     const alloy=lit&&tip?(p===3?4:p===4?12:13):m;
     local(i,x+(u-.5)*w,a,R*(outer-.071+.071*h-(edge?.026:0)),alloy,
           lit&&tip?(p===3?.14:.24):0,edge?.55:.91,0,0,lit?.27:.08);
    });
   }
  }
  function boss(x,side,w=14,lit=true){
   const shape=[
    [-.70,.57,1],[-.65,.91,0],[-.61,.94,9],[-.49,.979,4],[-.37,.99,5],
    [-.31,1,3],[-.24,.95,1],[-.22,.913,6,lit?.35:0],[-.18,.90,0],
    [0,.89,1],[.12,.90,0],[.15,.92,6,lit?.7:0],[.18,.964,2],
    [.24,.987,4],[.31,1,9],[.45,1,5],[.55,.97,4],[.61,.92,2],[.61,.85,3],
    [.60,.81,9],[.52,.774,0],[.5,.695,1],[.64,.652,3],[.72,.60,5],[.74,.56,4],
    [.74,.51,9],[.70,.464,1],[.69,.418,0],[.73,.405,2],[.82,.38,6,lit?.76:0],
    [.89,.34,4],[1,.30,3],[1,.21,2],[.90,.20,1],[.86,.125,0],[.86,.001,1]];
   revolve(shape.map(([u,r,m,e=0])=>[x+side*w*u,r,m,e]),60);
   race(x-.04*w*side,w*.435,.988,R>60?21:15,lit);
   // A second race on the end face, with bearing balls orbiting the shaft.
   const n=R>60?16:12;
   for(let b=0;b<n;b++){
    const angle=(b+phase)*tau/n;
    mesh(9,8,(i,u,v)=>{
     const lat=(u-.5)*pi,lon=v*tau;
     const r=.096*cos(lat);
     const radial=.725+r*cos(lon),tangent=r*sin(lon);
     local(i,x+side*w*(.64+.115*sin(lat)),angle+Math.atan2(tangent,radial),
           R*Math.hypot(radial,tangent),3,0,.91);
    });
   }
  }
  function rib(x,w,hot=false){
   const shape=[[-.55,.66,0],[-.54,.87,1],[-.46,.931,3],[-.36,.957,9],[-.29,.971,4],[-.235,.969,2],[-.2,.89,1],
    [-.09,.883,0],[-.067,.881,6,hot?1.34:0],[.078,.881,6,hot?1.21:0],[.1,.929,1],[.19,.96,9],[.25,.98,5],
    [.39,.976,4],[.47,.968,3],[.5,.912,1],[.51,.60,0]];
   revolve(shape.map(([u,r,m,e])=>[x+w*u,r,m,e]),62);
   race(x,w*.51,.98,R>60?20:14,hot);
  }
  function barrel(x1,x2,opts={}){
   const {tyre=false,skin=1}=opts;
   const width=x2-x1;
   const shape=[[0,.62,0,.4],[0,.815,1,.6],[.008,.845,2,.75],[.017,.875,2,.83],[.025,.883,1,.95],[.041,.889,1,1],
     [.104,.89,skin,1.04],[.30,.89,skin,1.04],[.5,.89,skin,1.04],[.70,.89,skin,1.04],
     [.896,.89,skin,1.04],[.958,.889,1,1],[.975,.883,1,.95],[.983,.875,2,.83],[.992,.845,2,.75],[1,.815,1,.6],[1,.62,0,.4]];
   mesh(shape.length-1,70,(i,u,v,j,n)=>{
    const a=(v-.5)*pi*1.28;
    const [p,r,m,sh]=shape[j];
    const x=x1+p*width,hx=v;
    const occ=sh*(1-.68*Math.pow(abs(sin(a)),6));
    local(i,x,a,r*R,m,0,occ,p,hx,Math.pow(max(0,sin(a)),6)*.2);
   });
   // The top and bottom shoulders are cut from the same barrel. Light
   // catches the edge of every link as it turns past the pressure window.
   if(tyre){
    const pitch=tau/25;
    for(let i=-9;i<=8;i++){
     const a=(i+phase)*pitch;
     for(let j=0;j<2;j++){
      const row=[[0,.88,0],[.018,.906,1],[.04,.94,3],[.063,.95,2],[.147,.95,8],[.185,.943,2],[.205,.88,0]];
      mesh(9,row.length-1,(i,u,v,p,k0)=>{
       const [t,r,m]=row[k0],x=x1+3+(.5*j+u*.496)*(width-6);
       const theta=a+t-.09+abs(u-j+.03)*.152;
       const fade=min(1,max(0,(abs(theta)-.88)/.22));
       local(i,x,theta,R*(.86+fade*(r-.86)),m,0,.18+.61*fade);
      });
     }
    }
    // Narrow worm gear in the slot separating pressure and wheel speed.
    // Pitch wraps along x, while the parent drum rotates about x.
    const pitchX=(width-12)/8;
    const row=[[0,0,0],[.19,0,1],[.30,1,12],[.38,1,10],[.57,.96,13],[.77,.57,1],[.88,0,0],[1,0,0]];
    for(let j=-1;j<9;j++){
     mesh(10,row.length-1,(i,u,v,p,k0)=>{
      const [t,h,m]=row[k0],a=(u-.5)*2.68;
      const dx=min(width-12,max(0,(j+t+phase-u*.53)*pitchX));
      const r=4.2+h*1.52;
      const z=R*.871+r*cos(a),y0=12+r*sin(a);
      local(i,x1+6+dx,Math.atan2(y0,z),Math.hypot(y0,z),m,h*.094,.8,0,0,.41);
     });
    }
   }
  }
  return {barrel,rib,boss,knurl,revolve,local};
 }

 // Fuel and temperature drums are coupled to a single shaft across the header.
 const fuel=bank(-18,356,46,46,.355);
 fuel.barrel(11,158);fuel.barrel(175,337);
 fuel.boss(1,-1,18);fuel.rib(166,19,true);fuel.boss(350,1,18);
 const temp=bank(1576,1934,46,45,-.328);
 temp.barrel(1587,1679);temp.barrel(1690,1793);temp.barrel(1802,1912);
 temp.boss(1578,-1,14);temp.rib(1684,11,true);temp.rib(1798,10,true);temp.boss(1920,1,15);
 const clock=bank(658,1223,39,39,.019);
 clock.barrel(668,894,{skin:11});clock.barrel(905,1061,{skin:1});clock.barrel(1070,1218,{skin:11});
 clock.boss(659,-1,14);clock.rib(899,14,true);clock.rib(1066,14,true);clock.boss(1226,1,14);
 // Hinged stops on the ends of the upper cross member.
 for(const s of [0,1]){
  const dir=s?-1:1,hub=s?1248:640;
  const gear=bank(hub-14,hub+14,39,32,.08*dir);
  gear.knurl(hub-12,24,.92,19);
  gear.rib(hub+dir*11,9);
 }
 // Fuel economy is read from two independent drums on staggered spindles.
 const instant=bank(44,207,526,35,.12);
 instant.barrel(74,205);instant.boss(208,1,9);instant.rib(68,13,true);
 instant.knurl(35,25,.91,20);
 const avg=bank(37,218,602,38,.297);
 avg.barrel(70,208);avg.boss(219,1,15);avg.rib(65,13,true);avg.knurl(24,33,.96,21);
 // Recessed mechanical distance counters.
 const trip=bank(-8,523,682,37,.286);
 trip.barrel(10,161,{drum:true});trip.barrel(174,336,{drum:true});trip.barrel(349,512,{drum:true});
 trip.boss(1,-1,15);trip.rib(167.5,14);trip.rib(342,14);trip.boss(523,1,15);
 // Driveline readings. The blank sleeve is left to the factory mode indicator.
 const motor=bank(1380,1930,682,37,-.073);
 motor.barrel(1378,1537);motor.barrel(1551,1690);motor.barrel(1704,1908);
 motor.boss(1377,-1,9);motor.rib(1544,14);motor.rib(1697,14);motor.boss(1918,1,17);
 const wheels=bank(1392,1865,565,77,-.125);
 wheels.barrel(1385,1444,{skin:2});wheels.boss(1389,-1,14);wheels.rib(1449,12,true);
 for(let i=0;i<4;i++){
  const a=1497+91*i;
  wheels.barrel(a-41,a+41,{tyre:true,skin:11});
  if(i<3)wheels.rib(a+45.5,10,false);
 }
 wheels.boss(1822,1,20);wheels.knurl(1840,53,.88,28,.91);wheels.boss(1905,1,25);
}
