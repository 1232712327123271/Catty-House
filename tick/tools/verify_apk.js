// Checks the packaged APK: entry list, dex/arsc/manifest presence, signature files,
// and whether the freshly compiled Java strings really made it into classes.dex.
// Usage: node tools/verify_apk.js [path]   (default: ../Tick-1.0.apk)
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');

const apk = process.argv[2] || '../Tick-1.0.apk';
const buf = fs.readFileSync(apk);

function findEocd(b) {
  for (let i = b.length - 22; i >= 0 && i > b.length - 66000; i--) {
    if (b.readUInt32LE(i) === 0x06054b50) return i;
  }
  return -1;
}

const eocd = findEocd(buf);
if (eocd < 0) {
  console.error('not a zip: no end-of-central-directory record');
  process.exit(1);
}
const count = buf.readUInt16LE(eocd + 10);
let p = buf.readUInt32LE(eocd + 16);
const entries = [];
for (let i = 0; i < count; i++) {
  if (buf.readUInt32LE(p) !== 0x02014b50) {
    console.error('bad central directory header at ' + p);
    process.exit(1);
  }
  const method = buf.readUInt16LE(p + 10);
  const compSize = buf.readUInt32LE(p + 20);
  const nameLen = buf.readUInt16LE(p + 28);
  const extraLen = buf.readUInt16LE(p + 30);
  const commentLen = buf.readUInt16LE(p + 32);
  const localOff = buf.readUInt32LE(p + 42);
  const name = buf.toString('utf8', p + 46, p + 46 + nameLen);
  entries.push({ name, method, compSize, localOff });
  p += 46 + nameLen + extraLen + commentLen;
}

function readEntry(e) {
  const nameLen = buf.readUInt16LE(e.localOff + 26);
  const extraLen = buf.readUInt16LE(e.localOff + 28);
  const start = e.localOff + 30 + nameLen + extraLen;
  const raw = buf.subarray(start, start + e.compSize);
  return e.method === 0 ? raw : zlib.inflateRawSync(raw);
}

const byName = new Map(entries.map((e) => [e.name, e]));
const required = ['AndroidManifest.xml', 'resources.arsc', 'classes.dex'];
let bad = 0;
for (const r of required) {
  const has = byName.has(r);
  console.log((has ? 'OK   ' : 'MISS ') + r);
  if (!has) bad++;
}
const sigs = entries.filter((e) => e.name.startsWith('META-INF/')).map((e) => e.name);
console.log('signature entries: ' + (sigs.length ? sigs.join(', ') : 'none'));
if (!sigs.some((s) => /\.(RSA|DSA|EC)$/i.test(s))) {
  console.log('MISS v1 signature block');
  bad++;
}
console.log('resource entries: ' + entries.filter((e) => e.name.startsWith('res/')).length);

const dex = readEntry(byName.get('classes.dex'));
console.log('classes.dex: ' + dex.length + ' bytes');
const probes = [
  ['random mode label', '随机'],
  ['empty-roll exit toast', '还没点名，已退出'],
  ['storage file name', 'tick.json'],
  ['xls guidance', '另存为'],
  ['class cap toast', '个班级了'],
  ['paste import label', '粘贴名单'],
  ['empty clipboard toast', '剪贴板里没有文字'],
];
for (const [label, s] of probes) {
  const hit = dex.includes(Buffer.from(s, 'utf8'));
  console.log((hit ? 'OK   ' : 'MISS ') + label + ' (' + s + ')');
  if (!hit) bad++;
}

console.log(bad === 0 ? 'APK VERIFY: OK' : 'APK VERIFY: ' + bad + ' problem(s)');
process.exit(bad === 0 ? 0 : 1);
