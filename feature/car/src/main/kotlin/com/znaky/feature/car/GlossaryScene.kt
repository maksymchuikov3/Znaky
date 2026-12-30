package com.znaky.feature.car

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.znaky.core.designsystem.R as DsR

/** Pictures that move in the term's card → what happens in them. Sources: feature/car/web3d/glossary. */
internal val GlossaryScenes = mapOf(
    "obgin" to "Синій автомобіль пропускає зустрічний, вмикає лівий покажчик повороту, виїжджає на смугу зустрічного руху, випереджає помаранчевий автомобіль і повертається на свою смугу.",
    "vyperedzhennia" to "Синій автомобіль їде сусідньою смугою швидше й випереджає попутний, не змінюючи смуги.",
    "perestr" to "Автомобіль вмикає покажчик повороту й переїжджає на сусідню смугу, зберігаючи напрямок руху.",
    "dystantsia" to "Передній автомобіль гальмує, а задній завдяки достатній відстані сповільнюється без маневру.",
    "interval" to "Автомобіль випереджає велосипедиста; простір між ними збоку підсвічено.",
    "halmovyi" to "Автомобіль екстрено гальмує; червоним позначено шлях від початку гальмування до зупинки.",
    "zup_shliakh" to "На дорогу виходить людина. Жовтим позначено шлях за час реакції водія, червоним — гальмовий шлях.",
    "chas_reak" to "На дорогу виходить людина. Жовтим позначено шлях, який автомобіль проїжджає до початку гальмування.",
    "dvi_sec" to "Передній автомобіль минає стовпчик, задній доїжджає до нього через дві секунди.",
    "zupynka" to "Автомобіль зупиняється біля краю дороги, висаджує пасажира й рушає далі.",
    "avariyka" to "Нерухомий автомобіль блимає всіма покажчиками повороту, інші його об’їжджають.",
    "vymush" to "Автомобіль зламався: водій вмикає аварійну сигналізацію й зупиняється біля краю дороги.",
    "znak_avar" to "За нерухомим автомобілем стоїть знак аварійної зупинки; відстань до нього підсвічено.",
    "pokazhchyky" to "Блимає лівий, а потім правий покажчик повороту.",
    "slipa" to "Мотоцикліст їде поруч із автомобілем у зоні, якої не видно в дзеркалах.",
    "bsm" to "Мотоцикліст опиняється в сліпій зоні, і біля дзеркала загоряється сигнал.",
    "buksyr" to "Один автомобіль тягне інший на тросі; на буксированому блимає аварійна сигналізація.",
    "zanos" to "Задня частина автомобіля зміщується вбік, водій вирівнює рух.",
    "esp" to "Автомобіль починає заносити, система пригальмовує одне колесо й повертає його на траєкторію.",
    "acc" to "Передній автомобіль сповільнюється, і задній сам зменшує швидкість, щоб зберегти відстань.",
    "aeb" to "Автомобіль сам гальмує й зупиняється перед нерухомим автомобілем.",
    "fcw" to "Відстань швидко скорочується, блимає попередження, і водій гальмує.",
    "lka" to "Автомобіль наближається до розмітки, і система повертає його до середини смуги.",
    "ldw" to "Автомобіль зачіпає розмітку, лінія блимає, і водій повертається у смугу.",
    "ess" to "Передній автомобіль різко гальмує, його аварійна сигналізація часто блимає.",
    "pereshkoda" to "На смузі лежить ящик. Автомобіль сповільнюється й об’їжджає його.",
    "nebezpeka" to "Людина виходить на дорогу, і автомобіль негайно гальмує.",
    "kolona_tz" to "Три вантажівки їдуть одна за одною з увімкненим ближнім світлом фар.",
    "vykhid" to "Двері припаркованого автомобіля чекають, доки проїде велосипедист, і лише тоді відчиняються.",
    "park" to "Автомобіль заднім ходом стає між двома припаркованими.",
    "parktronik" to "Автомобіль здає назад до стіни; дуги сигналу змінюються із зелених на червоні.",
    "rcta" to "Автомобіль виїжджає заднім ходом із парковки й зупиняється, бо збоку їде інший.",
    "daty" to "Синій автомобіль зупиняється перед перехрестям і пропускає помаранчевий, що наближається праворуч.",
    "perevaha" to "Синій автомобіль проїжджає перехрестя першим, помаранчевий чекає.",
    "perekhrestia" to "Автомобілі проїжджають перехрестя; його межі підсвічено.",
    "povorot" to "Автомобіль пропускає зустрічний і повертає ліворуч.",
    "rozvorot" to "Автомобіль розвертається на перехресті й їде у зворотному напрямку.",
    "perekhid" to "Автомобіль зупиняється перед пішохідним переходом і пропускає пішоходів.",
    "pereizd" to "Автомобіль чекає перед шлагбаумом, доки пройде поїзд, і рушає після відкриття.",
    "shlahbaum" to "Шлагбаум опускається, проходить поїзд, шлагбаум піднімається.",
    "svitlofor" to "Сигнали світлофора змінюються. Автомобіль зупиняється на червоний і рушає на зелений.",
    "blyzhne" to "Ніч. Фари освітлюють короткий відрізок дороги перед автомобілем.",
    "dalne" to "Ніч. Фари освітлюють дорогу далеко вперед.",
    "auto_dalne" to "Ніч. Дальнє світло саме перемикається на ближнє перед зустрічним автомобілем і знову вмикається.",
    "zaslipl" to "Ніч. Світло зустрічного автомобіля сліпить водія, і він сповільнюється.",

    // Mechanisms
    "chotyrytakt" to "Розріз циліндра. Поршень по черзі виконує впуск, стиснення, робочий хід із займанням суміші та випуск.",
    "tsylindr" to "Розріз двигуна. Виділено стінки циліндра, усередині якого поршень рухається вгору й униз.",
    "porshen" to "Розріз двигуна. Виділений поршень рухається в циліндрі вгору й униз під тиском газів.",
    "shatun" to "Розріз двигуна. Виділений шатун з’єднує поршень із колінчастим валом і хитається разом із ним.",
    "kryvoship" to "Розріз двигуна. Рух поршня вгору-вниз через шатун обертає виділений кривошип.",
    "klapan" to "Розріз головки циліндра. Виділені клапани по черзі відкриваються: лівий впускає повітря, правий випускає гази.",
    "rozpodval" to "Розріз головки циліндра. Кулачки виділених валів обертаються й по черзі натискають на клапани.",
    "svichka" to "Розріз циліндра. Свічка дає іскру, і стиснена суміш загоряється.",
    "forsunka" to "Розріз головки циліндра. Виділена форсунка розпилює пальне перед відкритим впускним клапаном.",
    "dyzel" to "Розріз дизельного двигуна. Поршень стискає повітря, форсунка впорскує пальне, і воно займається без свічки.",
    "stysk" to "Розріз циліндра. Поршень піднімається й стискає суміш до малого об’єму.",
    "robobiem" to "Розріз циліндра. Виділено об’єм, який звільняє поршень на шляху від верхньої точки до нижньої.",
    "detonatsia" to "Розріз циліндра. Після іскри суміш вибухає в кількох місцях одразу, і поршень отримує удар.",
    "dvz" to "Чотирициліндровий двигун без корпусу. Займання в циліндрах по черзі штовхають поршні, а вони обертають колінчастий вал.",
    "kolinval" to "Виділений колінчастий вал обертається під дією чотирьох поршнів.",
    "grm" to "Двигун без корпусу. Ланцюг від колінчастого вала обертає два розподільні вали, які відкривають клапани.",
    "remin_grm" to "Двигун без корпусу. Виділений зубчастий ремінь передає обертання від колінчастого вала до розподільних.",
    "lantsiug_grm" to "Двигун без корпусу. Виділений металевий ланцюг передає обертання від колінчастого вала до розподільних.",
    "dohc" to "Головка двигуна згори. Два виділені розподільні вали: один відкриває впускні клапани, другий випускні.",
    "makhovyk" to "Виділений важкий диск на кінці колінчастого вала обертається рівномірно.",
    "balans_val" to "Під колінчастим валом обертаються два виділені вали з противагами.",
    "oberty" to "Колінчастий вал розкручується, і стрілка тахометра піднімається; вал сповільнюється, і стрілка опускається.",
    "opozyt" to "Опозитний двигун. Поршні лежать горизонтально з двох боків колінчастого вала й рухаються назустріч один одному.",
    "vvt" to "Розріз муфти розподільного вала. Під тиском оливи її внутрішня частина повертається вперед і назад відносно зірочки.",
    "kompresia" to "Поршень стискає повітря в циліндрі, і стрілка манометра, вкрученого замість свічки, піднімається.",
    "peredatne" to "Мала шестерня робить три оберти, поки велика робить один.",
    "planet" to "Сонячна шестерня в центрі обертає сателіти. Спочатку загальмовано зовнішній вінець, потім водило із сателітами.",
    "mkpp" to "Механічна коробка без корпусу. Важіль перемикає передачі від першої до четвертої, робоча пара шестерень стає синьою.",
    "neitral" to "Механічна коробка без корпусу. Верхній вал обертається, а нижній, що веде до коліс, стоїть.",
    "synkhr" to "Виділене кільце притискається до шестерні, вирівнює швидкість обертання, і муфта вмикає передачу.",
    "dyfer" to "Диференціал у повороті. Одне колесо обертається швидше за друге, а виділені сателіти між ними прокручуються.",
    "golovna_per" to "Виділена мала шестерня обертає велику, і оберти перед колесами зменшуються.",
    "lsd" to "Колесо на бруді починає буксувати, але виділені фрикційні диски стримують різницю обертів.",
    "blok_dyf" to "Колесо на бруді буксує, потім виділена муфта вмикається, і обидва колеса обертаються разом.",
    "masl_nasos" to "Розріз масляного насоса. Дві шестерні переносять оливу вздовж стінок корпусу до виходу.",
    "zcheplennia" to "Розріз зчеплення. Педаль вичавлено: виділений диск відходить від маховика, і вал коробки зупиняється.",
    "vyzhym" to "Виділений підшипник натискає на пелюстки кошика, і зчеплення вимикається.",
    "dvomas" to "Маховик із двох частин. Виділені пружини між ними стискаються й гасять коливання.",
    "dsg" to "Коробка з двома зчепленнями. Одне зчеплення крутить непарні передачі, друге парні; вони вмикаються по черзі.",
    "gidrotr" to "Насосне колесо жене оливу на турбінне колесо, і воно поступово розкручується.",
    "variator" to "Між двома парами конусів рухається пас. Конуси плавно сходяться й розходяться, і передатне число змінюється.",
    "kardan" to "Виділений карданний вал із двома шарнірами передає обертання під кутом.",
    "shrus" to "Шарнір із виділеними кульками передає обертання, поки один вал повертається відносно другого.",
    "turbo" to "Вихлопні гази розкручують турбіну, а виділене колесо на тому самому валу нагнітає повітря в двигун.",
    "turbina" to "Вихлопні гази розкручують виділене турбінне колесо.",
    "westgate" to "Клапан у каналі відкривається, і частина вихлопних газів іде повз турбіну.",
    "termostat" to "Рідина нагрівається, клапан термостата опускається й відкриває шлях до радіатора.",
    "pompa" to "Розріз помпи. Виділене колесо з лопатями жене охолоджувальну рідину по колу.",
    "radiator" to "Гаряча рідина входить згори, повітря проходить крізь пластини, і вниз рідина доходить охолодженою.",
    "pidviska" to "Колесо наїжджає на нерівності. Виділені пружина, амортизатор і важіль гасять удари, кузов майже не рухається.",
    "makfer" to "Колесо на нерівностях. Виділена стійка з амортизатором тримає й спрямовує колесо.",
    "bahatovazh" to "Колесо на нерівностях. Його тримають кілька окремих виділених важелів.",
    "pruzhyna" to "Колесо на нерівностях. Виділена пружина стискається й розтискається.",
    "amort" to "Розріз амортизатора. Поршень рухається в оливі, вона проходить крізь малі отвори, і коливання згасають.",
    "kren" to "Автомобіль у повороті. Кузов нахиляється назовні.",
    "stab" to "Кузов нахиляється в повороті, виділений стабілізатор скручується й зменшує крен.",
    "pnevmo" to "Повітряні балони наповнюються й піднімають кузов, потім випускають повітря й опускають його.",
    "torsion_balka" to "Задні колеса по черзі піднімаються, і виділена балка між ними скручується.",
    "halm_dysk" to "Колодки затискають виділений диск, він сповільнюється й нагрівається.",
    "suport" to "Поршень у виділеному супорті притискає колодки до диска, і диск сповільнюється.",
    "kolodky" to "Виділені колодки з двох боків затискають гальмівний диск.",
    "barab" to "Циліндр розтискає виділені колодки, вони притискаються до барабана зсередини, і він сповільнюється.",
    "gol_tsyl" to "Розріз головного гальмівного циліндра. Поршні рухаються від педалі й виштовхують рідину у дві трубки.",
    "vak" to "Розріз підсилювача. Педаль натиснуто, повітря заходить за мембрану й допомагає штовхати поршень циліндра.",
    "reika" to "Кермо обертає малу шестерню, виділена рейка рухається вбік і повертає колеса.",
    "rozval" to "Вигляд спереду. Колеса нахиляються досередини й назовні, показано кут відносно вертикалі.",
    "skhodzh" to "Вигляд згори. Колеса сходяться й розходяться спереду, показано кут відносно напрямку руху.",
    "kaster" to "Вигляд збоку. Вісь повороту колеса нахилена назад, після повороту колесо вирівнюється.",
    "perednii" to "Прозорий автомобіль. Двигун крутить передні колеса, задні лише котяться.",
    "zadnii" to "Прозорий автомобіль. Двигун через карданний вал крутить задні колеса.",
    "auto_4wd" to "Прозорий автомобіль. Передні колеса буксують на льоду, і муфта підключає задні.",
    "pidkl_4wd" to "Прозорий автомобіль. Важіль роздавальної коробки підключає передні колеса до задніх.",
    "rekup" to "Прозорий електромобіль. Під час руху батарея живить двигун, під час сповільнення двигун заряджає батарею.",
    "hybrid" to "Прозорий автомобіль. Спочатку працює електродвигун, потім додається двигун внутрішнього згоряння, під час гальмування заряджається батарея.",
    "halm_sys" to "Прозорий автомобіль. Педаль натиснуто, гальмівна рідина йде трубками до всіх коліс.",
    "rws" to "Вигляд згори. На малій швидкості задні колеса повертаються проти передніх, на великій у той самий бік.",
    "starter" to "Шестерня стартера висувається, входить у зубці маховика й розкручує його, потім повертається.",
    "generator" to "Ротор обертається всередині мідних обмоток, струм іде до акумулятора й заряджає його.",
    "dvirnyky" to "Дощ. Виділені щітки змітають краплі з вітрового скла.",
    "nedost" to "Автомобіль у повороті ковзає передніми колесами й виходить назовні від потрібної траєкторії.",
    "nadl" to "У повороті задні колеса автомобіля зриваються назовні, і він повертає сильніше, ніж треба.",
    "abs" to "Два автомобілі різко гальмують. Синій з ABS об’їжджає перешкоду, помаранчевий із заблокованими колесами ковзає прямо.",
)

