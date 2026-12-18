'use strict';
const fs = require('node:fs/promises');
const path = require('node:path');
const assert = require('node:assert/strict');
const sharp = require('sharp');
const {createCanvas, GlobalFonts, convertSVGTextToPath} = require('@napi-rs/canvas');
const root = path.resolve(__dirname, '../../..');
const source = path.resolve(process.argv[2] || path.join(root, 'app/build/reports/christmasnight'));
const out = path.resolve(process.argv[3] || path.join(root, 'artifacts/skin-review/christmasnight'));
const kit = path.join(root, 'docs/H9_Cluster_Neutral_Design_Template_1920x720');
const maps = path.join(root, 'tools/assets/apex_sport');
const input = file => fs.readFile(path.join(source, file + '.png'));
const file = name => path.join(out, name + '.png');

async function review() {
    await fs.mkdir(out, {recursive:true});
    assert(GlobalFonts.registerFromPath(path.join(root, 'tools/assets/fonts/NotoSans.ttf'), 'Noto Sans'));
    const canvas = createCanvas(1920,720);
    const c = canvas.getContext('2d');
    c.fillStyle = '#06131fee';
    c.beginPath(); c.roundRect(784,678,352,32,16); c.fill();
    c.font = '13px "Noto Sans"';
    c.fillStyle = '#dae6ef';
    c.textAlign = 'center';
    c.fillText('ANDROID CANVAS   ·   ТЕСТОВЫЕ ПОКАЗАНИЯ',960,699);
    const tag = {input:canvas.toBuffer('image/png')};
    const motion = await input('motion');
    const {width,height,hasAlpha} = await sharp(motion).metadata();
    assert.equal(width,1920); assert.equal(height,720); assert(hasAlpha);
    const black = await sharp({create:{width,height,channels:3,background:'#000'}}).png().toBuffer();
    await sharp(black).composite([{input:motion},tag]).png().toFile(file('native-black'));
    for (const kind of ['dark','light']) {
        const svg = await fs.readFile(path.join(maps,'map-'+kind+'.svg'),'utf8');
        await sharp(convertSVGTextToPath(svg)).composite([{input:motion},tag]).png()
            .toFile(file('native-'+kind));
    }
    await sharp(black).composite([{input:motion},
        {input:path.join(kit,'05_system_fields_overlay.png')},tag]).png().toFile(file('native-fields'));
    for (const name of ['idle','maximum','cold','missing']) {
        await sharp(black).composite([{input:await input(name)},tag]).png().toFile(file('native-'+name));
    }
    await fs.writeFile(file('native-transparent'),motion);
    console.log(out);
}
review().catch(err => {console.error(err); process.exitCode = 1;});
