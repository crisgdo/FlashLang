package com.cristiano.flashlang.ui.theme

import androidx.compose.ui.graphics.Color

// Modo Escuro (Dark Mode) - Preto OLED Puro, Obsidian e Laranja Onyx
val BackgroundDark = Color(0xFF000000) // Preto OLED puro
val SurfaceDark = Color(0xFF0A0A0C) // Obsidian profundo (overlays)
val PrimaryDark = Color(0xFFFF7A00) // Laranja elétrico neon
val OnPrimaryDark = Color(0xFF000000) // Preto para contraste máximo (8.04:1)
val PrimaryContainerDark = Color(0xFF3A1D00) // Laranja profundo com baixa luminosidade
val OnPrimaryContainerDark = Color(0xFFFFB380) // Laranja suave legível

val SecondaryDark = Color(0xFFE58A42) // Âmbar alaranjado de suporte
val OnSecondaryDark = Color(0xFF000000) // Preto para contraste
val SecondaryContainerDark = Color(0xFF3B220C) // Âmbar escuro
val OnSecondaryContainerDark = Color(0xFFFFCC99) // Pêssego suave

val TertiaryDark = Color(0xFFFFB84D) // Âmbar de destaque
val OnTertiaryDark = Color(0xFF000000) // Preto para contraste
val TertiaryContainerDark = Color(0xFF422800) // Âmbar profundo
val OnTertiaryContainerDark = Color(0xFFFFDDB3) // Pêssego claro

val ErrorDark = Color(0xFFF87171) // Vermelho alerta
val OnErrorDark = Color(0xFF000000) // Preto (7.59:1 vs error)
val ErrorContainerDark = Color(0xFF451010) // Borgonha / vermelho profundo
val OnErrorContainerDark = Color(0xFFFFD1D1) // Rosa suave

val OnSurfaceDark = Color(0xFFFAF7F6) // Branco suave (alto contraste OLED)
val SurfaceVariantDark = Color(0xFF1E1E22) // Superfície intermediária
val OnSurfaceVariantDark = Color(0xFFA1A1AA) // Cinza neutro legível (>7:1 vs container)
val OutlineDark = Color(0xFF8D8987) // Bordas e divisores estruturais (>5:1 vs surface)
val OutlineVariantDark = Color(0x1FFAF7F6) // Bordas e linhas sutis (rgba(250, 247, 246, 0.12))

val SurfaceContainerLowestDark = Color(0xFF000000)
val SurfaceContainerLowDark = Color(0xFF0A0A0C)
val SurfaceContainerDark = Color(0xFF141416)
val SurfaceContainerHighDark = Color(0xFF1E1E22)
val SurfaceContainerHighestDark = Color(0xFF2A2A2F)

val InverseSurfaceDark = Color(0xFFFAF7F6)
val InverseOnSurfaceDark = Color(0xFF000000)
val InversePrimaryDark = Color(0xFFC84800)
val ScrimDark = Color(0xFF000000)

// Modo Claro (Light Mode) - Branco puro, Off-White neutro e Laranja Queimado
val BackgroundLight = Color(0xFFFAFAF9) // Off-white neutro
val SurfaceLight = Color(0xFFFFFFFF) // Branco puro
val PrimaryLight = Color(0xFFC84800) // Laranja queimado nobre e vibrante (4.79:1 vs #FFFFFF >= 4.5:1 WCAG AA)
val OnPrimaryLight = Color(0xFFFFFFFF) // Branco puro
val PrimaryContainerLight = Color(0xFFFFEDD5) // Tom pêssego/laranja pastel suave
val OnPrimaryContainerLight = Color(0xFF7C2D12) // Laranja queimado escuro

val SecondaryLight = Color(0xFF9A3412) // Laranja terroso
val OnSecondaryLight = Color(0xFFFFFFFF) // Branco
val SecondaryContainerLight = Color(0xFFFFEDD5) // Pastel suave
val OnSecondaryContainerLight = Color(0xFF7C2D12) // Laranja queimado

val TertiaryLight = Color(0xFFD97706) // Âmbar escuro
val OnTertiaryLight = Color(0xFFFFFFFF) // Branco
val TertiaryContainerLight = Color(0xFFFEF3C7) // Âmbar pastel
val OnTertiaryContainerLight = Color(0xFF78350F) // Marrom escuro

