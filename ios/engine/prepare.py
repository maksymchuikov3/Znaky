"""Build iOS-only copies of platform-neutral art. Never rewrite Android sources."""
import json, pathlib, re
root = pathlib.Path(__file__).resolve().parents[2]
engine = root / 'ios/engine'
dest = engine / 'build/input'
dest.mkdir(exist_ok=True, parents=True)
art = root / 'core/art/src/main'
learn = root / 'feature/learn/src/main/kotlin/com/znaky/feature/learn'
for file in (art / 'kotlin/com/znaky/core/art').glob('*.kt'):
    s = file.read_text().replace('@JvmField ', '').replace('@Synchronized ', '')
    s = s.replace('synchronized(parsed) {', 'run {')
    if file.name == 'Traffic3D.kt':
        start = s.index('private val built = object : LinkedHashMap')
        end = s.index('private fun rect(',start)
        s = s[:start] + 'private val built = linkedMapOf<Pair<Stage,Boolean>, Built>()\n    ' + s[end:]
        s = s.replace('built.getOrPut(stage to dark) {', 'built.getOrPut(stage to dark) {\n        if (built.size >= 16) built.remove(built.keys.first())')
    if file.name == 'OfficialSigns.kt':
        s = re.sub('val text = OfficialSigns::class.*', 'val text = js("globalThis.signSource") as String', s)
    (dest / file.name).write_text(s)
for file in [engine / 'Canvas.kt', learn / 'MedicineData.kt', learn / 'SignData.kt']:
    s = file.read_text().replace('import androidx.compose.runtime.Immutable','').replace('@Immutable','')
    (dest / file.name).write_text(s)
(dest/'SignModel.kt').write_text('package com.znaky.feature.learn\ninternal class RoadSignInfo(val code:String,val name:String,val description:String,val ruleRef:String="33")')
web = engine.parent / 'web'
web.mkdir(exist_ok=True)
(web/'signs.js').write_text('globalThis.signSource=' + json.dumps((art/'resources/com/znaky/core/art/ua-signs.txt').read_text())+';')
g = root/'feature/car/src/main/kotlin/com/znaky/feature/car/GlossaryTerms.kt'
terms = []
for line in g.read_text().splitlines():
    if line.strip().startswith('GlossaryTerm('):
        args = line.split('GlossaryTerm(',1)[1].strip().rstrip(",")[:-1]
        args = re.sub(r'TermCategory\.([A-Z_]+)',r'"\1"',args)
        terms.append(json.loads('['+args+']'))
assert len(terms)>600
(web/'terms.json').write_text(json.dumps(terms,ensure_ascii=False))
data = {'terms': terms}
for f in ['overview/overview','anatomy/parts','water/signs','courses/boat','courses/moto','pdr/psvv','pdr/boat']:
    base = 'learn' if f.startswith(('pdr','water')) else 'car'
    data[f] = json.loads((root/f'feature/{base}/src/main/assets/{f}.json').read_text())
catalog = (learn/'MarkingCatalog.kt').read_text()
catalog = catalog.replace('import androidx.compose.runtime.Immutable','').replace('import androidx.compose.ui.graphics.Color','').replace('@Immutable','')
catalog = catalog[:catalog.index('internal data class MarkingGroup')]+'internal object MarkingCatalog {\n'+catalog[catalog.index('    val items ='):]
(dest/'MarkingCatalog.kt').write_text(catalog)

mechanism = (g.parent/'MechanismArt.kt').read_text()
mechanism = 'package diagrams\n' + mechanism[mechanism.index('import kotlin.math.PI'):]
(dest/'Mechanism.kt').write_text(mechanism)
(dest/'Diagram.kt').write_text((engine/'Diagram.kt').read_text())
ice = (g.parent/'OverviewLessonScreen.kt').read_text()
ice = ice[ice.index('private fun pistonDrop'):]
ice = re.sub(r'(\d+)\.dp\.toPx\(\)',r'\1f',ice.replace('private fun DrawScope.', 'internal fun DrawScope.'))
(dest/'Engine.kt').write_text('package diagrams\nimport kotlin.math.*\n'+ice)

visual = root/'feature/visual/src/main/kotlin/com/znaky/feature/visual'
scene = (visual/'Scene.kt').read_text()
scene = 'package diagrams\nimport com.znaky.core.art.Math\n' + scene[scene.index('import com.znaky.core.art.ArtCanvas'):]
scene = scene.replace('@Immutable','').replace('toArgb().toLong()', 'value')
priority = (visual/'PriorityScreen.kt').read_text()
scene += '\n'+priority[priority.index('internal data class PriorityLevel'):priority.index('/** "Хто першим"')]
turn = (visual/'ExplainScreen.kt').read_text()
scene += '\n'+turn[turn.index('private val turnLeftCars'):turn.index('private data class ExplainStep')].replace('private val turnLeftCars','internal val turnLeftCars')
data['anatomy/rules']=json.loads((root/'feature/car/src/main/assets/anatomy/rules.json').read_text())
data['schema']={f.stem:json.loads(f.read_text()) for f in (root/'feature/car/src/main/assets/anatomy/schema').glob('*.json')}
data['left'] = re.findall(r'ExplainStep\("([^"]+)", "([^"]+)"',turn)
assert len(data['left']) == 3
(dest/'Scene.kt').write_text(scene)

hero=root/'core/designsystem/src/main/kotlin/com/znaky/core/designsystem/hero'
cockpit=(hero/'CockpitScene.kt').read_text()
cockpit='package diagrams\nimport kotlin.math.*\n'+cockpit[cockpit.index('const val COCKPIT_W'):]
cockpit=cockpit[:cockpit.index('@Composable')]+'''
private val sharedShapes by lazy { CockpitShapes() }
private val palette = listOf(CockpitInk(false),CockpitInk(true))
internal fun DrawScope.cockpit(vehicle:Vehicle,dark:Boolean,t:Float,top:Float) {
    val shapes = sharedShapes
    val ink = palette[if(dark) 1 else 0]
    run {
'''+cockpit[cockpit.index('        val k = size.width / COCKPIT_W'):]
cockpit=cockpit.replace('statusBar.getTop(this)', 'top').replace('PathParser().parsePathString(data).toPath()', 'Path(data)')
(dest/'Cockpit.kt').write_text(cockpit)
scenes=(g.parent/'GlossaryScene.kt').read_text()
data['animations']=dict(re.findall(r'^    "([a-zA-Z_0-9-]+)" to "(.+)",$',scenes,re.M))
assert len(data['animations'])>=200

signals = (learn/'OfficerScreen.kt').read_text()
stop = re.search('private const val STOP = (".+")', signals).group(1)
entries = re.findall(r'OfficerSignal\((.*?)\),\n', signals.split('val signals = listOf(')[1].split('fun inGroup')[0],re.S)
data["officers"] = [json.loads('['+entry.replace(' STOP,',' '+stop+',')+']') for entry in entries]
assert all(len(e)==10 for e in data["officers"]) and len(entries)>=15
data["groups"] = re.findall('OfficerGroup\\("([^"]+)", "([^"]+)", Color\\(.+?\\), "[^"]+", "([^"]+)"',signals)
assert len(data['groups'])==4
(web/'library.js').write_text('globalThis.materials='+json.dumps(data,ensure_ascii=False)+';')
