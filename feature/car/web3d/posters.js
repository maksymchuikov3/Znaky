// Redraws ../src/main/assets/overview3d/<vehicle>_<theme>.webp, the still pictures shown until the 3D page is ready.
// Run after ./build.sh: node posters.js (needs playwright and python3 with Pillow).
const { chromium } = require('playwright');
const { execFileSync } = require('child_process');
const path = require('path'), fs = require('fs'), os = require('os');
const dir = path.resolve(__dirname, '../src/main/assets/overview3d');
(async () => {
  const browser = await chromium.launch({ args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--allow-file-access-from-files'] });
  for (const kind of ['car', 'ev', 'moto', 'boat']) for (const theme of ['light', 'dark']) {
    const page = await browser.newPage({ viewport: { width: 360, height: 302 }, deviceScaleFactor: 2 });
    await page.goto(`file://${dir}/index.html${theme === 'dark' ? '?dark' : ''}#${kind}`);
    await page.addStyleTag({ content: 'html body{background:transparent!important}#ov,#lines{display:none}' });
    await page.evaluate(() => rz.set({ studio: true, explode: 0 }));
    await page.waitForTimeout(700);
    const png = path.join(os.tmpdir(), `${kind}_${theme}.png`);
    await page.screenshot({ path: png, omitBackground: true });
    execFileSync('python3', ['-c', 'import sys;from PIL import Image;Image.open(sys.argv[1]).save(sys.argv[2],quality=88,method=6)', png, path.join(dir, `${kind}_${theme}.webp`)]);
    fs.unlinkSync(png);
    await page.close();
  }
  await browser.close();
})();
