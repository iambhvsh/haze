package `in`.iambhvsh.haze.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal fun brandDarkColorScheme(): ColorScheme = darkColorScheme(
    primary = VibrantPrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = VibrantPrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = VibrantSecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = VibrantSecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = VibrantTertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = VibrantTertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark
)

internal fun brandLightColorScheme(): ColorScheme = lightColorScheme(
    primary = VibrantPrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = VibrantPrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = VibrantSecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = VibrantSecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,
    tertiary = VibrantTertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = VibrantTertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight
)

/** True-black page with pinned neutrals so wallpaper tints don't hurt contrast on OLED. */
internal fun ColorScheme.withAmoledSurfaces(): ColorScheme = copy(
    background = AmoledBackground,
    onBackground = AmoledOnSurface,
    surface = AmoledSurface,
    onSurface = AmoledOnSurface,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = AmoledOnSurfaceVariant,
    // Keep surfaceTint black so elevation uses container steps without adding a purple cast.
    surfaceTint = AmoledBackground,
    surfaceDim = AmoledSurfaceDim,
    surfaceBright = AmoledSurfaceBright,
    surfaceContainerLowest = AmoledSurfaceContainerLowest,
    surfaceContainerLow = AmoledSurfaceContainerLow,
    surfaceContainer = AmoledSurfaceContainer,
    surfaceContainerHigh = AmoledSurfaceContainerHigh,
    surfaceContainerHighest = AmoledSurfaceContainerHighest,
    inverseSurface = AmoledInverseSurface,
    inverseOnSurface = AmoledInverseOnSurface,
    outline = AmoledOutline,
    outlineVariant = AmoledOutlineVariant,
    scrim = Color.Black
)

/** Always light because scrims are dark in both light and dark themes. */
val ColorScheme.onScrim: Color get() = Color.White
