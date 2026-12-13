package com.znaky.core.designsystem.component

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.designsystem.theme.ZnakyTheme
import kotlinx.coroutines.delay

/** A short notice in the same dark pill as [SavedToastHost], with a Phosphor icon. */
@Stable
class NoticeToastState {
    internal var visible by mutableStateOf(false)
    internal var text by mutableStateOf("")
    @DrawableRes internal var icon by mutableIntStateOf(0)
    internal var stamp by mutableIntStateOf(0)

    fun show(text: String, @DrawableRes icon: Int) {
        this.text = text
        this.icon = icon
        visible = true
        stamp++
    }
}

@Composable
fun rememberNoticeToastState(): NoticeToastState = remember { NoticeToastState() }

@Composable
fun NoticeToastHost(state: NoticeToastState, modifier: Modifier = Modifier) {
    LaunchedEffect(state.stamp) {
        if (state.stamp > 0) {
            delay(3500)
            state.visible = false
        }
    }
    val c = ZnakyTheme.colors
    val pill = if (c.isDark) Color(0xFF3A342F) else Color(0xFF26303C)
    AnimatedVisibility(
        visible = state.visible,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 },
        exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 },
        modifier = modifier.navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 96.dp),
    ) {
        Row(
            Modifier
                .widthIn(max = 420.dp)
                .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
                .clip(RoundedCornerShape(18.dp))
                .background(pill)
                .padding(start = 8.dp, end = 18.dp, top = 8.dp, bottom = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.icon != 0) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) {
                    Icon(painterResource(state.icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            Text(state.text, style = ZnakyType.subhead, color = Color.White)
        }
    }
}
