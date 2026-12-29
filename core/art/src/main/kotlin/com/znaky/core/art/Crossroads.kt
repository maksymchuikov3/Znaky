package com.znaky.core.art

import com.znaky.core.art.Situations3D.Cue
import com.znaky.core.art.Situations3D.Situation
import com.znaky.core.art.Situations3D.Topic
import com.znaky.core.art.Situations3D.Version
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
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Crossroads situations made from data instead of being drawn one by one.
 *
 * A [Case] says how the crossroads is controlled (priority signs, traffic lights or a traffic
 * officer) and who comes from which arm and where they go. [solve] applies the Rules — who
 * may move at all (8.8, 8.7.3, 16.9), then between every two drivers whose paths cross:
 * main over secondary road (16.11), the tram (16.7, 16.12), the left turn (16.6, 16.13) and
 * the right hand rule (16.12, 16.14) — and gives the order in which they pass. From that
 * order the generator builds the question, the answers (the wrong ones come from typical
 * mistakes: ignoring a sign, the left-turn rule or the tram), the breakdown, the voice lines
 * and both animations.
 *
 * You always come from the south arm, so the «Білет» camera looks the same way as in tickets.
 */
object Crossroads {
    /** Arms clockwise from the north. Seen by a driver coming from arm A, [cw]`(1)` is on the left, `(3)` on the right. */
    enum class Arm {
        N, E, S, W;

        fun cw(k: Int): Arm = entries[(ordinal + k) % 4]
        val vertical: Boolean get() = this == N || this == S
    }

    enum class Move(val verb: String, val short: String) {
        STRAIGHT("їде прямо", "прямо"),
        LEFT("повертає ліворуч", "ліворуч"),
        RIGHT("повертає праворуч", "праворуч");

        fun target(from: Arm): Arm = when (this) { STRAIGHT -> from.cw(2); LEFT -> from.cw(1); RIGHT -> from.cw(3) }
    }

    /** Names in the cases the breakdown needs. */
    class Who(val kind: Kind, val color: Long, val label: String, val nom: String, val acc: String, val dat: String, val gen: String)

    /** The learner's car: named by its colour, as the official exam questions do. */
    private val ME = Who(Kind.CAR, Colors.ME, "Червоний", "червоний", "червоний", "червоному", "червоного")
    private val CAR = Who(Kind.CAR, Colors.CAR, "Легковий", "легковий", "легковий", "легковому", "легкового")
    private val BUS = Who(Kind.BUS, Colors.BUS, "Автобус", "автобус", "автобус", "автобусу", "автобуса")
    private val TRUCK = Who(Kind.TRUCK, Colors.TRUCK, "Вантажівка", "вантажівка", "вантажівку", "вантажівці", "вантажівки")
    private val TRAM = Who(Kind.TRAM, Colors.TRAM, "Трамвай", "трамвай", "трамвай", "трамваю", "трамвая")

    class Mover(val who: Who, val from: Arm, val move: Move) {
        val to: Arm get() = move.target(from)
        val tram: Boolean get() = who.kind == Kind.TRAM
    }

    sealed class Control {
        /** Priority signs; [main] = null for equal roads. [stop]: «Рух без зупинки заборонено» on your arm. [flashing]: the lights blink yellow. */
        class Signs(val main: Set<Arm>?, val stop: Boolean = false, val flashing: Boolean = false) : Control()

        /** Traffic lights: green for the arms in [green]; arms in [arrow] have a green arrow to the right lit with their red. */
        class Lights(val green: Set<Arm>, val arrow: Set<Arm> = emptySet()) : Control()

        /** A traffic officer in the middle with the chest towards [facing]. */
        class Officer(val facing: Arm, val pose: Kind) : Control()
    }

    class Case(val control: Control, val movers: List<Mover>, val tee: Boolean = false) {
        val me: Mover get() = movers[0]
    }

    enum class Rule { MAIN, TRAM, LEFT, RIGHT_HAND, ARROW }

    class Edge(val v: Int, val u: Int, val rule: Rule)

    class Solution(val allowed: BooleanArray, val edges: List<Edge>, val wave: IntArray) {
        /** Movers that pass, grouped by turn; those not allowed to move are left out. */
        val order: List<List<Int>> get() = (0..(wave.maxOrNull() ?: -1)).map { w -> wave.indices.filter { wave[it] == w } }.filter { it.isNotEmpty() }
    }

    // ---------------------------------------------------------------- geometry

    private const val L = Traffic3D.LANE

    private fun start(a: Arm) = when (a) { Arm.S -> floatArrayOf(L, 14f); Arm.N -> floatArrayOf(-L, -16f); Arm.E -> floatArrayOf(16f, -L); Arm.W -> floatArrayOf(-16f, L) }
    private fun end(a: Arm) = when (a) { Arm.N -> floatArrayOf(L, -70f); Arm.S -> floatArrayOf(-L, 70f); Arm.E -> floatArrayOf(70f, L); Arm.W -> floatArrayOf(-70f, -L) }

    private val routes = HashMap<String, Route>()

