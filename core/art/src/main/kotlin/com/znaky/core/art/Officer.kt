package com.znaky.core.art

import kotlin.math.sin

/** The traffic officer, front view, drawn in a 70 × 110 box scaled to the canvas. */
object Officer {
    private const val UNIFORM = 0xFF243246
    private const val UNIFORM_DARK = 0xFF19222F
    private const val VEST = 0xFFD4F03C
    private const val VEST_DARK = 0xFFB5D12A
    private const val REFLECT = 0xFFE4E8EE
    private const val SKIN = 0xFFF0C6A0
    private const val WHITE = 0xFFFFFFFF

    /** [armsOut]: both arms to the sides; otherwise the right arm points forward. [t] animates the baton. */
    fun draw(c: ArtCanvas, armsOut: Boolean, t: Float) = c.layer {
        val s = minOf(c.width / 70f, c.height / 110f)
        translate((c.width - 70f * s) / 2, (c.height - 110f * s) / 2)
        scale(s)
        val cx = 35f
        oval(17f, 101f, 53f, 108f, fill(0xFF000000, 0.25f))
        // Legs and shoes.
        rect(26.5f, 62f, 34.2f, 103f, fill(linear(0f, 62f, 0f, 103f, UNIFORM, UNIFORM_DARK)), radius = 3f)
        rect(35.8f, 62f, 43.5f, 103f, fill(linear(0f, 62f, 0f, 103f, UNIFORM, UNIFORM_DARK)), radius = 3f)
        rect(25f, 100f, 34.6f, 105f, fill(0xFF0E1218), radius = 2.4f)
        rect(35.4f, 100f, 45f, 105f, fill(0xFF0E1218), radius = 2.4f)
        // Arms behind the torso when lowered.
        if (!armsOut) {
            arm(this, 22.5f, 31f, 18.5f, 64f, 6.2f)
        }
        // Torso: uniform under a high-visibility vest with reflective stripes.
        path(ArtPath.roundedPolygon(5f, 22f, 27f, 48f, 27f, 47f, 66f, 23f, 66f), fill(linear(22f, 0f, 48f, 0f, VEST_DARK, VEST, VEST_DARK)))
        rect(23f, 46f, 47f, 49.5f, fill(REFLECT))
        rect(23.2f, 55f, 46.8f, 58.5f, fill(REFLECT))
        line(cx, 28f, cx, 66f, stroke(VEST_DARK, 0.8f))
        path(ArtPath.svg("M30 27 L35 35 L40 27 Z"), fill(UNIFORM))
        rect(29f, 25f, 41f, 29f, fill(UNIFORM), radius = 2f)
        // Head and cap with a white top and black peak.
        rect(32f, 20f, 38f, 26f, fill(Ink.shade(SKIN, 0.9f)))
        circle(cx, 16f, 7.2f, fill(SKIN))
        circle(32.4f, 16.5f, 0.8f, fill(0xFF2B2B2B)); circle(37.6f, 16.5f, 0.8f, fill(0xFF2B2B2B))
        path(ArtPath.svg("M32.6 20 Q35 21.6 37.4 20"), stroke(0xFF9C5B4A, 0.8f))
        path(ArtPath.svg("M26.5 11.5 Q27 3.6 35 3.4 Q43 3.6 43.5 11.5 Z"), fill(WHITE))
        rect(26.6f, 9.6f, 43.4f, 12.4f, fill(UNIFORM), radius = 0.8f)
        path(ArtPath.svg("M28 12.2 Q35 15.4 42 12.2 L42 13 Q35 16.2 28 13 Z"), fill(0xFF0E1218))
        circle(cx, 10.8f, 1.1f, fill(0xFFF2C14E))
        if (armsOut) {
            arm(this, 23f, 31f, 1.5f, 31f, 6.2f)
            arm(this, 47f, 31f, 68.5f, 31f, 6.2f)
            baton(this, 68.5f, 31f, 0f)
        } else {
            // Right arm (viewer's left) comes towards us, foreshortened; the baton nods a little.
            val nod = 5f * sin(t * 12f)
            arm(this, 23f, 31f, 15f, 40f, 7.6f)
            layer { rotate(nod, 15f, 40f); baton(this, 15f, 40f, 115f) }
        }
        if (!armsOut) arm(this, 47f, 31f, 51.5f, 64f, 6.2f, glove = true)
    }

    /** Poses of the front-view figure: the signals of ПДР 8.8–8.9. */
    val poses = listOf("sides", "down", "chest", "forward", "up", "stop", "whistle", "disc")

