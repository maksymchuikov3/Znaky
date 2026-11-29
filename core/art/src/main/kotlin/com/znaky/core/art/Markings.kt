package com.znaky.core.art

/**
 * Road markings of section 34 of the ПДР (ДСТУ 2587), one picture per item of the Rules.
 *
 * Horizontal markings are drawn on a patch of asphalt seen from above, with traffic going
 * to the right; vertical markings on the object they are painted on. Every picture is laid out
 * in a 160 × 96 box scaled to the canvas. Dash-to-gap ratios follow the standard: 1.5 is 1:3,
 * 1.6 is 3:1, 1.7 is short 1:1. Drawings are simplified, sizes are not to scale.
 */
object Markings {
    private const val PAINT = 0xFFF6F6F1
    private const val YELLOW = 0xFFF2C230
    private const val RED = 0xFFD9443A
    private const val BLACK = 0xFF1B1D21
    private const val W = 160f
    private const val H = 96f

    /** Codes of the items of section 34, as the Rules print them (one picture per item). */
    val numbers = listOf(
        "1.1", "1.2", "1.3", "1.4", "1.5", "1.6", "1.7", "1.8", "1.9", "1.10.1", "1.10.2", "1.10.3", "1.11", "1.12", "1.13",
        "1.14.1", "1.14.2", "1.14.3", "1.15", "1.16.1", "1.16.4", "1.17.1", "1.17.2", "1.17.3", "1.18", "1.19", "1.20", "1.21",
        "1.22", "1.23", "1.24", "1.25", "1.26", "1.27", "1.28.1", "1.28.2", "1.28.3", "1.29", "1.30", "1.31", "1.32", "1.33",
        "1.34", "1.35", "1.36", "1.37", "1.38", "1.39.1", "1.40",
        "2.1.1", "2.2.1", "2.3.1", "2.4", "2.5", "2.6",
    )

    fun has(number: String) = number in numbers

    fun draw(c: ArtCanvas, number: String, dark: Boolean) = c.layer {
        scale(c.width / W, c.height / H)
        if (number.startsWith("2.")) vertical(this, number, dark) else horizontal(this, number, dark)
    }

    // ---- Horizontal -------------------------------------------------------------------------

