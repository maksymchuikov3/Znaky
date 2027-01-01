package com.znaky.core.art

/**
 * A crossroads seen from above with the traffic officer in the middle, as in the ПДР textbook.
 * The officer stands with the chest to the bottom of the picture (south) and the back to the top;
 * his right side is on the left of the picture (west), his left side on the right (east).
 *
 * [pose] is «sides» (arms out, lowered or right arm before the chest — the same signal), «forward»
 * (right arm towards the chest side) or «up». [focus] lists the approaches to show, as letters
 * S, N, E, W (S = facing the chest, N = behind the back, W = his right side, E = his left side);
 * the first one gets «your» car. With [answers] the allowed directions are drawn: green arrows,
 * a red bar where traffic must stop, green crossings where pedestrians may go.
 * «tram» draws tracks and trams instead of cars, «walkers» the crossings with pedestrians, «special»
 * puts beacons on the first car. Everything is laid out in a 100 × 100 box scaled to the canvas.
 */
object OfficerScheme {
    private const val GREEN = 0xFF2FA66F
    private const val RED = 0xFFE0566A
    private const val PAINT = 0xFFF6F6F1

    /** Moves of cars from one approach: S straight, R right, L left (with U-turn). */
    fun allowed(pose: String, side: Char): String = when (pose) {
        "sides" -> if (side == 'W' || side == 'E') "SR" else ""
        "forward" -> when (side) { 'E' -> "SRL"; 'S' -> "R"; else -> "" }
        else -> ""
    }

    /** Moves of a tram from one approach (ПДР 8.8): along the officer's arms only. */
    fun allowedTram(pose: String, side: Char): String = when (pose) {
        "sides" -> if (side == 'W' || side == 'E') "S" else ""
        "forward" -> when (side) { 'E' -> "L"; 'S' -> "R"; else -> "" }
        else -> ""
    }

    /** Arms of the road where pedestrians may cross. */
    fun pedestrians(pose: String): String = when (pose) {
        "sides" -> "NS"
        "forward" -> "N"
        else -> ""
    }

    fun draw(c: ArtCanvas, pose: String, focus: String = "SNEW", answers: Boolean = true, dark: Boolean = false, tram: Boolean = false, walkers: Boolean = false, special: Boolean = false) = c.layer {
        val k = minOf(c.width, c.height) / 100f
        translate((c.width - 100f * k) / 2, (c.height - 100f * k) / 2)
        scale(k)
        val grass = if (dark) 0xFF26332B else 0xFFD7EAD3
        val walk = if (dark) 0xFF4A4741 else 0xFFE6E0D4
        val road = if (dark) 0xFF3A414B else 0xFF5A6370
        rect(0f, 0f, 100f, 100f, fill(grass))
        rect(26f, 0f, 74f, 100f, fill(walk)); rect(0f, 26f, 100f, 74f, fill(walk))
        rect(30f, 0f, 70f, 100f, fill(road)); rect(0f, 30f, 100f, 70f, fill(road))
        // Centre lines and stop lines on each arm.
        for (r in 0 until 4) layer {
            rotate(r * 90f, 50f, 50f)
            rect(49.4f, 76f, 50.6f, 100f, fill(PAINT, 0.8f))
            rect(50f, 74.5f, 70f, 76f, fill(PAINT, 0.9f))
        }
        if (tram) rails(this, pose)
        val crossings = pedestrians(pose)
        for ((side, rot) in listOf('S' to 0f, 'W' to 90f, 'N' to 180f, 'E' to 270f)) layer {
            rotate(rot, 50f, 50f)
            val open = side in crossings
            val ok = answers && open && !walkers
            var x = 31.5f
            while (x < 69f) { rect(x, 77.5f, x + 3f, 84f, fill(if (ok) GREEN else PAINT, if (ok) 0.95f else 0.55f)); x += 5f }
            if (walkers) crossing(this, open)
        }
        // Approaches: arrows of the allowed moves, a red bar where traffic waits.
        focus.forEachIndexed { i, side ->
            val rot = when (side) { 'W' -> 90f; 'N' -> 180f; 'E' -> 270f; else -> 0f }
            layer {
                rotate(rot, 50f, 50f)
                if (answers) {
                    val moves = if (tram) allowedTram(pose, side) else allowed(pose, side)
                    if (moves.isEmpty()) {
                        rect(52f, 71.5f, 68f, 74.5f, fill(RED), radius = 1.5f)
                    } else {
                        if ('S' in moves) arrow(60f, 72f, 60f, 18f, 2.6f, 6f, 6f, GREEN)
                        if ('R' in moves) {
                            path(ArtPath().moveTo(60f, 72f).quadTo(60f, 60f, 76f, 60f).lineTo(86f, 60f), stroke(GREEN, 2.6f, cap = Cap.BUTT))
                            arrowHead(90f, 60f, 0f, 6f, 6f, GREEN)
                        }
                        if ('L' in moves) {
                            // Round the officer, not through him.
                            path(ArtPath().moveTo(60f, 72f).lineTo(60f, 52f).quadTo(60f, 40f, 48f, 40f).lineTo(14f, 40f), stroke(GREEN, 2.6f, cap = Cap.BUTT))
                            arrowHead(10f, 40f, 180f, 6f, 6f, GREEN)
                            if (!tram) {
                                path(ArtPath().moveTo(60f, 72f).lineTo(60f, 69f).quadTo(60f, 62f, 50f, 62f).quadTo(40f, 62f, 40f, 69f).lineTo(40f, 70f), stroke(GREEN, 2.2f, cap = Cap.BUTT))
                                arrowHead(40f, 74f, 90f, 5f, 5f, GREEN)
                            }
                        }
                    }
                }
                when {
                    tram -> tram(this, 60f, 88f, if (i == 0) 0xFF7A63C9 else 0xFF9AA3AE)
                    special && i == 0 -> {
                        car(this, 60f, 88f, 0xFFF4F6F8)
                        rect(56.6f, 87.2f, 60f, 89.2f, fill(0xFF2F6BE0), radius = 0.8f)
                        rect(60f, 87.2f, 63.4f, 89.2f, fill(0xFFD42A20), radius = 0.8f)
                        circle(57f, 88.2f, 4.5f, fill(0xFF2F6BE0, 0.25f)); circle(63f, 88.2f, 4.5f, fill(0xFFD42A20, 0.25f))
                    }
                    else -> car(this, 60f, 88f, if (i == 0) 0xFF3F6FD1 else 0xFF9AA3AE)
                }
            }
        }
        officer(this, pose)
    }

