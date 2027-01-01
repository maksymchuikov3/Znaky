package com.znaky.core.art

/**
 * Road markings of section 34 of the ПДР (ДСТУ 2587), one picture per marking.
 *
 * Horizontal markings are drawn on a patch of asphalt seen from above: lines and crossings with
 * traffic going to the right, arrows, words and signs upright, as the driver sees them (traffic
 * going up). Vertical markings are drawn on the object they are painted on. Every picture is laid
 * out in a 160 × 96 box scaled to the canvas. Dash-to-gap ratios follow the standard: 1.5 and 1.8
 * are 1:3, 1.6, 1.9 and 1.11 are 3:1, 1.7 is short 1:1. Shapes and colours are checked against the
 * official pictures (pdr.infotech.gov.ua/theory/road-markings); sizes are not to scale.
 */
object Markings {
    private const val PAINT = 0xFFF6F6F1
    private const val YELLOW = 0xFFF2C230
    private const val RED = 0xFFD9443A
    private const val BLACK = 0xFF1B1D21
    private const val BLUE = 0xFF2F7FE6
    private const val W = 160f
    private const val H = 96f

    /** Every marking of section 34, in the order of the Rules. */
    val numbers = listOf(
        "1.1", "1.2", "1.3", "1.4", "1.5", "1.6", "1.7", "1.8", "1.9", "1.10.1", "1.10.2", "1.10.3", "1.11", "1.12", "1.13",
        "1.14.1", "1.14.2", "1.14.3", "1.15", "1.16.1", "1.16.2", "1.16.3", "1.16.4", "1.17.1", "1.17.2", "1.17.3", "1.18", "1.19", "1.20", "1.21",
        "1.22", "1.23", "1.24", "1.25", "1.26", "1.27", "1.28.1", "1.28.2", "1.28.3", "1.29", "1.30", "1.31", "1.32", "1.33",
        "1.34", "1.35", "1.36", "1.37", "1.38", "1.39.1", "1.39.2", "1.40",
        "2.1.1", "2.1.2", "2.1.3", "2.1.4", "2.1.5", "2.1.6", "2.2.1", "2.2.2", "2.3.1", "2.3.2", "2.3.3", "2.4", "2.5.1", "2.5.2", "2.6",
    )

    fun has(number: String) = number in numbers

