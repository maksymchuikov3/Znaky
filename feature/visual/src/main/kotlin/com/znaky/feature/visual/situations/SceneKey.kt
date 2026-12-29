package com.znaky.feature.visual.situations

import com.znaky.core.art.Situations3D
import com.znaky.core.art.Traffic3D
import kotlin.math.abs

/**
 * The one thing in a scene that decides who goes: the traffic officer, the sign on the red car's
 * road or its traffic light. Shown under the scene, before the answer, as «how to read» it:
 * what it is and what it shows, never who goes first.
 */
internal sealed class SceneKey {
    /** [pose] is OfficerScheme's «sides» / «forward» / «up»; [side] is the approach of the red car in its letters. */
    data class Officer(val pose: String, val side: Char, val sideText: String) : SceneKey()
    /** [second]: what hangs under the sign on the same post, another sign or the plate 7.8 («main:…»). */
    data class Sign(val code: String, val second: String? = null) : SceneKey() {
        val plate get() = second?.startsWith("main:") == true
    }
    data class Light(val light: Traffic3D.Light) : SceneKey()
    /** A crossroads with no priority signs and no lights. */
    data object Equal : SceneKey()

    companion object {
        fun of(s: Situations3D.Situation): SceneKey? {
            s.right.play.actors.firstOrNull { it.kind.officer }?.let { o ->
                val pose = when (o.kind) {
                    Traffic3D.Kind.OFFICER_FORWARD -> "forward"
                    Traffic3D.Kind.OFFICER_UP -> "up"
                    else -> "sides"
                }
                val head = s.title.substringBefore(" · ")
                val (side, text) = when {
                    "правим боком" in head -> 'W' to "до червоного правим боком"
                    "лівим боком" in head -> 'E' to "до червоного лівим боком"
                    "грудьми" in head -> 'S' to "до червоного грудьми"
                    "спиною" in head -> 'N' to "до червоного спиною"
                    else -> 'S' to ""
                }
                return Officer(pose, side, text)
            }
            // The red car comes from the south: its sign and its light face south (towards +z).
            fun facesRed(facing: Float, z: Float) = abs(facing) < 1f && z > 0f
            s.stage.lights.firstOrNull { facesRed(it.facing, it.z) }?.let { return Light(it.light) }
            redSign(s)?.let { return Sign(it.code, it.second) }
            return if (s.stage.layout == Traffic3D.Layout.CROSS && (s.topic == Situations3D.Topic.EQUAL || s.topic == Situations3D.Topic.TRAM)) Equal else null
        }
    }
}

/** The post with the sign for the red car: on its side of a crossroads, or ahead on a straight road. */
private fun redSign(s: Situations3D.Situation): Traffic3D.SignPost? =
    s.stage.signs.filter { abs(it.facing) < 1f && (it.z > 0f || s.stage.layout == Traffic3D.Layout.ROAD) }.minByOrNull { it.z }

/**
 * The circle on screen around the detail that decides who goes, for step 1 of the breakdown: the emergency vehicle,
 * the officer, the light or the sign of the red car; without them the road user to give way to.
 */
internal fun keySpot(s: Situations3D.Situation, version: Situations3D.Version, t: Float, cam: Traffic3D.Camera, width: Float, height: Float): FloatArray? {
    val actors = version.play.actors
    fun actor(i: Int) = if (i < 0) null else Traffic3D.actorSpot(version.play, i, t, cam, width, height)
    actor(actors.indexOfFirst { it.beacon })?.let { return it }
    actor(actors.indexOfFirst { it.kind.officer })?.let { return it }
    // The red car comes from the south, see [SceneKey.of].
    val post = when (SceneKey.of(s)) {
        is SceneKey.Light -> s.stage.lights.firstOrNull { abs(it.facing) < 1f && it.z > 0f }?.let { Traffic3D.postSpot(it.x, it.z, cam, width, height) }
        is SceneKey.Sign -> redSign(s)?.let { Traffic3D.signSpot(it, cam, width, height) }
        else -> null
    }
    post?.let { return it }
    actor(actors.indexOfFirst { it.kind == Traffic3D.Kind.PEDESTRIAN })?.let { return it }
    // «Якщо не пропустити автобус»: the crash names whom the red car has to let go.
    val named = s.crash.cues.first().text.lowercase()
    val others = actors.indices.filter { actors[it].id != "me" }
    return others.sortedBy { if (actors[it].label.lowercase().take(5) in named) 0 else 1 }.firstNotNullOfOrNull(::actor)
}

/** The name of a step after its number: the detail first, then who goes where. */
internal fun stepName(step: Int): String? = when (step) { 0 -> "Важлива деталь"; 1 -> "Траєкторія"; else -> null }

internal fun SceneKey.title(): String = when (this) {
    is SceneKey.Officer -> "Регулювальник"
    is SceneKey.Sign -> "Знак ${code} «${signName(code)}»"
    is SceneKey.Light -> "Світлофор"
    SceneKey.Equal -> "Рівнозначне перехрестя"
}

internal fun SceneKey.subtitle(): String = when (this) {
    is SceneKey.Officer -> listOf(poseName(pose), sideText).filter { it.isNotEmpty() }.joinToString(" · ")
    is SceneKey.Sign -> when {
        plate -> "На дорозі червоного, з табличкою 7.8 «Напрямок головної дороги»"
        second != null -> "На дорозі червоного, разом зі знаком $second «${signName(second)}»"
        else -> "На дорозі червоного"
    }
    is SceneKey.Light -> "Червоному: ${lightName(light)}"
    SceneKey.Equal -> "Знаків пріоритету і світлофора немає"
}

internal fun poseName(pose: String) = when (pose) {
    "forward" -> "Права рука витягнута вперед"
    "up" -> "Рука піднята вгору"
    else -> "Руки витягнуті в сторони"
}

internal fun lightName(l: Traffic3D.Light) = when (l) {
    Traffic3D.Light.GREEN -> "зелений сигнал"
    Traffic3D.Light.RED -> "червоний сигнал"
    Traffic3D.Light.YELLOW -> "жовтий сигнал"
    Traffic3D.Light.FLASH_YELLOW -> "миготливий жовтий"
}

/** Names of the signs the scenes use (ПДР, розділ 33). */
internal fun signName(code: String) = when (code) {
    "2.1" -> "Дати дорогу"
    "2.2" -> "Проїзд без зупинки заборонено"
    "2.3" -> "Головна дорога"
    "2.4" -> "Кінець головної дороги"
    "4.10" -> "Круговий рух"
    "5.38.1", "5.38.2" -> "Пішохідний перехід"
    else -> ""
}
