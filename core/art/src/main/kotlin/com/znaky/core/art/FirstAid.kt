package com.znaky.core.art

/**
 * Pictures for «Медицина» (домедична допомога): calm, flat, textbook-like scenes with simple
 * figures, no blood or gore. Every picture is laid out in a 100 × 100 box scaled to the canvas.
 */
object FirstAid {
    private const val SKIN = 0xFFF0C6A0
    private const val SKIN_DARK = 0xFFD9A57E
    private const val VICTIM = 0xFF7C93B8
    private const val HELPER = 0xFF4DB384
    private const val RED = 0xFFE0566A
    private const val WHITE = 0xFFFFFFFF
    private const val INK = 0xFF2B2622

    val keys = listOf("kit", "scene", "call", "breath", "cpr", "pressure", "tourniquet", "recovery", "spine", "burn", "blanket", "helmet")

    fun draw(c: ArtCanvas, key: String, dark: Boolean = false) = c.layer {
        val k = minOf(c.width, c.height) / 100f
        translate((c.width - 100f * k) / 2, (c.height - 100f * k) / 2)
        scale(k)
        val floor = if (dark) 0xFF3A3530 else 0xFFEDE5DA
        val bg = if (dark) 0xFF2A2622 else 0xFFFBF6EF
        when (key) {
            "kit" -> kit(this, 50f, 54f, 1f)
            "scene" -> scene(this, dark)
            "call" -> call(this, bg)
            "breath" -> { ground(this, floor); lying(this, 18f, 72f); hand(this, 22f, 62f); hand(this, 30f, 69f); waves(this, 22f, 56f) }
            "cpr" -> { ground(this, floor); lying(this, 14f, 74f); kneeling(this, 50f, 74f, pressing = true); compressMarks(this, 42f, 66f) }
            "pressure" -> { arm(this, bg); bandage(this, 52f, 56f); palm(this, 52f, 44f) }
            "tourniquet" -> { arm(this, bg); tourniquet(this, 40f, 56f); text("14:20", 70f, 30f, 9f, if (dark) 0xFFF3EDE6 else INK) }
            "recovery" -> { ground(this, floor); recovery(this) }
            "spine" -> { ground(this, floor); lying(this, 30f, 74f); hand(this, 22f, 64f); hand(this, 22f, 76f) }
            "burn" -> burn(this, bg)
            "blanket" -> { ground(this, floor); lying(this, 14f, 72f); blanket(this) }
            "helmet" -> { ground(this, floor); lying(this, 24f, 74f, helmet = true); hand(this, 16f, 64f); hand(this, 16f, 78f) }
        }
    }

    // ---- Pieces ------------------------------------------------------------------------------------

    private fun ground(c: ArtCanvas, color: Long) = c.rect(0f, 80f, 100f, 100f, fill(color))

    /** A first-aid kit: white case with a red cross. */
    private fun kit(c: ArtCanvas, cx: Float, cy: Float, k: Float) = c.at(cx, cy, k) {
        rect(-14f, -30f, 14f, -22f, stroke(0xFF9C2A3A, 4f), radius = 4f)
        rect(-36f, -24f, 36f, 28f, fill(RED), radius = 9f)
        rect(-36f, -24f, 36f, -14f, fill(0xFFF07A8A), radius = 9f)
        rect(-7f, -10f, 7f, 22f, fill(WHITE), radius = 2f)
        rect(-16f, -1f, 16f, 13f, fill(WHITE), radius = 2f)
    }

    /** The scene of a crash made safe: hazard lights on and the warning triangle behind the car. */
    private fun scene(c: ArtCanvas, dark: Boolean) = with(c) {
        rect(0f, 0f, 100f, 100f, fill(if (dark) 0xFF2C3642 else 0xFFDCE7F2))
        rect(0f, 62f, 100f, 100f, fill(if (dark) 0xFF3A414B else 0xFF5A6370))
        for (x in listOf(4f, 30f, 56f, 82f)) rect(x, 80f, x + 14f, 82f, fill(0xFFF6F6F1, 0.8f))
        // Car from the side.
        path(ArtPath.svg("M48 70 L50 58 Q52 52 60 52 L78 52 Q84 52 88 58 L94 62 Q97 63 97 67 L97 72 L48 72 Z"), fill(0xFF3F6FD1))
        rect(60f, 55f, 70f, 61f, fill(0xFFCFE0F5), radius = 1.5f); rect(72f, 55f, 82f, 61f, fill(0xFFCFE0F5), radius = 1.5f)
        circle(58f, 72f, 5.5f, fill(INK)); circle(88f, 72f, 5.5f, fill(INK))
        circle(49f, 64f, 2.6f, fill(0xFFFFB547)); circle(49f, 64f, 5f, fill(0xFFFFB547, 0.35f))
        // Warning triangle on the road.
        path(ArtPath.roundedPolygon(1f, 16f, 60f, 26f, 78f, 6f, 78f), fill(RED))
        path(ArtPath.roundedPolygon(0.6f, 16f, 66f, 21.6f, 75.6f, 10.4f, 75.6f), fill(if (dark) 0xFF3A414B else 0xFF5A6370))
        line(16f, 78f, 12f, 82f, stroke(INK, 1.2f)); line(16f, 78f, 20f, 82f, stroke(INK, 1.2f))
        text("20–40 м", 30f, 92f, 7f, 0xFFF6F6F1)
        // Helper in a reflective vest.
        circle(36f, 42f, 4.4f, fill(SKIN))
        rect(31f, 47f, 41f, 66f, fill(0xFFD4F03C), radius = 3f)
        rect(31f, 56f, 41f, 58f, fill(0xFFE4E8EE))
        rect(32f, 66f, 35.5f, 80f, fill(0xFF243246), radius = 1.5f); rect(36.5f, 66f, 40f, 80f, fill(0xFF243246), radius = 1.5f)
    }

