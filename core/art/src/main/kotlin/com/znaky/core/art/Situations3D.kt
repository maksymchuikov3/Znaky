package com.znaky.core.art

import com.znaky.core.art.Traffic3D.Actor
import com.znaky.core.art.Traffic3D.Blink
import com.znaky.core.art.Traffic3D.Colors
import com.znaky.core.art.Traffic3D.Crash
import com.znaky.core.art.Traffic3D.Drive
import com.znaky.core.art.Traffic3D.Kind
import com.znaky.core.art.Traffic3D.Layout
import com.znaky.core.art.Traffic3D.Light
import com.znaky.core.art.Traffic3D.Play
import com.znaky.core.art.Traffic3D.Route
import com.znaky.core.art.Traffic3D.SignPost
import com.znaky.core.art.Traffic3D.Stage
import com.znaky.core.art.Traffic3D.TrafficLight
import kotlin.math.hypot

/**
 * «Ситуації в 3D»: the hardest topics of the exam (priority at crossroads, roundabouts,
 * traffic lights, overtaking, passing an obstacle, leaving a yard, lane changes, emergency
 * vehicles) as 3D scenes with a question, a voiced breakdown and two animations: the right
 * way through and what happens if the rule is broken. Rules quoted from ПДР України.
 */
object Situations3D {
    enum class Topic(val title: String) {
        EQUAL("Рівнозначні перехрестя"),
        PRIORITY("Головна і другорядна"),
        MAIN_BENDS("Головна змінює напрямок"),
        TRAM("Трамвай на перехресті"),
        ROUNDABOUT("Круговий рух"),
        LIGHTS("Світлофор і спецтранспорт"),
        OFFICER("Регулювальник"),
        OVERTAKING("Обгін і зустрічний роз'їзд"),
        MANOEUVRES("Маневри"),
    }

    /** A line of the voiced breakdown, said at [t] seconds of the animation. */
    class Cue(val t: Float, val text: String)

    class Version(val play: Play, val cues: List<Cue>)

    class Situation(
        val id: String,
        val topic: Topic,
        val title: String,
        val question: String,
        val answers: List<String>,
        val correct: Int,
        /** The breakdown; parts between ** are bold. */
        val explanation: String,
        /** Point of the Rules, e.g. "16.13", and its section. */
        val point: String,
        val section: Int,
        val stage: Stage,
        val right: Version,
        val crash: Version,
    ) {
        /** Bookmark id in «Збережене». */
        val bookmarkId: String get() = BOOKMARK_PREFIX + id

        /** Vehicles with a label, for the legend under the scene. */
        val legend: List<Pair<String, Long>> get() = right.play.actors.filter { it.labelled }.map { it.label to it.color }
    }

    const val BOOKMARK_PREFIX = "sit3d:"

    fun byId(id: String): Situation? = all.firstOrNull { it.id == id }

    fun fromBookmark(bookmarkId: String): Situation? =
        if (bookmarkId.startsWith(BOOKMARK_PREFIX)) byId(bookmarkId.removePrefix(BOOKMARK_PREFIX)) else null

    // ------------------------------------------------------------ helpers

    private const val L = Traffic3D.LANE

    private fun route(r: Float, vararg xz: Float) = Route.of(r, *xz)

    private fun me(drive: Drive, blink: Blink = Blink.NONE) = Actor("me", "Ви", Kind.CAR, Colors.ME, drive, blink)
    private fun car(drive: Drive, blink: Blink = Blink.NONE, label: String = "Легковий") = Actor("car", label, Kind.CAR, Colors.CAR, drive, blink)

    /** Where routes [a] and [b] first cross: distance along a, along b, and the point x, z. */
    private fun meet(a: Route, b: Route, aFrom: Float = 0f, bFrom: Float = 0f): FloatArray {
        val pa = FloatArray(4); val pb = FloatArray(4)
        var best = floatArrayOf(a.length, b.length, 0f, 0f)
        var bestD = Float.MAX_VALUE
        var sa = aFrom
        while (sa < a.length) {
            a.at(sa, pa)
            var sb = bFrom
            while (sb < b.length) {
                b.at(sb, pb)
                val d = hypot(pa[0] - pb[0], pa[1] - pb[1])
                if (d < bestD) { bestD = d; best = floatArrayOf(sa, sb, (pa[0] + pb[0]) / 2, (pa[1] + pb[1]) / 2) }
                sb += 0.25f
            }
            if (bestD < 0.3f) break
            sa += 0.25f
        }
        return best
    }