    fun route(m: Mover): Route = routes.getOrPut("${m.from}${m.move}${m.tram}") {
        if (m.tram) return@getOrPut if (m.from == Arm.W) Route.of(4f, -24f, 0f, 90f, 0f) else Route.of(4f, 24f, 0f, -90f, 0f)
        val s = start(m.from); val e = end(m.to)
        when (m.move) {
            Move.STRAIGHT -> Route.of(4f, s[0], s[1], e[0], e[1])
            else -> {
                val corner = if (m.from.vertical) floatArrayOf(s[0], e[1]) else floatArrayOf(e[0], s[1])
                Route.of(if (m.move == Move.LEFT) 4f else 3.5f, s[0], s[1], corner[0], corner[1], e[0], e[1])
            }
        }
    }

    /** Distance from the start of the route to the stop line. */
    private fun toLine(m: Mover) = when { m.tram -> 16.6f; m.from == Arm.S -> 6.6f; else -> 8.6f }

    private fun half(k: Kind) = when (k) { Kind.BUS -> 5.5f; Kind.TRUCK -> 4.5f; Kind.TRAM -> 7.5f; else -> 2.2f }

    /** Where the vehicle waits: its nose just before the stop line. */
    private fun waitAt(m: Mover) = (toLine(m) - half(m.who.kind) - 0.4f).coerceAtLeast(0f)

    private val conflicts = HashMap<String, Boolean>()

    /** Whether the paths of [a] and [b] cross or merge inside the crossroads. */
    fun conflict(a: Mover, b: Mover): Boolean {
        if (a.from == b.from) return false
        // Two drivers turning left towards each other pass without crossing.
        if (a.move == Move.LEFT && b.move == Move.LEFT && b.from == a.from.cw(2)) return false
        return conflicts.getOrPut("${a.from}${a.move}${a.tram}|${b.from}${b.move}${b.tram}") {
            val pa = route(a).samples(0f, 40f, 0.4f).filter { abs(it[0]) < 11f && abs(it[1]) < 11f }
            val pb = route(b).samples(0f, 40f, 0.4f).filter { abs(it[0]) < 11f && abs(it[1]) < 11f }
            pa.any { p -> pb.any { q -> hypot(p[0] - q[0], p[1] - q[1]) < 1.8f } }
        }
    }

    // ---------------------------------------------------------------- the Rules

    /** What the officer allows from [arm] (8.8). */
    fun officerAllows(o: Control.Officer, arm: Arm, move: Move, tram: Boolean = false): Boolean {
        val f = o.facing
        return when (o.pose) {
            Kind.OFFICER_SIDES -> (arm == f.cw(1) || arm == f.cw(3)) && (move == Move.STRAIGHT || (!tram && move == Move.RIGHT))
            Kind.OFFICER_FORWARD -> when (arm) {
                f.cw(3) -> !tram || move == Move.LEFT
                f -> !tram && move == Move.RIGHT
                else -> false
            }
            else -> false
        }
    }

    private fun allowed(c: Case, m: Mover): Boolean = when (val k = c.control) {
        is Control.Signs -> true
        is Control.Lights -> m.from in k.green || (m.from in k.arrow && m.move == Move.RIGHT)
        is Control.Officer -> officerAllows(k, m.from, m.move, m.tram)
    }

    /** Who of [a] and [b] gives way, as an edge, or null when the Rules say nothing (they don't meet). */
    private fun yieldOf(c: Case, i: Int, j: Int, ignore: Set<Rule>): Edge? {
        val a = c.movers[i]; val b = c.movers[j]
        val k = c.control
        if (k is Control.Signs && k.main != null && Rule.MAIN !in ignore) {
            val ma = a.from in k.main; val mb = b.from in k.main
            if (ma != mb) return if (ma) Edge(j, i, Rule.MAIN) else Edge(i, j, Rule.MAIN)
        }
        if (k is Control.Lights && Rule.ARROW !in ignore) {
            val aa = a.from !in k.green; val ba = b.from !in k.green
            if (aa != ba) return if (aa) Edge(i, j, Rule.ARROW) else Edge(j, i, Rule.ARROW)
        }
        if (a.tram != b.tram && Rule.TRAM !in ignore) return if (a.tram) Edge(j, i, Rule.TRAM) else Edge(i, j, Rule.TRAM)
        if (Rule.LEFT !in ignore) {
            if (a.move == Move.LEFT && b.from == a.from.cw(2) && b.move != Move.LEFT) return Edge(i, j, Rule.LEFT)
            if (b.move == Move.LEFT && a.from == b.from.cw(2) && a.move != Move.LEFT) return Edge(j, i, Rule.LEFT)
        }
        if (Rule.RIGHT_HAND !in ignore) {
            if (b.from == a.from.cw(3)) return Edge(i, j, Rule.RIGHT_HAND)
            if (a.from == b.from.cw(3)) return Edge(j, i, Rule.RIGHT_HAND)
        }
        return null
    }

