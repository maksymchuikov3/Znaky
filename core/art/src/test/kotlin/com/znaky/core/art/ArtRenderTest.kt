package com.znaky.core.art

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every illustration draws without errors and actually paints something. */
class ArtRenderTest {
    private fun painted(w: Float, h: Float, draw: (ArtCanvas) -> Unit): Float {
        val c = Java2DCanvas(w, h, density = 1f)
        draw(c)
        var n = 0
        for (y in 0 until c.image.height step 2) for (x in 0 until c.image.width step 2) if ((c.image.getRGB(x, y) ushr 24) > 0) n++
        return n / ((c.image.width / 2f) * (c.image.height / 2f))
    }

    @Test fun everySignOfSection33IsDrawn() {
        // Current edition: 1.1–1.41, 2.1–2.6, 3.1–3.45, 4.1–4.24, 5.1–5.96, 6.1–6.23, 7.1–7.30 with all sub-variants.
        assertEquals(369, RoadSigns.codes.size)
        listOf("1.3.2", "1.4.7", "1.41", "2.2", "3.45", "4.20.3", "4.24", "5.32.3", "5.67.3", "5.96.2", "6.7.7", "6.23", "7.6.7", "7.30").forEach { assertTrue(it, RoadSigns.has(it)) }
        RoadSigns.codes.forEach { code ->
            assertTrue("sign $code is empty", painted(120f, 120f) { RoadSigns.draw(it, code) } > 0.15f)
        }
    }

    @Test fun officialArtworkIsUsedForSignsThatHaveIt() {
        assertEquals(368, OfficialSigns.codes.size) // all but 7.30
        OfficialSigns.codes.forEach { assertTrue("unknown official sign $it", RoadSigns.has(it)) }
        listOf("1.4.4", "1.27", "1.29", "1.30", "2.3", "3.1", "4.18", "5.40.2", "7.29.1").forEach { assertTrue(it, OfficialSigns.has(it)) }
    }

    @Test fun markingsCoverTheirTile() {
        Markings.numbers.forEach { n ->
            listOf(false, true).forEach { dark -> assertTrue(painted(160f, 96f) { Markings.draw(it, n, dark) } > 0.99f) }
        }
    }

    @Test fun streetSceneAndCarsDraw() {
        listOf(false, true).forEach { dark ->
            assertTrue(painted(300f, 300f) { c ->
                Street.crossroads(c, dark, zebra = true)
                Street.car(c, 54.5f, 80f, 0f, 0xFF2F6DB5)
                Street.trafficLight(c, 62f, 63f, 2)
                Street.mainRoadSign(c, 64f, 72f)
            } > 0.99f)
        }
    }

    @Test fun everySituationIn3dDrawsFromEveryView() {
        assertTrue(Situations3D.all.size >= 200)
        assertEquals(Situations3D.all.size, Situations3D.all.map { it.id }.toSet().size)
        Situations3D.all.forEach { s ->
            assertTrue(s.id, s.correct in s.answers.indices)
            assertTrue(s.id, s.right.cues.isNotEmpty() && s.crash.cues.isNotEmpty())
            assertTrue(s.id, s.crash.play.crash != null)
            assertEquals(s, Situations3D.fromBookmark(s.bookmarkId))
            Traffic3D.View.entries.forEach { view ->
                listOf(s.right, s.crash).forEach { v ->
                    for (k in if (s.id.startsWith("x-")) 0..4 step 2 else 0..4) {
                        val t = v.play.duration * k / 4f
                        assertTrue("${s.id} $view $t", painted(358f, 250f) { Traffic3D.draw(it, s.stage, v.play, t, Traffic3D.camera(s.stage, view), dark = k % 2 == 0, paths = true, blinkPhase = 0.3f) } > 0.99f)
                    }
                }
            }
        }
    }

    @Test fun officerDrawsInBothPoses() {
        assertTrue(painted(70f, 110f) { Officer.draw(it, armsOut = true, t = 0f) } > 0.2f)
        assertTrue(painted(70f, 110f) { Officer.draw(it, armsOut = false, t = 0.7f) } > 0.2f)
    }