    /**
     * Crash keys: both start from rest at t = 0 (or [aStart]/[bStart] seconds) and reach the meeting
     * point at [t], the culprit [a] [aBack] metres short of it, the other [bBack] short; then they stop.
     */
    private fun collide(a: Route, b: Route, t: Float, aBack: Float = 2.6f, bBack: Float = 0.6f, aStart: Float = 0f, bStart: Float = 0f): Triple<Drive, Drive, Crash> {
        val m = meet(a, b)
        val sa = m[0] - aBack; val sb = m[1] - bBack
        val da = if (aStart > 0f) Drive(a, 0f, 0f, aStart, 0f, t, sa, t + 0.4f, sa + 0.5f) else Drive(a, 0f, 0f, t, sa, t + 0.4f, sa + 0.5f)
        val db = if (bStart > 0f) Drive(b, 0f, 0f, bStart, 0f, t, sb, t + 0.4f, sb + 0.6f) else Drive(b, 0f, 0f, t, sb, t + 0.4f, sb + 0.6f)
        return Triple(da, db, Crash(t, m[2], m[3]))
    }

    // Approaches to the crossroads (start points next to the stop line) and exits.
    private val S_N = route(4f, L, 14f, L, -70f)
    private val S_W = route(5f, L, 14f, L, -L, -70f, -L)
    private val S_E = route(3.5f, L, 14f, L, L, 70f, L)
    private val N_S = route(4f, -L, -16f, -L, 70f)
    private val E_W = route(4f, 16f, -L, -70f, -L)
    private val W_E = route(4f, -16f, L, 70f, L)
    private val W_S = route(3.5f, -16f, L, -L, L, -L, 70f)

    private val SIGNS_ME_YIELD = listOf(
        SignPost("2.1", 5.4f, 8.6f, 0f),
        SignPost("2.1", -5.4f, -8.6f, 180f),
        SignPost("2.3", -8.6f, 5.4f, 90f),
        SignPost("2.3", 8.6f, -5.4f, 270f),
    )

    private fun lightsGreenForMe() = listOf(
        TrafficLight(5.4f, 8.6f, 0f, Light.GREEN),
        TrafficLight(-5.4f, -8.6f, 180f, Light.GREEN),
        TrafficLight(-8.6f, 5.4f, 90f, Light.RED),
        TrafficLight(8.6f, -5.4f, 270f, Light.RED),
    )

    // ------------------------------------------------------------ situations

    val all: List<Situation> by lazy {
        listOf(
            rightHand(), leftTurn(), giveWay(), tram(), roundabout(),
            greenLeft(), pedestrianOnTurn(), ambulance(),
            overtakeCrossing(), overtakeSignal(), obstacle(),
            yard(), laneChange(),
        ) + Crossroads.generated
    }

    fun topics(): List<Pair<Topic, List<Situation>>> = Topic.entries.map { t -> t to all.filter { it.topic == t } }.filter { it.second.isNotEmpty() }