    /** The order of passing, or null when drivers block each other in a circle. */
    fun solve(c: Case, ignore: Set<Rule> = emptySet()): Solution? {
        val n = c.movers.size
        val ok = BooleanArray(n) { allowed(c, c.movers[it]) }
        val edges = ArrayList<Edge>()
        for (i in 0 until n) for (j in i + 1 until n) {
            if (!ok[i] || !ok[j] || !conflict(c.movers[i], c.movers[j])) continue
            yieldOf(c, i, j, ignore)?.let { edges += it }
        }
        val wave = IntArray(n) { -1 }
        repeat(n + 1) {
            var changed = false
            for (i in 0 until n) {
                if (!ok[i]) continue
                val before = edges.filter { it.v == i }.map { wave[it.u] }
                if (before.any { it < 0 }) continue
                val w = (before.maxOrNull() ?: -1) + 1
                if (wave[i] != w) { wave[i] = w; changed = true }
            }
            if (!changed) return@repeat
        }
        for (i in 0 until n) if (ok[i] && wave[i] < 0) return null
        if (wave.any { it > n }) return null
        return Solution(ok, edges, wave)
    }

    // ---------------------------------------------------------------- words

    private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }

    private fun names(c: Case, idx: List<Int>): String {
        val parts = idx.map { c.movers[it].who.nom }
        return when (parts.size) { 1 -> parts[0]; else -> parts.dropLast(1).joinToString(", ") + " і " + parts.last() }
    }

    private fun datNames(c: Case, idx: List<Int>): String {
        val parts = idx.map { c.movers[it].who.dat }
        return when (parts.size) { 1 -> parts[0]; else -> parts.dropLast(1).joinToString(", ") + " і " + parts.last() }
    }

    fun orderText(c: Case, order: List<List<Int>>): String = cap(order.joinToString(", потім ") { names(c, it) })

    private fun armName(a: Arm) = when (a) { Arm.S -> "та, якою їде червоний,"; Arm.N -> "зустрічна"; Arm.W -> "ліва"; Arm.E -> "права" }

    private fun mainText(main: Set<Arm>): String {
        val l = Arm.entries.filter { it in main }.sortedBy { listOf(Arm.S, Arm.W, Arm.N, Arm.E).indexOf(it) }
        return "${armName(l[0])} і ${armName(l[1])}"
    }

    private fun reason(c: Case, e: Edge): String {
        val v = c.movers[e.v]; val u = c.movers[e.u]
        val pass = "пропускає"
        return when (e.rule) {
            Rule.MAIN -> "${cap(v.who.nom)} на другорядній, тож $pass ${u.who.acc} на головній."
            Rule.TRAM -> "${cap(v.who.nom)} $pass трамвай: він має перевагу незалежно від напрямку руху."
            Rule.LEFT -> "${cap(v.who.nom)} ${v.move.verb}, тож $pass ${u.who.acc}, бо ${u.who.nom} їде назустріч ${if (u.move == Move.STRAIGHT) "прямо" else "і повертає праворуч"}."
            Rule.RIGHT_HAND -> "${cap(u.who.nom)} праворуч від ${v.who.gen}, тож ${v.who.nom} $pass ${u.who.acc}."
            Rule.ARROW -> "${cap(v.who.nom)} їде на додаткову стрілку за червоного сигналу, тож $pass ${u.who.acc}: у того горить основний зелений."
        }
    }

    private fun officerSide(o: Control.Officer, arm: Arm): String = when (arm) {
        o.facing -> "грудьми"
        o.facing.cw(2) -> "спиною"
        o.facing.cw(3) -> "лівим боком"
        else -> "правим боком"
    }

    private fun poseText(pose: Kind) = when (pose) {
        Kind.OFFICER_SIDES -> "витягнув руки в сторони"
        Kind.OFFICER_FORWARD -> "витягнув праву руку вперед"
        else -> "підняв руку вгору"
    }

    private fun allowedMoves(o: Control.Officer, arm: Arm) = Move.entries.filter { officerAllows(o, arm, it) }

    private fun allowedText(moves: List<Move>) = when {
        moves.isEmpty() -> "Рух заборонено"
        moves.size == 3 -> "У будь-якому напрямку"
        moves == listOf(Move.STRAIGHT, Move.RIGHT) -> "Прямо і праворуч"
        moves == listOf(Move.RIGHT) -> "Тільки праворуч"
        else -> moves.joinToString(" і ") { it.short }
    }

    // ---------------------------------------------------------------- scene

    private val SIGN_AT = mapOf(
        Arm.S to floatArrayOf(5.4f, 8.6f, 0f), Arm.N to floatArrayOf(-5.4f, -8.6f, 180f),
        Arm.W to floatArrayOf(-8.6f, 5.4f, 90f), Arm.E to floatArrayOf(8.6f, -5.4f, 270f),
    )

    /** Sign posts stand further from the kerb and before the corner, so the large signs stay off the road. */
    private val POST_AT = mapOf(
        Arm.S to floatArrayOf(8f, 12f, 0f), Arm.N to floatArrayOf(-8f, -12f, 180f),
        Arm.W to floatArrayOf(-12f, 8f, 90f), Arm.E to floatArrayOf(12f, -8f, 270f),
    )

    /** A post with a plate is twice as tall on screen: it stands further out. */
    private fun postAt(a: Arm, plate: Boolean): FloatArray {
        val p = POST_AT.getValue(a)
        if (!plate) return p
        fun out(v: Float) = if (v < 0) -1f else 1f
        return if (a.vertical) floatArrayOf(p[0] + 2.6f * out(p[0]), p[1] + 4f * out(p[1]), p[2])
        else floatArrayOf(p[0] + 4f * out(p[0]), p[1] + 2.6f * out(p[1]), p[2])
    }

    /** The 7.8 plate for drivers coming from [from]: main road bold among all the arms. */
    private fun plate(from: Arm, main: Set<Arm>, arms: List<Arm>): String {
        fun rel(a: Arm) = "BLTR"[(a.ordinal - from.ordinal + 4) % 4]
        val m = main.map { rel(it) }.sortedBy { "BLTR".indexOf(it) }.joinToString("")
        return "main:$m/" + arms.map { rel(it) }.sortedBy { "BLTR".indexOf(it) }.joinToString("")
    }

    private val stages = HashMap<String, Stage>()

    private fun stage(c: Case): Stage {
        val arms = Arm.entries.filter { !(c.tee && it == Arm.N) }
        val tram = c.movers.any { it.tram }
        return when (val k = c.control) {
            is Control.Signs -> stages.getOrPut("s${k.main}${k.stop}${k.flashing}${c.tee}$tram") {
                val bend = k.main != null && k.main.toList().let { (a, b) -> a.cw(2) != b }
                val signs = if (k.main == null) emptyList() else arms.map { a ->
                    val p = postAt(a, bend)
                    val code = if (a in k.main) "2.3" else if (k.stop && a == Arm.S) "2.2" else "2.1"
                    SignPost(code, p[0], p[1], p[2], second = if (bend) plate(a, k.main, arms) else null)
                }
                // With flashing lights the posts stand on the far corner, the signs on the near one.
                val lights = if (k.flashing) arms.map { a -> TrafficLight(if (a.vertical) -SIGN_AT.getValue(a)[0] else SIGN_AT.getValue(a)[0], if (a.vertical) SIGN_AT.getValue(a)[1] else -SIGN_AT.getValue(a)[1], SIGN_AT.getValue(a)[2], Light.FLASH_YELLOW) } else emptyList()
                Stage(Layout.CROSS, signs = signs, lights = lights, tee = c.tee, tramEastWest = tram)
            }
            is Control.Lights -> stages.getOrPut("l${k.green}${k.arrow}$tram") {
                Stage(
                    Layout.CROSS, tramEastWest = tram,
                    lights = arms.map { a -> TrafficLight(lightX(a), lightZ(a), SIGN_AT.getValue(a)[2], if (a in k.green) Light.GREEN else Light.RED, arrowRight = a in k.arrow) },
                )
            }
            is Control.Officer -> stages.getOrPut("o$tram") { Stage(Layout.CROSS, tramEastWest = tram) }
        }
    }

    // Traffic lights stand where the signs would; with flashing lights the signs move a little aside.
    private fun lightX(a: Arm) = when (a) { Arm.S -> 6.4f; Arm.N -> -6.4f; Arm.W -> -8.6f; Arm.E -> 8.6f }
    private fun lightZ(a: Arm) = when (a) { Arm.S -> 8.6f; Arm.N -> -8.6f; Arm.W -> 6.4f; Arm.E -> -6.4f }

    private fun actor(m: Mover, d: Drive, id: String) =
        Actor(id, m.who.label, m.who.kind, m.who.color, d, when (m.move) { Move.LEFT -> Blink.LEFT; Move.RIGHT -> Blink.RIGHT; else -> Blink.NONE })

    private fun officerActor(o: Control.Officer): Actor {
        val d = when (o.facing) { Arm.N -> floatArrayOf(0f, -1f); Arm.S -> floatArrayOf(0f, 1f); Arm.E -> floatArrayOf(1f, 0f); Arm.W -> floatArrayOf(-1f, 0f) }
        return Actor("officer", "Регулювальник", o.pose, Colors.OFFICER, Drive(Route.of(0f, 0f, 0f, d[0], d[1]), 0f, 0f))
    }

    private const val GO = 5.4f
    private const val GAP = 3.2f
    private const val FIRST = 0.6f

    // ---------------------------------------------------------------- one situation

    /** Builds the situation for [c] with this [id], or null if it would not make a clear question. */
    fun build(id: String, c: Case): Situation? {
        val sol = solve(c) ?: return null
        val n = c.movers.size
        val meOk = sol.allowed[0]
        val myEdges = sol.edges.filter { it.v == 0 }
        val toMe = sol.edges.filter { it.u == 0 }
        // Something must depend on you, or there's no lesson.
        if (myEdges.isEmpty() && toMe.isEmpty() && meOk) return null
        val officer = c.control as? Control.Officer

        // Right version: each turn starts GAP seconds after the previous; same-turn drivers that meet go one after another.
        val order = sol.order
        val startAt = FloatArray(n) { -1f }
        order.forEachIndexed { w, group ->
            var extra = 0f
            group.forEachIndexed { k, i ->
                if (k > 0 && group.take(k).any { conflict(c.movers[it], c.movers[i]) }) extra += 1.2f
                startAt[i] = FIRST + w * GAP + extra
            }
        }
        val actors = ArrayList<Actor>()
        c.movers.forEachIndexed { i, m ->
            val r = route(m)
            val end = r.length - 1f
            val d = when {
                startAt[i] < 0f -> Drive(r, 0f, 0f, 1.6f, waitAt(m))
                startAt[i] <= FIRST + 0.01f -> Drive(r, 0f, 0f, GO + 0.6f, end)
                else -> Drive(r, 0f, 0f, 1.6f, waitAt(m), startAt[i], waitAt(m), startAt[i] + GO, end)
            }
            actors += actor(m, d, if (i == 0) "me" else "p$i")
        }
        officer?.let { actors += officerActor(it) }
        val duration = (startAt.maxOrNull() ?: 0f).coerceAtLeast(FIRST) + GO + 0.4f

        // Crash version: you break the rule, or someone breaks it against you.
        val crashPair: Pair<Int, Int> = when {
            myEdges.isNotEmpty() -> 0 to myEdges.minBy { sol.wave[it.u] }.u
            !meOk -> {
                val v = (1 until n).filter { sol.allowed[it] && conflict(c.me, c.movers[it]) }.minByOrNull { sol.wave[it] } ?: return null
                0 to v
            }
            toMe.isNotEmpty() -> toMe.minBy { sol.wave[it.v] }.v to 0
            else -> return null
        }
        val (ci, vi) = crashPair
        val culprit = c.movers[ci]; val victim = c.movers[vi]
        val cr = collide(route(culprit), route(victim), 2.6f, half(culprit.who.kind) + 0.2f, (half(victim.who.kind) - 1.6f).coerceAtLeast(0.6f))
        val crashActors = c.movers.mapIndexed { i, m ->
            val d = when (i) { ci -> cr.first; vi -> cr.second; else -> Drive(route(m), 0f, 0f, 1.6f, waitAt(m)) }
            actor(m, d, if (i == 0) "me" else "p$i")
        } + listOfNotNull(officer?.let { officerActor(it) })

        // Words.
        val others = c.movers.drop(1)
        val status = statusText(c)
        val q: String
        val answers: List<String>
        val correct: Int
        val hash = abs(id.hashCode())
        if (officer != null) {
            q = "Регулювальник стоїть до червоного ${officerSide(officer, Arm.S)} і ${poseText(officer.pose)}. У якому напрямку дозволено рух червоному?"
            val all = listOf("Рух заборонено", "Тільки праворуч", "Прямо і праворуч", "У будь-якому напрямку")
            val right = allowedText(allowedMoves(officer, Arm.S))
            answers = all; correct = all.indexOf(right)
            if (correct < 0) return null
        } else if (n == 2 || (myEdges.isNotEmpty() && hash % 2 == 1)) {
            if (n == 2) {
                val first = order.firstOrNull() ?: return null
                if (first.size != 1) return null
                q = "Хто проїде перехрестя першим?"
                answers = listOf(ME.label, others[0].who.label, "Той, хто під’їхав раніше")
                correct = if (first[0] == 0) 0 else 1
            } else {
                q = "Кому має дати дорогу червоний?"
                val right = myEdges.map { it.u }.sorted()
                fun text(set: List<Int>) = when (set.size) { 0 -> "Нікому"; 1 -> "Тільки ${c.movers[set[0]].who.dat}"; else -> cap(datNames(c, set)) }
                val pool = buildList {
                    add(right)
                    add(emptyList())
                    for (i in 1 until n) add(listOf(i))
                    add((1 until n).toList())
                    for (i in 1 until n) for (j in i + 1 until n) add(listOf(i, j))
                }.distinct()
                val wrong = pool.filter { it != right }.sortedBy { (it.hashCode() + hash) % 7 }.take(3)
                val opts = (wrong + listOf(right)).sortedBy { (it.hashCode() * 31 + hash) % 11 }
                answers = opts.map { text(it) }
                correct = opts.indexOf(right)
            }
        } else {
            q = if (c.control is Control.Lights && sol.allowed.any { !it }) "У якій черговості проїдуть ті, кому дозволено рух?" else "У якій черговості проїдуть перехрестя?"
            val right = orderText(c, order)
            val mistakes = listOf(setOf(Rule.MAIN), setOf(Rule.LEFT), setOf(Rule.TRAM), setOf(Rule.MAIN, Rule.LEFT), setOf(Rule.ARROW))
                .mapNotNull { solve(c, it)?.order?.let { o -> orderText(c, o) } }
            val myths = listOf(
                // «Straight goes first», «you go first», the right order backwards.
                orderText(c, order.flatten().sortedBy { if (c.movers[it].move == Move.STRAIGHT) 0 else 1 }.map { listOf(it) }),
                orderText(c, (listOf(0) + order.flatten().filter { it != 0 }).filter { sol.allowed[it] }.map { listOf(it) }),
                orderText(c, order.reversed()),
            )
            val wrong = (mistakes + myths).distinct().filter { it != right }.take(3)
            if (wrong.size < 2) return null
            val opts = (wrong + right).sortedBy { (it.hashCode() * 31 + hash) % 13 }
            answers = opts; correct = opts.indexOf(right)
        }

        val because = sol.edges.filter { e -> e.v == 0 || e.u == 0 || sol.edges.none { it.v == e.v && sol.wave[it.u] > sol.wave[e.u] } }
            .sortedBy { if (it.v == 0 || it.u == 0) 0 else 1 }
            .take(4)
            .joinToString(" ") { reason(c, it) }
        val waiting = (0 until n).filter { !sol.allowed[it] }
        val waitText = if (waiting.isEmpty()) "" else " ${cap(names(c, waiting))} ${if (waiting.size == 1) "чекає" else "чекають"}: ${if (officer != null) "регулювальник не дозволяє" else "горить червоний"}."
        val outcome = when {
            officer != null -> " Отже, для червоного: **${allowedText(allowedMoves(officer, Arm.S)).lowercase()}**."
            q.startsWith("Кому") -> " Тож червоний дає дорогу: **${if (myEdges.isEmpty()) "нікому" else datNames(c, myEdges.map { it.u })}**."
            else -> " Черговість: **${orderText(c, order).replaceFirstChar { it.lowercase() }}**."
        }
        val explanation = "$status $because$waitText$outcome".replace("  ", " ").trim()

        val cues = ArrayList<Cue>()
        cues += Cue(0f, statusVoice(c))
        order.forEachIndexed { w, group ->
            val t = FIRST + w * GAP
            val who = names(c, group)
            cues += Cue(
                t, // said as they start
                when {
                    group == listOf(0) && w > 0 -> "Тепер черга червоного."
                    w == 0 -> if (group.size > 1) "Першими рушають $who." else "Першим рушає $who."
                    else -> "Далі ${who}."
                },
            )
        }
        if (!meOk) cues += Cue(FIRST + GAP, "Червоному рух заборонено, він стоїть.")
        val crashCues = listOf(
            Cue(0f, if (ci == 0) (if (!meOk) "Якщо поїхати, коли рух заборонено," else "Якщо не пропустити ${victim.who.acc},") else "Якщо ${culprit.who.nom} не пропустить червоний,"),
            Cue(2f, "буде зіткнення посеред перехрестя."),
        )

        val point = pointOf(c, sol)
        return Situation(
            id = id,
            topic = topicOf(c),
            title = titleOf(c),
            question = q,
            answers = answers,
            correct = correct,
            explanation = explanation,
            point = point,
            section = point.substringBefore('.').toInt(),
            stage = stage(c),
            right = Version(Play(actors, duration), cues.sortedBy { it.t }),
            crash = Version(Play(crashActors, 4.4f, Crash(2.6f, cr.third.x, cr.third.z)), crashCues),
        )
    }


    private fun statusText(c: Case): String = when (val k = c.control) {
        is Control.Signs -> {
            val pre = if (k.flashing) "Світлофор блимає жовтим: перехрестя **нерегульоване**, діють знаки. " else ""
            pre + when {
                k.main == null && c.tee -> "Знаків пріоритету немає: Т-подібне перехрестя **рівнозначне**, хоч одна з доріг і закінчується."
                k.main == null -> "Знаків пріоритету немає: перехрестя **рівнозначне**."
                k.main.toList().let { (a, b) -> a.cw(2) == b } ->
                    "Головна дорога: ${mainText(k.main)}. Червоний на **${if (Arm.S in k.main) "головній" else "другорядній"}**${if (k.stop) ", а знак 2.2 вимагає зупинитися перед стоп-лінією" else ""}."
                else ->
                    "Головна дорога **змінює напрямок** (табличка 7.8): це ${mainText(k.main)}. Червоний на **${if (Arm.S in k.main) "головній" else "другорядній"}**. " +
                        "Ті, хто на головній, роз’їжджаються між собою як на рівнозначному перехресті, і ті, хто на другорядних, так само."
            }
        }
        is Control.Lights -> {
            val mine = Arm.S in k.green
            (if (mine) "Червоному і зустрічним горить **зелений**." else "Червоному горить **червоний** сигнал, зелений у тих, хто ліворуч і праворуч.") +
                (if (Arm.S in k.arrow) " Але ввімкнена **додаткова стрілка** праворуч." else "")
        }
        is Control.Officer -> "Регулювальник стоїть до червоного **${officerSide(k, Arm.S)}** і ${poseText(k.pose)}. " + when (k.pose) {
            Kind.OFFICER_SIDES -> "З лівого і правого боку від нього дозволено рух **прямо і праворуч**, з боку грудей і спини рух **заборонено**."
            Kind.OFFICER_FORWARD -> "З лівого боку від нього дозволено рух **у будь-якому напрямку**, з боку грудей **тільки праворуч**, з правого боку і спини рух **заборонено**."
            else -> "Це забороняє рух **усім**, як жовтий сигнал."
        }
    }

    /** A short version of the status for the voice. */
    private fun statusVoice(c: Case): String = when (val k = c.control) {
        is Control.Signs -> when {
            k.main == null -> if (c.tee) "Знаків пріоритету немає: Т-подібне перехрестя рівнозначне." else "Знаків пріоритету немає: перехрестя рівнозначне."
            k.main.toList().let { (a, b) -> a.cw(2) != b } -> "Головна дорога змінює напрямок. Червоний на ${if (Arm.S in k.main) "головній" else "другорядній"}."
            else -> (if (k.flashing) "Світлофор блимає жовтим: перехрестя нерегульоване, діють знаки. " else "") + "Червоний на ${if (Arm.S in k.main) "головній" else "другорядній"}."
        }
        is Control.Lights -> if (Arm.S in k.arrow) "Червоному горить червоний сигнал, але ввімкнена додаткова стрілка праворуч." else if (Arm.S in k.green) "Червоному і зустрічним горить зелений." else "Червоному горить червоний сигнал."
        is Control.Officer -> "Регулювальник стоїть до червоного ${officerSide(k, Arm.S)} і ${poseText(k.pose)}."
    }

    private fun pointOf(c: Case, s: Solution): String {
        val rules = s.edges.map { it.rule }.toSet()
        return when (val k = c.control) {
            is Control.Officer -> "8.8"
            is Control.Lights -> when { Rule.ARROW in rules -> "16.9"; Rule.TRAM in rules -> "16.7"; else -> "16.6" }
            is Control.Signs -> when {
                k.flashing -> "8.3"
                k.main != null && k.main.toList().let { (a, b) -> a.cw(2) != b } -> "16.14"
                k.main != null && Rule.MAIN in rules -> "16.11"
                Rule.TRAM in rules -> "16.12"
                Rule.LEFT in rules && s.edges.any { it.rule == Rule.LEFT && (it.v == 0 || it.u == 0) } -> "16.13"
                else -> "16.12"
            }
        }
    }

    private fun topicOf(c: Case): Topic = when (val k = c.control) {
        is Control.Officer -> Topic.OFFICER
        is Control.Lights -> Topic.LIGHTS
        is Control.Signs -> when {
            c.movers.any { it.tram } -> Topic.TRAM
            k.main == null -> Topic.EQUAL
            k.main.toList().let { (a, b) -> a.cw(2) != b } -> Topic.MAIN_BENDS
            else -> Topic.PRIORITY
        }
    }

    private fun titleOf(c: Case): String {
        val me = when (c.me.move) { Move.STRAIGHT -> "червоний прямо"; Move.LEFT -> "червоний ліворуч"; Move.RIGHT -> "червоний праворуч" }
        val head = when (val k = c.control) {
            is Control.Officer -> if (k.pose == Kind.OFFICER_UP) "Регулювальник, рука вгору" else "Регулювальник ${officerSide(k, Arm.S)}"
            is Control.Lights -> if (Arm.S in k.arrow) "Додаткова стрілка" else if (Arm.S in k.green) "Зелений" else "Червоний"
            is Control.Signs -> when {
                k.flashing -> "Жовтий миготливий"
                k.main == null && c.tee -> "Т-подібне"
                k.main == null -> "Рівнозначне"
                k.main.toList().let { (a, b) -> a.cw(2) != b } -> if (Arm.S in k.main) "Головна повертає, червоний на ній" else "Головна повертає, червоний на другорядній"
                Arm.S in k.main -> "Червоний на головній"
                k.stop -> "Знак «Стоп»"
                else -> "Червоний на другорядній"
            }
        }
        val rest = c.movers.drop(1).joinToString(", ") { it.who.nom }
        return "$head · $me · $rest"
    }

    // ---------------------------------------------------------------- crash helper

    private class Hit(val x: Float, val z: Float)

    private fun collide(a: Route, b: Route, t: Float, aBack: Float, bBack: Float): Triple<Drive, Drive, Hit> {
        val pa = FloatArray(4); val pb = FloatArray(4)
        var best = floatArrayOf(a.length, b.length, 0f, 0f)
        var bestD = Float.MAX_VALUE
        var sa = 0f
        while (sa < 40f) {
            a.at(sa, pa)
            var sb = 0f
            while (sb < 40f) {
                b.at(sb, pb)
                val d = hypot(pa[0] - pb[0], pa[1] - pb[1])
                if (d < bestD - 0.01f) { bestD = d; best = floatArrayOf(sa, sb, (pa[0] + pb[0]) / 2, (pa[1] + pb[1]) / 2) }
                sb += 0.25f
            }
            if (bestD < 0.3f) break
            sa += 0.25f
        }
        val s1 = (best[0] - aBack).coerceAtLeast(0.5f); val s2 = (best[1] - bBack).coerceAtLeast(0.5f)
        return Triple(Drive(a, 0f, 0f, t, s1, t + 0.4f, s1 + 0.5f), Drive(b, 0f, 0f, t, s2, t + 0.4f, s2 + 0.6f), Hit(best[2], best[3]))
    }

    // ---------------------------------------------------------------- the whole set

    private val KINDS = listOf(CAR, BUS, TRUCK)

    private fun code(m: Move) = when (m) { Move.STRAIGHT -> "S"; Move.LEFT -> "L"; Move.RIGHT -> "R" }

    /** Every combination of you and one to three others with [arms] to come from; tram lines along E–W when [tram]. */
    private fun combos(arms: List<Arm>, tee: Boolean, tram: Boolean): List<Pair<String, List<Mover>>> {
        val out = ArrayList<Pair<String, List<Mover>>>()
        val ok = { a: Arm, m: Move -> !(tee && m.target(a) == Arm.N) }
        val subsets = (1 until (1 shl arms.size)).map { mask -> arms.filterIndexed { i, _ -> mask and (1 shl i) != 0 } }
        for (meMove in Move.entries) {
            if (!ok(Arm.S, meMove)) continue
            for (set in subsets) {
                // Moves for every arm in the set.
                var lists = listOf(emptyList<Pair<Arm, Move>>())
                for (a in set) {
                    val moves = if (tram && a == set.firstOrNull { it == Arm.W || it == Arm.E }) listOf(Move.STRAIGHT) else Move.entries.filter { ok(a, it) }
                    lists = lists.flatMap { l -> moves.map { l + (a to it) } }
                }
                for (l in lists) {
                    val tramArm = if (tram) l.firstOrNull { it.first == Arm.W || it.first == Arm.E }?.first else null
                    if (tram && tramArm == null) continue
                    val seed = l.sumOf { it.first.ordinal * 3 + it.second.ordinal } + meMove.ordinal
                    var k = 0
                    val movers = listOf(Mover(ME, Arm.S, meMove)) + l.map { (a, m) ->
                        if (a == tramArm) Mover(TRAM, a, m) else Mover(KINDS[(seed + k++) % 3], a, m)
                    }
                    val key = code(meMove) + "-" + l.joinToString("") { (a, m) -> a.name + code(m) + if (a == tramArm) "t" else "" }
                    out += key to movers
                }
            }
        }
        return out
    }

    /** Keeps about [count] items spread evenly over [list]. */
    private fun <T> spread(list: List<T>, count: Int): List<T> {
        if (list.size <= count) return list
        return List(count) { i -> list[(i.toLong() * list.size / count).toInt()] }
    }

    private fun take(cases: List<Pair<String, Case>>, count: Int): List<Situation> {
        val built = cases.mapNotNull { (id, c) -> build(id, c) }
        // Prefer richer scenes: more drivers and more than one rule at work.
        val (rich, simple) = built.partition { it.right.play.actors.size >= 3 }
        return spread(rich, count * 3 / 4) + spread(simple, count - minOf(rich.size, count * 3 / 4))
    }

    val generated: List<Situation> by lazy {
        val list = ArrayList<Situation>()
        val four = listOf(Arm.E, Arm.N, Arm.W)
        val tee = listOf(Arm.E, Arm.W)

        // Equal crossroads and T-junctions.
        list += take(combos(four, false, false).map { (k, m) -> "x-eq-$k" to Case(Control.Signs(null), m) }, 46)
        list += take(combos(tee, true, false).map { (k, m) -> "x-teq-$k" to Case(Control.Signs(null), m, tee = true) }, 14)

        // Main and secondary road, straight.
        list += take(combos(four, false, false).map { (k, m) -> "x-mns-$k" to Case(Control.Signs(setOf(Arm.N, Arm.S)), m) }, 22)
        list += take(combos(four, false, false).map { (k, m) -> "x-mew-$k" to Case(Control.Signs(setOf(Arm.E, Arm.W)), m) }, 22)
        list += take(combos(four, false, false).map { (k, m) -> "x-stop-$k" to Case(Control.Signs(setOf(Arm.E, Arm.W), stop = true), m) }, 6)
        list += take(combos(tee, true, false).map { (k, m) -> "x-tew-$k" to Case(Control.Signs(setOf(Arm.E, Arm.W)), m, tee = true) }, 8)

        // Main road changes direction.
        for (bend in listOf(setOf(Arm.S, Arm.W), setOf(Arm.S, Arm.E), setOf(Arm.N, Arm.W), setOf(Arm.N, Arm.E))) {
            val tag = bend.joinToString("") { it.name.lowercase() }
            list += take(combos(four, false, false).map { (k, m) -> "x-b$tag-$k" to Case(Control.Signs(bend), m) }, 11)
        }
        list += take(combos(tee, true, false).map { (k, m) -> "x-tbse-$k" to Case(Control.Signs(setOf(Arm.S, Arm.E)), m, tee = true) }, 5)

        // Trams at unregulated crossroads.
        list += take(combos(four, false, true).map { (k, m) -> "x-tr-$k" to Case(Control.Signs(null), m) }, 12)
        list += take(combos(four, false, true).map { (k, m) -> "x-trm-$k" to Case(Control.Signs(setOf(Arm.N, Arm.S)), m) }, 6)

        // Flashing yellow: the signs decide.
        list += take(combos(four, false, false).map { (k, m) -> "x-fy-$k" to Case(Control.Signs(setOf(Arm.E, Arm.W), flashing = true), m) }, 8)

        // Traffic lights.
        list += take(combos(four, false, false).map { (k, m) -> "x-lg-$k" to Case(Control.Lights(setOf(Arm.N, Arm.S)), m) }, 18)
        list += take(combos(four, false, false).filter { it.second[0].move == Move.RIGHT }.map { (k, m) -> "x-la-$k" to Case(Control.Lights(setOf(Arm.E, Arm.W), arrow = setOf(Arm.S)), m) }, 12)

        // The traffic officer.
        for (pose in listOf(Kind.OFFICER_SIDES, Kind.OFFICER_FORWARD, Kind.OFFICER_UP)) {
            val facings = if (pose == Kind.OFFICER_UP) listOf(Arm.E) else Arm.entries
            for (f in facings) {
                val tag = pose.name.removePrefix("OFFICER_").lowercase().take(2) + f.name.lowercase()
                val per = if (pose == Kind.OFFICER_UP) 6 else 5
                list += take(combos(four, false, false).map { (k, m) -> "x-o$tag-$k" to Case(Control.Officer(f, pose), m) }, per)
            }
        }
        list.distinctBy { it.id }
    }
}