    private fun horizontal(c: ArtCanvas, n: String, dark: Boolean) = with(c) {
        asphalt(this, n, dark)
        when (n) {
            "1.1" -> line(48f)
            "1.2" -> { curb(dark); line(23f, 5f); line(70f, 1.8f, alpha = 0.3f) }
            "1.3" -> { line(45f); line(51f) }
            "1.4" -> { curb(dark); line(17.6f, 2.4f, YELLOW) }
            "1.5" -> dashes(48f, 10f, 30f)
            "1.6" -> dashes(48f, 30f, 10f)
            "1.7" -> dashes(48f, 7f, 7f)
            "1.8" -> { dashes(48f, 14f, 14f, w = 5f); line(20f, 1.8f, alpha = 0.3f); line(76f, 1.8f, alpha = 0.3f) }
            "1.9" -> { dashes(45f, 10f, 30f); dashes(51f, 10f, 30f, phase = 20f) }
            "1.10.1" -> { curb(dark); dashes(17.6f, 9f, 9f, w = 2.4f, color = YELLOW) }
            "1.10.2" -> {
                curb(dark)
                rect(52f, 24f, 108f, 74f, stroke(YELLOW, 2f))
                line(52f, 24f, 108f, 74f, stroke(YELLOW, 2f)); line(52f, 74f, 108f, 24f, stroke(YELLOW, 2f))
            }
            "1.10.3" -> {
                rect(40f, 12f, 120f, 84f, stroke(YELLOW, 2f))
                layer {
                    clip(ArtPath.roundRect(40f, 12f, 120f, 84f, 0f))
                    var x = -40f
                    while (x < 160f) {
                        line(x, 12f, x + 72f, 84f, stroke(YELLOW, 1.6f)); line(x + 72f, 12f, x, 84f, stroke(YELLOW, 1.6f)); x += 16f
                    }
                }
            }
            "1.11" -> { line(45f); dashes(51f, 10f, 30f) }
            "1.12" -> { line(48f, x1 = 112f); rect(112f, 48f, 118f, 92f, fill(PAINT)); lane(this, 70f, 50f) }
            "1.13" -> {
                line(48f, x1 = 108f)
                var y = 52f
                while (y < 90f) { path(ArtPath.roundedPolygon(0.4f, 118f, y, 118f, y + 7f, 108f, y + 3.5f), fill(PAINT)); y += 10f }
                lane(this, 70f, 50f)
            }
            "1.14.1", "1.14.2", "1.14.3" -> {
                val second = when (n) { "1.14.2" -> RED; "1.14.3" -> YELLOW; else -> null }
                var y = 8f; var i = 0
                while (y < 88f) {
                    val color = if (second != null && i % 2 == 1) second else PAINT
                    rect(62f, y, 98f, y + 6f, fill(color)); y += 11f; i++
                }
            }
            "1.15" -> {
                for (x in listOf(66f, 92f)) { var y = 6f; while (y < 90f) { rect(x - 2.5f, y, x + 2.5f, y + 5f, fill(PAINT)); y += 10f } }
                at(79f, 48f, 0.55f) { bicycle(PAINT, 3.4f) }
            }
            "1.16.1" -> {
                val island = ArtPath.roundedPolygon(1f, 30f, 48f, 80f, 36f, 130f, 48f, 80f, 60f)
                hatch(this, island, PAINT)
                line(0f, 48f, 30f, 48f, stroke(PAINT, 2.2f)); line(130f, 48f, 160f, 48f, stroke(PAINT, 2.2f))
            }
            "1.16.4" -> {
                val island = ArtPath.roundRect(52f, 36f, 108f, 60f, 3f)
                hatch(this, island, PAINT)
                line(0f, 48f, 44f, 48f, stroke(PAINT, 2.2f)); line(116f, 48f, 160f, 48f, stroke(PAINT, 2.2f))
            }
            "1.17.1" -> { curb(dark); zigzag(this, 24f, 46f, 26f, 116f, YELLOW) }
            "1.17.2" -> {
                rails(this, 40f); rails(this, 56f)
                zigzag(this, 20f, 34f, 22f, 132f, YELLOW); zigzag(this, 62f, 76f, 22f, 132f, YELLOW)
            }
            "1.17.3" -> {
                curb(dark)
                rect(34f, 22f, 126f, 56f, stroke(PAINT, 1.8f))
                text("TAXI", 80f, 40f, 15f, PAINT)
            }
            "1.18" -> {
                line(32f, 1.8f, alpha = 0.6f); line(64f, 1.8f, alpha = 0.6f)
                laneArrow(this, 16f, 0); laneArrow(this, 48f, 1); laneArrow(this, 80f, 2)
            }
            "1.19" -> {
                dashes(48f, 10f, 30f, x1 = 70f); line(48f, x0 = 120f)
                path(ArtPath().moveTo(40f, 70f).quadTo(92f, 70f, 112f, 50f), stroke(PAINT, 4f, cap = Cap.BUTT))
                arrowHead(116f, 46f, -42f, 7f, 9f, PAINT)
            }
            "1.20" -> {
                path(ArtPath.roundedPolygon(1f, 52f, 18f, 52f, 78f, 116f, 48f), stroke(PAINT, 4.4f))
                line(48f, x1 = 30f)
            }
            "1.21" -> { layer { scale(1.6f, 1f); text("STOP", 50f, 48f, 26f, PAINT, condensed = true) } }
            "1.22" -> {
                for (x in listOf(50f, 72f, 94f)) {
                    var y = 12f
                    while (y < 84f) { path(ArtPath.roundedPolygon(0.4f, x, y, x, y + 7f, x + 9f, y + 3.5f), fill(PAINT)); y += 12f }
                }
            }
            "1.23" -> {
                rect(54f, 0f, 106f, 96f, fill(if (dark) 0xFF4A515B else 0xFF6B7480))
                for (x in listOf(62f, 84f)) {
                    var y = 10f
                    while (y < 86f) { path(ArtPath.roundedPolygon(0.4f, x, y, x, y + 10f, x + 12f, y + 5f), fill(PAINT)); y += 18f }
                }
            }
            "1.24" -> {
                for (yy in listOf(16f, 48f, 80f)) {
                    val p = ArtPath().moveTo(0f, yy)
                    var x = 0f; var up = true
                    while (x < 160f) { x += 10f; p.lineTo(x, yy + if (up) -4f else 4f); up = !up }
                    path(p, stroke(PAINT, 2.2f, roundJoin = false))
                }
            }
            "1.25" -> { var x = 20f; var gap = 26f; while (x < 150f) { rect(x, 8f, x + 7f, 88f, fill(YELLOW)); x += gap; gap = maxOf(gap - 3.5f, 11f) } }
            "1.26" -> { rect(40f, 26f, 120f, 70f, stroke(PAINT, 2f)); text("М-06", 80f, 48f, 18f, PAINT) }
            "1.27" -> { line(14f, 5f); layer { scale(1.7f, 1f); text("А", 47f, 52f, 34f, PAINT) } }
            "1.28.1" -> { line(14f, 5f); layer { scale(1.5f, 1f); text("А", 36f, 52f, 30f, PAINT) }; at(110f, 54f, 0.9f) { bicycle(PAINT, 3f) } }
            "1.28.2" -> {
                line(48f, 1.8f)
                at(56f, 30f, 0.7f) { pedestrian(PAINT) }
                at(80f, 72f, 0.8f) { bicycle(PAINT, 3f) }
            }
            "1.28.3" -> {
                at(60f, 48f, 1f) { bicycle(PAINT, 3f) }
                for (x in listOf(98f, 112f)) poly(PAINT, 4f, x, 32f, x + 10f, 48f, x, 64f, cap = Cap.BUTT)
            }
            "1.29" -> painted(this, "1.32")
            "1.30" -> painted(this, "1.39")
            "1.31" -> painted(this, "3.29")
            "1.32" -> painted(this, "5.43")
            "1.33" -> {
                curb(dark)
                rect(16f, 18f, 144f, 46f, stroke(PAINT, 2f))
                for (x in listOf(48f, 80f, 112f)) line(x, 18f, x, 46f, stroke(PAINT, 2f, dash = floatArrayOf(4f, 4f)))
                text("P", 32f, 32f, 13f, PAINT)
            }
            "1.34" -> { curb(dark); bays(this) }
            "1.35" -> { curb(dark); bays(this); at(80f, 44f, 0.62f) { wheelchair(PAINT, 0xFF000000) } }
            "1.36" -> { line(30f, 5f); line(62f, 5f); at(80f, 46f, 0.8f) { bicycle(PAINT, 3f) } }
            "1.37" -> {
                line(30f, 5f); line(62f, 5f)
                at(48f, 46f, 0.6f) { bicycle(PAINT, 3f) }
                arrow(90f, 46f, 126f, 46f, 5f, 12f, 10f, PAINT)
            }
            "1.38" -> { curb(dark); bays(this); text("EV", 80f, 40f, 14f, PAINT); lightning(this, 80f, 58f) }
            "1.39.1" -> { line(14f, 5f); layer { scale(1.45f, 1f); text("ШКОЛА", 55f, 50f, 16f, PAINT) } }
            "1.40" -> { curb(dark); bays(this); pram(this, 80f, 44f) }
        }
        wear(this, n, dark)
    }