    private fun rightHand(): Situation {
        val stage = Stage(Layout.CROSS)
        val right = Play(
            listOf(
                me(Drive(S_N, 0f, 0f, 3.4f, 0f, 8.5f, 84f)),
                car(Drive(E_W, 0f, 0f, 5.2f, 86f)),
            ),
            9f,
        )
        val (dm, dc, cr) = collide(S_N, E_W, 2.3f)
        return Situation(
            id = "right-hand",
            topic = Topic.EQUAL,
            title = "Перешкода справа",
            question = "Перехрестя рівнозначних доріг, знаків немає. Хто проїде першим?",
            answers = listOf("Ви, бо їдете прямо", "Легковий, що наближається праворуч", "Той, хто першим під'їхав"),
            correct = 1,
            explanation = "Знаків пріоритету немає, тож дороги **рівнозначні**. Тут діє правило «перешкода справа»: " +
                "ви даєте дорогу тому, хто наближається **праворуч**. Легковий праворуч від вас, тому **спершу він**, потім ви.",
            point = "16.12", section = 16,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Знаків немає: перехрестя рівнозначне."),
                Cue(1.6f, "Легковий праворуч від вас, тому він має перевагу."),
                Cue(4.2f, "Він проїхав. Тепер рушаєте ви."),
            )),
            crash = Version(Play(listOf(me(dm), car(dc)), 4f, cr), listOf(
                Cue(0f, "Якщо не пропустити того, хто праворуч,"),
                Cue(2f, "машини зіткнуться посеред перехрестя."),
            )),
        )
    }

    private fun leftTurn(): Situation {
        val stage = Stage(Layout.CROSS)
        val bus = { d: Drive -> Actor("bus", "Автобус", Kind.BUS, Colors.BUS, d, Blink.RIGHT) }
        val right = Play(
            listOf(
                me(Drive(S_W, 0f, 0f, 5.6f, 0f, 11f, 88f), Blink.LEFT),
                car(Drive(N_S, 0f, 0f, 2.8f, 0f, 8.4f, 84f)),
                bus(Drive(W_S, 0f, 0f, 5.2f, 64f)),
            ),
            11f,
        )
        val (dm, dc, cr) = collide(S_W, N_S, 2.6f)
        return Situation(
            id = "left-turn",
            topic = Topic.EQUAL,
            title = "Поворот ліворуч",
            question = "Кому ви повинні дати дорогу, повертаючи ліворуч?",
            answers = listOf("Тільки автобусу", "Тільки легковому автомобілю", "Нікому"),
            correct = 1,
            explanation = "Повертаючи ліворуч, ви даєте дорогу **зустрічному**, що їде прямо чи праворуч. Тому **спершу легковий**, потім ви. " +
                "Автобус ліворуч від вас і повертає праворуч, ваші шляхи не перетинаються, тож йому дорогу ви не даєте. " +
                "А от легковий пропускає автобус: для нього автобус праворуч.",
            point = "16.13", section = 16,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Ви повертаєте ліворуч. Зустрічний легковий їде прямо, йому ви даєте дорогу."),
                Cue(3.2f, "Автобус для легкового праворуч, тож легковий спершу пропускає автобус."),
                Cue(6.4f, "Легковий проїхав. Тепер повертаєте ви."),
            )),
            crash = Version(Play(listOf(me(dm, Blink.LEFT), car(dc), bus(Drive(W_S, 0f, 0f, 5.2f, 64f))), 4.4f, cr), listOf(
                Cue(0f, "Якщо не пропустити зустрічного,"),
                Cue(2.2f, "машини зіткнуться посеред перехрестя."),
            )),
        )
    }

    private fun giveWay(): Situation {
        val stage = Stage(Layout.CROSS, signs = SIGNS_ME_YIELD)
        val W = route(4f, -20f, L, 70f, L)
        val bus = { d: Drive -> Actor("bus", "Автобус", Kind.BUS, Colors.BUS, d) }
        val right = Play(listOf(me(Drive(S_N, 0f, 0f, 4.6f, 0f, 9.6f, 84f)), bus(Drive(W, 0f, 0f, 6.4f, 90f))), 10f)
        val (dm, db, cr) = collide(S_N, W, 2.6f, aBack = 2.4f, bBack = 1.5f)
        return Situation(
            id = "give-way",
            topic = Topic.PRIORITY,
            title = "Знак «Дати дорогу»",
            question = "Перед вами знак «Дати дорогу». Хто проїде перехрестя першим?",
            answers = listOf("Ви, бо автобус ліворуч", "Автобус", "Ви, бо їдете прямо"),
            correct = 1,
            explanation = "Знак 2.1 «Дати дорогу» означає, що ви на **другорядній** дорозі. Тому даєте дорогу всім, хто їде **по головній**, " +
                "звідки б вони не наближались і куди б не їхали. Правило «перешкода справа» тут не діє. Спершу **автобус**, потім ви.",
            point = "16.11", section = 16,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Знак «Дати дорогу»: ви на другорядній дорозі."),
                Cue(1.8f, "Автобус їде головною, і байдуже, що він ліворуч: він проїжджає першим."),
                Cue(5f, "Тепер можна їхати вам."),
            )),
            crash = Version(Play(listOf(me(dm), bus(db)), 4.2f, cr), listOf(
                Cue(0f, "Якщо виїхати з другорядної, не пропустивши автобус,"),
                Cue(2.3f, "ви врізаєтесь йому в бік."),
            )),
        )
    }

    private fun tram(): Situation {
        val stage = Stage(Layout.CROSS, tramEastWest = true)
        val T = route(4f, -24f, 0f, 90f, 0f)
        val tram = { d: Drive -> Actor("tram", "Трамвай", Kind.TRAM, Colors.TRAM, d) }
        val right = Play(listOf(me(Drive(S_N, 0f, 0f, 5.2f, 0f, 10f, 84f)), tram(Drive(T, 0f, 0f, 7f, 96f))), 10.5f)
        val (dm, dt, cr) = collide(S_N, T, 2.6f, aBack = 2.4f, bBack = 2f)
        return Situation(
            id = "tram",
            topic = Topic.TRAM,
            title = "Трамвай ліворуч",
            question = "Рівнозначне перехрестя. Ліворуч наближається трамвай. Хто має перевагу?",
            answers = listOf("Ви, бо трамвай ліворуч", "Трамвай", "Той, хто першим виїхав на перехрестя"),
            correct = 1,
            explanation = "На нерегульованому перехресті **трамвай має перевагу** перед машинами, що наближаються рівнозначною дорогою, " +
                "**незалежно від напрямку** його руху. Тому, хоч трамвай і ліворуч, ви його пропускаєте.",
            point = "16.12", section = 16,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Дороги рівнозначні, але ліворуч трамвай."),
                Cue(1.8f, "Трамвай має перевагу незалежно від того, звідки він їде."),
                Cue(5.4f, "Трамвай проїхав. Рушаєте ви."),
            )),
            crash = Version(Play(listOf(me(dm), tram(dt)), 4.2f, cr), listOf(
                Cue(0f, "Трамвай не може об'їхати машину і гальмує довго."),
                Cue(2.4f, "Якщо його не пропустити, зіткнення неминуче."),
            )),
        )
    }

    private fun roundabout(): Situation {
        val stage = Stage(
            Layout.ROUNDABOUT,
            signs = listOf(SignPost("4.10", 5.6f, 18.2f, 0f, second = "2.1"), SignPost("4.10", -5.6f, -18.2f, 180f, second = "2.1")),
            crossArms = emptySet(), ticketZ = 34f,
        )
        val ringR = 10.5f
        val mePts = ArrayList<FloatArray>().apply {
            add(floatArrayOf(L, 26f)); add(floatArrayOf(L, 16f))
            addAll(Route.arc(0f, 0f, ringR, 78f, -78f))
            add(floatArrayOf(L, -16f)); add(floatArrayOf(L, -70f))
        }
        val meR = Route.fromPoints(mePts)
        val ringPts = ArrayList<FloatArray>().apply {
            addAll(Route.arc(0f, 0f, ringR, 165f, 12f))
            add(floatArrayOf(16f, L)); add(floatArrayOf(70f, L))
        }
        val ringRoute = Route.fromPoints(ringPts)
        val right = Play(
            listOf(me(Drive(meR, 0f, 0f, 1.8f, 8.5f, 5.6f, 8.5f, 11.5f, 86f)), car(Drive(ringRoute, 0f, 0f, 6.2f, 80f), Blink.RIGHT)),
            11.5f,
        )
        val (dm, dc, cr) = collide(meR, ringRoute, 2.8f, aBack = 2.4f, bBack = 0.8f)
        return Situation(
            id = "roundabout",
            topic = Topic.ROUNDABOUT,
            title = "Круговий рух",
            question = "Ви в'їжджаєте на кільце. Ліворуч по колу вже їде легковий. Хто проїде першим?",
            answers = listOf("Ви, бо легковий ліворуч", "Легковий, що вже рухається по колу", "Хто швидше"),
            correct = 1,
            explanation = "На перехресті з **круговим рухом** (знак 4.10) перевагу мають ті, хто **вже рухається по колу**. " +
                "Правило «перешкода справа» тут не діє, а знак «Дати дорогу» на в'їзді це підтверджує. Спершу легковий, потім ви.",
            point = "16.12", section = 16,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Знак «Круговий рух» і «Дати дорогу» на в'їзді."),
                Cue(1.6f, "Легковий уже на колі, тож він має перевагу. Ви чекаєте перед в'їздом."),
                Cue(5.8f, "Коло вільне. В'їжджаєте ви."),
            )),
            crash = Version(Play(listOf(me(dm), car(dc, Blink.RIGHT)), 4.4f, cr), listOf(
                Cue(0f, "Якщо в'їхати на коло, не пропустивши того, хто вже на ньому,"),
                Cue(2.6f, "буде удар у бік."),
            )),
        )
    }

    private fun greenLeft(): Situation {
        val stage = Stage(Layout.CROSS, lights = lightsGreenForMe())
        val right = Play(
            listOf(me(Drive(S_W, 0f, 0f, 1.6f, 9f, 5f, 9f, 10f, 88f), Blink.LEFT), car(Drive(N_S, 0f, 0f, 5.4f, 86f))),
            10f,
        )
        val (dm, dc, cr) = collide(S_W, N_S, 2.6f)
        return Situation(
            id = "green-left",
            topic = Topic.LIGHTS,
            title = "Зелений: поворот ліворуч",
            question = "Горить зелений. Ви повертаєте ліворуч, назустріч їде легковий. Хто проїде першим?",
            answers = listOf("Ви, бо у вас зелений", "Зустрічний легковий", "Одночасно, якщо обережно"),
            correct = 1,
            explanation = "Зелений дозволяє рух **обом** напрямкам одразу. Повертаючи ліворуч чи розвертаючись на зелений, " +
                "ви даєте дорогу **зустрічним**, що їдуть прямо або праворуч. Тому заїжджаєте на перехрестя, чекаєте і повертаєте, " +
                "коли легковий проїде.",
            point = "16.6", section = 16,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Зелений горить і вам, і зустрічному."),
                Cue(1.8f, "Виїжджаєте на перехрестя і чекаєте, поки проїде легковий."),
                Cue(5.2f, "Зустрічна смуга вільна. Завершуєте поворот."),
            )),
            crash = Version(Play(listOf(me(dm, Blink.LEFT), car(dc)), 4.4f, cr), listOf(
                Cue(0f, "Зелений не дає переваги над зустрічним."),
                Cue(2.4f, "Повернувши перед ним, ви підставляєте бік під удар."),
            )),
        )
    }

    private fun pedestrianOnTurn(): Situation {
        val stage = Stage(Layout.CROSS, lights = lightsGreenForMe())
        val P = route(1f, 5.7f, -4f, 5.7f, 9f)
        val ped = { d: Drive -> Actor("ped", "Пішохід", Kind.PEDESTRIAN, Colors.PED, d) }
        val right = Play(listOf(me(Drive(S_E, 0f, 0f, 1.6f, 9f, 6.4f, 9f, 10.4f, 76f), Blink.RIGHT), ped(Drive(P, 0f, 0f, 6.2f, 13f))), 10.5f)
        val (dm, dp, cr) = collide(S_E, P, 2.4f, aBack = 2.2f, bBack = 0f)
        return Situation(
            id = "pedestrian-turn",
            topic = Topic.LIGHTS,
            title = "Пішохід на повороті",
            question = "Горить зелений, ви повертаєте праворуч. Кому треба дати дорогу?",
            answers = listOf("Нікому, у вас зелений", "Пішоходу, що переходить дорогу, на яку ви повертаєте", "Лише машинам праворуч"),
            correct = 1,
            explanation = "Повертаючи праворуч чи ліворуч, і на регульованому, і на нерегульованому перехресті ви даєте дорогу " +
                "**пішоходам**, які переходять проїзну частину, **на яку ви повертаєте**. Пішоходи йдуть на свій зелений одночасно з вами.",
            point = "16.2", section = 16,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Ви повертаєте праворуч на зелений."),
                Cue(1.6f, "Пішохід переходить дорогу, на яку ви повертаєте. Зупиніться перед переходом."),
                Cue(6.4f, "Перехід вільний, завершуйте поворот."),
            )),
            crash = Version(Play(listOf(me(dm, Blink.RIGHT), ped(dp)), 4f, cr), listOf(
                Cue(0f, "Пішохода за стійкою даху легко не помітити."),
                Cue(2.4f, "Не пропустивши його, ви збиваєте людину на переході."),
            )),
        )
    }

    private fun ambulance(): Situation {
        val stage = Stage(Layout.CROSS, lights = lightsGreenForMe())
        val A = route(4f, 17f, -L, -80f, -L)
        val amb = { d: Drive -> Actor("amb", "Швидка", Kind.AMBULANCE, Colors.AMBULANCE, d, beacon = true) }
        val right = Play(listOf(me(Drive(S_N, 0f, 0f, 4.6f, 0f, 9.4f, 84f)), amb(Drive(A, 0f, 0f, 4.6f, 110f))), 9.5f)
        val (dm, da, cr) = collide(S_N, A, 2.4f, aBack = 2.4f, bBack = 1.2f)
        return Situation(
            id = "ambulance",
            topic = Topic.LIGHTS,
            title = "«Швидка» з маячком",
            question = "У вас зелений. Праворуч наближається «швидка» з синім маячком і сиреною. Що робити?",
            answers = listOf("Їхати, бо у вас зелений", "Дати дорогу «швидкій»", "Посигналити й проїхати першим"),
            correct = 1,
            explanation = "Коли наближається машина з увімкненим **синім маячком** і (або) **спецсигналом**, усі, кому вона може заважати, " +
                "**зобов'язані дати їй дорогу**, навіть якщо у них зелений. Чекаєте, поки «швидка» проїде.",
            point = "3.2", section = 3,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Синій маячок і сирена: «швидка» їде на виклик."),
                Cue(1.6f, "Навіть на зелений ви її пропускаєте."),
                Cue(4.8f, "«Швидка» проїхала. Можна рушати."),
            )),
            crash = Version(Play(listOf(me(dm), amb(da)), 4f, cr), listOf(
                Cue(0f, "«Швидка» їде на червоний, розраховуючи, що її пропустять."),
                Cue(2.4f, "Якщо поїхати на свій зелений, зіткнення неминуче."),
            )),
        )
    }

    private fun overtakeCrossing(): Situation {
        val stage = Stage(
            Layout.ROAD, focusZ = -3f, roadCrossingZ = -22f,
            signs = listOf(SignPost("5.38.1", 5.4f, -19.6f, 0f), SignPost("5.38.2", -5.4f, -24.4f, 180f)),
            ticketZ = 24f,
        )
        val meStraight = route(4f, L, 12f, L, -90f)
        val truckR = route(4f, L, 0f, L, -90f)
        val P = route(1f, 6.4f, -22f, -7f, -22f)
        val truck = { d: Drive -> Actor("truck", "Вантажівка", Kind.TRUCK, Colors.TRUCK, d) }
        val ped = { d: Drive, at: Float -> Actor("ped", "Пішохід", Kind.PEDESTRIAN, Colors.PED, d, appearAt = at) }
        val truckDrive = Drive(truckR, 0f, 0f, 3f, 13.5f, 7.6f, 13.5f, 11.5f, 70f)
        val right = Play(
            listOf(
                me(Drive(meStraight, 0f, 0f, 3.4f, 17f, 8f, 17f, 12f, 66f)),
                truck(truckDrive),
                ped(Drive(P, 0f, 0f, 1.6f, 0f, 7.2f, 13.4f), 0f),
            ),
            12f,
        )
        val overtake = route(4f, L, 12f, L, 6f, -L, -3f, -L, -90f)
        val (dm, dp, cr) = collide(overtake, P, 4f, aBack = 2.2f, bBack = 0f, bStart = 1.6f)
        return Situation(
            id = "overtake-crossing",
            topic = Topic.OVERTAKING,
            title = "Обгін перед переходом",
            question = "Вантажівка попереду гальмує перед пішохідним переходом. Чи можна її обігнати?",
            answers = listOf("Так, якщо зустрічна смуга вільна", "Ні, обгін ближче 50 м до переходу заборонено", "Так, якщо подати звуковий сигнал"),
            correct = 1,
            explanation = "Обгін **заборонено ближче ніж за 50 м перед пішохідним переходом** у населеному пункті (100 м поза ним). " +
                "Вантажівка закриває огляд: з-за неї може вийти **пішохід**, якого ви не бачите. Зупиняєтесь за вантажівкою і чекаєте.",
            point = "14.6", section = 14,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Попереду пішохідний перехід, вантажівка гальмує."),
                Cue(2f, "Вона закриває огляд, тому ви не обганяєте, а зупиняєтесь позаду."),
                Cue(7.6f, "Пішохід перейшов. Рух продовжується."),
            )),
            crash = Version(
                Play(listOf(me(dm), truck(truckDrive), ped(dp, 0f)), 5.4f, cr),
                listOf(
                    Cue(0f, "Ви виїжджаєте на зустрічну, щоб обігнати вантажівку."),
                    Cue(2.6f, "З-за неї виходить пішохід, якого не було видно."),
                ),
            ),
        )
    }

    private fun overtakeSignal(): Situation {
        val stage = Stage(Layout.ROAD, focusZ = -3f, westYardZ = -24f, ticketZ = 24f)
        val meStraight = route(4f, L, 12f, L, -90f)
        val turnLeft = route(5f, L, 2f, L, -24f, -30f, -24f)
        val right = Play(
            listOf(
                me(Drive(meStraight, 0f, 0f, 3.6f, 14f, 6.2f, 16f, 10.5f, 70f)),
                car(Drive(turnLeft, 0f, 0f, 3.2f, 19f, 6.8f, 44f), Blink.LEFT),
            ),
            10.5f,
        )
        val overtake = route(4f, L, 12f, L, 4f, -L, -6f, -L, -90f)
        val (dm, dc, cr) = collide(overtake, turnLeft, 3.6f, aBack = 2.4f, bBack = 1f)
        return Situation(
            id = "overtake-signal",
            topic = Topic.OVERTAKING,
            title = "Попереду сигнал ліворуч",
            question = "Легковий попереду увімкнув лівий поворот. Чи можна почати обгін?",
            answers = listOf("Так, якщо зустрічна смуга вільна", "Ні, обгін починати не можна", "Так, якщо обганяти швидко"),
            correct = 1,
            explanation = "Перед обгоном водій має переконатися, що той, хто їде **попереду по тій самій смузі**, " +
                "**не подав сигнал повороту ліворуч**. Якщо подав, обгін починати не можна: машина зараз повертатиме через вашу траєкторію.",
            point = "14.2", section = 14,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Легковий попереду блимає лівим поворотом."),
                Cue(1.8f, "Обганяти не можна. Ви пригальмовуєте і пропускаєте його маневр."),
                Cue(6.4f, "Він повернув у двір. Їдете далі."),
            )),
            crash = Version(Play(listOf(me(dm), car(dc, Blink.LEFT)), 4.6f, cr), listOf(
                Cue(0f, "Ви починаєте обгін, а легковий повертає ліворуч."),
                Cue(3.4f, "Удар у лівий бік легкового."),
            )),
        )
    }

    private fun obstacle(): Situation {
        val stage = Stage(Layout.ROAD, focusZ = -3f, ticketZ = 24f)
        val broken = Actor("broken", "Перешкода", Kind.BROKEN, Colors.BROKEN, Drive(route(1f, L, -13f, L, -20f), 0f, 0f), Blink.HAZARD)
        val around = route(3.5f, L, 12f, L, -3f, -1.4f, -9f, -1.4f, -17f, L, -23f, L, -90f)
        val oncoming = route(4f, -L, -48f, -L, 60f)
        val right = Play(
            listOf(
                me(Drive(around, 0f, 0f, 2.6f, 13.5f, 6.4f, 13.5f, 11.5f, 80f)),
                car(Drive(oncoming, 0f, 0f, 6.6f, 104f)),
                broken,
            ),
            11.5f,
        )
        val (dm, dc, cr) = collide(around, oncoming, 3.4f, aBack = 2.3f, bBack = 2.3f)
        return Situation(
            id = "obstacle",
            topic = Topic.OVERTAKING,
            title = "Перешкода на вашій смузі",
            question = "На вашій смузі стоїть зламане авто, назустріч їде легковий. Хто має дати дорогу?",
            answers = listOf("Зустрічний легковий", "Ви", "Той, хто ближче до перешкоди"),
            correct = 1,
            explanation = "Якщо зустрічний роз'їзд утруднений, дорогу дає той, **на чиїй смузі перешкода**. " +
                "Перешкода на вашій смузі, тож ви **зупиняєтесь**, пропускаєте зустрічного і тільки потім об'їжджаєте авто.",
            point = "13.4", section = 13,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Попереду на вашій смузі зламане авто з аварійкою."),
                Cue(1.8f, "Перешкода на вашому боці, тому ви пропускаєте зустрічного."),
                Cue(6.6f, "Зустрічна вільна. Об'їжджаєте перешкоду."),
            )),
            crash = Version(Play(listOf(me(dm), car(dc), broken), 4.6f, cr), listOf(
                Cue(0f, "Ви виїжджаєте на зустрічну, щоб об'їхати перешкоду,"),
                Cue(3.2f, "і стикаєтесь із тим, хто їхав своєю смугою."),
            )),
        )
    }

    private fun yard(): Situation {
        val stage = Stage(Layout.ROAD, focusX = 3f, focusZ = -3f, yardZ = -6f, ticketX = 30f, ticketZ = -6f, ticketYaw = 90f)
        val out = route(4.5f, 16f, -6f, L, -6f, L, -90f)
        val road = route(4f, L, 22f, L, -90f)
        val walk = route(1f, 5.6f, 3f, 5.6f, -20f)
        val ped = { d: Drive -> Actor("ped", "Пішохід", Kind.PEDESTRIAN, Colors.PED, d) }
        val right = Play(
            listOf(
                me(Drive(out, 0f, 0f, 1.4f, 4.8f, 5.6f, 4.8f, 10f, 80f), Blink.RIGHT),
                car(Drive(road, 0f, 0f, 5.4f, 104f)),
                ped(Drive(walk, 0f, 0f, 7f, 23f)),
            ),
            10f,
        )
        val (dm, dc, cr) = collide(out, road, 2.8f, aBack = 2.4f, bBack = 1f)
        return Situation(
            id = "yard",
            topic = Topic.MANOEUVRES,
            title = "Виїзд із двору",
            question = "Ви виїжджаєте з двору на дорогу. Кому треба дати дорогу?",
            answers = listOf("Тільки легковому", "Тільки пішоходу", "І пішоходу, і легковому"),
            correct = 2,
            explanation = "Виїжджаючи з двору, стоянки, АЗС чи іншої **прилеглої території**, ви даєте дорогу **пішоходам** " +
                "на тротуарі і **всім машинам** на дорозі. Спершу пропускаєте пішохода перед тротуаром, потім легковий, і тільки тоді виїжджаєте.",
            point = "10.2", section = 10,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Ви на прилеглій території, тож поступаєтесь усім."),
                Cue(1.6f, "Спершу пішохід на тротуарі, потім легковий на дорозі."),
                Cue(5.8f, "Тепер вільно. Виїжджаєте праворуч."),
            )),
            crash = Version(Play(listOf(me(dm, Blink.RIGHT), car(dc), ped(Drive(walk, 0f, 0f, 3f, 0f, 9f, 23f))), 4.4f, cr), listOf(
                Cue(0f, "Якщо виїхати з двору, не зупинившись,"),
                Cue(2.6f, "легковий на дорозі не встигне загальмувати."),
            )),
        )
    }

    private fun laneChange(): Situation {
        val stage = Stage(Layout.ROAD, focusX = 5f, focusZ = -4f, wide = true, ticketX = 2f, ticketZ = 22f)
        val carR = route(5f, 10f, 4f, 10f, -6f, 6f, -14f, 6f, -120f)
        val meLate = route(5f, L, 8f, L, -26f, 6f, -34f, 6f, -120f)
        val right = Play(
            listOf(
                me(Drive(meLate, 0f, 0f, 9f, 78f), Blink.RIGHT),
                car(Drive(carR, 0f, 0f, 9f, 100f), Blink.LEFT),
            ),
            9f,
        )
        val meEarly = route(5f, L, 8f, L, 0f, 6f, -8f, 6f, -120f)
        val (dm, dc, cr) = collide(meEarly, carR, 3f, aBack = 1.6f, bBack = 0.2f)
        return Situation(
            id = "lane-change",
            topic = Topic.MANOEUVRES,
            title = "Одночасне перестроювання",
            question = "Ви і легковий одночасно перестроюєтесь у середню смугу. Хто має дати дорогу?",
            answers = listOf("Легковий, бо він праворуч від смуги", "Ви, бо ви ліворуч", "Той, хто позаду"),
            correct = 1,
            explanation = "Коли машини, що їдуть в одному напрямку, перестроюються **одночасно**, дорогу дає та, що **ліворуч**. " +
                "Ви ліворуч від легкового, тому пропускаєте його і перестроюєтесь слідом.",
            point = "10.3", section = 10,
            stage = stage,
            right = Version(right, listOf(
                Cue(0f, "Обидва вмикаєте поворот у середню смугу."),
                Cue(1.6f, "Ви ліворуч, тому поступаєтесь легковому."),
                Cue(5f, "Він перестроївся. Тепер ви, позаду нього."),
            )),
            crash = Version(Play(listOf(me(dm, Blink.RIGHT), car(dc, Blink.LEFT)), 4f, cr), listOf(
                Cue(0f, "Якщо обидва перестроюються, не поступившись,"),
                Cue(2.6f, "машини б'ються боками в середній смузі."),
            )),
        )
    }
}
