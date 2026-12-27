package com.znaky.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** «07:35». */
fun clockTime(minuteOfDay: Int): String = "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60)

/** «о 07:35», but «об 11:00»: одинадцята starts with a vowel. */
fun atTime(minuteOfDay: Int): String = (if (minuteOfDay / 60 == 11) "об " else "о ") + clockTime(minuteOfDay)

/** «Час» with the chosen time; a tap opens the clock, where any minute of the day can be chosen. */
@Composable
fun TimeRow(minuteOfDay: Int, title: String, onChange: (Int) -> Unit) {
    val c = ZnakyTheme.colors
    var choosing by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = "Змінити час") { choosing = true }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Час", style = ZnakyType.bodyStrong, color = c.textPrimary, modifier = Modifier.weight(1f))
        Box(
            Modifier.clip(RoundedCornerShape(12.dp)).background(c.primaryTint).heightIn(min = 48.dp).padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(clockTime(minuteOfDay), style = ZnakyType.bodyStrong, color = c.link)
        }
    }
    if (choosing) {
        Dialog(onDismissRequest = { choosing = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            TimeChoice(minuteOfDay, title, onSave = { choosing = false; onChange(it) }, onDismiss = { choosing = false })
        }
    }
}

/** A 24-hour clock face or two number fields; nothing is saved until the button that names the time. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeChoice(minuteOfDay: Int, title: String, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    val c = ZnakyTheme.colors
    val state = rememberTimePickerState(minuteOfDay / 60, minuteOfDay % 60, is24Hour = true)
    var typing by rememberSaveable { mutableStateOf(false) }
    val chosen = state.hour * 60 + state.minute
    Column(
        Modifier
            .padding(16.dp)
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(c.surface)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).semantics { heading() })
            if (typing) TimeInput(state) else TimePicker(state)
        }
        ZButton("Зберегти ${clockTime(chosen)}", { onSave(chosen) }, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            DialogAction(if (typing) "Циферблат" else "Ввести цифрами", Modifier.weight(1f)) { typing = !typing }
            DialogAction("Скасувати", Modifier.weight(1f), onDismiss)
        }
    }
}

@Composable
private fun DialogAction(text: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = ZnakyType.bodyStrong, color = ZnakyTheme.colors.link, textAlign = TextAlign.Center) }
}