    /** The side the figure is seen from: LEFT is what stands on the officer's left hand, so he faces the viewer's left. */
    enum class View { FRONT, BACK, LEFT, RIGHT }

    /**
     * The officer facing us in one of [poses]: «sides» arms out, «down» arms lowered, «chest» right arm
     * bent before the chest, «forward» right arm towards us, «up» right arm raised, «stop» pointing a
     * stop disc at a vehicle, «whistle» blowing the whistle, «disc» arms out with a disc instead of the baton.
     * [t] (0..1) nods the baton a little. [view] turns him; from the sides and the back only the poses of
     * ПДР 8.8 («sides», «down», «chest», «forward», «up») are drawn.
     */
    fun pose(c: ArtCanvas, pose: String, t: Float = 0f, view: View = View.FRONT) = c.layer {
        val s = minOf(c.width / 70f, c.height / 118f)
        translate((c.width - 70f * s) / 2, (c.height - 118f * s) / 2 + 8f * s)
        scale(s)
        val nod = 4f * sin(t * 6.283f)
        oval(17f, 101f, 53f, 108f, fill(0xFF000000, 0.22f))
        if (view == View.LEFT || view == View.RIGHT) {
            if (view == View.RIGHT) { translate(70f, 0f); scale(-1f, 1f) }
            profile(this, pose, nod, near = view == View.RIGHT)
            return@layer
        }
        val back = view == View.BACK
        if (back) { translate(70f, 0f); scale(-1f, 1f) }
        rect(26.5f, 62f, 34.2f, 103f, fill(linear(0f, 62f, 0f, 103f, UNIFORM, UNIFORM_DARK)), radius = 3f)
        rect(35.8f, 62f, 43.5f, 103f, fill(linear(0f, 62f, 0f, 103f, UNIFORM, UNIFORM_DARK)), radius = 3f)
        rect(25f, 100f, 34.6f, 105f, fill(0xFF0E1218), radius = 2.4f)
        rect(35.4f, 100f, 45f, 105f, fill(0xFF0E1218), radius = 2.4f)
        // Arms that hang behind the torso are drawn first.
        val leftDown = pose != "sides" && pose != "disc"
        if (pose == "down") arm(this, 22.5f, 31f, 18.5f, 64f, 6.2f)
        if (leftDown) arm(this, 47.5f, 31f, 51.5f, 64f, 6.2f)
        if (back) {
            // Arms in front of the chest are behind the torso from here.
            if (pose == "forward") {
                arm(this, 23f, 31f, 15f, 40f, 7f)
                layer { rotate(nod, 15f, 40f); baton(this, 15f, 40f, 160f) }
            }
            if (pose == "chest") arm(this, 21f, 45f, 32f, 42f, 6.2f, glove = false)
            torso(this, back = true)
        } else {
            torso(this)
        }
        when (if (back && pose == "forward") "" else if (back && pose == "chest") "chestBack" else pose) {
            "chestBack" -> arm(this, 23f, 31f, 21f, 45f, 6.2f, glove = false)
            "disc" -> {
                arm(this, 23f, 31f, 4f, 31f, 6.2f)
                arm(this, 47f, 31f, 66f, 31f, 6.2f)
                line(4f, 31f, 4f, 24f, stroke(0xFF14171C, 1.6f))
                disc(this, 4f, 19f)
            }
            "sides" -> {
                arm(this, 23f, 31f, 1.5f, 31f, 6.2f)
                arm(this, 47f, 31f, 68.5f, 31f, 6.2f)
                layer { rotate(nod, 1.5f, 31f); baton(this, 1.5f, 31f, 180f) }
            }
            "down" -> layer { rotate(nod, 18.5f, 64f); baton(this, 18.5f, 64f, 100f) }
            "chest" -> {
                arm(this, 23f, 31f, 21f, 45f, 6.2f, glove = false)
                arm(this, 21f, 45f, 40f, 40f, 6.2f)
                layer { rotate(nod, 40f, 40f); baton(this, 40f, 40f, -14f) }
            }
            "forward" -> {
                arm(this, 23f, 31f, 15f, 40f, 7.6f)
                layer { rotate(nod, 15f, 40f); baton(this, 15f, 40f, 115f) }
            }
            "up" -> {
                arm(this, 23f, 31f, 19f, 5f, 6.2f)
                layer { rotate(nod, 19f, 5f); baton(this, 19f, 5f, -96f) }
            }
            "stop" -> {
                arm(this, 23f, 31f, 6f, 44f, 6.2f)
                line(6f, 44f, 1.5f, 50f, stroke(0xFF14171C, 1.6f))
                disc(this, 0.5f, 52f)
            }
            "whistle" -> {
                arm(this, 23f, 31f, 22f, 40f, 6.2f, glove = false)
                arm(this, 22f, 40f, 32f, 20.5f, 6.2f)
                rect(32.5f, 19.5f, 38f, 22f, fill(0xFF8A9099), radius = 1f)
                for (k in 0..2) arc(37f + k * 3f, 14f - k * 1f, 43f + k * 4f, 22f + k * 1f, -50f, 60f, stroke(0xFF3F6FD1, 1f, alpha = 0.8f - k * 0.2f))
            }
        }
    }

