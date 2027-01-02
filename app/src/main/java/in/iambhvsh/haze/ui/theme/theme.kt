package `in`.iambhvsh.haze.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import `in`.iambhvsh.haze.data.settings.AccentColor

private val PureBlack = Color(0xFF000000)
private val ExpressiveMotionScheme = MotionScheme.expressive()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HazeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    accentColor: AccentColor = AccentColor.PERIWINKLE,
    /** True-black surfaces; dark themes only. */
    amoled: Boolean = false,
    /** The TV layout keeps the system typeface it was drawn for. */
    television: Boolean = false,
    content: @Composable () -> Unit
) {
    val isOled = darkTheme && amoled
    val context = LocalContext.current
    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        remember(darkTheme, isOled, context) {
            val dynamic = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (isOled) {
                val darkSurface = Color(0xFF0E0E0E)
                val lighterSurface = Color(0xFF161616)
                dynamic.copy(
                    background = PureBlack,
                    surface = PureBlack,
                    surfaceDim = PureBlack,
                    surfaceBright = darkSurface,
                    surfaceContainerLowest = PureBlack,
                    surfaceContainerLow = darkSurface,
                    surfaceContainer = darkSurface,
                    surfaceContainerHigh = lighterSurface,
                    surfaceContainerHighest = lighterSurface,
                )
            } else {
                dynamic
            }
        }
    } else {
        rememberDynamicColorScheme(
            seedColor = Color(accentColor.argb),
            isDark = darkTheme,
            isAmoled = isOled,
            specVersion = if (isOled) ColorSpec.SpecVersion.SPEC_2021 else ColorSpec.SpecVersion.SPEC_2025
        )
    }

    val view = LocalView.current
    val overArtwork = StatusBarArtwork.claims > 0
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).let { controller ->
                controller.isAppearanceLightStatusBars = !darkTheme && !overArtwork
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalAmoledBlack provides isOled,
        LocalContentColor provides colorScheme.onBackground
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = if (television) PlainTypography else Typography,
            shapes = ExpressiveShapes,
            motionScheme = ExpressiveMotionScheme,
            content = content
        )
    }
}

/** Whether the app is drawing the AMOLED/OLED variant: a dark theme with true-black pages. */
val LocalAmoledBlack = staticCompositionLocalOf { false }

/**
 * The page behind grouped lists such as Settings. Matches shelf's Theme: `surface` on normal
 * Light/Dark (so `surfaceContainer` cards stand out clearly) and pure black on OLED.
 */
@Composable
@ReadOnlyComposable
fun groupedPageColor(): Color =
    if (LocalAmoledBlack.current) MaterialTheme.colorScheme.background
    else MaterialTheme.colorScheme.surface
