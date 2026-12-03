package com.znaky.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyTheme

/**
 * The one bottom sheet of the app. Its height is capped at 88% of the screen and the content scrolls
 * inside that fixed frame, so the sheet no longer jumps when a long page is dragged up, and there is
 * no half-open state to snap to. Pass content that does not scroll on its own.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZSheet(onDismiss: () -> Unit, containerColor: Color? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = ZnakyTheme.colors
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.88f).dp
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = containerColor ?: c.surface,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = maxHeight).verticalScroll(rememberScrollState()).navigationBarsPadding(),
            content = content,
        )
    }
}
