// Standalone PNG icon generator (no deps). Writes res/mipmap/ic_launcher.png
const fs = require("fs");
const zlib = require("zlib");
const path = require("path");

const S = 512;
const px = new Float64Array(S * S * 4); // RGBA

function setPx(x, y, r, g, b, a) {
  const i = (y * S + x) * 4;
  px[i] = r; px[i + 1] = g; px[i + 2] = b; px[i + 3] = a;
}
function lerp(a, b, t) { return a + (b - a) * t; }

// rounded rect mask (corner radius rad)
function inRoundRect(x, y, rx, ry, w, h, rad) {
  if (x < rx || x > rx + w || y < ry || y > ry + h) return false;
  const cx = Math.min(Math.max(x, rx + rad), rx + w - rad);
  const cy = Math.min(Math.max(y, ry + rad), ry + h - rad);
  const dx = x - cx, dy = y - cy;
  return dx * dx + dy * dy <= rad * rad;
}
// plain rect
function inRect(x, y, rx, ry, w, h) {
  return x >= rx && x <= rx + w && y >= ry && y <= ry + h;
}

const C1 = [52, 14, 62];     // deep plum
const C2 = [169, 45, 96];    // magenta
const C3 = [233, 107, 143];  // light pink

for (let y = 0; y < S; y++) {
  for (let x = 0; x < S; x++) {
    // background rounded square (inset 4px), vertical gradient
    if (!inRoundRect(x, y, 4, 4, S - 8, S - 8, 110)) continue;
    const t = y / S;
    const g = t < 0.5 ? lerp(C1[1], C2[1], t) : lerp(C2[1], C3[1], (t - 0.5) * 2);
    const r = t < 0.5 ? lerp(C1[0], C2[0], t) : lerp(C2[0], C3[0], (t - 0.5) * 2);
    const b = t < 0.5 ? lerp(C1[2], C2[2], t) : lerp(C2[2], C3[2], (t - 0.5) * 2);
    setPx(x, y, Math.round(r), Math.round(g), Math.round(b), 255);
  }
}

// white torii silhouette
const W = [255, 255, 255, 255];
// top beam
for (let y = 132; y <= 176; y++)
  for (let x = 140; x <= 372; x++)
    if (inRoundRect(x, y, 140, 132, 232, 44, 14)) setPx(x, y, ...W);
// second beam (nuki)
for (let y = 244; y <= 284; y++)
  for (let x = 176; x <= 336; x++)
    if (inRoundRect(x, y, 178, 244, 156, 36, 12)) setPx(x, y, ...W);
// pillars
function pillar(xc) {
  for (let y = 168; y <= 396; y++)
    for (let x = xc - 22; x <= xc + 22; x++)
      if (inRoundRect(x, y, xc - 22, 168, 44, 228, 18)) setPx(x, y, ...W);
}
pillar(204);
pillar(308);
// red rising-sun disc between beams
for (let y = 120; y <= 300; y++)
  for (let x = 120; x <= 392; x++) {
    const dx = x - 256, dy = y - 148; // circle center upper-middle
    if (dx * dx + dy * dy <= 40 * 40) setPx(x, y, 235, 52, 66, 255);
  }

// ---- encode PNG ----
function crc32(buf) {
  let c, table = crc32.table;
  if (!table) {
    table = crc32.table = new Int32Array(256);
    for (let n = 0; n < 256; n++) {
      c = n;
      for (let k = 0; k < 8; k++) c = (c & 1) ? (0xEDB88320 ^ (c >>> 1)) : (c >>> 1);
      table[n] = c;
    }
  }
  c = ~0;
  for (let i = 0; i < buf.length; i++) c = (c >>> 8) ^ table[(c ^ buf[i]) & 0xFF];
  return (~c) >>> 0;
}
function chunk(type, data) {
  const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type, "ascii"), data]);
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
}

const raw = Buffer.alloc(S * (1 + S * 4));
for (let y = 0; y < S; y++) {
  const row = (1 + S * 4) * y;
  raw[row] = 0; // filter none
  for (let x = 0; x < S; x++) {
    const i = (y * S + x) * 4;
    const o = row + 1 + x * 4;
    raw[o] = px[i]; raw[o + 1] = px[i + 1]; raw[o + 2] = px[i + 2]; raw[o + 3] = px[i + 3];
  }
}

const ihdr = Buffer.alloc(13);
ihdr.writeUInt32BE(S, 0); ihdr.writeUInt32BE(S, 4);
ihdr[8] = 8; ihdr[9] = 6; ihdr[10] = 0; ihdr[11] = 0; ihdr[12] = 0; // 8-bit RGBA

const png = Buffer.concat([
  Buffer.from([0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A]),
  chunk("IHDR", ihdr),
  chunk("IDAT", zlib.deflateSync(raw, { level: 9 })),
  chunk("IEND", Buffer.alloc(0)),
]);

const out = path.join(__dirname, "res", "mipmap", "ic_launcher.png");
fs.mkdirSync(path.dirname(out), { recursive: true });
fs.writeFileSync(out, png);
console.log("Wrote icon:", out, png.length, "bytes");