    /** A phone with 103 and 112. */
    private fun call(c: ArtCanvas, bg: Long) = with(c) {
        rect(0f, 0f, 100f, 100f, fill(bg))
        rect(30f, 12f, 70f, 88f, fill(INK), radius = 8f)
        rect(33f, 18f, 67f, 80f, fill(0xFFE8EFFC), radius = 4f)
        text("103", 50f, 40f, 13f, RED)
        text("112", 50f, 58f, 9f, 0xFF3F6FD1)
        circle(50f, 72f, 5f, fill(HELPER))
        path(ArtPath.svg("M47.6 70.4 Q48.4 69.4 49.2 70.2 L50 71.2 Q50.4 72 49.6 72.6 Q50.6 74.2 52 75 Q52.6 74.2 53.4 74.6 L54.4 75.4 Q55 76.2 54 77 Q52 77.6 49.6 75.6 Q47.2 73.4 47.6 70.4 Z"), fill(WHITE))
        for (i in 0..2) arc(70f + i * 4f, 20f - i * 4f, 84f + i * 4f, 34f + i * 4f, -80f, 70f, stroke(0xFF3F6FD1, 2f, alpha = 0.8f - i * 0.2f))
    }

    /** A person lying on the back, head on the left at ([x], [y]) = head centre. */
    private fun lying(c: ArtCanvas, x: Float, y: Float, helmet: Boolean = false) = with(c) {
        rect(x + 6f, y - 5f, x + 46f, y + 6f, fill(VICTIM), radius = 5f)
        rect(x + 44f, y - 4f, x + 78f, y + 1f, fill(0xFF3F4E62), radius = 2.5f)
        rect(x + 44f, y + 1.2f, x + 78f, y + 6f, fill(0xFF35425A), radius = 2.5f)
        circle(x, y, 6f, fill(SKIN))
        if (helmet) {
            path(ArtPath.svg("M${x - 7.5f} ${y + 2f} A7.5 7.5 0 0 1 ${x + 7.5f} ${y + 2f} L${x + 7.5f} ${y + 4f} L${x - 7.5f} ${y + 4f} Z"), fill(0xFFE5793D))
            circle(x, y - 0.5f, 7.5f, stroke(0xFFE5793D, 3f))
        }
    }

    /** A helper kneeling at the chest, arms straight down when [pressing]. */
    private fun kneeling(c: ArtCanvas, x: Float, y: Float, pressing: Boolean) = with(c) {
        rect(x - 2f, y - 4f, x + 18f, y + 2f, fill(0xFF243246), radius = 3f)
        path(ArtPath.roundedPolygon(4f, x - 2f, y - 4f, x + 8f, y - 4f, x + 4f, y - 30f, x - 6f, y - 30f), fill(HELPER))
        circle(x - 2f, y - 36f, 5.4f, fill(SKIN))
        if (pressing) {
            line(x - 4f, y - 27f, x - 8f, y - 11f, stroke(HELPER, 4.4f))
            rect(x - 12f, y - 12f, x - 3f, y - 8f, fill(SKIN_DARK), radius = 2f)
        }
    }

    private fun compressMarks(c: ArtCanvas, x: Float, y: Float) = with(c) {
        text("30 : 2", 50f, 18f, 10f, RED)
        text("100–120 / хв · 5–6 см", 50f, 32f, 6.4f, 0xFF655C54)
        line(x - 8f, y - 14f, x - 8f, y - 20f, stroke(RED, 1.4f)); arrowHead(x - 8f, y - 12f, 90f, 2.4f, 3f, RED)
    }

