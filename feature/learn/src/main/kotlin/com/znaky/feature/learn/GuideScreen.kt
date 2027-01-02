package com.znaky.feature.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.znaky.core.designsystem.R as DsR
import com.znaky.core.designsystem.component.LoadingBox
import com.znaky.core.designsystem.component.TopBar
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.ZnakyType

/** «Основи керування ТЗ» or, for skippers, «Основи судноводіння»: the chapters of our own guide [key], each with what is inside and a check once it is read. */
@Composable
internal fun GuideScreen(key: String, onBack: () -> Unit, onOpen: (Int) -> Unit, viewModel: RulesViewModel = hiltViewModel()) {
    val loaded by viewModel.book(key).collectAsStateWithLifecycle()
    val book = loaded ?: return LoadingBox()
    val read by viewModel.read.collectAsStateWithLifecycle()
    val c = ZnakyTheme.colors
    LazyColumn(
        Modifier.fillMaxSize().background(c.background).statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "top") { TopBar(onBack = onBack) }
        item(key = "title") {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(book.title, style = ZnakyType.largeTitle, color = c.textPrimary, modifier = Modifier.semantics { heading() })
                Text("${book.subtitle}. Цитати Правил виділено синім, поради з практики зеленим", style = ZnakyType.callout, color = c.textSecondary)
            }
        }
        items(book.sections, key = { it.n }) { s -> ChapterRow(s, "$key-${s.n}" in read) { onOpen(s.n) } }
    }
}

@Composable
private fun ChapterRow(s: PdrSection, read: Boolean, onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp)).background(c.surface)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.primaryTint), contentAlignment = Alignment.Center) {
            Text("${s.n}", style = ZnakyType.bodyStrong, color = c.onPrimaryTint)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(s.title, style = ZnakyType.bodyStrong, color = c.textPrimary)
            Text(s.summary, style = ZnakyType.footnote, color = c.textSecondary)
        }
        if (read) Icon(painterResource(DsR.drawable.ph_check_circle), contentDescription = "Прочитано", tint = c.success, modifier = Modifier.size(22.dp))
        else Icon(painterResource(DsR.drawable.ph_caret_right), contentDescription = null, tint = c.textTertiary, modifier = Modifier.size(18.dp))
    }
}
