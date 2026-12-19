'use strict';
// A single perspective rasterizer for the entire instrument, including its type.
// Each attribute follows the same depth and visibility tests as the base metal.
function machine(env,S){
 const W=1920*S,H=720*S,M=W*H,pixels=env.create(W,H).getContext('2d');
 const im=pixels.createImageData(W,H),pix=im.data,dep=new Float32Array(M),ids=new Uint8Array(M),glare=new Uint8Array(M);
 const {max,min,sin,cos,sqrt,abs,floor,ceil,exp}=Math,step=15,buf=new Float64Array(1950000);
 const peak=(p,r)=>1/(1+p*p/(r*r)),cl=x=>max(0,min(1,x));
 // Colours of the studio lamps. Shape, orientation and width are shared by all parts.
 // velvet, basalt, tungsten, alloy, pearl, ceramic, red lacquer, glass, rubber, palladium, warm steel.
 const mat=[
 [.025,.036,.048,.045,.02],[.064,.079,.102,.21,.03],[.162,.195,.226,.59,.19],
 [.30,.344,.393,.86,.27],[.643,.689,.72,.69,.14],[.94,.97,.99,.32,.067],
 [.85,.122,.021,.55,.09],[.023,.040,.060,.16,.03],[.060,.064,.073,.105,.02],
 [.27,.276,.29,1.52,.47],[.315,.264,.216,.88,.25],[.038,.052,.065,.09,.005],
 [.58,.226,.069,.48,.12],[.239,.091,.052,.323,.065]
 ];
 let shadeT=0,pass=0,graphic=null,id=0,exposure=1,angle=0;
 function clear(t,q,style=0){
  shadeT=t||0;angle=q||0;pass=style;dep.fill(0);pix.fill(0);ids.fill(0);glare.fill(0);
 }
 // Input coordinates of the projected vertex are supplied together with
 // camera-relative coordinates in millimetres. Z grows towards the driver.
 function vertex(i,x,y,z,X,Y,Z,m,light=0,ao=1,u=0,v=0,warm=0){
  buf[i]=x*S;buf[i+1]=y*S;buf[i+2]=z+1024;buf[i+3]=X;buf[i+4]=Y;buf[i+5]=Z;
  buf[i+6]=m;buf[i+7]=light;buf[i+8]=ao;buf[i+9]=u;buf[i+10]=v;buf[i+11]=warm;
 }
 function shade(i,a,b,c,d){
  const u=buf[b+3]-buf[a+3],v=buf[b+4]-buf[a+4],w=buf[b+5]-buf[a+5];
  const l=buf[d+3]-buf[c+3],j=buf[d+4]-buf[c+4],k=buf[d+5]-buf[c+5];
  let nx=v*k-w*j,ny=w*l-u*k,nz=u*j-v*l;
  let g=1/sqrt(nx*nx+ny*ny+nz*nz+1e-10);nx*=g;ny*=g;nz*=g;
  const x=buf[i]/S,y=buf[i+1]/S,z=buf[i+5];
  let vx=(960-x)*.000174+angle*.004,vy=(325-y)*.00037,vz=1;
  g=1/sqrt(vx*vx+vy*vy+1);vx*=g;vy*=g;vz*=g;
  let ctx=vx*nx+vy*ny+vz*nz;
  if(ctx<0){nx=-nx;ny=-ny;nz=-nz;ctx=-ctx}
  const rx=2*ctx*nx-vx,ry=2*ctx*ny-vy,rz=2*ctx*nz-vz;
  const m=buf[i+6],c0=mat[m],ambient=buf[i+8],s=buf[i+7],warm=buf[i+11];
  const fr=(1-ctx)*(1-ctx),soft=cl(-.34*nx-.746*ny+.55*nz);
  const aoi=cl(.47+.43*nz-.1*ny);
  const envx=rx+.135*cos(x*.012+y*.006)+.00013*(x-960),envy=ry+.13*rx+z*.00055;
  const overhead=peak(envy+.52,.16)*cl(.6+rz);
  const skylight=peak(envy+.69,.047)*cl(.92+rz);
  const edge=peak(envx+.67-.35*ry,.053)*cl(.55+rz);
  const rim=peak(envx-.60+.25*ry,.128)*cl(.65+rz);
  const edge2=peak(envx-.76+.25*ry,.03)*cl(.77+rz);
  const desk=peak(ry-.74-.15*rx,.048)*cl(1-rz);
  const studio=peak(ry-.14+rx*.48,.18)*cl(.95-rz);
  const ice=peak(envx+.06,.42)*peak(envy+.17,.20)*cl(rz-.6);
  const floor=peak(ry-.42+rx*.22,.086)*cl(rz+.4);
  const key=.104+.50*soft+.286*aoi+.075*cos(.023*x+.004*y)+.055*cos(.026*y);
  const daylight=(overhead*.72+skylight*1.18+edge*1.33+rim*.59+edge2*.96+desk*.9+studio*.37+ice*.52+floor*.21);
  const c1=c0[3]*(.85+.14*soft),grazing=c0[4]*fr;
  const reflection=c1*(daylight+.105*(1-ry)+.04)+grazing;
  const hot=.55*peak(ry+.56*rx-.51,.086)*cl(.73+rz)+.33*peak(rx-.3,.38)*cl(-rz);
  const l1=ambient*exposure*237;
  const cold=(.28*edge+.56*desk+.31*ice+.3*rim+.16*overhead)*c1;
  let r=(c0[0]*key+reflection*.94-.31*cold+warm*(.26+hot))*l1;
  let g1=(c0[1]*key+reflection*.98+.02*cold+warm*(.052+.185*hot))*l1;
  let b1=(c0[2]*key+reflection+.20*cold+warm*.013)*l1;
  if(s>0){r+=284*s;g1+=41*s+max(0,s-.89)*52;b1+=2*s+max(0,s-1.22)*60;}
  else if(s<0){r-=s*146;g1-=s*221;b1-=s*246;}
  buf[i+12]=min(310,r+3);buf[i+13]=min(297,g1+4);buf[i+14]=min(282,b1+5);
 }
 function tri(i,j,k){
  const A=buf,x=A[i],y=A[i+1],b=A[j]-x,c=A[j+1]-y,d=A[k]-x,e=A[k+1]-y;
  const area=b*e-c*d;if(abs(area)<.00001)return;
  const u0=max(0,ceil(x+min(0,b,d)-.5)),u1=min(W-1,floor(x+max(0,b,d)-.5));
  const v0=max(0,ceil(y+min(0,c,e)-.5)),v1=min(H-1,floor(y+max(0,c,e)-.5));
  const a=e/area,f=-d/area,q=-c/area,v=b/area;
  for(let yy=v0;yy<=v1;yy++){
   let h=(u0+.5-x)*a+(yy+.5-y)*f,l=(u0+.5-x)*q+(yy+.5-y)*v;
   for(let xx=u0,idx=yy*W+u0;xx<=u1;xx++,idx++,h+=a,l+=q){
    const m=1-h-l;
    if(min(m,h,l)<-.000001)continue;
    const z=m*A[i+2]+h*A[j+2]+l*A[k+2];
    if(z<dep[idx])continue;
    let r=m*A[i+12]+h*A[j+12]+l*A[k+12],g=m*A[i+13]+h*A[j+13]+l*A[k+13],blue=m*A[i+14]+h*A[j+14]+l*A[k+14];
    let flag=id;
    if(graphic){
     const u=m*A[i+9]+h*A[j+9]+l*A[k+9],t=m*A[i+10]+h*A[j+10]+l*A[k+10];
     const tx=(u*(graphic.w-1)+.5)|0,ty=(t*(graphic.h-1)+.5)|0;
     if(tx>=0&&tx<graphic.w&&ty>=0&&ty<graphic.h){
      let p=(ty*graphic.w+tx)*4,alpha=graphic.d[p+3]/255;
      if(alpha>.004){
       let light=max(.3,m*A[i+8]+h*A[j+8]+l*A[k+8]);
       let inv=1-alpha;light*=alpha;
       r=r*inv+graphic.d[p]*light;g=g*inv+graphic.d[p+1]*light;blue=blue*inv+graphic.d[p+2]*light;
       if(graphic.d[p]+graphic.d[p+1]+graphic.d[p+2]>90)flag=graphic.tag;
      }
     }
    }
    const idx4=idx*4;
    dep[idx]=z;ids[idx]=flag;
    const s=m*A[i+7]+h*A[j+7]+l*A[k+7];
    glare[idx]=min(255,max(0,s*195));
    pix[idx4]=r;pix[idx4+1]=g;pix[idx4+2]=blue;pix[idx4+3]=255;
   }
  }
 }
 function mesh(n,m,fn,tag=0,pic=null){
  id=tag;graphic=pic;
  let stride=(m+1)*step,i=0;
  if((n+1)*stride>=buf.length)throw Error('Mesh too large');
  for(let u=0;u<=n;u++)for(let v=0;v<=m;v++,i+=step)fn(i,u/n,v/m,u,v);
  i=0;
  for(let u=0;u<=n;u++)for(let v=0;v<=m;v++,i+=step)
   shade(i,u?i-stride:i,u<n?i+stride:i,v?i-step:i,v<m?i+step:i);
  i=0;
  for(let u=0;u<n;u++,i+=step)for(let v=0;v<m;v++,i+=step){
   let j=i+stride;tri(i,j,j+step);tri(i,j+step,i+step);
  }
 }
 // Occlusion is measured between visible surfaces, not painted into the background.
 const kernel=[[-2,-2],[2,-3],[-1,3],[4,2],[-7,-1],[-3,-7],[6,-7],[1,7],[-13,-11],[13,7],[-2,-19],[19,-5],[-29,-21],[-8,-32]];
 const ofs=kernel.map(([x,y])=>Math.round(x*S)+W*Math.round(y*S));
 const threshold=kernel.map(([x,y])=>3+Math.sqrt(x*x+y*y)*.68);
 function finish(quality=1){
  for(let y=0;y<H;y++){
   let y0=y/S;
   for(let x=0,i=y*W;x<W;x++,i++){

    let z=dep[i];if(!z)continue;
    const p=i*4,flag=ids[i];
    if(pass===1&&(flag===1||flag>=4)){pix[p+3]=0;continue}
    if(pass>=2&&(!flag||pass===3&&flag===3)){pix[p+3]=0;continue}
    if(!quality)continue;
    let occ=0,bloom=0;
    for(let n=0;n<ofs.length;n++){
     const j=i+ofs[n],v=dep[j]-z;
     if(v>threshold[n])occ+=n<4?.104:n<8?.084:.057;
     if(glare[j])bloom+=glare[j]*(n<4?.13:n<8?.075:.03);
    }
    const a=flag===1||flag>=4?.995-max(0,occ-.48)*.3:max(.24,1-occ*.88);
    let shine=glare[i]>.4?.16:.99;
    const grain=(mixer(x,y)-.5)*3*min(1,pix[p+1]*.015);
    pix[p]=pix[p]*a+shine*bloom+grain;
    pix[p+1]=pix[p+1]*a+shine*bloom*.21+grain;
    pix[p+2]=pix[p+2]*a+shine*bloom*.031+grain;
   }
  }
  pixels.putImageData(im,0,0);return pixels.canvas;
 }
 function mixer(x,y){let s=Math.imul(x,1664525)^Math.imul(y,1013904223);s=Math.imul(s^(s>>>15),2246822519);return (s>>>0)/4294967296;}
 return {clear,vertex,mesh,finish,W,H,S,ids,dep,pix};
}
