'use strict';
// Hand-built miniature landscapes. Coordinates are relative to the centre of each glass sphere.
function globe(c,g,x,y,right,rng){
  const {rad,lin,grad,ellipse,dot,box,line,path,arc,star,glow,clipBall}=g;
  c.save();c.translate(x,y);
  const gold=lin(-90,-120,82,120,'#fffada','#b27a2d','#64310c','#e7b655','#fff5ba','#b47a2c','#58321c','#b27d32','#fff3b6');
  const edge=lin(-116,92,113,-110,'#62432b','#e6a14a','#fff3a7','#674016','#41220f','#fada86','#fff5cb','#b06015');
  dot(0,0,148.6,'#162431');
  dot(0,0,147.2,gold,'#e2af62',.65);
  dot(0,0,145.8,'#412915');
  dot(0,0,144.5,edge);
  dot(0,0,141.7,'#162639','#653f20',1);
  // Knurled gilt rim with a second, fine wire inside the bevel.
  c.save();
  for(let i=0;i<256;i++){
    c.rotate(Math.PI/128);
    line(0,141.5,0,143.5,i%2?'#70441d9e':'#ffeba686',.68);
  }c.restore();
  dot(0,0,140.8,'#132631',gold,1.35);
  dot(0,0,138.1,'#0b1821','#b99256',.65);
  c.save();clipBall(0,0,137.4);
  // Blue hour. The upper half stays dark for high-contrast white digits.
  box(-140,-140,280,280,lin(0,-138,0,140,[0,'#1a3747'],[.28,'#0c2232'],[.53,'#071825'],[.62,'#103550'],[.75,'#407398'],[.87,'#e19d63'],[1,'#143044']));
  dot(0,0,139,grad(-42,-79,170,'#35627335','#1c32431c','#00091400'));
  const horizon=right?35:-32;
  glow(horizon,86,74,'255,171,83',.47);
  for(let j=0;j<90;j++){
    const u=rng()*251-125,v=rng()*189-112;
    if(v<38&&Math.abs(u)<87)continue;
    const r=.22+rng()*.94;
    dot(u,v,r,'rgba(200,238,255,'+(.09+rng()*.41)+')');
  }
  for(const [u,v] of [[-57,53],[51,38],[76,52],[-76,28],[19,49]]){
    glow(u,v,6,'245,237,196',.33);star(u,v,1.7+rng()*2.2,'#fffae1',4,.23,0,.7);
  }
  // Three planes of mountains and snow-covered forest.
  for(let k=0;k<3;k++){
    const a=53+k*16;
    let s='M-155 154';
    for(let i=-150;i<=150;i+=5){
      const h=a+17*Math.cos(i/25+k/2)+3*Math.sin(i/8)-rng()*3;
      s+=' L'+i+' '+h;
    }path(s+' L150 150 Z',['#3f6989','#274c6c','#1d3953'][k]);
    for(let i=-116;i<117;i+=3+rng()*3){
      const h=a+17*Math.cos(i/25+k/2)+3*Math.sin(i/8)+3;
      const t=(.28+rng()*.8)*(k+1)*8;
      path('M'+(i-3)+' '+(h+3)+' l3 -'+t+' l3 '+t+'Z',['#497393','#345977','#193751'][k]);
    }
  }
  path('M-142 98 Q-97 78 -24 89 T144 82 V154 H-144Z',lin(0,82,0,140,'#d7efff','#6494bb','#385673'));
  // Irregular boughs, visible snow on the tops, light strands wrapping a tree.
  function fir(u,v,h,shade,snow,lit=false) {
    c.save();c.translate(u,v);c.scale(h/100,h/100);
    box(-1.6,-53,3.2,54,'#2b2830');
    for(let k=0;k<9;k++){
      const span=(28-k*2.7)*(.86+.23*rng()),a=-5-k*10.4;
      const base='M0 '+(k===8?-100:a-28)+' ';
      let s=base;
      for(let j=0;j<=16;j++){
        const w=j/8-1,b=a+Math.sin(j*1.7)*2+rng()*2-Math.abs(w)*1.25;
        s+='L'+(w*span)+' '+b+' ';
        if(j%2===0)s+='l'+(-w*2)+' -3 ';
      }
      path(s+'Z',shade);
      for(const sign of [-1,1]){
        c.save();c.scale(sign,1);c.translate(0,a);
        const mid=span*.58;
        path('M-1 -19 Q'+mid*.5+' -10 '+span+' -2 Q'+mid+' -3 '+mid+' -5 L'+span*.77+' -3 Q3 -3 -1 -9Z',snow);
        path('M0 -16 Q'+mid+' -7 '+(span*.91)+' -4 Q'+mid+' -4 0 -12Z','#ebfaff72');
        c.restore();
      }
    }
    if(lit){
      for(let k=0;k<6;k++){
        const w=23-3.1*k,b=-15-k*13;
        const height=t=>b+4*Math.cos(t*2.7+k*2)+t*3;
        let s='M'+(-w)+' '+height(-1);
        for(let i=1;i<=16;i++)s+=' L'+(w*(i/8-1))+' '+height(i/8-1);
        path(s,null,'#d9aa67',.76);
        for(let i=0;i<=(7-k*.78);i++){
          const t=i/(7-k*.78)*2-1;
          const px=w*t,py=height(t);
          glow(px,py,6,'255,144,26',.93);dot(px,py,1.65,i%4?'#ffe89a':'#ff6246');
          dot(px-.2,py-.2,.78,'#fffde4');
        }
      }
      glow(0,-101,17,'255,178,41',.95);
      star(0,-101,7.8,'#fff5b4',5,.44);star(0,-101,11,'#ffeb9b',4,.08);
    }
    c.restore();
  }
  for(let j=0;j<13;j++){
    const u=-102+j*17;
    fir(u,91+.03*u,10+rng()*22,'#1d3e53','#779bb6');
  }
  function chalet(u,v,size,mirrored){
    c.save();c.translate(u,v);c.scale(mirrored?-size:size,size);
    glow(0,0,57,'255,164,50',.37);
    ellipse(4,3,44,3,'#334d6d73');
    box(-21,-19,50,21,'#633422');
    path('M-21 -18 L-6 -36 10 -19 V1 H-21 Z',lin(-18,-29,6,0,'#592918','#aa5221','#75391b'));
    for(let j=-17;j<=0;j+=2.6)line(-20,j,28,j,'#391d199e',.73);
    box(16,-36,5,14,'#71351d');box(15,-37,7,2.4,'#e5f5ff',.7);
    path('M-6 -38 L16 -38 L35 -18 L10 -18Z','#55261b');
    path('M-6 -39 L16 -39 L35 -20 L10 -20Z',lin(0,-39,0,-20,'#eefaff','#79a2c6'));
    path('M-26 -17 L-6 -39 13 -17',null,'#3b1a14',4);
    path('M-26 -19 L-6 -40 13 -19 35 -19',null,'#f3fcff',3.3);
    line(-25,-15,-6,-35,'#ffc251',1);line(-6,-35,12,-16,'#ffc251',1);
    for(let i=0;i<16;i++){
      const xx=-24+i*2.4,yy=-33+Math.abs(i-7.5)*2.5;
      glow(xx,yy,3,'255,153,23',.7);dot(xx,yy,.8,'#fff8cb');
    }
    for(const [xx,yy,w,h] of [[-15,-9,6,8],[-6,-23,6,6],[4,-9,6,8],[16,-9,5,8],[25,-9,5,8],[-6,-6,5,13]]){
      glow(xx,yy,9,'255,160,0',.79);box(xx-w/2,yy-h/2,w,h,'#ffdb68',0,'#4e1f06',.95);
      box(xx-w/2+.5,yy-h/2+.6,w-1,h*.5,'#fff8b6');
      line(xx,yy-h/2,xx,yy+h/2,'#8e3b10',.65);line(xx-w/2,yy,xx+w/2,yy,'#7c360d',.65);
    }
    path('M-10 1 L-3 1 L12 13 L-12 9 Z',lin(0,0,0,12,'#ffc44dba','#fff5ca19'));
    c.restore();
  }
  if(right){
    chalet(62,90,.63,true);chalet(29,93,.83,false);
  }else{
    chalet(-41,94,1.07,false);chalet(19,88,.43,false);
  }
  path('M-145 103 Q-78 93 -26 99 Q45 105 145 77 L145 148 L-140 148Z',lin(0,91,0,136,'#deeffd','#a0c1db','#557fa2'));
  path(right?'M28 94 Q-29 105 2 110 T-6 146 L43 146 Q8 122 -1 115 T32 94Z':'M-46 93 Q24 104 -12 112 T-12 142 L27 140 Q-18 126 -4 116 T-42 93Z',
       lin(0,94,0,134,'#fff2c2','#f8c285','#809fbe'));
  for(const sign of [-1,1]) {
    const n=sign*(right?-1:1);
    for(let i=0;i<4;i++){
      const xx=n*(65+i*10),yy=103-i*2.4,ht=34+rng()*24;
      fir(xx,yy,ht,'#0c2b3e','#99bcd3');
    }
  }
  fir(right?-45:43,103,right?58:62,'#092f2e','#5a928c',true);
  fir(right?-65:69,108,48,'#092c3c','#a1bcd1');
  path('M-145 108 Q-76 87 -25 114 T150 83 V170 H-145Z',lin(0,106,0,140,'#beddef','#5178a2','#162e47'));
  for(let i=0;i<180;i++){
    const u=rng()*228-114,v=rng()*96+36;
    if(v<64&&Math.abs(u)>66)continue;
    dot(u,v,.28+.76*rng(),'rgba(226,246,255,'+(.19+.7*rng())+')');
  }
  // Twilight at the sides of the scene keeps the first and last scale numbers distinct.
  for(const side of [-1,1]){
    c.save();c.translate(side*100,39);c.scale(1.2,.89);
    dot(0,0,45,grad(0,0,45,[0,'#081b2eff'],[.46,'#081b2ef8'],[.78,'#0c22327f'],[1,'#0c223200']));
    c.restore();
  }
  // Fresnel darkening, reflected sky and two bevel highlights.
  dot(0,0,138,grad(0,0,138,[0,'#02101d00'],[.74,'#06131e00'],[.91,'#061a2325'],[.98,'#08141d7a'],[1,'#45677670']));
  path('M-129 -50 Q-11 -105 121 -54 C68 -168 -100 -153 -129 -50Z',
    lin(-38,-141,-38,-61,'#ebffff5a','#c8ebf70c','#c3e6ee00'));
  arc(0,0,135.1,183,263,lin(-133,0,0,-140,'#defaff00','#f7ffffad','#fffdf506'),1.8);
  arc(0,0,136,35,131,lin(100,80,-102,125,'#ffffff00','#f7ffffe3','#98d5fe00'),2.1);
  c.restore();
  arc(0,0,146.7,191,258,lin(-150,0,-30,-145,'#ffff0000','#fffde3','#ffffff00'),1.8);
  for(const a of [212,318,64]){
    const u=145*Math.cos(rad(a)),v=145*Math.sin(rad(a));
    const s=a===212?1:.6;
    glow(u,v,s*11,'255,191,78',.72);star(u,v,s*9,'#fff5d5',4,.115,15,.8);dot(u,v,1.6*s,'#fff');
  }
  c.restore();
}
module.exports={globe};
