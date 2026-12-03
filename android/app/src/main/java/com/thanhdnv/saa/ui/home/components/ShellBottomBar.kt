package com.thanhdnv.saa.ui.home.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

private data class TabSpec(val tab: BottomTab, @DrawableRes val icon: Int, val label: Int)

private val Tabs = listOf(
    TabSpec(BottomTab.Saa2025, R.drawable.ic_tab_saa, R.string.tab_saa_2025),
    TabSpec(BottomTab.Awards, R.drawable.ic_tab_awards, R.string.tab_awards),
    TabSpec(BottomTab.Kudos, R.drawable.ic_tab_kudos, R.string.tab_kudos),
    TabSpec(BottomTab.Profile, R.drawable.ic_tab_profile, R.string.tab_profile),
)

/**
 * Bottom navigation (node 6885:9056): translucent gold-tinted bar with 20 top radius, four tabs of at least 60x44
 * (24 icon + 4 + 12/16 label; they grow with a large font scale) spread between 24 side paddings. The selected tab is gold, the rest white. The design bar is 72 = 54 + the iOS
 * home-indicator area, which is the Android navigation-bar inset here.
 */
@Composable
fun ShellBottomBar(selected: BottomTab, onTabClick: (BottomTab) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tabs.forEach { spec -> BottomBarTab(spec, selected = spec.tab == selected, onClick = { onTabClick(spec.tab) }) }
        }
    }
}

@Composable
private fun BottomBarTab(spec: TabSpec, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val tint = if (selected) colors.primary else colors.onBackground
    Column(
        modifier = Modifier
            .widthIn(min = 60.dp)
            .heightIn(min = 44.dp)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(painterResource(spec.icon), contentDescription = null, modifier = Modifier.size(24.dp), tint = tint)
        Text(
            text = stringResource(spec.label),
            style = MaterialTheme.typography.bodySmall,
            color = tint,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
