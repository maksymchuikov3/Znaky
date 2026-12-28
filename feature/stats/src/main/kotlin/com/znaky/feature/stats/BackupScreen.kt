package com.znaky.feature.stats

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.APP_NAME
import com.znaky.core.designsystem.component.CloseButton
import com.znaky.core.designsystem.component.Divider
import com.znaky.core.designsystem.component.Group
import com.znaky.core.designsystem.component.HomeBackdrop
import com.znaky.core.designsystem.component.IconBadge
import com.znaky.core.designsystem.component.LinkRow
import com.znaky.core.designsystem.component.PolicySheet
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.component.ZButton
import com.znaky.core.designsystem.component.ZSheet
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType
import com.znaky.core.domain.backup.BackupRead
import com.znaky.core.domain.backup.BackupSummary
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** «Дані» in the settings: the copy and the policy. */
@Composable
internal fun DataSettings(onOpenBackup: () -> Unit) {
    val c = ZnakyTheme.colors
    var policy by rememberSaveable { mutableStateOf(false) }
    if (policy) PolicySheet(onDismiss = { policy = false })
    Label("Дані")
    Group {
        LinkRow(DsR.drawable.ph_cloud, c.link, c.primaryTint, "Резервна копія", value = "", onClick = onOpenBackup)
        Divider()
        LinkRow(DsR.drawable.ph_file_text, c.sand, c.sandTint, "Політика конфіденційності", value = "", onClick = { policy = true })
    }
}

/** «сьогодні о 17:20», «24 грудня о 20:41». */
internal fun moment(millis: Long, today: LocalDate = LocalDate.now()): String {
    val at = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val day = if (at.toLocalDate() == today) "сьогодні" else at.toLocalDate().dayMonth()
    return "$day о ${at.format(DateTimeFormatter.ofPattern("H:mm"))}"
}

private const val FILE_TYPE = "application/octet-stream"

@Composable
internal fun BackupScreen(firstLaunch: Boolean, onBack: () -> Unit, viewModel: BackupViewModel = hiltViewModel()) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(FILE_TYPE)) { uri -> uri?.let(viewModel::save) }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(viewModel::open) }
    // A phone without the system file window is rare, but a tap must not close the app there.
    val pick = { runCatching { opener.launch(arrayOf("*/*")) }; Unit }
    val save = { runCatching { saver.launch("$APP_NAME ${LocalDate.now()}.backup") }; Unit }
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (firstLaunch && !asked) {
            asked = true
            pick()
        }
    }
    LaunchedEffect(ui.restart) { if (ui.restart) restartApp(context) }
    BackupContent(
        ui, firstLaunch, onBack,
        onAndroid = { openBackupSettings(context) },
        onSave = save,
        onOpen = pick,
        onUndo = viewModel::askUndo,
        onShare = { file -> shareFile(context, Uri.parse(file)) },
        onCloseSaved = viewModel::closeSaved,
    )
    ui.sheet?.let { sheet ->
        ZSheet(onDismiss = { if (!ui.busy) viewModel.closeSheet() }) {
            BackupSheetContent(
                sheet, ui.busy,
                onRestore = viewModel::restore,
                onUndo = viewModel::undo,
                onOther = { viewModel.closeSheet(); if (sheet == BackupSheet.SaveFailed) save() else pick() },
                onDismiss = viewModel::closeSheet,
            )
        }
    }
}

@Composable
internal fun BackupContent(
    ui: BackupUi,
    firstLaunch: Boolean,
    onBack: () -> Unit,
    onAndroid: () -> Unit,
    onSave: () -> Unit,
    onOpen: () -> Unit,
    onUndo: () -> Unit,
    onShare: (String) -> Unit,
    onCloseSaved: () -> Unit,
) {
    val c = ZnakyTheme.colors
    Box(Modifier.fillMaxSize()) {
        HomeBackdrop.Draw(Modifier.matchParentSize())
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TopBar(onBack = onBack, backLabel = if (firstLaunch) "Назад" else "Налаштування")
            Text(
                if (firstLaunch) "Відновлення" else "Резервна копія",
                style = ZnakyType.largeTitle, color = c.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp).semantics { heading() },
            )
            if (!firstLaunch) {
                Label("Автоматично")
                Group { ActionRow(DsR.drawable.ph_cloud, "Копія Android", "Вмикається в налаштуваннях телефона", onAndroid) }
                Note("Android зберігає копію сам, зазвичай уночі через Wi-Fi. Чи є вже копія, застосунок не бачить")
            }
            Label("Файл")
            Group {
                if (!firstLaunch) {
                    ActionRow(DsR.drawable.ph_upload_simple, "Зберегти у файл", ui.savedAt?.let { "Останній: ${moment(it)}" } ?: "Файл ще не збережено", onSave)
                    Divider()
                }
                ActionRow(DsR.drawable.ph_download_simple, "Відновити з файлу", null, onOpen)
                if (!firstLaunch && ui.restoredAt != null) {
                    Divider()
                    ActionRow(DsR.drawable.ph_arrow_counter_clockwise, "Скасувати відновлення", "Повернути дані, які були до відновлення ${moment(ui.restoredAt)}", onUndo)
                }
            }
            Note(
                if (firstLaunch) "Файл створюється на попередньому телефоні: Налаштування, розділ «Резервна копія». У назві файлу є дата збереження"
                else "Прогрес усіх курсів, збережене, план і дата іспиту, ситуації в 3D, місце навчання, налаштування. Імені, телефону й пошти у файлі немає. Незавершений іспит не копіюється",
            )
        }
        if (ui.savedFile != null) SavedBar(Modifier.align(Alignment.BottomCenter), onShare = { onShare(ui.savedFile) }, onClose = onCloseSaved)
    }
}