    /** Drawings of an item of the Rules: the code itself or its variants («2.5» → 2.5.1 and 2.5.2). */
    fun variants(code: String): List<String> = numbers.filter { it == code || it.startsWith("$code.") }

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
            "1.8" -> { dashes(48f, 10f, 30f, w = 5f); line(20f, 1.8f, alpha = 0.3f); line(76f, 1.8f, alpha = 0.3f) }
            "1.9" -> { dashes(45f, 30f, 10f); dashes(51f, 30f, 10f) }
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
            "1.11" -> { line(45f); dashes(51f, 30f, 10f) }
            "1.12" -> { line(48f, x1 = 112f); rect(112f, 48f, 118f, 92f, fill(PAINT)); lane(this, 70f, 50f) }
            "1.13" -> {
                line(48f, x1 = 108f)
                var y = 52f
                while (y < 90f) { path(ArtPath.roundedPolygon(0.4f, 118f, y, 118f, y + 7f, 108f, y + 3.5f), fill(PAINT)); y += 10f }
                lane(this, 70f, 50f)
            }
            "1.14.1" -> { var y = 8f; while (y < 88f) { rect(62f, y, 98f, y + 6f, fill(PAINT)); y += 11f } }
            "1.14.2" -> { var y = 6f; var i = 0; while (y < 88f) { rect(60f, y, 100f, y + 7.6f, fill(if (i % 2 == 0) PAINT else RED)); y += 7.6f; i++ } }
            "1.14.3" -> {
                var y = 8f
                while (y < 88f) { rect(50f, y, 72f, y + 6f, fill(PAINT)); rect(88f, y, 110f, y + 6f, fill(PAINT)); y += 11f }
                rect(72f, 8f, 75f, 91f, fill(RED)); rect(85f, 8f, 88f, 91f, fill(RED))
            }
            "1.15" -> {
                rect(58f, 0f, 102f, 96f, fill(RED))
                for (x in listOf(58f, 98f)) { var y = 2f; while (y < 96f) { rect(x, y, x + 4f, y + 4f, fill(PAINT)); y += 8f } }
            }
            "1.16.1" -> {
                hatch(this, ArtPath.roundedPolygon(1f, 44f, 48f, 130f, 30f, 130f, 66f), PAINT)
                line(0f, 48f, 44f, 48f, stroke(PAINT, 2.2f))
            }
            // The chevrons point at the oncoming traffic: towards the nose where flows part, away from it where they merge.
            "1.16.2" -> { chevronIsland(this, 40f, 130f); line(0f, 48f, 40f, 48f, stroke(PAINT, 2.2f)) }
            "1.16.3" -> { chevronIsland(this, 120f, 30f); line(120f, 48f, 160f, 48f, stroke(PAINT, 2.2f)) }
            "1.16.4" -> {
                val island = ArtPath.roundRect(50f, 34f, 110f, 62f, 14f)
                hatch(this, island, PAINT)
                line(0f, 48f, 44f, 48f, stroke(PAINT, 2.2f)); line(116f, 48f, 160f, 48f, stroke(PAINT, 2.2f))
            }
            "1.17.1" -> { curb(dark); zigzag(this, 24f, 42f, 24f, 136f, ends = true) }
            "1.17.2" -> {
                rails(this, 40f); rails(this, 56f)
                zigzag(this, 18f, 32f, 0f, 160f); zigzag(this, 72f, 86f, 0f, 160f)
            }
            "1.17.3" -> {
                curb(dark)
                val d = stroke(YELLOW, 2.2f, cap = Cap.BUTT, dash = floatArrayOf(9f, 7f))
                line(28f, 17f, 28f, 58f, d); line(132f, 17f, 132f, 58f, d); line(28f, 58f, 132f, 58f, d)
                text("TAXI", 80f, 38f, 20f, YELLOW)
            }
            "1.18" -> {
                for (x in listOf(40f, 80f, 120f)) rect(x - 0.9f, 0f, x + 0.9f, H, fill(PAINT, 0.6f))
                for (k in 0..3) laneArrow(this, 20f + k * 40f, k)
            }
            "1.19" -> {
                dashes(48f, 10f, 30f, x1 = 70f); line(48f, x0 = 120f)
                path(ArtPath().moveTo(40f, 70f).quadTo(92f, 70f, 112f, 50f), stroke(PAINT, 4f, cap = Cap.BUTT))
                arrowHead(116f, 46f, -42f, 7f, 9f, PAINT)
            }
            "1.20" -> { laneUp(); path(ArtPath.roundedPolygon(0.5f, 58f, 14f, 102f, 14f, 80f, 84f), stroke(PAINT, 8f, roundJoin = false)) }
            "1.21" -> { laneUp(); tall("STOP", 80f, 48f, 42f, 0.48f) }
            "1.22" -> {
                for (k in 0..6) rect(65f, 9f + k * 12f, 95f, 15f + k * 12f, fill(PAINT))
                for (k in 0..12) {
                    val len = if (k % 2 == 0) 11f else 22f; val y = 10.2f + k * 6f
                    rect(60f - len, y, 60f, y + 3.4f, fill(PAINT)); rect(100f, y, 100f + len, y + 3.4f, fill(PAINT))
                }
            }
            "1.23" -> {
                rect(64f, 0f, 96f, 96f, fill(BLACK))
                for (k in 0..2) rect(68f, 6f + k * 31f, 92f, 28f + k * 31f, fill(YELLOW))
            }
            "1.24" -> {
                for (yy in listOf(16f, 48f, 80f)) {
                    path(ArtPath().moveTo(-4f, yy - 3f).lineTo(16f, yy + 4f).lineTo(42f, yy - 4f).lineTo(68f, yy + 4f).lineTo(96f, yy - 5f).lineTo(96f, yy + 5f), stroke(PAINT, 2.6f, cap = Cap.BUTT, roundJoin = false))
                }
                var y = 4f; while (y < 92f) { rect(114f, y, 148f, y + 6f, fill(PAINT)); y += 12f }
            }
            "1.25" -> { var x = 20f; var gap = 26f; while (x < 150f) { rect(x, 8f, x + 7f, 88f, fill(YELLOW)); x += gap; gap = maxOf(gap - 3.5f, 11f) } }
            "1.26" -> { laneUp(); tall("М-06", 80f, 48f, 42f, 0.46f) }
            "1.27" -> { laneUp(5f); tall("А", 80f, 48f, 62f, 0.62f) }
            "1.28.1" -> { laneUp(5f); tall("А", 80f, 28f, 46f, 0.62f); at(80f, 72f, 0.9f) { bicycle(PAINT, 3f) } }
            "1.28.2" -> {
                laneUp(5f)
                at(74f, 32f, 0.9f) { pedestrian(PAINT) }; at(94f, 37f, 0.55f) { pedestrian(PAINT) }
                at(80f, 72f, 0.9f) { bicycle(PAINT, 3f) }
            }
            "1.28.3" -> {
                laneUp()
                at(80f, 24f, 0.9f) { bicycle(PAINT, 3f) }
                for (y in listOf(56f, 72f)) poly(PAINT, 5.4f, 60f, y + 14f, 80f, y, 100f, y + 14f, cap = Cap.BUTT)
            }
            "1.29" -> painted(this, "1.32")
            "1.30" -> painted(this, "1.39")
            "1.31" -> painted(this, "3.29")
            "1.32" -> painted(this, "5.43")
            "1.33" -> {
                curb(dark)
                at(50f, 32f, 0.62f) { carTop(this) }; at(112f, 32f, 0.62f) { carTop(this) }
                line(50f, 2.6f, BLUE)
            }
            "1.34" -> { curb(dark); bays(this) }
            "1.35" -> { curb(dark); bays(this); at(81f, 42f, 0.95f) { wheelchair(PAINT, 0xFF000000) } }
            "1.36" -> { laneUp(5f); at(80f, 48f, 1.25f) { bicycle(PAINT, 3f) } }
            "1.37" -> {
                for (x in listOf(20f, 140f)) rect(x - 2.5f, 0f, x + 2.5f, H, fill(PAINT))
                bikeArrow(this, 48f, 1); bikeArrow(this, 80f, 2); bikeArrow(this, 108f, 3)
            }
            "1.38" -> { curb(dark); bays(this); plug(this, 80f, 42f) }
            "1.39.1" -> { laneUp(x0 = 14f, x1 = 146f); tall("ШКОЛА", 80f, 48f, 44f, 0.48f) }
            "1.39.2" -> { laneUp(x0 = 14f, x1 = 146f); tall("SCHOOL", 80f, 48f, 44f, 0.46f) }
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

