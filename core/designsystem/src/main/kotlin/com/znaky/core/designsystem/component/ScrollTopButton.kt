package com.znaky.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.znaky.core.designsystem.theme.ZnakyTheme
import com.znaky.core.designsystem.theme.onScrollButton
import com.znaky.core.designsystem.theme.scrollButton

/** Round «нагору» button over long lists. */
@Composable
fun ScrollTopButton(onClick: () -> Unit) {
    val c = ZnakyTheme.colors
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(c.scrollButton)
            .clickable(role = Role.Button, onClickLabel = "Нагору", onClick = onClick)
            .semantics { contentDescription = "Нагору" },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = c.onScrollButton, modifier = Modifier.size(30.dp))
    }
}
