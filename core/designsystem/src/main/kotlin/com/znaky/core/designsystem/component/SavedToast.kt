package com.znaky.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import kotlinx.coroutines.delay

/**
 * One toast for the whole app: it appears whenever something is added to or removed from «Збережене».
 * Call [show] with the new saved state; draw it with [SavedToastHost] at the bottom of the screen.
 */
@Stable
class SavedToastState {
    internal var visible by mutableStateOf(false)
    internal var saved by mutableStateOf(true)
    internal var stamp by mutableIntStateOf(0)

    fun show(saved: Boolean) {
        this.saved = saved
        visible = true
        stamp++
    }
}

@Composable
fun rememberSavedToastState(): SavedToastState = remember { SavedToastState() }

@Composable
fun SavedToastHost(state: SavedToastState, modifier: Modifier = Modifier) {
    LaunchedEffect(state.stamp) {
        if (state.stamp > 0) {
            delay(2000)
            state.visible = false
        }
    }
    val c = ZnakyTheme.colors
    val added = state.saved
    // A fixed dark pill reads well on both themes; the badge says what happened.
    val pill = if (c.isDark) Color(0xFF3A342F) else Color(0xFF26303C)
    val badge = if (added) c.accent else Color(0x33FFFFFF)
    val badgeInk = if (added) Color(0xFF3A2A1F) else Color.White
    AnimatedVisibility(
        visible = state.visible,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
        exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 },
        modifier = modifier.navigationBarsPadding().padding(bottom = 96.dp),
    ) {
        Row(
            Modifier
                .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
                .clip(RoundedCornerShape(18.dp))
                .background(pill)
                .padding(start = 8.dp, end = 18.dp, top = 8.dp, bottom = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(badge), contentAlignment = Alignment.Center) {
                Icon(
                    if (added) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = null, tint = badgeInk, modifier = Modifier.size(18.dp),
                )
            }
            Text(
                if (added) "Додано до збереженого" else "Прибрано зі збереженого",
                style = ZnakyType.bodyStrong,
                color = Color.White,
            )
        }
    }
}
