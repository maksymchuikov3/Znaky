package com.znaky.feature.car

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pictures in the flat «схема» style (rendered by tools/art/anatomy-schema from the «Огляд ТЗ» model).
 * They sit on the same soft card in «Будова» and in the «Огляд ТЗ» cards.
 */
internal object SchemaArt {
    /** Group colours of the pictures, the same as in the web scene (light, dark). */
    private val Hues = mapOf(
        "orange" to (0xFFF2A673 to 0xFFE79A68),
        "purple" to (0xFFA894E6 to 0xFF9D8BE0),
        "blue" to (0xFF7FA4EA to 0xFF7499E0),
        "red" to (0xFFEE8F98 to 0xFFE2848E),
        "yellow" to (0xFFEAC766 to 0xFFDDBB5C),
        "green" to (0xFF84CDA2 to 0xFF78C196),
        "none" to (0xFFB6BDC9 to 0xFF6B7383),
    )

    fun hue(name: String, dark: Boolean): Color {
        val (l, d) = Hues[name] ?: Hues.getValue("none")
        return Color(if (dark) d else l)
    }

    fun card(dark: Boolean): Brush =
        Brush.verticalGradient(if (dark) listOf(Color(0xFF1C2733), Color(0xFF101820)) else listOf(Color(0xFFFFFFFF), Color(0xFFE9EEF5)))
}

/** Decodes a picture from assets off the main thread; null while loading or when it is missing. */
@Composable
internal fun rememberAssetImage(path: String): ImageBitmap? {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
        }
    }
    return image
}
