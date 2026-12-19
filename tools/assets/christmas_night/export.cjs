'use strict';
const fs = require('node:fs/promises');
const path = require('node:path');
const assert = require('node:assert/strict');
const {createHash} = require('node:crypto');
const {createCanvas, Path2D} = require('@napi-rs/canvas');
const sharp = require('sharp');
const {tools} = require('./drawing.cjs');
const {drawArtwork} = require('./art.cjs');
const layout = require('./layout.json');
const root = path.resolve(__dirname, '../../..');
const output = path.join(root, 'app/src/main/assets/dashboard/skins/christmasnight');
const template = path.join(root, 'docs/H9_Cluster_Neutral_Design_Template_1920x720');

async function render(clean) {
    const [w, h] = layout.canvas;
    const canvas = createCanvas(w * 3, h * 3);
    const c = canvas.getContext('2d');
    c.scale(3, 3);
    c.lineJoin = 'round';
    if (clean) {
        // Only keep the sky under removable ornaments, table rules and separators.
        c.beginPath();
        for (const rect of [[373,0,187,376], [1360,0,187,416], [80,555,145,20],
            [1350,480,520,155], [0,638,560,82], [1350,638,570,82]]) c.rect(...rect);
        c.clip();
    }
    drawArtwork(c, tools(c, Path2D), layout, clean);
    return sharp(canvas.toBuffer('image/png')).resize(w, h, {kernel:'mitchell'}).png().toBuffer();
}

async function exportArtwork() {
    const [w, h] = layout.canvas;
    const png = await render(false);
    const background = await render(true);
    const base = await fs.readFile(path.join(template, layout.template.untouched));
    assert.equal(createHash('sha256').update(base).digest('hex'), layout.template.sha256);
    const strict = await sharp(path.join(template, layout.template.strict)).greyscale().raw().toBuffer();
    const alpha = await sharp(png).extractChannel('alpha').raw().toBuffer();
    const [left, top, right, bottom] = layout.template.corridor;
    let protectedCount = 0;
    for (let i = 0; i < w * h; i++) {
        const x = i % w, y = Math.floor(i / w);
        if (x >= left && x < right && y >= top && y < bottom) assert.equal(alpha[i], 0);
        if (!strict[i]) continue;
        protectedCount++;
        for (let j = -1; j <= 1; j++) for (let k = -1; k <= 1; k++) {
            assert.equal(alpha[i + j*w + k], 0);
        }
    }
    assert.equal(protectedCount, 40651);
    for (const [file, buf] of [['ornaments.png', png], ['readout_background.png', background], ['map_black_gradient.png', base]]) {
        const dest = path.join(output, file);
        if (process.argv.includes('--check')) assert.ok((await fs.readFile(dest)).equals(buf), file);
        else await fs.writeFile(dest, buf);
        console.log(file, createHash('sha256').update(buf).digest('hex'));
    }
}
exportArtwork().catch(err => {console.error(err); process.exitCode = 1;});