    private fun zigzag(c: ArtCanvas, yTop: Float, yBottom: Float, x0: Float, x1: Float, ends: Boolean = false) = with(c) {
        val p = ArtPath()
        if (ends) p.moveTo(x0, yBottom + 3f).lineTo(x0, yTop) else p.moveTo(x0, yBottom)
        var x = x0; var up = !ends
        while (x < x1 - 0.1f) { x += 10f; p.lineTo(x, if (up) yTop else yBottom); up = !up }
        if (ends) p.lineTo(x, yBottom + 3f)
        path(p, stroke(YELLOW, 2.2f, cap = Cap.BUTT, roundJoin = false))
    }

    /** Directional island of 1.16.2 and 1.16.3: nose at [nose], wide end at [base], chevrons pointing left. */
    private fun chevronIsland(c: ArtCanvas, nose: Float, base: Float) = with(c) {
        val shape = ArtPath.roundedPolygon(1f, nose, 48f, base, 28f, base, 68f)
        layer {
            clip(shape)
            var x = 20f
            while (x < 150f) { poly(PAINT, 4.4f, x + 16f, 24f, x, 48f, x + 16f, 72f, cap = Cap.BUTT); x += 13f }
        }
        path(shape, stroke(PAINT, 2.6f))
    }

    private fun rails(c: ArtCanvas, y: Float) = with(c) {
        rect(0f, y - 1f, W, y + 1f, fill(0xFFB8BEC6))
        rect(0f, y + 7f, W, y + 9f, fill(0xFFB8BEC6))
    }

    /** Arrow of 1.18 in a lane centred on [x], traffic going up: 0 left, 1 straight, 2 straight or right, 3 left past a closed first road. */
    private fun laneArrow(c: ArtCanvas, x: Float, kind: Int) = with(c) {
        when (kind) {
            0 -> { poly(PAINT, 4f, x + 5f, 80f, x + 5f, 34f, x - 4f, 26f, cap = Cap.BUTT); arrowHead(x - 10f, 21f, -140f, 9f, 11f, PAINT) }
            1 -> arrow(x, 80f, x, 14f, 4f, 11f, 14f, PAINT)
            2 -> {
                arrow(x - 4f, 80f, x - 4f, 14f, 4f, 11f, 14f, PAINT)
                poly(PAINT, 4f, x - 4f, 58f, x + 5f, 48f, cap = Cap.BUTT); arrowHead(x + 11f, 42f, -45f, 9f, 11f, PAINT)
            }
            else -> {
                poly(PAINT, 4f, x + 6f, 80f, x + 6f, 34f, x - 3f, 26f, cap = Cap.BUTT); arrowHead(x - 9f, 21f, -140f, 9f, 11f, PAINT)
                poly(PAINT, 4f, x + 6f, 62f, x - 6f, 62f, cap = Cap.BUTT); rect(x - 9f, 55f, x - 5f, 69f, fill(PAINT))
            }
        }
    }

