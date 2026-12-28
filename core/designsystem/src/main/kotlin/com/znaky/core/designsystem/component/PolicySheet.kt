package com.znaky.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** Short privacy policy and terms, in plain words: on the first launch and in the settings. */
@Composable
fun PolicySheet(onDismiss: () -> Unit) {
    ZSheet(onDismiss = onDismiss) { PolicyContent(onDismiss) }
}

@Composable
fun PolicyContent(onDismiss: () -> Unit) {
    val c = ZnakyTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Політика конфіденційності", style = ZnakyType.title, color = c.textPrimary, modifier = Modifier.semantics { heading() })
        Paragraph("«Старт ПДР» працює без облікового запису і без реклами.")
        Paragraph("Що зберігається: прогрес, відповіді, збережене, план і дата іспиту, місце навчання та налаштування. Усе це зберігається на телефоні.")
        Paragraph("Що не збирається: ім’я, телефон, пошта, геолокація, контакти. Застосунок не надсилає дані на сервери.")
        Paragraph("Копія Android: якщо в телефоні ввімкнено резервне копіювання, Android зберігає ці дані в обліковому записі Google власника телефона або переносить на новий телефон.")
        Paragraph("Файл прогресу: створюється лише за натисканням, місце зберігання обирає власник. Файл не зашифровано, імені, телефону й пошти в ньому немає.")
        Paragraph("Чого немає в копіях: незавершеного іспиту і тимчасових файлів.")
        Paragraph("Нагадування: це звичайні сповіщення на телефоні. Їх можна вимкнути в налаштуваннях застосунку або телефона.")
        Paragraph("Видалення: після видалення застосунку або очищення його даних прогрес на телефоні зникає. Копія Android і збережений файл можуть залишитися.")
        Text("Умови користування", style = ZnakyType.title, color = c.textPrimary, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
        Paragraph("«Старт ПДР» — незалежний застосунок. Він допомагає готуватися до теоретичного іспиту, але не замінює автошколу, офіційний текст ПДР і рішення сервісного центру МВС.")
        Paragraph("Джерела питань і Правил та дати останнього звіряння вказано в налаштуваннях, на сторінці «Про базу питань». Якщо щось розходиться, правильним є офіційне джерело.")
        ZButton("Зрозуміло", onDismiss, Modifier.fillMaxWidth())
    }
}

@Composable
private fun Paragraph(text: String) {
    Text(text, style = ZnakyType.callout, color = ZnakyTheme.colors.textSecondary)
}