    private fun hand(c: ArtCanvas, x: Float, y: Float) = with(c) {
        // The helper's sleeve comes in from above, the palm rests on the casualty.
        line(x + 4f, y - 3f, x + 16f, y - 18f, stroke(HELPER, 6f))
        oval(x - 5f, y - 3.4f, x + 5f, y + 3.4f, fill(SKIN_DARK))
    }

    private fun waves(c: ArtCanvas, x: Float, y: Float) = with(c) {
        for (i in 0..2) arc(x - 6f - i * 4f, y - 10f - i * 4f, x + 6f + i * 4f, y + 2f + i * 4f, 220f, 100f, stroke(0xFF3F6FD1, 1.6f, alpha = 0.9f - i * 0.25f))
        text("10 с", x + 40f, y - 14f, 8f, 0xFF3F6FD1)
    }

    /** A forearm across the picture, hand on the right. */
    private fun arm(c: ArtCanvas, bg: Long) = with(c) {
        rect(0f, 0f, 100f, 100f, fill(bg))
        rect(4f, 48f, 76f, 66f, fill(SKIN), radius = 9f)
        oval(70f, 46f, 94f, 68f, fill(SKIN))
        rect(0f, 46f, 14f, 68f, fill(VICTIM), radius = 2f)
    }

    private fun bandage(c: ArtCanvas, x: Float, y: Float) = c.rect(x - 10f, y - 9f, x + 10f, y + 9f, fill(WHITE), radius = 3f)

    /** A helper's palm pressing from above. */
    private fun palm(c: ArtCanvas, x: Float, y: Float) = with(c) {
        rect(x - 10f, y - 6f, x + 10f, y + 6f, fill(SKIN_DARK), radius = 5f)
        rect(x - 6f, 6f, x + 6f, y - 4f, fill(HELPER), radius = 4f)
        arrowHead(x + 16f, y - 2f, 90f, 4f, 5f, RED)
        line(x + 16f, y - 18f, x + 16f, y - 6f, stroke(RED, 2f))
    }

    private fun tourniquet(c: ArtCanvas, x: Float, y: Float) = with(c) {
        rect(x - 5f, y - 12f, x + 5f, y + 12f, fill(0xFF2B2E33), radius = 2f)
        rect(x - 2f, y - 22f, x + 2f, y - 10f, fill(0xFF1B1D21), radius = 1f)
        rect(x - 12f, y - 24f, x + 12f, y - 20f, fill(0xFF1B1D21), radius = 2f)
        rect(x + 6f, y - 6f, x + 22f, y + 2f, fill(RED), radius = 2f)
        text("T", x + 14f, y - 2f, 6f, WHITE)
    }

    /** The recovery position: on the side, upper knee bent, hand under the cheek. */
    private fun recovery(c: ArtCanvas) = with(c) {
        path(ArtPath.svg("M24 70 Q22 60 32 58 L58 58 Q66 58 66 66 L66 74 L28 76 Z"), fill(VICTIM))
        path(ArtPath.svg("M64 62 L80 56 L88 70 L84 72 L78 64 L66 72 Z"), fill(0xFF3F4E62))
        rect(62f, 72f, 92f, 78f, fill(0xFF35425A), radius = 3f)
        circle(18f, 66f, 6.4f, fill(SKIN))
        oval(12f, 72f, 24f, 78f, fill(SKIN_DARK))
        path(ArtPath.svg("M30 60 L22 54 L26 50 L34 56 Z"), fill(VICTIM))
        text("на боці", 50f, 30f, 9f, 0xFF3F6FD1)
    }

    /** Cooling a burnt hand under running water. */
    private fun burn(c: ArtCanvas, bg: Long) = with(c) {
        rect(0f, 0f, 100f, 100f, fill(bg))
        rect(30f, 8f, 58f, 16f, fill(0xFF9AA3AE), radius = 3f); rect(50f, 14f, 58f, 26f, fill(0xFF9AA3AE), radius = 2f)
        for (i in 0..3) line(52f + i * 1.6f, 28f, 50f + i * 2.6f, 62f, stroke(0xFF7FB2F0, 1.8f, alpha = 0.8f))
        rect(18f, 58f, 70f, 74f, fill(SKIN), radius = 8f)
        oval(62f, 56f, 84f, 76f, fill(SKIN))
        oval(44f, 60f, 58f, 70f, fill(0xFFF2A3AC))
        text("10–20 хв", 50f, 90f, 9f, 0xFF3F6FD1)
    }

    private fun blanket(c: ArtCanvas) = with(c) {
        path(ArtPath.svg("M20 64 Q50 56 94 64 L94 80 L20 80 Z"), fill(0xFFE2C981))
        path(ArtPath.svg("M20 64 Q50 56 94 64"), stroke(0xFFF2E3B0, 2f))
        for (x in listOf(34f, 50f, 66f, 82f)) line(x, 62f, x - 4f, 80f, stroke(0xFFF2E3B0, 1f, alpha = 0.7f))
    }
}
