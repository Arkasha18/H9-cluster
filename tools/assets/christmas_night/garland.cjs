'use strict';
function festive(c,g,rng) {
  const {rad,lin,grad,ellipse,dot,box,line,path,arc,star,flake,glow,clipBall}=g;
  function branch(x,y,angle,len,width,light=false) {
    c.save();c.translate(x,y);c.rotate(rad(angle));
    const curve=(rng()-.5)*.11*len;
    const blade=t=>curve*t*t;
    path('M0 0 Q'+len/2+' 0 '+len+' '+curve,null,'#755638',len/42);
    const colours=light?['#063f35','#1a6651','#36745a','#3e8567','#429071','#62997a','#73a789']:['#062f2a','#0d4034','#165441','#1a634f','#2a7556','#479274'];
    const count=Math.floor(len*2.7);
    for(let i=0;i<count;i++){
      const t=i/count,v=(1-t*.23)*Math.sqrt(1-t*t);
      const n=(rng()>.5?1:-1)*width*(.28+.82*rng())*v;
      const base=t*len,end=base+Math.min(len*.3,width*(.55+1.35*rng()))*(1-t*.65);
      const tone=colours[Math.floor(rng()*colours.length)];
      const h=blade(t),tip=h+n+curve*t*.17;
      const main='M'+base+' '+(h+1.4)+' Q'+(base+n*.23)+' '+(h+n*.4)+' '+end+' '+tip+' Q'+(base+2+n*.23)+' '+(h+n*.38)+' '+(base+1.43)+' '+(h-.27)+' Z';
      path(main,tone);
      if(rng()<.21)line(base+(end-base)*.45,h+n*.6,end,tip,light?'#cae9ce8a':'#d7f0cd54',.55);
    }
    for(let i=0;i<len*.25;i++){
      const t=rng()*.93;
      line(t*len,blade(t),t*len+width*(.8+rng())*(1-t*.7),blade(t)+width*(rng()-.5)*1.1*(1-t),light?'#82a778':'#406f54',.75);
    }
    c.restore();
  }
  function bead(x,y,r,colour=0,pattern=false) {
    const palettes=[
      ['#ffb08d','#f13332','#b40819','#540711','#2f0712','#bc3331'],
      ['#fff8c7','#ffdb81','#db8b2f','#83501d','#673416','#eda744'],
      ['#88fce9','#378883','#196762','#0f353d','#0b1c22','#1c7876']
    ];
    const a=palettes[colour];
    c.save();c.translate(x,y);c.scale(r,r);
    dot(.04,.04,1.02,'#00130b72');
    dot(0,0,1,grad(-.37,-.43,1.65,[0,a[0]],[.17,a[1]],[.54,a[2]],[.8,a[3]],[.94,a[4]],[1,a[5]]),a[1],.018);
    c.save();clipBall(0,0,.98);
    dot(0,0,1,grad(0,0,1,[0,'#00000000'],[.7,'#27000b00'],[.94,'#29000a3d'],[1,'#ffb68388']));
    if(pattern){
      flake(.14,.08,.54,'#ffd784',.04,13);
      for(const s of [-1,1]){
        for(let i=0;i<2;i++)path('M-1 '+s*(.35+i*.09)+' Q0 '+s*(.99+.08*i)+' 1 '+s*(.4+i*.08),null,'#fbd08a',i?.014:.026);
      }
      for(let j=0;j<90;j++){
        const w=rng()*2-1,q=rng()*2-1;
        if(Math.hypot(w-.14,q-.08)>.55)dot(w,q,.011+rng()*.012,'#fff2bdba');
      }
    }
    ellipse(-.46,-.55,.25,.114,'#fffaf5b8',null,0,-36);
    ellipse(-.19,-.74,.095,.038,'#fffced76',null,0,-15);
    arc(0,0,.88,16,92,lin(0,1,1,0,'#eee4c000','#ffe7b0aa','#ffa44d00'),.049);
    c.restore();c.restore();
  }
  function cap(x,y,w,h){
    c.save();c.translate(x,y);c.scale(w/48,h/20);
    const brass=lin(-24,0,24,0,'#542c0c','#e9a43c','#ffed9c','#966221','#f6c965','#fffad6','#d28528','#66370e');
    box(-23,0,46,19,brass,2,'#633f1c',.75);
    for(let i=-21;i<=21;i+=4.2){
      line(i,3,i,18,'#492914ad',1.2);line(i+1,3,i+1,18,'#fff2b7c9',.85);
    }
    box(-24,-.5,48,4,brass,1,'#613814',.65);
    box(-25,15.5,50,5,brass,1.4,'#653315',.85);line(-23,16.3,23,16.3,'#fff3b7',.85);
    c.restore();
  }
  function hanger(x,y,w=1){
    line(x,-10,x,y,'#b78338',w*2);
    line(x-.23,-10,x-.23,y,'#fcd681',w*.76);
    for(let i=6;i<y;i+=6)dot(x,i,w*1.3,'#f4cb76');
  }
  function bauble(x,y,r,colour,pattern=false) {
    hanger(x,y-r*.9,.68);
    cap(x,y-r*1.15,r*.4,r*.24);
    bead(x,y,r,colour,pattern);
  }
  function bow(x,y,k=1) {
    c.save();c.translate(x,y);c.scale(k,k);
    for(const sign of [-1,1]){
      c.save();c.scale(sign,1);
      c.save();c.scale(1,.64);
      const edge=lin(3,10,75,47,'#9b4629','#ffd77e','#fff0ad','#b07431');
      const tail=lin(10,12,52,48,'#430611','#811024','#eb2331','#ac0923','#6a0815','#d42c32');
      path('M3 3 C22 5 35 18 42 36 Q49 54 68 60 L47 61 L40 78 Q23 65 21 41 C20 25 10 14 3 10Z',tail,'#44080e',1);
      path('M7 6 Q33 12 41 37 Q48 55 65 59 M6 10 C33 29 14 54 40 75',null,edge,1.45);
      path('M9 10 C41 18 18 51 46 63 C30 34 52 24 9 10Z','#5d071949');
      c.restore();
      const fold=lin(20,-31,47,24,'#75001a','#e70825','#fb3640','#a9031e','#590011','#300210');
      path('M4 -7 C20 -18 50 -44 66 -32 C75 -25 80 -2 79 9 C76 28 51 35 15 13 L3 7Z',fold,'#510617',1);
      path('M10 7 C24 -3 66 -11 75 4 C82 16 60 35 11 9Z',lin(21,-2,31,20,'#3b000e','#610413','#c41523','#5f030c'));
      path('M12 8 C49 16 50 -25 75 6 C65 -7 33 2 12 8Z','#32000a');
      path('M5 -6 C24 -18 51 -43 64 -30 C73 -22 76 -6 76 3 C66 -10 46 -9 8 9Z',lin(12,2,68,-19,'#920215','#d90e26','#eb243b','#fa4750','#bc001f','#840019'));
      path('M6 -5 C32 -23 55 -41 65 -29 C73 -18 76 -6 76 3 C70 -6 48 -10 10 8',null,edge,1.45);
      path('M11 8 C51 32 78 21 76 4',null,edge,1.4);
      path('M9 3 Q25 -6 46 -12 Q28 -9 9 4 M8 -4 Q37 -21 44 -22 L8 -2Z','#ffc08564');
      c.restore();
    }
    path('M-12 -10 Q-2 -16 12 -10 Q9 3 13 12 Q0 16 -12 11 Q-9 0 -12 -10Z',lin(-12,0,12,0,'#6c0016','#f13c40','#ff6972','#bd0721','#7f0220'),'#a86d21',1);
    line(-8,-10,-9,11,'#fecb65',1);line(9,-10,10,11,'#fecb65',1);
    c.restore();
  }
  function bulb(x,y,k){
    glow(x,y,17*k,'255,149,35',.46);glow(x,y,8*k,'255,180,48',.6);
    dot(x,y,2.1*k,'#ffd763');dot(x,y,1.56*k,'#fffde4');
    if(k>1.17)star(x,y,6*k,'#fff5b07a',4,.13,-13);
  }
  function garland(right, clean){
    c.save();if(right){c.translate(1920,0);c.scale(-1,1);}
    hanger(235,163,1.55);
    if(!clean)hanger(478,127,1);
    bauble(73,134,30,right?1:0,true);
    bauble(139,100,16,right?0:1);
    bauble(366,72,19,right?1:0,true);
    bauble(421,55,10,right?0:1);
    bauble(21,224,14,right?0:1);
    for(let j=0;j<2;j++){
      for(let i=0;i<11;i++){
        const x=i*41-35,y=24+30*Math.cos(i*.29)-j*29;
        branch(x,y,12+rng()*42-i*2.8,58+54*rng(),14+10*rng(),j===1);
        if(i<6)branch(x+50,y-10,125+rng()*43,58+28*rng(),14+8*rng(),j===1);
      }
      for(let i=0;i<7;i++){
        const y=20+30*i,x=19-i*5-j*6;
        branch(x,y,44+rng()*60,58+25*rng(),15+rng()*8,j===1);
      }
    }
    for(let i=0;i<34;i++){
      const y=12+rng()*44,x=20+rng()*359;
      if(x>230&&y>35)continue;
      bead(x,y,2.2+rng()*5.6,rng()>.72?1:0);
    }
    for(let i=0;i<16;i++){
      const x=10+i*29;
      bulb(x,8+Math.cos(i*.21)*28+24*rng(),.66+.78*rng());
    }
    for(let i=0;i<8;i++)bulb(rng()*26,49+27*i,.75+rng()*.45);
    for(const [x,y,a,l] of [[28,481,92,69],[3,605,-78,91],[-8,565,-25,66],[-8,543,-46,79],[-22,628,-60,90],[14,614,-8,59],[29,598,-43,49]]){
      branch(x,y,a,l,15+rng()*5,rng()>.5);
    }
    bead(24,574,16,0,true);bead(48,592,9,1);bead(31,603,6,0);
    bulb(18,521,1.1);bulb(49,553,.84);bulb(10,608,1.2);bulb(56,610,.88);
    c.restore();
  }
  return {cap,bow,garland,bulb,bead};
}
module.exports={festive};
