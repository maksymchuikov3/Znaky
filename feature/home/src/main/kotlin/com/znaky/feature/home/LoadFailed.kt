package com.znaky.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** The questions did not load: another try, and after a second failure a line on what else helps. */
@Composable
internal fun LoadFailed(state: HomeUiState.ContentError, onRetry: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        ) {
            Box(Modifier.size(64.dp).background(c.redTint, CircleShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ph_warning), contentDescription = null, tint = c.red, modifier = Modifier.size(32.dp))
            }
            Text("Питання не завантажено", style = ZnakyType.title2, color = c.textPrimary, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
            Text(
                if (state.again) "Повторна спроба не допомогла. Варто перезапустити застосунок або встановити оновлення" else "Збій може бути тимчасовим",
                style = ZnakyType.body, color = c.textSecondary, textAlign = TextAlign.Center,
            )
        }
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ZButton(if (state.loading) "Завантаження…" else "Спробувати ще раз", onRetry, Modifier.fillMaxWidth(), enabled = !state.loading)
        }
    }
}
