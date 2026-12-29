package com.znaky.core.model

/**
 * What decides the answer on the photo of a question: marked after the answer and only when asked for.
 * The photo itself stays the official original; the mark is drawn over it.
 */
data class KeyDetail(
    val questionId: String,
    /** The centre and the radius of the mark; shares of the width and the height, the radius of the width. */
    val x: Float,
    val y: Float,
    val radius: Float,
    /** «суцільна лінія» */
    val title: String,
    /** «34.1» and its sentence, word for word. */
    val point: String,
    val quote: String,
    /** A driving instructor has confirmed the detail and the point; until then the app does not show it. */
    val checked: Boolean,
)

object KeyDetails {
    val all = listOf(
        KeyDetail("o-14-52", 0.325f, 0.87f, 0.075f, "суцільна лінія", "34.1", "Лінії 1.1 і 1.3 перетинати забороняється.", checked = false),
    )

    fun of(questionId: String): KeyDetail? = all.firstOrNull { it.questionId == questionId && it.checked }
}
