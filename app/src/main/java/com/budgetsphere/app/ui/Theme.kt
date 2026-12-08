package com.budgetsphere.app.ui

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

val Emerald = Color(0xFF1F9D78)
val Navy = Color(0xFF18233A)
val Ink = Color(0xFF172033)
val Mist = Color(0xFFF4F7F5)
val Cloud = Color(0xFFE8EFEC)
val Coral = Color(0xFFE56B58)
val Lavender = Color(0xFF7668D6)

private val SystemLightColors =
    lightColorScheme(
        primary = Emerald,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD7F3E9),
        onPrimaryContainer = Color(0xFF073D2C),
        secondary = Navy,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0E8F5),
        onSecondaryContainer = Ink,
        tertiary = Lavender,
        onTertiary = Color.White,
        background = Mist,
        onBackground = Ink,
        surface = Color.White,
        onSurface = Ink,
        surfaceVariant = Cloud,
        onSurfaceVariant = Color(0xFF617069),
        outline = Color(0xFFD4DED9),
        error = Color(0xFFB6473B),
        errorContainer = Color(0xFFFFE2DD),
    )

private val SystemDarkColors =
    darkColorScheme(
        primary = Color(0xFF61D6AD),
        onPrimary = Color(0xFF073D2C),
        primaryContainer = Color(0xFF155E49),
        onPrimaryContainer = Color(0xFFB9F6DE),
        secondary = Color(0xFFAFC3E8),
        onSecondary = Color(0xFF1D2A43),
        secondaryContainer = Color(0xFF2A3A5B),
        onSecondaryContainer = Color(0xFFDCE7FF),
        tertiary = Color(0xFFBBB1FF),
        onTertiary = Color(0xFF29215E),
        background = Color(0xFF101722),
        onBackground = Color(0xFFE8F0EC),
        surface = Color(0xFF172130),
        onSurface = Color(0xFFE8F0EC),
        surfaceVariant = Color(0xFF253448),
        onSurfaceVariant = Color(0xFFB2C1BB),
        outline = Color(0xFF42564F),
        error = Color(0xFFFFB4A9),
        errorContainer = Color(0xFF6A2C25),
    )

private val WhiteColors =
    lightColorScheme(
        primary = Color(0xFF356A86),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDCECF5),
        onPrimaryContainer = Color(0xFF123447),
        secondary = Color(0xFF5E7180),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFEAF0F4),
        onSecondaryContainer = Color(0xFF263642),
        tertiary = Color(0xFF7085A2),
        onTertiary = Color.White,
        background = Color(0xFFF8FAFC),
        onBackground = Color(0xFF1D2933),
        surface = Color.White,
        onSurface = Color(0xFF1D2933),
        surfaceVariant = Color(0xFFEEF2F5),
        onSurfaceVariant = Color(0xFF64727C),
        outline = Color(0xFFD5DEE4),
        error = Color(0xFFB84E4E),
        errorContainer = Color(0xFFFFE4E1),
    )

private val CreamColors =
    lightColorScheme(
        primary = Color(0xFF6F8064),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE3ECD9),
        onPrimaryContainer = Color(0xFF263622),
        secondary = Color(0xFF927B62),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF2E8D9),
        onSecondaryContainer = Color(0xFF443628),
        tertiary = Color(0xFF9B6D5F),
        onTertiary = Color.White,
        background = Color(0xFFFFF9EF),
        onBackground = Color(0xFF332D27),
        surface = Color(0xFFFFFCF6),
        onSurface = Color(0xFF332D27),
        surfaceVariant = Color(0xFFF5EDDF),
        onSurfaceVariant = Color(0xFF756A5C),
        outline = Color(0xFFE0D4C3),
        error = Color(0xFFB55345),
        errorContainer = Color(0xFFFFE3DB),
    )

private val GreenBlueColors =
    lightColorScheme(
        primary = Color(0xFF3E7C78),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFD6EFEB),
        onPrimaryContainer = Color(0xFF123C3A),
        secondary = Color(0xFF4F7291),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDDEAF5),
        onSecondaryContainer = Color(0xFF1D3449),
        tertiary = Color(0xFF6B7FA1),
        onTertiary = Color.White,
        background = Color(0xFFF1F8F7),
        onBackground = Color(0xFF1B3030),
        surface = Color(0xFFFAFDFC),
        onSurface = Color(0xFF1B3030),
        surfaceVariant = Color(0xFFE5F0EF),
        onSurfaceVariant = Color(0xFF607675),
        outline = Color(0xFFCFE0DE),
        error = Color(0xFFB34F4F),
        errorContainer = Color(0xFFFFE1DE),
    )

private val BlackColors =
    darkColorScheme(
        primary = Color(0xFF8ED0C4),
        onPrimary = Color(0xFF123B38),
        primaryContainer = Color(0xFF28514D),
        onPrimaryContainer = Color(0xFFD0F2EA),
        secondary = Color(0xFFAFC9E1),
        onSecondary = Color(0xFF1D3448),
        secondaryContainer = Color(0xFF2D455D),
        onSecondaryContainer = Color(0xFFDDEEFF),
        tertiary = Color(0xFFC6C0F1),
        onTertiary = Color(0xFF302D50),
        background = Color(0xFF080A0B),
        onBackground = Color(0xFFE9F0EE),
        surface = Color(0xFF111516),
        onSurface = Color(0xFFE9F0EE),
        surfaceVariant = Color(0xFF202829),
        onSurfaceVariant = Color(0xFFB6C5C1),
        outline = Color(0xFF455553),
        error = Color(0xFFFFB4AB),
        errorContainer = Color(0xFF672D28),
    )

@Composable
fun BudgetSphereTheme(
    mode: String = "System",
    accent: Color? = null,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        "Black", "Dark" -> true
        "White", "Cream", "Green Blue", "Light" -> false
        else -> isSystemInDarkTheme()
    }
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity, dark) {
        val style = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        activity?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose {}
    }
    val baseColors = when (mode) {
        "White", "Light" -> WhiteColors
        "Black", "Dark" -> BlackColors
        "Cream" -> CreamColors
        "Green Blue" -> GreenBlueColors
        else -> if (dark) SystemDarkColors else SystemLightColors
    }
    val primary by animateColorAsState(
        if (accent == null) baseColors.primary else lerp(baseColors.primary, accent, 0.24f),
        label = "Workspace accent",
    )
    MaterialTheme(
        colorScheme = baseColors.copy(primary = primary),
        typography = Typography().withBudgetSphereScale(),
        shapes = Shapes(
            extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(10),
            small = androidx.compose.foundation.shape.RoundedCornerShape(12),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(18),
            large = androidx.compose.foundation.shape.RoundedCornerShape(24),
            extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(30),
        ),
        content = content,
    )
}

private fun Typography.withBudgetSphereScale() = copy(
    displayLarge = displayLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
    headlineLarge = headlineLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
    headlineMedium = headlineMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
    titleLarge = titleLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
    titleMedium = titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
    bodyLarge = bodyLarge.copy(lineHeight = bodyLarge.lineHeight * 1.15f),
    labelLarge = labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
)