    /** Tram tracks of both roads, with the curve the signal opens. */
    private fun rails(c: ArtCanvas, pose: String) = with(c) {
        val steel = 0xFFB9C0C9
        fun pair(x: Float) {
            rect(x - 2.4f, 0f, x - 1.6f, 100f, fill(steel)); rect(x + 1.6f, 0f, x + 2.4f, 100f, fill(steel))
        }
        for (rot in listOf(0f, 90f)) layer { rotate(rot, 50f, 50f); pair(40f); pair(60f) }
        if (pose == "forward") {
            // From his left side round to the chest side, and from the chest side to his left.
            for (d in listOf(-2f, 2f)) {
                path(ArtPath().moveTo(74f, 40f + d).lineTo(52f, 40f + d).quadTo(40f + d, 40f + d, 40f + d, 52f).lineTo(40f + d, 74f), stroke(steel, 0.8f, Cap.BUTT))
                path(ArtPath().moveTo(60f + d, 74f).quadTo(60f + d, 60f + d, 76f, 60f + d), stroke(steel, 0.8f, Cap.BUTT))
            }
        }
    }

    private fun tram(c: ArtCanvas, x: Float, y: Float, body: Long) = with(c) {
        rect(x - 4.2f, y - 11f, x + 4.2f, y + 13f, fill(body), radius = 1.6f)
        rect(x - 3.2f, y - 9.8f, x + 3.2f, y - 7.4f, fill(0xFF1F2E4A), radius = 0.8f)
        rect(x - 2.6f, y - 5f, x + 2.6f, y + 9f, fill(0xFFFFFFFF, 0.28f), radius = 0.8f)
        path(ArtPath.svg("M${x - 2.4f} ${y + 1f} L$x ${y - 2.4f} L${x + 2.4f} ${y + 1f} L$x ${y + 4.4f} Z"), stroke(0xFF1F2E4A, 0.8f))
    }

    /** People at both ends of the south crossing: a green two-way arrow, or a red bar in front of each. */
    private fun crossing(c: ArtCanvas, open: Boolean) = with(c) {
        for (x in listOf(25.5f, 74.5f)) {
            oval(x - 1.9f, 77.6f, x + 1.9f, 83.8f, fill(if (x < 50f) 0xFF3F6FD1 else 0xFFD99A12))
            circle(x, 80.7f, 1.7f, fill(0xFF4A3527))
        }
        if (open) {
            line(36f, 80.7f, 64f, 80.7f, stroke(GREEN, 2.8f, Cap.BUTT))
            arrowHead(69f, 80.7f, 0f, 6.4f, 6.4f, GREEN)
            arrowHead(31f, 80.7f, 180f, 6.4f, 6.4f, GREEN)
        } else {
            rect(28.6f, 76.8f, 31f, 84.6f, fill(RED), radius = 1.2f)
            rect(69f, 76.8f, 71.4f, 84.6f, fill(RED), radius = 1.2f)
        }
    }

