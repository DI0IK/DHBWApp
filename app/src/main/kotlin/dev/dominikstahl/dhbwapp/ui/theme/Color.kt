package dev.dominikstahl.dhbwapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// DHBW Editorial & Bento Light Palette
val DhbwCrimson = Color(0xFFC8102E)
val DhbwOnCrimson = Color(0xFFFFFFFF)
val DhbwCrimsonContainer = Color(0xFFFFDADE)
val DhbwOnCrimsonContainer = Color(0xFF40000B)

val DhbwSlate = Color(0xFF334155)
val DhbwOnSlate = Color(0xFFFFFFFF)
val DhbwSlateContainer = Color(0xFFE2E8F0)
val DhbwOnSlateContainer = Color(0xFF0F172A)

val DhbwTeal = Color(0xFF0F766E)
val DhbwOnTeal = Color(0xFFFFFFFF)
val DhbwTealContainer = Color(0xFFCCFBF1)
val DhbwOnTealContainer = Color(0xFF042F2E)

val DhbwLightBackground = Color(0xFFFAF9F7)
val DhbwLightSurface = Color(0xFFFFFFFF)
val DhbwLightSurfaceVariant = Color(0xFFF1EFF2)
val DhbwLightSurfaceContainerLow = Color(0xFFF6F4F2)
val DhbwLightSurfaceContainer = Color(0xFFF0EDE9)
val DhbwLightSurfaceContainerHigh = Color(0xFFE8E4DF)
val DhbwLightOnSurface = Color(0xFF18181B)
val DhbwLightOnSurfaceVariant = Color(0xFF52525B)
val DhbwLightOutline = Color(0xFFD4D4D8)
val DhbwLightOutlineVariant = Color(0xFFE4E4E7)

// DHBW Editorial & Bento Dark Palette
val DhbwCrimsonDark = Color(0xFFFF8A95)
val DhbwOnCrimsonDark = Color(0xFF680016)
val DhbwCrimsonContainerDark = Color(0xFF910022)
val DhbwOnCrimsonContainerDark = Color(0xFFFFDADE)

val DhbwSlateDark = Color(0xFF94A3B8)
val DhbwOnSlateDark = Color(0xFF1E293B)
val DhbwSlateContainerDark = Color(0xFF283548)
val DhbwOnSlateContainerDark = Color(0xFFE2E8F0)

val DhbwTealDark = Color(0xFF5EEAD4)
val DhbwOnTealDark = Color(0xFF003731)
val DhbwTealContainerDark = Color(0xFF115E59)
val DhbwOnTealContainerDark = Color(0xFFCCFBF1)

val DhbwDarkBackground = Color(0xFF0F1115)
val DhbwDarkSurface = Color(0xFF14171D)
val DhbwDarkSurfaceVariant = Color(0xFF222732)
val DhbwDarkSurfaceContainerLow = Color(0xFF171A21)
val DhbwDarkSurfaceContainer = Color(0xFF1C2029)
val DhbwDarkSurfaceContainerHigh = Color(0xFF252A36)
val DhbwDarkOnSurface = Color(0xFFF4F4F5)
val DhbwDarkOnSurfaceVariant = Color(0xFFA1A1AA)
val DhbwDarkOutline = Color(0xFF3F3F46)
val DhbwDarkOutlineVariant = Color(0xFF2A2F3A)

@Immutable
data class DhbwSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
)

val LightDhbwSemanticColors = DhbwSemanticColors(
    success = Color(0xFF15803D),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFDCFCE7),
    onSuccessContainer = Color(0xFF14532D),
    warning = Color(0xFFB45309),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF78350F),
    danger = Color(0xFFB91C1C),
    onDanger = Color(0xFFFFFFFF),
    dangerContainer = Color(0xFFFEE2E2),
    onDangerContainer = Color(0xFF7F1D1D),
    info = Color(0xFF0369A1),
    onInfo = Color(0xFFFFFFFF),
    infoContainer = Color(0xFFE0F2FE),
    onInfoContainer = Color(0xFF0C4A6E),
)

val DarkDhbwSemanticColors = DhbwSemanticColors(
    success = Color(0xFF4ADE80),
    onSuccess = Color(0xFF052E16),
    successContainer = Color(0xFF14532D),
    onSuccessContainer = Color(0xFFBBF7D0),
    warning = Color(0xFFFBBF24),
    onWarning = Color(0xFF451A03),
    warningContainer = Color(0xFF451A03),
    onWarningContainer = Color(0xFFFDE68A),
    danger = Color(0xFFF87171),
    onDanger = Color(0xFF450A0A),
    dangerContainer = Color(0xFF7F1D1D),
    onDangerContainer = Color(0xFFFECACA),
    info = Color(0xFF38BDF8),
    onInfo = Color(0xFF082F49),
    infoContainer = Color(0xFF0C4A6E),
    onInfoContainer = Color(0xFFBAE6FD),
)

val LocalDhbwColors = staticCompositionLocalOf { LightDhbwSemanticColors }