    private fun asphalt(c: ArtCanvas, n: String, dark: Boolean) = with(c) {
        val top = if (dark) 0xFF3A414B else 0xFF5A6370
        val bottom = if (dark) 0xFF323841 else 0xFF4F5864
        rect(0f, 0f, W, H, fill(linear(0f, 0f, 0f, H, top, bottom)))
        var seed = n.hashCode() and 0xFFFF
        repeat(260) {
            seed = (seed * 1103515245 + 12345) and 0x7FFFFFFF
            val x = (seed % 10000) / 10000f * W
            seed = (seed * 1103515245 + 12345) and 0x7FFFFFFF
            val y = (seed % 10000) / 10000f * H
            circle(x, y, 0.5f + (seed % 3) * 0.2f, fill(if (it % 3 == 0) 0xFFFFFFFF else 0xFF000000, 0.08f))
        }
    }

    private fun wear(c: ArtCanvas, n: String, dark: Boolean) = with(c) {
        var seed = (n.hashCode() * 31) and 0xFFFF
        val bottom = if (dark) 0xFF323841 else 0xFF4F5864
        repeat(24) {
            seed = (seed * 1103515245 + 12345) and 0x7FFFFFFF
            circle((seed % 1000) / 1000f * W, ((seed / 1000) % 1000) / 1000f * H, 0.7f, fill(bottom, 0.5f))
        }
    }

    /** Pavement along the top edge, with the kerb. */
    private fun ArtCanvas.curb(dark: Boolean) {
        rect(0f, 0f, W, 14f, fill(if (dark) 0xFF8D8A84 else 0xFFC9C3B8))
        rect(0f, 14f, W, 16f, fill(if (dark) 0xFF6E6B66 else 0xFF9C968C))
    }

