'use strict';
// Offline material baker. Only metal, glass and the calibration backdrop are packaged.
// Android owns every text run, instrument angle and animation clock.
const fs=require('node:fs'),path=require('node:path'),vm=require('node:vm');
const {createCanvas,Path2D}=require('@napi-rs/canvas');
const root=path.resolve(__dirname,'../../..');
const out=path.join(root,'app/src/main/assets/dashboard/skins/axial');
const tools=['metal','panel','housing','drums','turbine'].map(f=>fs.readFileSync(path.join(__dirname,f+'.js'),'utf8')).join('\n');
const {machine,mountFrame,bed,panelKit,buildPod,boreBanks}=vm.runInThisContext(
    '(function(){'+tools+'\nreturn {machine,mountFrame,bed,panelKit,buildPod,boreBanks};})()');
fs.mkdirSync(out,{recursive:true});
const env={create:createCanvas,Path:Path2D};
const eng=machine(env,2),layers=createCanvas(1920,720).getContext('2d');
const ctx=(w,h)=>createCanvas(w,h).getContext('2d');
function save(file,c){fs.writeFileSync(path.join(out,file+'.png'),c.canvas.toBuffer('image/png'))}
function render(phase,lit,full=false,drums=0,withBanks=true){
 eng.clear(0,0);layers.clearRect(0,0,1920,720);
 if(full){
  bed(layers,panelKit(layers,Path2D));
  mountFrame(eng,{phase:drums});
  if(withBanks)boreBanks(eng,{phase:drums});
 }
 for(const s of [0,1])buildPod(eng,s,phase,lit);
 layers.imageSmoothingEnabled=true;layers.imageSmoothingQuality='high';
 layers.drawImage(eng.finish(1),0,0,1920,720);
}
// Castings exposed when a complete bank of mechanical readouts is disabled.
// Only pack the two bottom corners. The map and the upper cross member stay untouched.
render(0,false,true,0,false);
const empty=ctx(1120,240);
for(const side of [0,1])empty.drawImage(layers.canvas,1360*side,480,560,240,560*side,0,560,240);
save('supports',empty);
if(process.argv.includes('--supports'))process.exit(0);
render(0,false,true);
save('housing',layers);
require('./mechanics.cjs')(n=>{
 if(n!==0)render(0,false,true,n);
 return layers;
},ctx,save,out);
if(!process.argv.includes('--mechanics')){
// A masked highlight covers only the guide vanes inside the machined rim.
render(0,true);
const hot=ctx(560,280);
for(const s of [0,1]){
 const cx=s?1682:238;
 hot.save();hot.beginPath();hot.arc(s*280+140,140,132,0,Math.PI*2);
 hot.arc(s*280+140,140,79,0,Math.PI*2,true);hot.clip('evenodd');
 hot.drawImage(layers.canvas,cx-140,197,280,280,s*280,0,280,280);
 hot.restore();
}
save('vanes',hot);
// One blade pitch of the front rotor and four pitches of the compressor.
// Only moving texels survive. Empty areas compress to a transparent run.
const frames=24;
const strips=[];
for(const s of [0,1]){
 const cx=s?1682:238;
 strips.push({name:'fan'+s,x:cx-86,y:251,w:172,h:172,inner:true,cx},
  {name:'shaft'+s,x:s?1480:240,y:124,w:200,h:216,inner:false,cx});
}
for(const a of strips){a.canvas=ctx(a.w*6,a.h*4);a.tiles=[]}
for(let n=0;n<frames;n++){
 render(n/frames,false);
 for(const a of strips)a.tiles.push(layers.getImageData(a.x,a.y,a.w,a.h));
 if(n%6===0)console.log(n,frames);
}
for(const a of strips){
 const ref=a.tiles[0].data,moving=new Uint8Array(a.w*a.h);
 let count=0,x0=a.w,y0=a.h,x1=0,y1=0;
 for(let p=0;p<moving.length;p++){
  const x=p%a.w,y=p/a.w|0,i=p*4;
  if((Math.hypot(x+a.x+.5-a.cx,y+a.y+.5-337)<88)!==a.inner)continue;
  if(ref[i+3]!==255)continue;
  if(a.tiles.some(({data:v})=>Math.abs(v[i]-ref[i])+Math.abs(v[i+1]-ref[i+1])+Math.abs(v[i+2]-ref[i+2])>3)){
   moving[p]=1;count++;x0=Math.min(x,x0);x1=Math.max(x,x1);y0=Math.min(y,y0);y1=Math.max(y,y1);
  }
 }
 if(count<500)throw Error('Missing rotor '+a.name);
 console.log(a.name,count,x0,y0,x1,y1);
 a.tiles.forEach((tile,n)=>{
  const v=tile.data;
  for(let p=0;p<moving.length;p++)if(!moving[p])v.fill(0,p*4,p*4+4);
  a.canvas.putImageData(tile,(n%6)*a.w,(n/6|0)*a.h);
 });
 save(a.name,a.canvas);
}
}
const src=path.join(root,'docs/H9_Cluster_Neutral_Design_Template_1920x720/04_yandex_map_black_gradient_rgba.png');
fs.copyFileSync(src,path.join(out,'map_black_gradient.png'));
// Demo owns this fictional map. Composite its contribution over the otherwise
// black demo window, attenuated by both the calibrated 04 layer and the metal.
async function demo(){
 const {loadImage,GlobalFonts}=require('@napi-rs/canvas');
 GlobalFonts.registerFromPath(path.join(root,'tools/assets/fonts/NotoSans.ttf'),'Noto Sans');
 const target=path.join(root,'app/src/demo/res/drawable-nodpi');
 fs.mkdirSync(target,{recursive:true});
 const img=ctx(1920,720);
 img.drawImage(require('./district.cjs')('dark',panelKit),0,0);
 img.globalCompositeOperation='destination-out';
 img.drawImage(await loadImage(src),0,0);
 img.drawImage(await loadImage(path.join(out,'housing.png')),0,0);
 fs.writeFileSync(path.join(target,'axial_demo_map.png'),img.canvas.toBuffer('image/png'));
}
demo().catch(e=>{console.error(e);process.exitCode=1;});
