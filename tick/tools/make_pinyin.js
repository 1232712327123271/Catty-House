// Build app/assets/pinyin.txt from the pinyin-data dump (U+XXXX: reading1,reading2  # char).
// Output format is two lines: all mapped characters, then one space-separated syllable per
// character in the same order (first, most common reading of each character).
// Usage: node tools/make_pinyin.js [input] [output]
const fs = require('fs');

const input = process.argv[2] || 'precondition/pinyin.txt';
const output = process.argv[3] || 'app/assets/pinyin.txt';

const wanted = (cp) =>
  (cp >= 0x3400 && cp <= 0x4dbf) || (cp >= 0x4e00 && cp <= 0x9fff) || cp === 0x3007;

const entries = [];
for (const raw of fs.readFileSync(input, 'utf8').split(/\r?\n/)) {
  const m = /^U\+([0-9A-Fa-f]{4,6}):\s*([^#]+)/.exec(raw);
  if (!m) continue;
  const cp = parseInt(m[1], 16);
  if (!wanted(cp)) continue;
  const readings = m[2].split(',').map((s) => s.trim()).filter(Boolean);
  if (readings.length === 0) continue;
  // Names are read with tones: prefer the first toned reading over a neutral one
  // (子 is listed as "zi,zǐ" and a name never reads it as "zi").
  const toned = readings.find((s) => /[āáǎàēéěèīíǐìōóǒòūúǔùǖǘǚǜǹḿ]/.test(s));
  entries.push([cp, toned || readings[0]]);
}
entries.sort((a, b) => a[0] - b[0]);

const chars = entries.map(([cp]) => String.fromCodePoint(cp)).join('');
const syls = entries.map(([, s]) => s).join(' ');
fs.mkdirSync(output.replace(/[\\/][^\\/]+$/, ''), { recursive: true });
fs.writeFileSync(output, chars + '\n' + syls + '\n', 'utf8');

const multi = entries.filter(([, s]) => /,/.test(s)).length;
console.log('entries: ' + entries.length);
console.log('unique syllables: ' + new Set(entries.map(([, s]) => s)).size);
console.log('asset bytes: ' + fs.statSync(output).size);
console.log('range: U+' + entries[0][0].toString(16).toUpperCase() + ' .. U+' + entries[entries.length - 1][0].toString(16).toUpperCase());