    private fun ArtCanvas.line(y: Float, w: Float = 2.2f, color: Long = PAINT, x0: Float = 0f, x1: Float = W, alpha: Float = 1f) =
        rect(x0, y - w / 2, x1, y + w / 2, fill(color, alpha))

    private fun ArtCanvas.dashes(y: Float, dash: Float, gap: Float, w: Float = 2.2f, color: Long = PAINT, phase: Float = 4f, x1: Float = W) {
        var x = -phase
        while (x < x1) { rect(x.coerceAtLeast(0f), y - w / 2, (x + dash).coerceAtMost(x1), y + w / 2, fill(color)); x += dash + gap }
    }

    /** A car going right in the lower lane, for the transverse lines. */
    private fun lane(c: ArtCanvas, x: Float, y: Float) = c.at(x, y + 20f, 0.36f) { carTop(this) }

    private fun carTop(c: ArtCanvas) = with(c) {
        rect(-30f, -14f, 30f, 14f, fill(0xFF3F6FD1), radius = 7f)
        rect(-6f, -12f, 14f, 12f, fill(0xFF1F2E4A), radius = 4f)
        rect(-26f, -12f, -14f, 12f, fill(0xFF1F2E4A, 0.8f), radius = 3f)
    }

    private fun hatch(c: ArtCanvas, shape: ArtPath, color: Long) = with(c) {
        layer {
            clip(shape)
            var x = -60f
            while (x < 200f) { line(x, 0f, x + 40f, 96f, stroke(color, 2.4f)); x += 9f }
        }
        path(shape, stroke(color, 2.2f))
    }

    private fun zigzag(c: ArtCanvas, yTop: Float, yBottom: Float, x0: Float, x1: Float, color: Long) = with(c) {
        rect(x0, yBottom - 1.1f, x1, yBottom + 1.1f, fill(color))
        val p = ArtPath().moveTo(x0, yBottom)
        var x = x0; var up = true
        while (x < x1) { x += 9f; p.lineTo(x.coerceAtMost(x1), if (up) yTop else yBottom); up = !up }
        path(p, stroke(color, 2.2f, roundJoin = false))
    }

    private fun rails(c: ArtCanvas, y: Float) = with(c) {
        rect(0f, y - 1f, W, y + 1f, fill(0xFFB8BEC6))
        rect(0f, y + 7f, W, y + 9f, fill(0xFFB8BEC6))
    }

    /** Arrow of 1.18 in a lane centred on [y]: 0 left, 1 straight, 2 straight or right. */
    private fun laneArrow(c: ArtCanvas, y: Float, kind: Int) = with(c) {
        when (kind) {
            0 -> { poly(PAINT, 4f, 50f, y, 96f, y, 112f, y - 10f, cap = Cap.BUTT); arrowHead(114f, y - 12f, -60f, 6f, 8f, PAINT) }
            1 -> arrow(50f, y, 118f, y, 4f, 12f, 12f, PAINT)
            else -> {
                arrow(50f, y, 118f, y, 4f, 12f, 12f, PAINT)
                poly(PAINT, 4f, 76f, y, 96f, y, 108f, y + 9f, cap = Cap.BUTT); arrowHead(110f, y + 11f, 60f, 6f, 8f, PAINT)
            }
        }
    }

    /** A sign painted on the road: stretched along the direction of travel, as drivers see it foreshortened. */
    private fun painted(c: ArtCanvas, code: String) = c.layer {
        line(10f, 5f); line(86f, 5f)
        translate(26f, 18f)
        scale(1.08f, 0.6f)
        rotate(-90f, 50f, 50f)
        RoadSigns.draw(object : ArtCanvas by this {
            override val width = 100f
            override val height = 100f
        }, code)
    }

    private fun bays(c: ArtCanvas) = with(c) {
        rect(16f, 72f, 144f, 74f, fill(PAINT))
        for (x in listOf(16f, 56f, 104f, 144f)) rect(x - 1f, 16f, x + 1f, 74f, fill(PAINT))
    }

    private fun lightning(c: ArtCanvas, x: Float, y: Float) = c.path(
        ArtPath.roundedPolygon(0.3f, x + 1f, y - 7f, x - 5f, y + 1f, x - 0.5f, y + 1f, x - 2f, y + 8f, x + 5f, y - 1f, x + 0.5f, y - 1f),
        fill(PAINT),
    )