    /** Thin open arrow of 1.37, traffic going up: 1 straight, 2 right, 3 straight or right. */
    private fun bikeArrow(c: ArtCanvas, x: Float, kind: Int) = with(c) {
        val w = 3.4f
        if (kind != 2) { poly(PAINT, w, x, 80f, x, 18f, cap = Cap.BUTT); poly(PAINT, w, x - 7f, 25f, x, 17f, x + 7f, 25f, cap = Cap.BUTT) }
        if (kind == 2) { poly(PAINT, w, x - 4f, 80f, x - 4f, 36f, x + 9f, 24f, cap = Cap.BUTT); poly(PAINT, w, x - 0.5f, 22f, x + 10f, 23f, x + 9f, 33f, cap = Cap.BUTT) }
        if (kind == 3) { poly(PAINT, w, x, 54f, x + 17f, 54f, cap = Cap.BUTT); poly(PAINT, w, x + 11f, 47f, x + 18f, 54f, x + 11f, 61f, cap = Cap.BUTT) }
    }

    /** Edges of one lane going up. */
    private fun ArtCanvas.laneUp(w: Float = 2.2f, x0: Float = 36f, x1: Float = 124f) {
        for (x in listOf(x0, x1)) rect(x - w / 2, 0f, x + w / 2, H, fill(PAINT))
    }

    /** Words on the road are stretched along the direction of travel. */
    private fun ArtCanvas.tall(t: String, x: Float, y: Float, size: Float, k: Float) = layer {
        translate(x, y); scale(k, 1f); text(t, 0f, 0f, size, PAINT)
    }

    /** A sign painted on the road: stretched along the direction of travel. */
    private fun painted(c: ArtCanvas, code: String) = c.layer {
        laneUp(5f)
        translate(50f, 8f)
        scale(0.6f, 0.8f)
        RoadSigns.draw(object : ArtCanvas by this {
            override val width = 100f
            override val height = 100f
        }, code)
    }

    /** Parking places marked with 1.34: a line between the places with a cross bar at its end. */
    private fun bays(c: ArtCanvas) = with(c) {
        for (x in listOf(10f, 56f, 104f, 150f)) { rect(x - 1.4f, 16f, x + 1.4f, 72f, fill(PAINT)); rect(x - 9f, 70f, x + 9f, 74f, fill(PAINT)) }
    }