val ErrorLight = Color(0xFFDC2626) // Vermelho alerta
val OnErrorLight = Color(0xFFFFFFFF) // Branco
val ErrorContainerLight = Color(0xFFFEE2E2) // Rosa pastel
val OnErrorContainerLight = Color(0xFF7F1D1D) // Vinho escuro

val OnSurfaceLight = Color(0xFF191817) // Grafite quase preto (17.73:1 vs surface)
val SurfaceVariantLight = Color(0xFFEAE8E5) // Superfície intermediária
val OnSurfaceVariantLight = Color(0xFF57534E) // Cinza médio legível (6.82:1 vs container)
val OutlineLight = Color(0xFF78716C) // Bordas e divisores (4.80:1 vs surface)
val OutlineVariantLight = Color(0xFFE7E5E4) // Linhas suaves

val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF7F6F5)
val SurfaceContainerLight = Color(0xFFF3F2F0)
val SurfaceContainerHighLight = Color(0xFFEAE8E5)
val SurfaceContainerHighestLight = Color(0xFFE1DFDC)

val InverseSurfaceLight = Color(0xFF191817)
val InverseOnSurfaceLight = Color(0xFFFAFAF9)
val InversePrimaryLight = Color(0xFFFF7A00)
val ScrimLight = Color(0xFF000000)

// Extended Colors (Tokens semânticos de sucesso e aviso)
val SuccessDark = Color(0xFF4ADE80)
val OnSuccessDark = Color(0xFF000000)
val SuccessContainerDark = Color(0xFF123824)
val OnSuccessContainerDark = Color(0xFFA7F3D0)
val WarningDark = Color(0xFFFFB84D)
val OnWarningDark = Color(0xFF000000)
val WarningContainerDark = Color(0xFF422800)
val OnWarningContainerDark = Color(0xFFFFDDB3)

val SuccessLight = Color(0xFF16A34A)
val OnSuccessLight = Color(0xFFFFFFFF)
val SuccessContainerLight = Color(0xFFDCFCE7)
val OnSuccessContainerLight = Color(0xFF14532D)
val WarningLight = Color(0xFFD97706)
val OnWarningLight = Color(0xFFFFFFFF)
val WarningContainerLight = Color(0xFFFEF3C7)
val OnWarningContainerLight = Color(0xFF78350F)

// Badge tokens (Protótipo HTML: amber-bg / amber, green-bg / green, red-bg / red)
val BadgeAmberBackgroundDark = Color(0x29FFB84D) // rgba(255, 184, 77, 0.16)
val BadgeAmberTextDark = Color(0xFFFFB84D)
val BadgeAmberBackgroundLight = Color(0xFFFEF3C7)
val BadgeAmberTextLight = Color(0xFFD97706)

val BadgeGreenBackgroundDark = Color(0x294ADE80) // rgba(74, 222, 128, 0.16)
val BadgeGreenTextDark = Color(0xFF4ADE80)
val BadgeGreenBackgroundLight = Color(0xFFDCFCE7)
val BadgeGreenTextLight = Color(0xFF16A34A)

val BadgeRedBackgroundDark = Color(0x29F87171) // rgba(248, 113, 113, 0.16)
val BadgeRedTextDark = Color(0xFFF87171)
val BadgeRedBackgroundLight = Color(0xFFFEE2E2)
val BadgeRedTextLight = Color(0xFFDC2626)

// Onyx OLED Refined tokens (DESIGN.md)
val OnyxCanvasDark = Color(0xFF000000)
val OnyxOverlayDark = Color(0xFF0A0A0C)
val OnyxHairlineDark = Color(0xFF222226)
val OnyxSubtleRuleDark = Color(0xFF1D1D21)
val OnyxMutedDark = Color(0xFF52525B)
val OnyxChartNewDark = Color(0xFF2E2E33)
val OnyxChartLearningDark = Color(0xFFD4D4D8)
val OnyxChartMasteredDark = Color(0xFFFF7A00)
val OnyxEmptyDotDark = Color(0xFF3F3F46)

val OnyxCanvasLight = Color(0xFFFAFAF9)
val OnyxOverlayLight = Color(0xFFFFFFFF)
val OnyxHairlineLight = Color(0xFFE4E2DF)
val OnyxSubtleRuleLight = Color(0xFFECEAE7)
val OnyxMutedLight = Color(0xFF78716C)
val OnyxChartNewLight = Color(0xFFD6D3D1)
val OnyxChartLearningLight = Color(0xFF57534E)
val OnyxChartMasteredLight = Color(0xFFC84800)
val OnyxEmptyDotLight = Color(0xFFD6D3D1)
