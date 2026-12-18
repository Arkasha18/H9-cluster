'use strict';
function panelKit(c,Path) {
 function stops(g,a){a.forEach((v,i)=>Array.isArray(v)?g.addColorStop(v[0],v[1]):g.addColorStop(i/(a.length-1),v));return g;}
 const lin=(x,y,u,v,...a)=>stops(c.createLinearGradient(x,y,u,v),a),grad=(x,y,r,...a)=>stops(c.createRadialGradient(x,y,0,x,y,r),a);
 function path(s,fill,stroke,w=1){
  const p=typeof s==='string'?new Path(s):s;
  if(fill){c.fillStyle=fill;c.fill(p,'evenodd');}
  if(stroke&&w){c.lineWidth=w;c.strokeStyle=stroke;c.stroke(p);}
 }
 function line(x,y,u,v,col,w=1){c.beginPath();c.moveTo(x,y);c.lineTo(u,v);c.strokeStyle=col;c.lineWidth=w;c.stroke();}
 function box(x,y,w,h,fill){c.fillStyle=fill;c.fillRect(x,y,w,h);}
 function orb(x,y,w,h,str,amt,rot=0){
  c.save();c.translate(x,y);c.rotate(rot);c.scale(1,h/w);
  let fill=grad(0,0,w,'rgba('+str+','+amt+')','rgba('+str+','+amt*.35+')','rgba('+str+',0)');
  box(-w,-w,2*w,2*w,fill);c.restore();
 }
 function text(s,x,y,px,ink,font='FluxLabel',maxWidth=999){
  c.textAlign='left';c.textBaseline='alphabetic';let b,w;
  do{c.font=px+'px "'+font+'"';b=c.measureText(s);w=b.actualBoundingBoxLeft+b.actualBoundingBoxRight;
   if(w<=maxWidth-.6||px<10)break;px-=.25;
  }while(true);
  c.fillStyle=ink;c.fillText(s,x+.5*(b.actualBoundingBoxLeft-b.actualBoundingBoxRight),y);
  return {s,x,y,px,bounds:[x-w*.5,y-b.actualBoundingBoxAscent,x+w*.5,y+b.actualBoundingBoxDescent]};
 }
 return {lin,grad,path,line,box,orb,text};
}
