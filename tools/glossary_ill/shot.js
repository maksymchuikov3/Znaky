// node shot.js pictures.html outDir  → <id>_L.png / <id>_D.png (936×510)
const {chromium} = require('playwright');
(async () => {
  const [html, out] = process.argv.slice(2);
  const b = await chromium.launch(); const p = await b.newPage({deviceScaleFactor: 1});
  await p.goto('file://' + require('path').resolve(html));
  for (const id of await p.$$eval('div[id]', d => d.map(x => x.id))) {
    await (await p.$('#' + id)).screenshot({path: `${out}/${id}.png`, omitBackground: true});
  }
  await b.close();
})();
