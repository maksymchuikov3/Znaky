// node stills.js <picture>[,<picture>…]: redraws assets/glossary/<picture>_L|D.webp from the scene (needs playwright and python3 with Pillow).
// node stills.js <picture> <folder> <fps>: saves every frame of the loop as PNG for a preview.
const {chromium} = require('playwright'), {execFileSync} = require('child_process'), path = require('path'), fs = require('fs'), os = require('os');
const assets = path.resolve(__dirname, '../../src/main/assets'), [ids, dir, fps] = process.argv.slice(2);
(async () => {
  const b = await chromium.launch({args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--allow-file-access-from-files']});
  const jobs = ids.split(',').flatMap(id => ['light', 'dark'].map(theme => [id, theme]));
  await Promise.all([1, 2, 3, 4].map(async () => { for (let job; (job = jobs.shift());) { const [id, theme] = job;
    const p = await b.newPage({viewport: {width: 312, height: 170}, deviceScaleFactor: dir ? 2 : 3}); p.on('console', m => /GL Driver/.test(m.text()) || console.log(id, m.text())); p.on('pageerror', e => console.log('ERR', e.message));
    await p.addInitScript(d => Object.defineProperty(window, 'devicePixelRatio', {get: () => d}), dir ? 2 : 3);
    await p.goto(`file://${assets}/glossary3d/index.html${theme === 'dark' ? '?dark' : ''}#${id}`);
    const L = theme === 'dark' ? 'D' : 'L', info = await p.evaluate(() => ({failed: gl.failed, still: gl.still, duration: gl.duration})); if (info.failed) throw Error('scene failed');
    const shot = async (t, file) => { await p.evaluate(x => gl.at(x), t); await p.locator('#c').screenshot({path: file}); };
    if (dir) { fs.mkdirSync(dir, {recursive: true}); for (let i = 0; i < info.duration * fps; i++) await shot(i / fps, `${dir}/${L}_${String(i).padStart(3, '0')}.png`); }
    else { const png = path.join(os.tmpdir(), `${id}_${L}.png`); await shot(info.still, png);
      execFileSync('python3', ['-c', 'import sys;from PIL import Image;Image.open(sys.argv[1]).convert("RGB").save(sys.argv[2],quality=78,method=6)', png, `${assets}/glossary/${id}_${L}.webp`]); fs.unlinkSync(png); }
    console.log(id, theme, 'draw calls', await p.evaluate(() => gl.calls())); await p.close();
  } }));
  await b.close();
})();
