package com.thanhdnv.saa.ui.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.language.AppLanguage

/**
 * Language dropdown (flag + code + arrow, node 6885:8976). Tapping opens a popup menu anchored directly under it
 * listing every [AppLanguage]. Open/closed is local state; [initiallyExpanded] exists for previews.
 */
@Composable
internal fun LanguageSelector(
    selected: AppLanguage,
    onSelected: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val selectorDescription = stringResource(R.string.a11y_language_selector, selected.accessibleName())

    Box(modifier) {
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable(role = Role.DropdownList) { expanded = true }
                .semantics { contentDescription = selectorDescription }
                .padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Image(painterResource(selected.flagRes()), contentDescription = null, modifier = Modifier.size(24.dp))
                Text(selected.code, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
            }
            Image(painterResource(R.drawable.ic_dropdown_arrow), contentDescription = null, modifier = Modifier.size(24.dp))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            AppLanguage.entries.forEach { language ->
                val optionDescription = language.accessibleName()
                DropdownMenuItem(
                    text = { LanguageOptionLabel(language) },
                    onClick = {
                        expanded = false
                        onSelected(language)
                    },
                    modifier = Modifier
                        .background(if (language == selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .semantics { contentDescription = optionDescription },
                )
            }
        }
    }
}

@Composable
private fun LanguageOptionLabel(language: AppLanguage) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Image(painterResource(language.flagRes()), contentDescription = null, modifier = Modifier.size(24.dp))
        Text(language.code, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
