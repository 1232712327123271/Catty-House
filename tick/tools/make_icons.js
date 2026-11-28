const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

const CRC_TABLE = (() => {
  const t = new Int32Array(256);
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    t[n] = c;
  }
  return t;
})();

function crc32(buf) {
  let c = 0xffffffff;
  for (let i = 0; i < buf.length; i++) c = CRC_TABLE[(c ^ buf[i]) & 0xff] ^ (c >>> 8);
  return (c ^ 0xffffffff) >>> 0;
}

function chunk(type, data) {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length, 0);
  const t = Buffer.from(type, 'ascii');
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(Buffer.concat([t, data])), 0);
  return Buffer.concat([len, t, data, crc]);
}

function encodePNG(w, h, rgba) {
  const sig = Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]);
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0);
  ihdr.writeUInt32BE(h, 4);
  ihdr[8] = 8;
  ihdr[9] = 6;
  ihdr[10] = 0;
  ihdr[11] = 0;
  ihdr[12] = 0;
  const raw = Buffer.alloc((w * 4 + 1) * h);
  for (let y = 0; y < h; y++) {
    raw[y * (w * 4 + 1)] = 0;
    rgba.copy(raw, y * (w * 4 + 1) + 1, y * w * 4, (y + 1) * w * 4);
  }
  const idat = zlib.deflateSync(raw, { level: 9 });
  return Buffer.concat([sig, chunk('IHDR', ihdr), chunk('IDAT', idat), chunk('IEND', Buffer.alloc(0))]);
}

function distToSeg(px, py, ax, ay, bx, by) {
  const dx = bx - ax;
  const dy = by - ay;
  const len2 = dx * dx + dy * dy;
  let t = len2 === 0 ? 0 : ((px - ax) * dx + (py - ay) * dy) / len2;
  t = Math.max(0, Math.min(1, t));
  const cx = ax + t * dx;
  const cy = ay + t * dy;
  return Math.hypot(px - cx, py - cy);
}

const CHECK = [
  [0.285, 0.515],
  [0.435, 0.665],
  [0.725, 0.345],
];

function render(size) {
  const SS = 4;
  const out = Buffer.alloc(size * size * 4);
  const radius = 0.225;
  const stroke = 0.055;
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      let bgCov = 0;
      let fgCov = 0;
      for (let sy = 0; sy < SS; sy++) {
        for (let sx = 0; sx < SS; sx++) {
          const u = (x + (sx + 0.5) / SS) / size;
          const v = (y + (sy + 0.5) / SS) / size;
          const cx = Math.min(Math.max(u, radius), 1 - radius);
          const cy = Math.min(Math.max(v, radius), 1 - radius);
          const inside = u >= 0 && u <= 1 && v >= 0 && v <= 1 &&
            Math.hypot(u - cx, v - cy) <= radius;
          if (inside) {
            bgCov++;
            let d = Infinity;
            for (let i = 0; i < CHECK.length - 1; i++) {
              d = Math.min(d, distToSeg(u, v, CHECK[i][0], CHECK[i][1], CHECK[i + 1][0], CHECK[i + 1][1]));
            }
            if (d <= stroke) fgCov++;
          }
        }
      }
      const total = SS * SS;
      const a = bgCov / total;
      const f = bgCov === 0 ? 0 : fgCov / bgCov;
      const r = Math.round(0x12 * (1 - f) + 0xff * f);
      const g = Math.round(0x12 * (1 - f) + 0xff * f);
      const b = Math.round(0x14 * (1 - f) + 0xff * f);
      const i = (y * size + x) * 4;
      out[i] = r;
      out[i + 1] = g;
      out[i + 2] = b;
      out[i + 3] = Math.round(a * 255);
    }
  }
  return encodePNG(size, size, out);
}

const dirs = [
  ['mipmap-mdpi', 48],
  ['mipmap-hdpi', 72],
  ['mipmap-xhdpi', 96],
  ['mipmap-xxhdpi', 144],
  ['mipmap-xxxhdpi', 192],
];
const resRoot = process.argv[2];
for (const [dir, size] of dirs) {
  const p = path.join(resRoot, dir);
  fs.mkdirSync(p, { recursive: true });
  fs.writeFileSync(path.join(p, 'ic_launcher.png'), render(size));
  console.log('wrote', path.join(dir, 'ic_launcher.png'), size);
}