@Composable
private fun Note(text: String) {
    Text(text, style = ZnakyType.footnote, color = ZnakyTheme.colors.textSecondary, modifier = Modifier.padding(horizontal = 22.dp, vertical = 2.dp))
}

@Composable
private fun ActionRow(icon: Int, title: String, subtitle: String?, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconBadge(icon, c.link, c.primaryTint)
        Column(Modifier.weight(1f)) {
            Text(title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            if (subtitle != null) Text(subtitle, style = ZnakyType.footnote, color = c.textSecondary)
        }
        Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(16.dp))
    }
}

/** Stays until it is closed: the way to send the file must not run away. */
@Composable
private fun SavedBar(modifier: Modifier, onShare: () -> Unit, onClose: () -> Unit) {
    val c = ZnakyTheme.colors
    val large = LocalDensity.current.fontScale >= 1.3f
    @Composable
    fun Send() = Box(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onShare).heightIn(min = 48.dp).padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) { Text("Надіслати", style = ZnakyType.bodyStrong, color = c.background) }
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp).clip(RoundedCornerShape(18.dp)).background(c.textPrimary)
            .padding(start = 16.dp, end = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // With a large phone font the action goes under the words.
        if (!large) Icon(painterResource(DsR.drawable.ph_check), contentDescription = null, tint = c.background, modifier = Modifier.size(18.dp))
        Column(Modifier.weight(1f)) {
            Text("Файл збережено", style = ZnakyType.bodyStrong, color = c.background, modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp))
            if (large) Send()
        }
        if (!large) Send()
        CloseButton(onClose, "Закрити", c.background.copy(alpha = 0.16f), c.background)
    }
}

@Composable
internal fun BackupSheetContent(
    sheet: BackupSheet,
    busy: Boolean,
    onRestore: (BackupRead.Ready) -> Unit,
    onUndo: () -> Unit,
    onOther: () -> Unit,
    onDismiss: () -> Unit,
) {
    when (sheet) {
        is BackupSheet.Restore -> Frame("Відновити з файлу?", busy, "Відновити", { onRestore(sheet.file) }, "Не змінювати", onDismiss) {
            Text("Файл збережено ${moment(sheet.file.createdAtMillis)}", style = ZnakyType.footnote, color = ZnakyTheme.colors.textSecondary)
            Compare(sheet.file.summary, sheet.phone)
            Body("Прогрес і налаштування на телефоні буде замінено. Їх копія залишиться на 7\u00A0днів, відновлення можна скасувати")
        }
        BackupSheet.Undo -> Frame("Скасувати відновлення?", busy, "Повернути попередні дані", onUndo, "Не змінювати", onDismiss) {
            Body("На телефон повернуться дані, які були до відновлення. Прогрес, набраний після нього, буде втрачено")
        }
        BackupSheet.Damaged -> Problem("Файл не вдалося прочитати", "Файл пошкоджено, недоступний або його створено не в «Старт ПДР». Дані на телефоні не змінено", "Обрати інший файл", busy, onOther, onDismiss)
        BackupSheet.Newer -> Problem("Потрібна новіша версія застосунку", "Файл створено в новішій версії. Після оновлення застосунку його можна відкрити. Дані на телефоні не змінено", "Обрати інший файл", busy, onOther, onDismiss)
        BackupSheet.SaveFailed -> Problem("Файл не вдалося зберегти", "Можливо, на телефоні мало місця або папка недоступна. Прогрес на телефоні не змінено", "Обрати інше місце", busy, onOther, onDismiss)
        BackupSheet.RestoreFailed -> Problem("Відновлення не вдалося", "Повернуто дані, які були на телефоні", "Обрати інший файл", busy, onOther, onDismiss)
    }
}

