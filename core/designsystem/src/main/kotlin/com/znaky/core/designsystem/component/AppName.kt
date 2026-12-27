package com.znaky.core.designsystem.component

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

/** The name of the app as the learner sees it: Cyrillic only, one space. The launcher label is app_name in :app. */
const val APP_NAME = "Старт ПДР"

/** Colour of «ПДР» in the logo: mint on dark, a deeper shade of it on light, where mint cannot be read. */
fun appNameAccent(dark: Boolean): Color = if (dark) Color(0xFF7FE8D2) else Color(0xFF0B6B5D)

/**
 * The name on one line. With a large phone font on a narrow screen it gets smaller instead of being cut or wrapped.
 * [accent] colours «ПДР» where the name is a logo; without it the whole name has [color].
 */
@Composable
fun AppName(style: TextStyle, color: Color, modifier: Modifier = Modifier, accent: Color = color) {
    val name = buildAnnotatedString {
        append(APP_NAME.substringBefore(' ') + " ")
        withStyle(SpanStyle(color = accent)) { append(APP_NAME.substringAfter(' ')) }
    }
    BasicText(
        name,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = style.fontSize, stepSize = 1.sp),
    )
}
