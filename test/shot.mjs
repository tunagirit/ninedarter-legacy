// The memory of the screen of an old Android as a picture: node shot.mjs raw.bin width height out.png
import fs from 'node:fs'; import zlib from 'node:zlib';
const [, , raw, W, H, out] = process.argv, w = +W, h = +H, b = fs.readFileSync(raw), deep = b.length >= w * h * 4 && b.length % (w * h * 4) === 0 && b.length !== w * h * 4 / 1 * 0.5 && process.env.DEPTH === '32' ? 4 : 2;
const px = Buffer.alloc((w * 3 + 1) * h);
for (let y = 0; y < h; y++) for (let x = 0; x < w; x++) { const i = (y * w + x) * deep, o = y * (w * 3 + 1) + 1 + x * 3; if (i + deep > b.length) continue; if (deep === 2) { const p = b.readUInt16LE(i); px[o] = (p >> 11) * 255 / 31; px[o + 1] = ((p >> 5) & 63) * 255 / 63; px[o + 2] = (p & 31) * 255 / 31; } else { px[o] = b[i]; px[o + 1] = b[i + 1]; px[o + 2] = b[i + 2]; } }
const part = (t, d) => { const r = Buffer.concat([Buffer.from(t), d]), n = Buffer.alloc(4), c = Buffer.alloc(4); n.writeUInt32BE(d.length); c.writeUInt32BE(zlib.crc32(r)); return Buffer.concat([n, r, c]); }, head = Buffer.alloc(13); head.writeUInt32BE(w, 0); head.writeUInt32BE(h, 4); head[8] = 8; head[9] = 2;
fs.writeFileSync(out, Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), part('IHDR', head), part('IDAT', zlib.deflateSync(px)), part('IEND', Buffer.alloc(0))]));