private const val TAG = "StartPdr3D"

/** Calls from the page arrive on a background thread and are passed to the main one. */
internal class GlossarySceneBridge(private val ready: () -> Unit, private val fail: () -> Unit) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onReady() {
        Log.i(TAG, "glossary scene: first frame")
        main.post(ready)
    }

    @JavascriptInterface
    fun onFail(reason: String) {
        Log.w(TAG, "glossary scene stopped: $reason")
        main.post(fail)
    }
}

/**
 * The term's picture as a live 3D scene. The still picture lies underneath: it is shown until the first frame, and stays when
 * animations are switched off in the system, WebGL is missing or the phone is too slow. A tap pauses and resumes.
 */
@Composable
internal fun GlossaryMovingPicture(id: String, dark: Boolean, description: String) {
    val context = LocalContext.current
    val still = remember(context) { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    key(id, dark) {
        var failed by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth().aspectRatio(GLOSSARY_PICTURE_RATIO).clip(RoundedCornerShape(16.dp))) {
            GlossaryPicture(id, dark, GlossaryScenes[id]?.let { "$description. $it" } ?: description)
            if (!still && !failed) LiveScene(id, dark) { failed = true }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LiveScene(id: String, dark: Boolean, onFail: () -> Unit) {
    var view by remember { mutableStateOf<WebView?>(null) }
    var ready by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    LaunchedEffect(view, ready, paused) { if (ready) view?.evaluateJavascript("gl.play(${!paused})", null) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { view?.onPause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { view?.onResume() }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                settings.javaScriptEnabled = true
                settings.blockNetworkLoads = true
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                // Without this a crash of the page's own process (e.g. low memory) would close the whole app.
                webViewClient = object : WebViewClient() {
                    override fun onRenderProcessGone(gone: WebView, detail: RenderProcessGoneDetail): Boolean {
                        Log.w(TAG, "glossary scene: page process gone")
                        onFail()
                        return true
                    }
                }
                addJavascriptInterface(GlossarySceneBridge({ ready = true }, onFail), "Android")
                loadUrl("file:///android_asset/glossary3d/index.html${if (dark) "?dark" else ""}#$id")
                view = this
            }
        },
        onRelease = {
            view = null
            it.removeJavascriptInterface("Android")
            it.destroy()
        },
    )
    // On top of the page, so that a drag still scrolls the card.
    Box(
        Modifier.fillMaxSize().clickable(enabled = ready, role = Role.Button, onClickLabel = if (paused) "Продовжити анімацію" else "Зупинити анімацію") { paused = !paused },
        contentAlignment = Alignment.BottomEnd,
    ) {
        if (paused) {
            Box(Modifier.padding(8.dp).size(32.dp).clip(CircleShape).background(Color(0x99222428)), contentAlignment = Alignment.Center) {
                Icon(painterResource(DsR.drawable.ph_play), contentDescription = "Анімацію зупинено", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}
