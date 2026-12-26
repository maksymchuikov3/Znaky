package com.znaky.feature.exam

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.component.LargeTitle
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** Variant 2 «Спокійний чек-лист»: the exam rules as a calm checked list, then the start button. */
@Composable
internal fun ExamIntroScreen(onStart: () -> Unit, onBack: () -> Unit, onNoExam: () -> Unit, viewModel: ExamIntroViewModel = hiltViewModel()) {
    val available by viewModel.available.collectAsStateWithLifecycle()
    val interrupted by viewModel.interrupted.collectAsStateWithLifecycle()
    if (available == false) {
        LaunchedEffect(Unit) { onNoExam() }
        return LoadingBox()
    }
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding()) {
        TopBar(onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            LargeTitle("Пробний іспит", subtitle = "Все як у сервісному центрі МВС")
            if (interrupted) InterruptedNote()
            SectionLabel("Правила іспиту")
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.surface),
            ) {
                RULES.forEachIndexed { i, (title, note) ->
                    if (i > 0) Box(Modifier.fillMaxWidth().padding(start = 52.dp).height(1.dp).background(c.separator))
                    RuleRow(title, note)
                }
            }
        }
        Box(Modifier.navigationBarsPadding()) {
            ZButton(
                "Почати іспит",
                onClick = onStart,
                icon = Icons.Rounded.PlayArrow,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
        }
    }
}

private val RULES = listOf(
    "20 питань" to "з офіційної бази ГСЦ МВС",
    "20 хвилин" to "відлік часу не зупиняється",
    "Допускаються 2 помилки" to "третя помилка завершує іспит",
    "Без підказок" to "правильні відповіді та пояснення — після завершення",
)

/** The time of an exam cannot be followed through a restart of the phone, so that attempt is over. */
@Composable
internal fun InterruptedNote() {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp).clip(RoundedCornerShape(20.dp)).background(c.sandTint)
            .padding(horizontal = 16.dp, vertical = 14.dp).semantics(mergeDescendants = true) {},
    ) {
        Text("Попередній іспит перервано", style = ZnakyType.bodyStrong, color = c.sand)
        Text("Телефон було перезавантажено. Спробу не враховано в готовності", style = ZnakyType.subhead, color = c.sand)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = ZnakyType.caption.copy(letterSpacing = 1.2.sp),
        color = ZnakyTheme.colors.textTertiary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun RuleRow(title: String, note: String) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp).semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = c.onPrimary, modifier = Modifier.size(16.dp))
        }
        Column {
            Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text(note, style = ZnakyType.footnote.copy(fontWeight = ZnakyType.subhead.fontWeight), color = c.textSecondary)
        }
    }
}
