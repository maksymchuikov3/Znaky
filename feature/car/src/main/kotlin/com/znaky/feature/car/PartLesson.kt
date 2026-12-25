package com.znaky.feature.car

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.ButtonKind
import com.znaky.core.designsystem.component.RuleQuoteBlock
import com.znaky.core.designsystem.component.RuleTarget
import com.znaky.core.designsystem.component.StepBar
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

@Composable
internal fun PartLesson(kind: String, data: AnatomyData, id: String, onOpenTheory: (RuleTarget) -> Unit, close: () -> Unit) {
    val c = ZnakyTheme.colors
    val part = data.parts.getValue(id)
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("anatomy_steps", Context.MODE_PRIVATE) }
    val progress = "$kind.$id"
    val quotes = remember(data, id) { data.quotes(id) }
    val pages = remember(part) {
        buildList {
            add("Призначення" to part.kid)
            if (part.facts.isNotEmpty()) add("Ключові факти" to part.facts.joinToString("\n\n") { it.joinToString(" · ") })
            part.how.forEach { add("Як це працює" to it) }
            add("Що перевіряти" to part.check.joinToString("\n\n") { "• $it" })
            if (part.exam.isNotBlank() || quotes.isNotEmpty()) add("На іспиті" to part.exam)
        }
    }
    val last = pages.lastIndex
    var step by rememberSaveable(progress) { mutableIntStateOf(prefs.getInt(progress, 0).coerceIn(0, last)) }
    fun move(index: Int) {
        step = index
        prefs.edit().putInt(progress, index).apply()
    }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = close) {
            StepBar(pages.size, step + 1, Modifier.weight(1f), color = c.primary)
            Text("Крок ${step + 1} з ${pages.size}", color = c.textSecondary, style = ZnakyType.footnote)
        }
        AnimatedContent(targetState = step, modifier = Modifier.weight(1f), label = "part-step") { page ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(part.name, style = ZnakyType.title2, color = c.textPrimary)
                Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    key(kind, id) { ModelView(kind, id, 1, part.name, onSelect = null) }
                }
                Text(pages[page].first, style = ZnakyType.headline, color = c.primary)
                Text(pages[page].second, style = ZnakyType.callout, color = c.textPrimary)
                // The last step ends with the official text it rests on.
                if (page == last) quotes.forEach { RuleQuoteBlock(it, onOpen = onOpenTheory) }
            }
        }
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 0) ZButton("Назад", onClick = { move(step - 1) }, kind = ButtonKind.Tinted, modifier = Modifier.weight(1f))
            ZButton(
                if (step == last) "Готово" else "Далі",
                onClick = {
                    if (step < last) move(step + 1) else {
                        prefs.edit().remove(progress).putBoolean("$progress.done", true).apply()
                        close()
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
