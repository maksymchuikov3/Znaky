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
