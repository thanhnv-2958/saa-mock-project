package com.thanhdnv.saa.ui.theme

import androidx.compose.ui.graphics.Color

/** MoMorph design tokens (file 9ypp4enmFmdK3YAFJLIu6C, variable collection "Color"). Consumed only through [SaaTheme]. */
internal val DetailsBackground = Color(0xFF00101A)
internal val DetailsContainer = Color(0xFF101417)
internal val DetailsDivider = Color(0xFF2E3940)
internal val DetailsBorder = Color(0xFF998C5F)
internal val DetailsTextPrimary1 = Color(0xFFFFEA9E)
internal val DetailsTextPrimary2 = Color(0xFF00101A)
internal val DetailsTextSecondary1 = Color(0xFFFFFFFF)
internal val DetailsTextSecondary2 = Color(0xFF999999)
internal val DetailsSecondaryButtonNormal = Color(0x1AFFEA9E) // rgba(255, 234, 158, 0.10)
// Not a Figma token: spec asks for orange errors and the file has none; chosen by the team
// (contrast 8.2:1 on #00101A). Replace when the designer delivers an official error token.
internal val DetailsError = Color(0xFFFF8A3D)

// Home screen tokens (file 9ypp4enmFmdK3YAFJLIu6C, [iOS] Home OuH1BUTYT0). Each is mapped onto an otherwise unused M3 slot in Theme.kt.
internal val HomeShadowMid = Color(0xFF10181F)        // "Shadow Left" gradient mid stop
internal val HomeGlow = Color(0xFFFAE287)             // FAB / award card glow (box-shadow colour)
internal val HomeBadgeDot = Color(0xFFD4271D)         // notification bell badge
internal val HomeBottomBarSurface = Color(0x26FFEA9E) // bottom bar fill rgba(255, 234, 158, 0.15)

// Kudos screen tokens (file 9ypp4enmFmdK3YAFJLIu6C, [iOS] Sun*Kudos fO0Kt19sZZ). Mapped onto unused M3 slots in Theme.kt.
internal val KudosContainerDeep = Color(0xFF00070C) // "Details-Container-2": stats / gifts panels, filter dropdown
internal val KudosCardSurface = Color(0xFFFFF8E1)   // Highlight card fill (dark text on it is DetailsTextPrimary2)
internal val KudosTitleChip = Color(0xFF092432)     // title-badge chip fill (rgba(9, 36, 50, 0.5) over artwork)
internal val KudosAvatarFill = Color(0xFFEEEEEE)    // initials avatar disc (the design shows a photo on #EEE)
