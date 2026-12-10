package com.thanhdnv.saa.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SaaColorScheme = darkColorScheme(
    primary = DetailsTextPrimary1,
    onPrimary = DetailsTextPrimary2,
    secondaryContainer = DetailsSecondaryButtonNormal,
    onSecondaryContainer = DetailsTextSecondary1,
    background = DetailsBackground,
    onBackground = DetailsTextSecondary1,
    surface = DetailsBackground,
    onSurface = DetailsTextSecondary1,
    onSurfaceVariant = DetailsTextSecondary2,
    surfaceContainer = DetailsContainer,
    surfaceContainerLow = HomeShadowMid,
    surfaceVariant = HomeBottomBarSurface,
    surfaceContainerLowest = KudosContainerDeep,
    surfaceContainerHighest = KudosCardSurface,
    tertiaryContainer = KudosTitleChip,
    surfaceBright = KudosAvatarFill,
    secondary = HomeGlow,
    tertiary = HomeBadgeDot,
    outline = DetailsBorder,
    outlineVariant = DetailsDivider,
    error = DetailsError,
)

/**
 * App theme (signature frozen). MoMorph design colors/typography are exposed through `MaterialTheme.colorScheme` /
 * `MaterialTheme.typography`; other UI must read them from there only.
 */
@Composable
fun SaaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SaaColorScheme,
        typography = SaaTypography,
        content = content,
    )
}