    private fun disc(c: ArtCanvas, x: Float, y: Float) = with(c) {
        circle(x, y, 5.4f, fill(WHITE))
        circle(x, y, 4.2f, fill(0xFFD42A20))
        circle(x, y, 1.8f, fill(0xFFFF8A80))
    }

    /** The officer from the side, facing the picture's left. [near]: the right arm is on our side. */
    private fun profile(c: ArtCanvas, pose: String, nod: Float, near: Boolean) = with(c) {
        val legs = fill(linear(0f, 62f, 0f, 103f, UNIFORM, UNIFORM_DARK))
        val far = fill(linear(0f, 62f, 0f, 103f, UNIFORM_DARK, UNIFORM_DARK))
        rect(29f, 62f, 36.5f, 102f, far, radius = 3f)
        rect(25f, 99.6f, 36.5f, 104f, fill(0xFF0E1218), radius = 2.2f)
        rect(32.5f, 62f, 41f, 103f, legs, radius = 3f)
        rect(28.5f, 100f, 41.2f, 105f, fill(0xFF0E1218), radius = 2.4f)
        /** The right arm, which carries the signal; the left one simply hangs unless both go out. */
        fun right() {
            when (pose) {
                "forward" -> {
                    arm(this, 34.5f, 32f, 12f, 32f, 6.2f)
                    layer { rotate(nod, 12f, 32f); baton(this, 12f, 32f, 180f) }
                }
                "up" -> {
                    arm(this, 35f, 31f, 33.5f, 3f, 6.2f)
                    layer { rotate(nod, 33.5f, 3f); baton(this, 33.5f, 3f, -94f) }
                }
                "chest" -> {
                    arm(this, 35.5f, 31f, 33f, 45f, 6.2f, glove = false)
                    arm(this, 33f, 45f, 23f, 40f, 6f)
                }
                "down" -> {
                    arm(this, 35.5f, 31f, 34.5f, 64f, 6.2f)
                    layer { rotate(nod, 34.5f, 64f); baton(this, 34.5f, 64f, 100f) }
                }
            }
        }
        if (!near) right()
        // Torso in the vest, head with the peak to the left.
        path(ArtPath.roundedPolygon(5f, 28f, 27f, 42f, 27f, 43f, 66f, 27f, 66f), fill(linear(27f, 0f, 43f, 0f, VEST, VEST_DARK)))
        rect(27.2f, 46f, 42.8f, 49.5f, fill(REFLECT))
        rect(27f, 55f, 43f, 58.5f, fill(REFLECT))
        rect(30.5f, 24.5f, 40f, 28.5f, fill(UNIFORM), radius = 2f)
        rect(32.5f, 20f, 38.5f, 26f, fill(Ink.shade(SKIN, 0.9f)))
        circle(35f, 16f, 7.2f, fill(SKIN))
        path(ArtPath.svg("M28.4 14 L25.6 18 L28.6 18.6 Z"), fill(SKIN))
        path(ArtPath.svg("M37 11 L42.2 11 Q42.8 17 40 20.5 L37.6 18 Z"), fill(0xFF4A3527))
        circle(37f, 16.8f, 1.4f, fill(Ink.shade(SKIN, 0.9f)))
        circle(30.4f, 15.8f, 0.8f, fill(0xFF2B2B2B))
        path(ArtPath.svg("M29 20 L31.4 20"), stroke(0xFF9C5B4A, 0.8f))
        path(ArtPath.svg("M26.5 11.5 Q27 3.6 35 3.4 Q43 3.6 43.5 11.5 Z"), fill(WHITE))
        rect(26.8f, 9.6f, 43.4f, 12.4f, fill(UNIFORM), radius = 0.8f)
        path(ArtPath.svg("M28.6 11.6 L21.8 13.8 L22 14.8 L29 13 Z"), fill(0xFF0E1218))
        if (pose == "sides") {
            // Towards us, so the arm is almost only the glove (and the baton's end when it is the right one).
            circle(35.5f, 32.5f, 4.6f, fill(UNIFORM))
            circle(35.5f, 32.5f, 3.9f, fill(REFLECT))
            circle(35.5f, 32.5f, 3.5f, fill(WHITE))
            if (near) { circle(35.5f, 32.5f, 1.7f, fill(0xFF14171C)); circle(35.5f, 32.5f, 1f, fill(WHITE)) }
        } else if (!near) {
            arm(this, 35.5f, 31f, 35.5f, 64f, 6.2f)
        }
        if (near) right()
    }

