package com.znaky.feature.car

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.component.StepBar
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

@Composable
internal fun PartLesson(kind: String, data: AnatomyData, id: String, close: () -> Unit) {
    val c = ZnakyTheme.colors
    val part = data.parts.getValue(id)
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("anatomy_steps", Context.MODE_PRIVATE) }
    val progress = "$kind.$id"
    val pages = remember(part) {
        buildList {
            add("Призначення" to part.kid)
            if (part.facts.isNotEmpty()) add("Ключові факти" to part.facts.joinToString("\n\n") { it.joinToString(" · ") })
            part.how.forEach { add("Як це працює" to it) }
            add("Що перевіряти" to part.check.joinToString("\n\n") { "• $it" })
            if (part.exam.isNotBlank()) add("На іспиті" to part.exam)
        }
    }
    val quiz = pages.size
    var step by rememberSaveable(progress) { mutableIntStateOf(prefs.getInt(progress, 0).coerceIn(0, quiz)) }
    var answer by rememberSaveable(progress) { mutableStateOf<String?>(null) }
    val options = remember(progress) {
        val others = data.kinds.getValue(kind).parts.filter { it != id && it in data.parts }
        val rng = kotlin.random.Random(progress.hashCode())
        (others.shuffled(rng).take(2) + id).shuffled(rng)
    }
    fun move(index: Int) {
        answer = null
        step = index
        prefs.edit().putInt(progress, index).apply()
    }
    Column(Modifier.fillMaxSize().background(c.background).statusBarsPadding().navigationBarsPadding()) {
        TopBar(onBack = close) {
            StepBar(quiz + 1, step + 1, Modifier.weight(1f), color = c.primary)
            Text("Крок ${step + 1} з ${quiz + 1}", color = c.textSecondary, style = ZnakyType.footnote)
        }
        AnimatedContent(targetState = step, modifier = Modifier.weight(1f), label = "part-step") { page ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (page < quiz) {
                    Text(part.name, style = ZnakyType.title2, color = c.textPrimary)
                    Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        key(kind, id) { ModelView(kind, id, 1, onSelect = null) }
                    }
                    Text(pages[page].first, style = ZnakyType.headline, color = c.primary)
                    Text(pages[page].second, style = ZnakyType.callout, color = c.textPrimary)
                } else {
                    Text("Перевір себе", style = ZnakyType.title2, color = c.textPrimary)
                    Text(part.question, style = ZnakyType.callout, color = c.textPrimary)
                    options.forEach { choice ->
                        OutlinedButton(
                            enabled = answer != id,
                            onClick = {
                                answer = choice
                                if (choice == id) prefs.edit().remove(progress).putBoolean("$progress.done", true).apply()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(data.parts.getValue(choice).name, color = c.textPrimary) }
                    }
                    if (answer != null) Text(
                        if (answer == id) "Правильно! ${part.name}" else "Спробуй ще раз або повернися до пояснення.",
                        style = ZnakyType.bodyStrong, color = c.onPrimaryTint,
                    )
                }
            }
        }
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 0) OutlinedButton(onClick = { move(step - 1) }, modifier = Modifier.weight(1f)) { Text("Назад", color = c.textPrimary) }
            Button(
                enabled = step < quiz || answer == id,
                onClick = { if (step < quiz) move(step + 1) else close() },
                modifier = Modifier.weight(1f),
            ) { Text(if (step == quiz) "Готово" else if (step == quiz - 1) "До тесту" else "Далі") }
        }
    }
}
