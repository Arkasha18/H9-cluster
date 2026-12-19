'use strict';
// Recover only the metal that moves from the fully depth-tested 3D assembly.
// The rendered periods share an atlas, never a playback clock. Bounds are
// expressed in screen coordinates so the Android view has no mirrored layout.
const fs=require('node:fs'),path=require('node:path');
module.exports=function bake(render,ctx,save,out){
 const regions=[];
 function part(axis,x,y,x1,y1,sign=1){
  regions.push({axis,x,y,w:x1-x,h:y1-y,sign,frames:[]});
 }
 part('FUEL',0,0,36,94);
 part('FUEL',149,0,196,94);
 part('RANGE',328,0,384,94);
 part('RANGE',384,14,626,55);
 part('CLOCK',626,0,675,80);
 part('GEAR',889,0,913,80);
 part('GEAR',1055,0,1079,80);
 part('CLOCK',1214,0,1268,80,-1);
 part('COOLANT',1280,14,1536,55,-1);
 part('COOLANT',1536,0,1594,94);
 part('OIL',1657,0,1694,94);
 part('AMBIENT',1772,0,1808,94);
 part('AMBIENT',1888,0,1920,94);
 part('INSTANT',25,490,82,563);
 part('INSTANT',197,490,231,563);
 part('AVERAGE',16,563,91,643);
 part('AVERAGE',203,563,257,643);
 part('ODO',0,643,35,720);
 part('DAY',151,643,190,720);
 part('TRIP',330,643,369,720);
 part('TRIP',505,643,556,720);
 part('VOLTAGE',1360,643,1388,720);
 part('STEERING',1525,643,1559,720);
 part('TORQUE',1680,643,1712,720);
 part('TORQUE',1896,643,1920,720);
 part('THRUST',1360,486,1404,643);
 part('THRUST',1431,486,1456,643);
 for(const [i,name] of ['FL','FR','RL','RR'].entries()){
  const x=1456+91*i,e=i<3?x+91:1808;
  part(name,x,486,e,516);
  part(name,x,570,x+79,585);
  part(name,x,614,e,643);
  if(i<3){
   part(name,x+74,516,e,570);
   part(name,x+79,570,e,585);
   part(name,x+74,585,e,614);
  }
 }
 part('HUB',1808,486,1836,643);
 part('HUB',1836,486,1920,643);
 const frames=24,cols=6,cellWidth=338;
 for(let n=0;n<frames;n++){
  const frame=render(n/frames);
  for(const a of regions)a.frames.push(frame.getImageData(a.x,a.y,a.w,a.h));
  if(n%6===0)console.log('Machining',n,frames);
 }
 const rects=[];
 for(const a of regions){
  const ref=a.frames[0].data;
  let l=a.w,t=a.h,r=-1,b=-1;
  for(let i=0;i<a.w*a.h;i++){
   const k=i*4;
   // Keep the calibrated alpha of the outer silhouette in housing.png.
   const moving=ref[k+3]===255 && a.frames.some(({data:v})=>
    Math.abs(v[k]-ref[k])+Math.abs(v[k+1]-ref[k+1])+Math.abs(v[k+2]-ref[k+2])>15);
   if(!moving){
    for(const f of a.frames)f.data.fill(0,k,k+4);
    continue;
   }
   const x=i%a.w,y=i/a.w|0;
   l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);
  }
  if(r<l)throw Error('Stationary part '+a.axis+' '+a.x+','+a.y);
  rects.push({...a,l,t,width:r-l+1,height:b-t+1});
 }
 // Skyline pack within a single phase. One-pixel gutters avoid filtered seams.
 const roof=new Uint16Array(cellWidth);
 rects.sort((a,b)=>b.height-a.height||b.width-a.width);
 for(const r of rects){
  let best=Infinity;
  for(let i=0;i<=cellWidth-r.width-1;i++){
   let top=0;
   for(let j=i;j<=i+r.width;j++)top=Math.max(top,roof[j]);
   if(top<best){best=top;r.dx=i;r.dy=top;}
  }
  roof.fill(best+r.height+1,r.dx,r.dx+r.width+1);
 }
 const cellHeight=Math.max(...roof);
 const sheet=ctx(cellWidth*cols,cellHeight*frames/cols);
 if(sheet.canvas.height>2048)throw Error('Atlas height '+sheet.canvas.height);
 const parts=[];
 for(const r of rects){
  for(let n=0;n<frames;n++){
   sheet.putImageData(r.frames[n],(n%cols)*cellWidth+r.dx-r.l,
      (n/cols|0)*cellHeight+r.dy-r.t,r.l,r.t,r.width,r.height);
  }
  parts.push([r.axis,r.x+r.l,r.y+r.t,r.width,r.height,r.dx,r.dy,r.sign]);
 }
 save('mechanics',sheet);
 console.log('Parts',parts.length,'atlas',sheet.canvas.width,sheet.canvas.height);
 const meta={frames,cols,cellWidth,cellHeight,parts};
 fs.writeFileSync(path.join(out,'mechanics.json'),JSON.stringify(meta)+'\n');
};