    private fun torso(c: ArtCanvas, back: Boolean = false) = with(c) {
        val cx = 35f
        path(ArtPath.roundedPolygon(5f, 22f, 27f, 48f, 27f, 47f, 66f, 23f, 66f), fill(linear(22f, 0f, 48f, 0f, VEST_DARK, VEST, VEST_DARK)))
        rect(23f, 46f, 47f, 49.5f, fill(REFLECT))
        rect(23.2f, 55f, 46.8f, 58.5f, fill(REFLECT))
        line(cx, 28f, cx, 66f, stroke(VEST_DARK, 0.8f))
        if (!back) path(ArtPath.svg("M30 27 L35 35 L40 27 Z"), fill(UNIFORM))
        rect(29f, 25f, 41f, 29f, fill(UNIFORM), radius = 2f)
        rect(32f, 20f, 38f, 26f, fill(Ink.shade(SKIN, 0.9f)))
        circle(cx, 16f, 7.2f, fill(SKIN))
        if (back) {
            path(ArtPath.svg("M27.9 11 L42.1 11 Q42.6 18.5 39 21.4 L31 21.4 Q27.4 18.5 27.9 11 Z"), fill(0xFF4A3527))
            path(ArtPath.svg("M26.5 11.5 Q27 3.6 35 3.4 Q43 3.6 43.5 11.5 Z"), fill(WHITE))
            rect(26.6f, 9.6f, 43.4f, 12.4f, fill(UNIFORM), radius = 0.8f)
            return@with
        }
        circle(32.4f, 16.5f, 0.8f, fill(0xFF2B2B2B)); circle(37.6f, 16.5f, 0.8f, fill(0xFF2B2B2B))
        path(ArtPath.svg("M32.6 20 Q35 21.6 37.4 20"), stroke(0xFF9C5B4A, 0.8f))
        path(ArtPath.svg("M26.5 11.5 Q27 3.6 35 3.4 Q43 3.6 43.5 11.5 Z"), fill(WHITE))
        rect(26.6f, 9.6f, 43.4f, 12.4f, fill(UNIFORM), radius = 0.8f)
        path(ArtPath.svg("M28 12.2 Q35 15.4 42 12.2 L42 13 Q35 16.2 28 13 Z"), fill(0xFF0E1218))
        circle(cx, 10.8f, 1.1f, fill(0xFFF2C14E))
    }

    private fun arm(c: ArtCanvas, x0: Float, y0: Float, x1: Float, y1: Float, w: Float, glove: Boolean = true) = with(c) {
        line(x0, y0, x1, y1, stroke(UNIFORM, w))
        // Reflective cuff and white glove.
        val dx = x1 - x0; val dy = y1 - y0
        val len = kotlin.math.hypot(dx, dy)
        val k = (len - 4.5f) / len
        line(x0 + dx * k, y0 + dy * k, x0 + dx * (k + 0.06f), y0 + dy * (k + 0.06f), stroke(REFLECT, w, Cap.BUTT))
        if (glove) circle(x1, y1, w * 0.55f, fill(WHITE))
    }

    /** A black-and-white striped baton from the hand at ([x], [y]) at [deg] (0 = to the right, clockwise). */
    private fun baton(c: ArtCanvas, x: Float, y: Float, deg: Float) = c.layer {
        rotate(deg, x, y)
        rect(x - 0.5f, y - 1.3f, x + 11f, y + 1.3f, fill(WHITE), radius = 1.3f)
        for (i in 0..2) rect(x + 1.5f + i * 3.4f, y - 1.3f, x + 3.1f + i * 3.4f, y + 1.3f, fill(0xFF14171C))
        rect(x - 0.5f, y - 1.3f, x + 11f, y + 1.3f, stroke(0xFF000000, 0.3f, alpha = 0.4f), radius = 1.3f)
    }
}
