'use strict';
const {festive}=require('./garland.cjs');
const {globe}=require('./globe.cjs');
function drawArtwork(c,g,layout,clean=false) {
  let seed=483093;
  function rng(){seed=(Math.imul(seed,1664525)+1013904223)>>>0;return seed/4294967296;}
  const {rad,lin,grad,ellipse,dot,box,line,path,arc,star,flake,glow,clipBall}=g;
  const {cap,bow,garland,bulb,bead}=festive(c,g,rng);
  const gold='#f5cb79';
  function haze(x,y,rx,ry,col1,col2){
    c.save();c.translate(x,y);c.scale(rx,ry);
    dot(0,0,1,grad(0,0,1,[0,col1],[.68,col2],[1,'#02121d00']));c.restore();
  }
  function divider(x1,x2,y,col='#f4c679'){
    line(x1,y,x2,y,lin(x1,y,x2,y,col+'00',col+'a2',col+'00'),1);
  }
  function sky(right){
    c.save();if(right){c.translate(1920,0);c.scale(-1,1);}
    haze(80,87,472,279,'#0c3243','#052330');
    haze(163,256,217,234,'#185161','#062534');
    haze(90,379,135,280,'#0c3042','#051923');
    haze(4,378,126,361,'#155363','#071f2b');
    if(!clean)haze(467,214,89,155,'#15455b','#104053');
    if(right){
      haze(326,399,229,294,'#071d2c','#03131ca9');
      haze(191,536,353,155,'#0a1c29','#05121c');
    }
    const fade=lin(0,0,556,0,[0,'#081921'],[.905,'#051621'],[.954,'#051621eb'],[1,'#061b2700']);
    box(-1,646,558,75,fade);
    for(let i=0;i<276;i++){
      const x=rng()*536,y=rng()*(x<75?493:x<377?478:347);
      const a=.1+rng()*.58,r=.26+rng()*1.04;
      if(rng()<.24)glow(x,y,r*7,'110,196,243',.18);
      dot(x,y,r,'rgba(200,229,255,'+a+')');
      if(i%27===0)star(x,y,4.5,'#c4f4ffc0',4,.15,9);
    }
    for(const [x,y,r] of [[343,152,13],[92,185,10],[29,375,14],[49,455,11],[169,129,9],[523,112,10],[391,228,7]]){
      flake(x,y,r,'#c1f3ffd1',1.04,r*2);glow(x,y,r*1.6,'132,206,251',.2);
    }
    for(const [x,y,r] of [[125,138,12],[44,199,9],[322,87,8],[327,190,7],[406,131,8],[95,257,6],[59,396,7],[185,183,6],[44,314,7],[126,169,5],[38,245,6],[17,402,8]]){
      glow(x,y,r*2,'255,166,35',.26);star(x,y,r,'#f8e5a5',4,.16,0,.7);dot(x,y,1.3,'#fff6df');
    }
    c.restore();
  }
  function pendant(x,temperature){
    c.save();c.translate(x,0);
    const brass=lin(-73,136,68,337,'#704011','#ffd37a','#fff2bc','#b98233','#63390e','#fcc576','#fff8c4','#804413','#eebc5e');
    const outline='M0 121 C9 141 75 132 75 176 L75 310 C75 346 26 340 0 367 C-26 340 -75 346 -75 310 L-75 176 C-75 132 -9 141 0 121Z';
    path(outline,lin(0,121,0,367,'#174457','#051a22','#091b20','#143c42','#102526'),brass,2.7);
    c.save();c.translate(0,244);c.scale(.947,.961);c.translate(0,-244);
    path(outline,lin(-75,218,75,218,'#295856','#0e3535','#061e26','#061e26','#0a2b31','#26535a'),'#ffdc8d9f',.88);
    path('M-71 248 L-71 180 Q-71 147 -20 143 C-62 173 -7 219 -71 248Z',lin(-75,170,-32,211,'#e1fff83c','#93ecf300'));
    c.restore();
    cap(0,114,27,11);
    for(const s of [-1,1]){
      star(35*s,169,4.5,'#e5bf74',4,.31,0,.85);
      line(21*s,169,30*s,169,'#ab864e',.9);
      star(60*s,286,2.7,'#efca7f',4,.33,0,.88);
    }
    c.save();c.translate(0,-2);c.lineCap='round';
    if(temperature){
      path('M-4 170 L-4 156 A3.5 3.5 0 0 1 3 156 L3 170 A6 6 0 1 1 -4 170 M8 157 h5 M8 162 h4 M8 167 h5',null,gold,1.9);
      line(-.5,162,-.5,175,gold,2.1);dot(-.5,174,3,gold);
      path('M-15 177 l4 -1 M10 176 l4 1',null,gold,1.8);
    }else{
      path('M-13 178 H5 M-10 177 V156 Q-10 154 -8 154 H0 Q2 154 2 156 V177 M2 165 Q8 164 8 169 V172 C8 176 13 176 13 172 V162 L8 157 M13 162 L11 164',null,gold,2);
      box(-7.3,157.5,6.6,6,gold,1);
    }
    c.restore();
    star(0,345,6.7,gold,4,.34);line(-25,344,-9,344,'#bb955d',.82);line(9,344,25,344,'#bb955d',.82);
    c.restore();
  }
  sky(false);sky(true);
  box(0,-1,1920,79,lin(0,0,0,78,'#0b2b36','#061e2a','#00101800'));
  const lineGold=lin(518,0,1396,0,'#ebb25800','#ebc679','#b99955','#f2cb76','#ebb25800');
  line(511,74,1400,74,lineGold,.87);
  for(const x of [672,1207]){
    flake(x,43,12.5,'#f4cb7f',1.28,15);
    glow(x,43,22,'248,185,109',.19);
  }
  garland(false,clean);garland(true,clean);
  for(const [x,right] of [[235,false],[1685,true]]){
    ellipse(x,173,10,14,null,'#cf9546',4.5);
    ellipse(x,173,10,14,null,'#ffe095',1.8);
    cap(x,177,49,22);
    globe(c,g,x,342,right,rng);
    bow(x,81,.83);
  }
  if(clean)return;
  pendant(478,false);pendant(1442,true);
  flake(1442,392,13,'#c5efff',1.5,0);
  glow(1442,392,18,'97,206,255',.24);
  for(const x of [1409,1475])star(x,392,3.8,gold,4,.3);
  divider(92,214,565);
  divider(1359,1850,491);
  divider(1364,1823,537,'#67b6ba');
  divider(1364,1823,583,'#76a3b2');
  for(const x of [1457,1547,1637,1727]){
    line(x,514,x,626,lin(x,514,x,626,'#6fa5b400','#68a5ba85','#6fa5b400'),.8);
  }
  for(const [a,b,x] of [[0,557,278],[1361,1919,1610]]){
    divider(a,b,648);star(x,648,3.8,'#f1ce7b',4,.3,0,1.7);
  }
  for(const x of [190,366,1538,1691]){
    line(x,656,x,711,lin(x,656,x,711,'#deb96700','#deb967be','#deb96700'),1);
    star(x,685,3.8,'#e4be6c',4,.4,0,.8);
  }
}
module.exports={drawArtwork};
