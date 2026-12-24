package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.stringsFor

private val StudyFlowDarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = Color(0xFF14073B),
    primaryContainer = Color(0xFF2D1E63),
    onPrimaryContainer = LavenderGlow,
    secondary = IndigoAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E2B58),
    onSecondaryContainer = Color(0xFFD6DCFF),
    tertiary = EmeraldBreak,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = EmeraldDeep,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = NavyCanvas,
    onBackground = TextPrimaryDark,
    surface = NavySurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = NavySurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = NavyVoid,
    surfaceContainerLow = NavyCanvas,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceHigh,
    surfaceContainerHighest = NavySurfaceHighest,
    outline = NavyOutline,
    outlineVariant = NavyOutlineSubtle,
    error = RoseUrgent,
    onError = Color(0xFF4C0519),
    errorContainer = RoseDeep,
    onErrorContainer = Color(0xFFFFE4E6)
)

private val StudyFlowLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E0FF),
    onPrimaryContainer = Color(0xFF1D0D61),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8F9FD),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFE1E6F5),
    outline = LightOutline,
    outlineVariant = Color(0xFFE5EAF5),
    error = Color(0xFFE11D48),
    onError = Color.White
)

val StudyFlowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StudyFlowTheme(
    darkTheme: Boolean = true,
    language: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudyFlowDarkColorScheme else StudyFlowLightColorScheme
    val typography = if (language == AppLanguage.AR) StudyFlowArabicTypography else StudyFlowTypography
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppLanguage provides language,
        LocalStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = StudyFlowShapes,
            content = content
        )
    }
}