    /**
     * What a driver sees from the road: the officer in [figure] pose from [view], and on the plate below
     * the moves [allowed] for that [side] under signal [pose], or a red bar.
     */
    fun seen(c: ArtCanvas, pose: String, side: Char, figure: String, view: Officer.View, dark: Boolean = false, t: Float = 0f) = c.layer {
        val k = minOf(c.width, c.height) / 100f
        translate((c.width - 100f * k) / 2, (c.height - 100f * k) / 2)
        scale(k)
        val road = if (dark) 0xFF3A414B else 0xFFC9D0DA
        path(ArtPath.svg("M30 46 L70 46 L96 80 L4 80 Z"), fill(road))
        layer { translate(17f, 1f); Officer.pose(Box(this, 66f, 76f), figure, t, view) }
        rect(20f, 80f, 80f, 97f, fill(0xFF243246), radius = 6f)
        val moves = allowed(pose, side)
        if (moves.isEmpty()) {
            rect(36f, 86.5f, 64f, 90.5f, fill(RED), radius = 2f)
        } else {
            val icons = listOf('L', 'S', 'R').filter { it in moves }.let { if ('L' in moves) listOf('U') + it else it }
            icons.forEachIndexed { i, m ->
                layer {
                    translate(50f + (i - (icons.size - 1) / 2f) * 14f - 5f, 83.5f)
                    when (m) {
                        'S' -> arrow(5f, 10f, 5f, 0f, 1.8f, 4.4f, 5f, GREEN_LIGHT)
                        'R' -> turn(this)
                        'L' -> { translate(10f, 0f); scale(-1f, 1f); turn(this) }
                        'U' -> {
                            path(ArtPath().moveTo(8f, 10f).lineTo(8f, 4f).quadTo(8f, 0.8f, 5f, 0.8f).quadTo(2f, 0.8f, 2f, 4f).lineTo(2f, 6.4f), stroke(GREEN_LIGHT, 1.8f, Cap.BUTT))
                            arrowHead(2f, 10f, 90f, 4.4f, 5f, GREEN_LIGHT)
                        }
                    }
                }
            }
        }
    }

    private const val GREEN_LIGHT = 0xFF5FD69C

    private fun turn(c: ArtCanvas) = with(c) {
        path(ArtPath().moveTo(2.5f, 10f).lineTo(2.5f, 7f).quadTo(2.5f, 3f, 6.5f, 3f).lineTo(7f, 3f), stroke(GREEN_LIGHT, 1.8f, Cap.BUTT))
        arrowHead(10.5f, 3f, 0f, 4.4f, 5f, GREEN_LIGHT)
    }

    /** A part of a canvas with its own size, for art that fits itself to the canvas. */
    private class Box(c: ArtCanvas, override val width: Float, override val height: Float) : ArtCanvas by c

    /** A vehicle stopped on demand of the police at the right edge, hazard lights on ([t] 0..1 blinks them). */
    fun hazard(c: ArtCanvas, dark: Boolean = false, t: Float = 0f) = c.layer {
        val k = minOf(c.width, c.height) / 100f
        translate((c.width - 100f * k) / 2, (c.height - 100f * k) / 2)
        scale(k)
        rect(0f, 0f, 100f, 100f, fill(if (dark) 0xFF26332B else 0xFFD7EAD3))
        rect(4f, 0f, 62f, 100f, fill(if (dark) 0xFF3A414B else 0xFF5A6370))
        rect(62f, 0f, 65f, 100f, fill(if (dark) 0xFF4A4741 else 0xFFE6E0D4))
        for (i in 0..5) rect(32.3f, 4f + i * 17f, 33.7f, 13f + i * 17f, fill(PAINT, 0.8f))
        layer {
            translate(49f, 52f); scale(1.9f)
            car(this, 0f, 0f, 0xFF3F6FD1)
            val on = t < 0.5f
            for (x in listOf(-3.6f, 3.6f)) for (y in listOf(-7f, 7f)) {
                if (on) circle(x, y, 3.2f, fill(0xFFFFB020, 0.35f))
                circle(x, y, 1.1f, fill(if (on) 0xFFFFB020 else 0xFFB87A10))
            }
        }
        layer { translate(64f, 24f); Officer.pose(Box(this, 34f, 58f), "stop", t) }
    }

