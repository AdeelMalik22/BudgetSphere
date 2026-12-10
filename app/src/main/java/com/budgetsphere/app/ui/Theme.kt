package com.budgetsphere.app.ui

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Navy = Color(0xFF14213D)

private val LightColors = lightColorScheme(
    primary = Color(0xFF3156C7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7EDFF),
    onPrimaryContainer = Color(0xFF203C99),
    secondary = Color(0xFF46546C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBEFF6),
    onSecondaryContainer = Color(0xFF33425C),
    tertiary = Color(0xFF087456),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDEF4EB),
    onTertiaryContainer = Color(0xFF08533F),
    background = Color(0xFFF5F7FC),
    onBackground = Color(0xFF17233B),
    surface = Color.White,
    onSurface = Color(0xFF17233B),
    surfaceVariant = Color(0xFFEFF2F8),
    onSurfaceVariant = Color(0xFF52617A),
    outline = Color(0xFF75839A),
    outlineVariant = Color(0xFFDCE3EF),
    surfaceContainerLow = Color(0xFFF0F3F9),
    surfaceContainer = Color(0xFFEAEEF6),
    surfaceContainerHigh = Color(0xFFE5EBF5),
    error = Color(0xFFAD303D),
    onError = Color.White,
    errorContainer = Color(0xFFFFE8E9),
    onErrorContainer = Color(0xFF801B29),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFAEC0FF),
    onPrimary = Color(0xFF172F82),
    primaryContainer = Color(0xFF283B75),
    onPrimaryContainer = Color(0xFFDEE5FF),
    secondary = Color(0xFFB8C5DF),
    onSecondary = Color(0xFF23324B),
    secondaryContainer = Color(0xFF263551),
    onSecondaryContainer = Color(0xFFDCE6FC),
    tertiary = Color(0xFF85DCBD),
    onTertiary = Color(0xFF003827),
    tertiaryContainer = Color(0xFF174F3E),
    onTertiaryContainer = Color(0xFFAAEFD7),
    background = Color(0xFF0F1728),
    onBackground = Color(0xFFEBF0FF),
    surface = Color(0xFF172338),
    onSurface = Color(0xFFEBF0FF),
    surfaceVariant = Color(0xFF22314B),
    onSurfaceVariant = Color(0xFFB5C2DA),
    outline = Color(0xFF8898B4),
    outlineVariant = Color(0xFF354664),
    surfaceContainerLow = Color(0xFF18253A),
    surfaceContainer = Color(0xFF1C2A41),
    surfaceContainerHigh = Color(0xFF263550),
    error = Color(0xFFFFB3BA),
    onError = Color(0xFF650E20),
    errorContainer = Color(0xFF672637),
    onErrorContainer = Color(0xFFFFD9DD),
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

private val FinanceTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(
            fontSize = 38.sp,
            lineHeight = 44.sp,
            letterSpacing = (-1.1).sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
        ),
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp),
        headlineMedium = headlineMedium.copy(
            fontSize = 28.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
        ),
        titleLarge = titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
    )
}

@Composable
fun BudgetSphereTheme(mode: String = "System", content: @Composable () -> Unit) {
    val dark = when (mode) {
        "Dark", "Black" -> true
        "Light", "White", "Cream", "Green Blue" -> false
        else -> isSystemInDarkTheme()
    }
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity, dark) {
        val transparent = android.graphics.Color.TRANSPARENT
        val style = if (dark) SystemBarStyle.dark(transparent)
        else SystemBarStyle.light(transparent, transparent)
        activity?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        onDispose {}
    }
    MaterialTheme(
        colorScheme = when (mode) {
            "White" -> LightColors.copy(background = Color.White)
            "Black" -> DarkColors.copy(background = Color(0xFF090D15))
            "Cream" -> CreamColors
            "Green Blue" -> GreenBlueColors
            else -> if (dark) DarkColors else LightColors
        },
        typography = FinanceTypography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(6.dp),
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}
