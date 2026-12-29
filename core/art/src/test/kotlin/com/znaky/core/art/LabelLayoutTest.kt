package com.znaky.core.art

import org.junit.Assert.assertTrue
import org.junit.Test

/** Labels on the 3D situations must not cover another vehicle or another label. */
class LabelLayoutTest {
    private fun overlap(a: FloatArray, b: FloatArray): Float {
        val w = minOf(a[2], b[2]) - maxOf(a[0], b[0]); val h = minOf(a[3], b[3]) - maxOf(a[1], b[1])
        return if (w > 0f && h > 0f) w * h else 0f
    }

    @Test fun labelsStayClear() {
        val w = 328f; val h = 236f
        var frames = 0
        val bad = ArrayList<String>()
        for (s in Situations3D.all) for (view in Traffic3D.View.entries) for (k in 1..3) {
            val play = s.right.play
            val t = play.duration * k / 4f
            val (boxes, labels) = Traffic3D.labelLayout(play, t, Traffic3D.camera(s.stage, view, play), w, h)
            frames++
            val issue = labels.withIndex().any { (i, l) ->
                val area = (l.rect[2] - l.rect[0]) * (l.rect[3] - l.rect[1])
                boxes.any { b -> overlap(l.rect, b) > area * 0.2f } ||
                    labels.drop(i + 1).any { o -> overlap(l.rect, o.rect) > 4f } ||
                    l.rect[0] < 0f || l.rect[1] < 0f || l.rect[2] > w || l.rect[3] > h
            }
            if (issue) bad += "${s.id} $view t=$t"
        }
        println("label layout: ${bad.size} of $frames frames with overlaps: ${bad.take(10)}")
        // A few frames in dense traffic may stay tight; the rest must be clean.
        assertTrue("${bad.size} of $frames frames: ${bad.take(10)}", bad.size <= frames / 200)
    }

    /** Number badges: never on top of each other, inside the picture, numbered like the legend. */
    @Test fun pinsStayClear() {
        val w = 342f; val h = 236f
        var frames = 0
        val bad = ArrayList<String>()
        for (s in Situations3D.all) for (view in Traffic3D.View.entries) for (k in 0..3) {
            val play = s.right.play
            val t = play.duration * k / 4f
            val pins = Traffic3D.pinLayout(play, t, Traffic3D.camera(s.stage, view, play), w, h, s.stage.signs)
            frames++
            val issue = pins.withIndex().any { (i, p) ->
                pins.drop(i + 1).any { o -> overlap(p.rect, o.rect) > 2f } ||
                    p.rect[0] < 0f || p.rect[1] < 0f || p.rect[2] > w || p.rect[3] > h
            }
            if (issue) bad += "${s.id} $view t=$t"
        }
        println("pins: ${bad.size} of $frames frames with overlaps: ${bad.take(10)}")
        assertTrue("${bad.size} of $frames frames: ${bad.take(10)}", bad.size <= frames / 200)
        val legend = Situations3D.all.first().legend
        val play = Situations3D.all.first().right.play
        play.actors.forEachIndexed { i, a -> if (a.labelled) assertTrue(legend[Traffic3D.pinNumber(play, i) - 1].first == a.label) }
    }

    /** Signs that face the viewer are large enough to read, whole and clear of the vehicles. */
    @Test fun signsAreLargeAndClear() {
        val w = 361f; val h = 236f
        var frames = 0
        val bad = ArrayList<String>()
        for (s in Situations3D.all) if (s.stage.signs.isNotEmpty()) for (view in Traffic3D.View.entries) for (k in 0..6) {
            val play = s.right.play
            val t = Traffic3D.lastFullFrame(s.stage, play) * k / 6f
            val (signs, cars) = Traffic3D.signLayout(s.stage, play, t, Traffic3D.camera(s.stage, view, play), w, h)
            val seen = signs.filter { it[2] > 0f && it[0] < w && it[3] > 0f && it[1] < h }
            frames++
            seen.forEach { assertTrue("${s.id} $view: ${it[2] - it[0]}", it[2] - it[0] >= w * 0.08f) }
            val hidden = seen.any { r -> cars.any { overlap(r, it) > minOf((it[2] - it[0]) * (it[3] - it[1]), (r[2] - r[0]) * (r[3] - r[1])) * 0.25f } }
            val cut = seen.any { it[0] < 0f || it[1] < 0f || it[2] > w || it[3] > h }
            if (hidden || cut) bad += "${s.id} $view k=$k ${if (cut) "cut" else "over"}"
        }
        println("signs: ${bad.size} of $frames: ${bad.groupingBy { it.substringAfter(' ').substringBefore(" k") + it.takeLast(4) }.eachCount()} ${bad.take(12)}")
        assertTrue("${bad.size} of $frames frames: ${bad.take(10)}", bad.size <= frames / 100)
    }
}