    /** The officer above the traffic light and the priority sign: whose orders come first (ПДР 8.3). */
    fun priority(c: ArtCanvas, t: Float = 0f) = c.layer {
        val k = minOf(c.width, c.height) / 100f
        translate((c.width - 100f * k) / 2, (c.height - 100f * k) / 2)
        scale(k)
        layer { translate(20f, 2f); Officer.pose(Box(this, 60f, 92f), "sides", t) }
        rect(7f, 52f, 19f, 82f, fill(0xFF14171C), radius = 3f)
        circle(13f, 58f, 3.6f, fill(0xFFE0463C)); circle(13f, 67f, 3.6f, fill(0xFF5B4A1C)); circle(13f, 76f, 3.6f, fill(0xFF1F4A33))
        rect(12f, 82f, 14f, 95f, fill(0xFF8A9099))
        layer { translate(77f, 54f); RoadSigns.draw(Box(this, 20f, 20f), "2.3") }
        rect(86f, 74f, 88f, 95f, fill(0xFF8A9099))
    }

    /** The duty person at a level crossing: both signals that forbid the movement (ПДР 20.5 «а»). */
    fun railway(c: ArtCanvas, dark: Boolean = false, t: Float = 0f) = c.layer {
        val k = minOf(c.width, c.height) / 100f
        translate((c.width - 100f * k) / 2, (c.height - 100f * k) / 2)
        scale(k)
        rect(0f, 70f, 100f, 90f, fill(if (dark) 0xFF4A4741 else 0xFFCFC6B6))
        for (i in 0..9) rect(2f + i * 10f, 71f, 6f + i * 10f, 89f, fill(0xFF7A5B41))
        rect(0f, 74f, 100f, 75.6f, fill(0xFF8A9099)); rect(0f, 84f, 100f, 85.6f, fill(0xFF8A9099))
        layer { translate(0f, 8f); Officer.pose(Box(this, 44f, 76f), "up", t) }
        layer { translate(42f, 8f); Officer.pose(Box(this, 50f, 76f), "sides", t, Officer.View.BACK) }
    }

    /** A car seen from above going up, centred on ([x], [y]). */
    private fun car(c: ArtCanvas, x: Float, y: Float, body: Long) = with(c) {
        rect(x - 4.4f, y - 8f, x + 4.4f, y + 8f, fill(body), radius = 2.4f)
        rect(x - 3.4f, y - 4.6f, x + 3.4f, y - 1f, fill(0xFF1F2E4A), radius = 1f)
        rect(x - 3.2f, y + 3f, x + 3.2f, y + 5.4f, fill(0xFF1F2E4A, 0.8f), radius = 1f)
    }

    /** The officer from above: shoulders across, chest (vest stripe) to the south, arms by the pose. */
    private fun officer(c: ArtCanvas, pose: String) = with(c) {
        val uniform = 0xFF243246
        val vest = 0xFFD4F03C
        circle(50f, 50f, 9f, fill(0xFFFFFFFF, 0.35f))
        // Right arm (west, picture left) and left arm (east).
        when (pose) {
            "sides" -> {
                line(43f, 50f, 34f, 50f, stroke(uniform, 3f)); circle(34f, 50f, 1.6f, fill(0xFFFFFFFF))
                line(57f, 50f, 66f, 50f, stroke(uniform, 3f)); circle(66f, 50f, 1.6f, fill(0xFFFFFFFF))
                line(34f, 50f, 28f, 50f, stroke(0xFFFFFFFF, 1.6f))
            }
            "forward" -> {
                line(44f, 51f, 44f, 61f, stroke(uniform, 3f)); circle(44f, 61f, 1.6f, fill(0xFFFFFFFF))
                line(44f, 61f, 44f, 67f, stroke(0xFFFFFFFF, 1.6f))
            }
            "up" -> { circle(44f, 50f, 2.8f, fill(uniform)); circle(44f, 50f, 1.4f, fill(0xFFFFFFFF)) }
        }
        oval(42f, 46f, 58f, 54.5f, fill(vest))
        rect(43f, 51.2f, 57f, 52.6f, fill(0xFFE4E8EE))
        circle(50f, 49.5f, 3.6f, fill(0xFFFFFFFF))
        circle(50f, 49.5f, 1.4f, fill(uniform))
        // The chest faces the bottom of the picture; the label sits on that side, clear of the arm.
        text("ГРУДИ", 57.5f, 59f, 3f, 0xFFFFFFFF)
    }
}
