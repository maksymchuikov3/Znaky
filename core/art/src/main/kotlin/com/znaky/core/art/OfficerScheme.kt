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
 * Everything is laid out in a 100 × 100 box scaled to the canvas.
 */
object OfficerScheme {
    private const val GREEN = 0xFF2FA66F
    private const val RED = 0xFFE0566A
    private const val PAINT = 0xFFF6F6F1

    /** Moves from one approach: S straight, R right, L left (with U-turn). Tram moves are not drawn. */
    fun allowed(pose: String, side: Char): String = when (pose) {
        "sides" -> if (side == 'W' || side == 'E') "SR" else ""
        "forward" -> when (side) { 'E' -> "SRL"; 'S' -> "R"; else -> "" }
        else -> ""
    }

    /** Arms of the road where pedestrians may cross. */
    fun pedestrians(pose: String): String = when (pose) {
        "sides" -> "NS"
        "forward" -> "N"
        else -> ""
    }

    fun draw(c: ArtCanvas, pose: String, focus: String = "SNEW", answers: Boolean = true, dark: Boolean = false) = c.layer {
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
        val crossings = pedestrians(pose)
        for ((side, rot) in listOf('S' to 0f, 'W' to 90f, 'N' to 180f, 'E' to 270f)) layer {
            rotate(rot, 50f, 50f)
            val ok = answers && side in crossings
            var x = 31.5f
            while (x < 69f) { rect(x, 77.5f, x + 3f, 84f, fill(if (ok) GREEN else PAINT, if (ok) 0.95f else 0.55f)); x += 5f }
        }
        // Approaches: arrows of the allowed moves, a red bar where traffic waits.
        focus.forEachIndexed { i, side ->
            val rot = when (side) { 'W' -> 90f; 'N' -> 180f; 'E' -> 270f; else -> 0f }
            layer {
                rotate(rot, 50f, 50f)
                if (answers) {
                    val moves = allowed(pose, side)
                    if (moves.isEmpty()) {
                        rect(52f, 71.5f, 68f, 74.5f, fill(RED), radius = 1.5f)
                    } else {
                        if ('S' in moves) arrow(60f, 72f, 60f, 18f, 2.6f, 6f, 6f, GREEN)
                        if ('R' in moves) {
                            path(ArtPath().moveTo(60f, 72f).quadTo(60f, 60f, 76f, 60f).lineTo(86f, 60f), stroke(GREEN, 2.6f, cap = Cap.BUTT))
                            arrowHead(90f, 60f, 0f, 6f, 6f, GREEN)
                        }
                        if ('L' in moves) {
                            path(ArtPath().moveTo(60f, 72f).quadTo(60f, 40f, 30f, 40f).lineTo(14f, 40f), stroke(GREEN, 2.6f, cap = Cap.BUTT))
                            arrowHead(10f, 40f, 180f, 6f, 6f, GREEN)
                        }
                    }
                }
                car(this, 60f, 88f, if (i == 0) 0xFF3F6FD1 else 0xFF9AA3AE)
            }
        }
        officer(this, pose)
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