    private fun pram(c: ArtCanvas, x: Float, y: Float) = with(c) {
        path(ArtPath.svg("M${x - 14} ${y - 4} A14 12 0 0 0 ${x + 14} ${y - 4} Z"), fill(PAINT))
        path(ArtPath.svg("M${x - 14} ${y - 6} A10 10 0 0 1 ${x} ${y - 16} L$x ${y - 6} Z"), fill(PAINT))
        line(x + 14f, y - 4f, x + 20f, y - 14f, stroke(PAINT, 2.2f))
        circle(x - 8f, y + 12f, 4f, fill(PAINT)); circle(x + 8f, y + 12f, 4f, fill(PAINT))
    }

    // ---- Vertical -----------------------------------------------------------------------------

    private fun vertical(c: ArtCanvas, n: String, dark: Boolean) = with(c) {
        val sky = if (dark) 0xFF2C3642 else 0xFFDCE7F2
        val ground = if (dark) 0xFF3A414B else 0xFF8A929C
        rect(0f, 0f, W, H, fill(sky))
        rect(0f, 78f, W, H, fill(ground))
        when (n) {
            "2.1.1" -> {
                stripesBox(this, 22f, 18f, 70f, 78f, BLACK, PAINT, 45f)
                stripesBox(this, 90f, 18f, 138f, 78f, RED, YELLOW, 45f)
            }
            "2.2.1" -> {
                rect(0f, 8f, W, 30f, fill(if (dark) 0xFF7C7A76 else 0xFFB9B3A8))
                stripesBox(this, 0f, 30f, 80f, 40f, BLACK, PAINT, 0f, step = 10f)
                stripesBox(this, 80f, 30f, 160f, 40f, RED, YELLOW, 0f, step = 10f)
                rect(10f, 40f, 22f, 78f, fill(if (dark) 0xFF6E6B66 else 0xFFA29C92)); rect(138f, 40f, 150f, 78f, fill(if (dark) 0xFF6E6B66 else 0xFFA29C92))
            }
            "2.3.1" -> {
                rect(78f, 40f, 82f, 80f, fill(0xFF8A9099))
                stripesBox(this, 56f, 46f, 104f, 74f, RED, PAINT, 35f, step = 11f)
                at(80f, 26f, 0.3f) { RoadSigns.draw(object : ArtCanvas by this { override val width = 100f; override val height = 100f }, "4.7") }
            }
            "2.4" -> {
                for ((x, band) in listOf(50f to BLACK, 110f to BLACK)) {
                    rect(x - 12f, 36f, x + 12f, 80f, fill(PAINT), radius = 3f)
                    oval(x - 12f, 31f, x + 12f, 41f, fill(0xFFE9ECEF))
                    for (k in 0..1) rect(x - 12f, 48f + k * 14f, x + 12f, 54f + k * 14f, fill(band))
                    rect(x - 4f, 42f, x + 4f, 46f, fill(0xFFF08A1C), radius = 1f)
                }
            }
            "2.5" -> {
                for (x in listOf(40f, 80f, 120f)) {
                    rect(x - 4f, 28f, x + 4f, 82f, fill(PAINT), radius = 1.5f)
                    rect(x - 4f, 36f, x + 4f, 48f, fill(BLACK))
                    rect(x - 2.4f, 39f, x + 2.4f, 45f, fill(0xFFF08A1C), radius = 0.8f)
                }
            }
            "2.6" -> {
                rect(0f, 66f, W, 70f, fill(if (dark) 0xFF4A4F57 else 0xFF6E757E))
                var x = 0f; var i = 0
                while (x < W) { rect(x, 70f, x + 20f, 80f, fill(if (i % 2 == 0) BLACK else PAINT)); x += 20f; i++ }
            }
        }
    }

    private fun stripesBox(c: ArtCanvas, l: Float, t: Float, r: Float, b: Float, a: Long, bColor: Long, deg: Float, step: Float = 12f) = with(c) {
        layer {
            clip(ArtPath.roundRect(l, t, r, b, 0f))
            rect(l, t, r, b, fill(bColor))
            if (deg == 0f) {
                var x = l; var i = 0
                while (x < r) { if (i % 2 == 0) rect(x, t, x + step, b, fill(a)); x += step; i++ }
            } else {
                val h = b - t
                val shift = h * kotlin.math.tan(Math.toRadians(deg.toDouble())).toFloat()
                var x = l - shift - step * 2; var i = 0
                while (x < r + step) {
                    if (i % 2 == 0) path(ArtPath.roundedPolygon(0f, x, b, x + step, b, x + step + shift, t, x + shift, t), fill(a))
                    x += step; i++
                }
            }
        }
    }
}