    /** Symbol of 1.38: a ring that turns into a cable with a plug. */
    private fun plug(c: ArtCanvas, x: Float, y: Float) = c.at(x, y, 1f) {
        arc(-19f, -19f, 19f, 19f, 248f, 337f, stroke(PAINT, 3.6f, cap = Cap.BUTT))
        rotate(45f)
        rect(-18.6f, -1.8f, -5f, 1.8f, fill(PAINT))
        rect(-6f, -5f, 1f, 5f, fill(PAINT)); rect(1f, -6.5f, 4f, 6.5f, fill(PAINT))
        rect(4f, -4.6f, 11f, -2f, fill(PAINT)); rect(4f, 2f, 11f, 4.6f, fill(PAINT))
    }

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
            "2.1.1", "2.1.2", "2.1.3", "2.1.4", "2.1.5", "2.1.6" -> {
                val k = n.last() - '0'
                rect(42f, 8f, 118f, 79f, fill(if (dark) 0xFF7C7A76 else 0xFFB9B3A8), radius = 1.5f)
                rect(42f, 8f, 118f, 13f, fill(if (dark) 0xFF8D8A84 else 0xFFCBC5BA), radius = 1.5f)
                panel(this, 60f, 18f, 100f, 78f, if (k > 3) RED else BLACK, if (k > 3) YELLOW else PAINT, (k - 1) % 3)
            }
            "2.2.1", "2.2.2" -> {
                val concrete = if (dark) 0xFF6E6B66 else 0xFFA29C92
                rect(0f, 6f, W, 28f, fill(if (dark) 0xFF7C7A76 else 0xFFB9B3A8))
                if (n == "2.2.1") stripesBox(this, 0f, 28f, W, 42f, BLACK, PAINT) else stripesBox(this, 0f, 28f, W, 42f, RED, YELLOW)
                rect(10f, 42f, 22f, 78f, fill(concrete)); rect(138f, 42f, 150f, 78f, fill(concrete))
            }
            "2.3.1", "2.3.2", "2.3.3" -> {
                val (code, lean) = when (n) { "2.3.1" -> "4.7" to 0; "2.3.2" -> "4.9" to 1; else -> "4.8" to 2 }
                panel(this, 62f, 42f, 98f, 79f, RED, PAINT, lean)
                layer {
                    translate(61f, 3f); scale(0.38f)
                    RoadSigns.draw(object : ArtCanvas by this { override val width = 100f; override val height = 100f }, code)
                }
            }
            "2.4" -> for (x in listOf(50f, 110f)) {
                layer {
                    clip(ArtPath.roundRect(x - 14f, 18f, x + 14f, 82f, 3f))
                    for (k in 0..5) rect(x - 14f, 18f + k * 11f, x + 14f, 29f + k * 11f, fill(if (k % 2 == 0) BLACK else PAINT))
                    rect(x - 14f, 18f, x - 9f, 84f, fill(0xFF000000, 0.14f)); rect(x + 9f, 18f, x + 14f, 84f, fill(0xFF000000, 0.14f))
                }
                oval(x - 14f, 14f, x + 14f, 23f, fill(0xFF34373D))
            }
            "2.5.1", "2.5.2" -> {
                val lean = if (n == "2.5.1") 8f else -8f
                for (x in listOf(36f, 80f, 124f)) {
                    rect(x - 9f, 18f, x + 9f, 84f, fill(PAINT), radius = 1.5f)
                    path(ArtPath.roundedPolygon(0f, x - 9f, 36f - lean, x + 9f, 36f + lean, x + 9f, 56f + lean, x - 9f, 56f - lean), fill(BLACK))
                    rect(x - 2.6f, 40f, x + 2.6f, 52f, fill(0xFFF08A1C), radius = 0.8f)
                }
            }
            "2.6" -> {
                rect(0f, 66f, W, 70f, fill(if (dark) 0xFF4A4F57 else 0xFF6E757E))
                var x = 0f; var i = 0
                while (x < W) { rect(x, 70f, x + 20f, 80f, fill(if (i % 2 == 0) BLACK else PAINT)); x += 20f; i++ }
            }
        }
    }

    /** Upright stripes of 2.2.1 and 2.2.2. */
    private fun stripesBox(c: ArtCanvas, l: Float, t: Float, r: Float, b: Float, a: Long, bColor: Long, step: Float = 10f) = with(c) {
        rect(l, t, r, b, fill(bColor))
        var x = l
        while (x < r) { rect(x, t, x + step, b, fill(a)); x += step * 2 }
    }

    /** Panel of 2.1 and 2.3: stripes going down to the right (0), chevrons pointing up (1), stripes going down to the left (2). */
    private fun panel(c: ArtCanvas, l: Float, t: Float, r: Float, b: Float, stripe: Long, base: Long, kind: Int) = with(c) {
        rect(l, t, r, b, fill(base))
        layer {
            clip(ArtPath.roundRect(l, t, r, b, 0f))
            val step = 9f
            val mid = (l + r) / 2
            val drop = if (kind == 1) (r - l) / 2 * 0.8f else (r - l) * 0.8f
            var y = t - drop - step
            while (y < b + step) {
                val p = when (kind) {
                    0 -> ArtPath.roundedPolygon(0f, l, y, r, y + drop, r, y + drop + step, l, y + step)
                    1 -> ArtPath.roundedPolygon(0f, l, y + drop, mid, y, r, y + drop, r, y + drop + step, mid, y + step, l, y + drop + step)
                    else -> ArtPath.roundedPolygon(0f, r, y, l, y + drop, l, y + drop + step, r, y + step)
                }
                path(p, fill(stripe)); y += step * 2
            }
        }
        rect(l, t, r, b, stroke(0xFF2A2D33, 1.6f, roundJoin = false))
    }
}