@Composable
private fun Body(text: String) = Text(text, style = ZnakyType.callout, color = ZnakyTheme.colors.textSecondary)

@Composable
private fun Frame(title: String, busy: Boolean, action: String, onAction: () -> Unit, quiet: String, onQuiet: () -> Unit, content: @Composable () -> Unit) {
    val c = ZnakyTheme.colors
    Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = ZnakyType.title2, color = c.textPrimary, modifier = Modifier.semantics { heading() })
        content()
        ZButton(action, onAction, Modifier.fillMaxWidth(), enabled = !busy)
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(enabled = !busy, role = Role.Button, onClick = onQuiet).heightIn(min = 48.dp).padding(8.dp),
            contentAlignment = Alignment.Center,
        ) { Text(quiet, style = ZnakyType.bodyStrong, color = c.link, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun Problem(title: String, text: String, action: String, busy: Boolean, onAction: () -> Unit, onDismiss: () -> Unit) {
    val c = ZnakyTheme.colors
    Frame(title, busy, action, onAction, "Закрити", onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(c.sandTint), contentAlignment = Alignment.Center) {
                Icon(painterResource(DsR.drawable.ph_warning), contentDescription = null, tint = c.sand, modifier = Modifier.size(24.dp))
            }
            Text(text, style = ZnakyType.callout, color = c.textSecondary, modifier = Modifier.weight(1f))
        }
    }
}

/** What the file holds next to what the phone holds. */
@Composable
private fun Compare(file: BackupSummary, phone: BackupSummary) {
    val c = ZnakyTheme.colors
    val rows = listOf(
        Triple("Опрацьовані питання", file.questions, phone.questions),
        Triple("Пробні іспити", file.exams, phone.exams),
        Triple("Збережене", file.saved, phone.saved),
        Triple("Ситуації в 3D", file.situations, phone.situations),
        Triple("Уроки курсів", file.lessons, phone.lessons),
    ).filter { it.second > 0 || it.third > 0 }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(c.surfaceMuted).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Three columns do not fit a large phone font: the numbers go under the name.
        val large = LocalDensity.current.fontScale >= 1.3f
        if (!large) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1.6f))
            Text("У файлі", style = ZnakyType.caption, color = c.textSecondary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            Text("На телефоні", style = ZnakyType.caption, color = c.textSecondary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
        if (rows.isEmpty()) Text("Відповідей ще немає, лише налаштування", style = ZnakyType.callout, color = c.textPrimary)
        rows.forEach { (name, inFile, onPhone) ->
            if (large) Column(Modifier.semantics(mergeDescendants = true) { }) {
                Text(name, style = ZnakyType.bodyStrong, color = c.textPrimary)
                Text("У файлі: $inFile", style = ZnakyType.callout, color = c.textPrimary)
                Text("На телефоні: $onPhone", style = ZnakyType.callout, color = c.textSecondary)
            } else Row(Modifier.semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(name, style = ZnakyType.callout, color = c.textPrimary, modifier = Modifier.weight(1.6f))
                Text("$inFile", style = ZnakyType.bodyStrong, color = c.textPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                Text("$onPhone", style = ZnakyType.callout, color = c.textSecondary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** The phone's own backup screen; phones differ, so the plain settings are the last resort. */
private fun openBackupSettings(context: Context) {
    for (action in listOf("android.settings.BACKUP_AND_RESET_SETTINGS", Settings.ACTION_PRIVACY_SETTINGS, Settings.ACTION_SETTINGS)) {
        try {
            context.startActivity(Intent(action))
            return
        } catch (e: ActivityNotFoundException) {
            continue
        } catch (e: SecurityException) {
            continue
        }
    }
}

private fun shareFile(context: Context, uri: Uri) {
    val send = Intent(Intent.ACTION_SEND).setType(FILE_TYPE).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // The chooser hands the read permission on only for a uri in the clip data.
    send.clipData = android.content.ClipData.newRawUri(null, uri)
    runCatching { context.startActivity(Intent.createChooser(send, "Надіслати файл прогресу")) }
}

/** A new process: every screen reads the restored data from the disk. */
private fun restartApp(context: Context) {
    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)?.component ?: return
    context.startActivity(Intent.makeRestartActivityTask(launch))
    Runtime.getRuntime().exit(0)
}
