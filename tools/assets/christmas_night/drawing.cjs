'use strict';
function tools(c,Path) {
  const rad=a=>a*Math.PI/180;
  const point=(x,y,r,a)=>[x+r*Math.cos(rad(a)),y+r*Math.sin(rad(a))];
  function stops(g,a){
    a.forEach((v,i)=>Array.isArray(v)?g.addColorStop(v[0],v[1]):g.addColorStop(i/(a.length-1),v));
    return g;
  }
  const lin=(x,y,u,v,...a)=>stops(c.createLinearGradient(x,y,u,v),a);
  const grad=(x,y,r,...a)=>stops(c.createRadialGradient(x,y,0,x,y,r),a);
  function paint(p,fill,stroke,width=1) {
    if(fill){c.fillStyle=fill;c.fill(p);}
    if(stroke&&width>0){c.strokeStyle=stroke;c.lineWidth=width;c.stroke(p);}
  }
  const path=(s,...a)=>paint(new Path(s),...a);
  function ellipse(x,y,rx,ry,fill,stroke,w=1,angle=0) {
    const p=new Path();p.ellipse(x,y,rx,ry,rad(angle),0,Math.PI*2);paint(p,fill,stroke,w);
  }
  const dot=(x,y,r,...a)=>ellipse(x,y,r,r,...a);
  function box(x,y,w,h,fill,r=0,stroke,sw=1) {
    if(!r&&!stroke){c.fillStyle=fill;c.fillRect(x,y,w,h);return;}
    const p=new Path();p.roundRect(x,y,w,h,r);paint(p,fill,stroke,sw);
  }
  function line(x1,y1,x2,y2,stroke,w=1) {
    c.beginPath();c.moveTo(x1,y1);c.lineTo(x2,y2);c.strokeStyle=stroke;c.lineWidth=w;c.stroke();
  }
  function arc(x,y,r,a,b,stroke,w=1) {
    if(a>=b)return;
    c.beginPath();c.arc(x,y,r,rad(a),rad(b));c.strokeStyle=stroke;c.lineWidth=w;c.stroke();
  }
  function star(x,y,r,col,n=4,k=.21,rotation=0,ratio=1){
    const p=new Path();
    for(let i=0;i<2*n;i++){
      const [u,v]=point(0,0,i%2?r*k:r,i*180/n+rotation-90);
      if(!i)p.moveTo(x+u*ratio,y+v);else p.lineTo(x+u*ratio,y+v);
    }p.closePath();paint(p,col);
  }
  function flake(x,y,r,col,w=1,rotation=0){
    c.save();c.translate(x,y);c.rotate(rad(rotation));c.lineCap='round';
    for(let i=0;i<6;i++){
      line(0,0,0,-r,col,w);
      for(const s of [-1,1]){
        line(0,-r*.55,s*.245*r,-r*.78,col,w*.84);
        line(0,-r*.28,s*.19*r,-r*.37,col,w*.77);
      }
      c.rotate(Math.PI/3);
    }c.restore();
  }
  function glow(x,y,r,rgb='255,172,49',alpha=.6) {
    dot(x,y,r,grad(x,y,r,'rgba('+rgb+','+alpha+')','rgba('+rgb+','+(alpha*.24)+')','rgba('+rgb+',0)'));
  }
  function clipBall(x,y,r){c.beginPath();c.arc(x,y,r,0,2*Math.PI);c.clip();}
  function centred(text,x,y,size,color,font='PFLabel',max=999) {
    let m,w;
    do{
      c.font=size+'px "'+font+'"';c.textAlign='left';c.textBaseline='alphabetic';m=c.measureText(text);
      w=m.actualBoundingBoxLeft+m.actualBoundingBoxRight;
      if(w<=max-.75||size<=9)break;
      size-=.25;
    }while(true);
    const origin=x+(m.actualBoundingBoxLeft-m.actualBoundingBoxRight)*.5;
    c.fillStyle=color;c.fillText(text,origin,y);
    const b=[x-w/2,y-m.actualBoundingBoxAscent,x+w/2,y+m.actualBoundingBoxDescent];
    return {text,size,bounds:b.map(v=>+v.toFixed(2)),visualCenter:[x,+(b[1]/2+b[3]/2).toFixed(2)]};
  }
  return {rad,point,lin,grad,paint,path,ellipse,dot,box,line,arc,star,flake,glow,clipBall,centred};
}
module.exports={tools};