    @Test fun officerPosesAndSchemesDraw() {
        Officer.poses.forEach { pose ->
            listOf(0f, 0.6f).forEach { t -> assertTrue(pose, painted(70f, 118f) { Officer.pose(it, pose, t) } > 0.15f) }
            listOf(false, true).forEach { dark ->
                assertTrue(pose, painted(100f, 100f) { OfficerScheme.draw(it, pose, dark = dark) } > 0.99f)
                assertTrue(pose, painted(100f, 100f) { OfficerScheme.draw(it, pose, focus = "W", answers = false, dark = dark) } > 0.99f)
            }
        }
        // Arms out: straight and right from the sides, nothing from the chest or the back.
        Officer.poses.take(5).forEach { pose ->
            Officer.View.entries.forEach { v -> assertTrue("$pose $v", painted(70f, 118f) { Officer.pose(it, pose, view = v) } > 0.1f) }
        }
        assertEquals("S", OfficerScheme.allowedTram("sides", 'E'))
        assertEquals("L", OfficerScheme.allowedTram("forward", 'E'))
        assertEquals("R", OfficerScheme.allowedTram("forward", 'S'))
        assertEquals("", OfficerScheme.allowedTram("forward", 'W'))
        listOf("sides", "forward", "up").forEach { pose ->
            assertTrue(painted(100f, 100f) { OfficerScheme.draw(it, pose, tram = true) } > 0.99f)
            assertTrue(painted(100f, 100f) { OfficerScheme.draw(it, pose, "", walkers = true) } > 0.99f)
        }
        assertEquals("SR", OfficerScheme.allowed("sides", 'W'))
        assertEquals("", OfficerScheme.allowed("sides", 'S'))
    }

    @Test fun firstAidPicturesDraw() {
        FirstAid.keys.forEach { key ->
            listOf(false, true).forEach { dark -> assertTrue(key, painted(160f, 120f) { FirstAid.draw(it, key, dark) } > 0.03f) }
        }
    }

    @Test fun carScenesDrawAcrossTheLoop() {
        CarScenes.Kind.entries.forEach { kind ->
            for (i in 0..10) assertTrue("$kind at ${i / 10f}", painted(358f, 250f) { CarScenes.draw(it, kind, i / 10f, dark = i % 2 == 0) } > 0.05f)
        }
    }

    @Test fun car3dRendersFromEveryAngle() {
        Car3D.Kind.entries.forEach { kind ->
            val r = Car3D.Renderer(Car3D.build(kind))
            Car3D.View.entries.forEach { view ->
                for (yaw in 0 until 360 step 45) assertTrue(painted(300f, 260f) { r.draw(it, yaw.toFloat(), if (view == Car3D.View.SCHEME) -88f else -22f, view) } > 0.08f)
            }
        }
    }

    @Test fun courseScenesDrawAcrossTheLoop() {
        CourseScenes.Kind.entries.forEach { kind ->
            for (i in 0..10) assertTrue("$kind at ${i / 10f}", painted(358f, 250f) { CourseScenes.draw(it, kind, i / 10f, dark = i % 2 == 0) } > 0.05f)
        }
    }

    @Test fun anatomyModelsRenderWithAMarkerPerPart() {
        Anatomy3D.Kind.entries.forEach { kind ->
            val model = Anatomy3D.build(kind) { 0xFF2F7DE1 }
            assertTrue("$kind has ${model.anchors.size} markers", model.anchors.size >= 18)
            val r = Car3D.Renderer(model.mesh)
            for (yaw in 0 until 360 step 60) assertTrue("$kind at $yaw", painted(300f, 260f) { r.draw(it, yaw.toFloat(), -16f, Car3D.View.X_RAY, shellAlpha = 0.4f) } > 0.03f)
        }
    }

    @Test fun svgParserHandlesRelativeAndArcCommands() {
        val p = ArtPath.svg("M10 10 h20 v20 l-20 0 z m40 0 a10 10 0 0 1 20 0 q5 5 10 0 c1 1 2 2 3 3")
        val verbs = ArrayList<String>()
        var end = 0f to 0f
        p.replay(object : ArtPath.PathSink {
            override fun moveTo(x: Float, y: Float) { verbs += "M"; end = x to y }
            override fun lineTo(x: Float, y: Float) { verbs += "L"; end = x to y }
            override fun quadTo(x1: Float, y1: Float, x: Float, y: Float) { verbs += "Q"; end = x to y }
            override fun cubicTo(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) { verbs += "C"; end = x to y }
            override fun close() { verbs += "Z" }
        })
        assertEquals(listOf("M", "L", "L", "L", "Z", "M"), verbs.take(6))
        assertEquals(83f, end.first, 0.01f)
        assertEquals(13f, end.second, 0.01f)
    }
}
