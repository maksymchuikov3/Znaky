package com.znaky.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.R
import com.znaky.core.designsystem.component.CloseButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.backup.RestoreNotice

/** Shown once after the progress came from another phone or a file, until it is closed. */
@Composable
internal fun RestoredCard(notice: RestoreNotice, surface: Color, onClose: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(surface).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(R.drawable.ph_check_circle), contentDescription = null, tint = c.success, modifier = Modifier.padding(top = 6.dp).size(24.dp).align(Alignment.Top))
        Column(Modifier.weight(1f).padding(top = 6.dp)) {
            Text("Прогрес відновлено", style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text(
                when (notice) {
                    RestoreNotice.DONE -> "План, налаштування й місце навчання на місці"
                    RestoreNotice.REMINDERS_BLOCKED -> "Для нагадувань на цьому телефоні потрібен дозвіл: Налаштування, розділ «Сповіщення»"
                },
                style = ZnakyType.footnote, color = c.textSecondary,
            )
        }
        CloseButton(onClose, "Закрити повідомлення про відновлення", c.surfaceMuted, c.textSecondary)
    }
}
