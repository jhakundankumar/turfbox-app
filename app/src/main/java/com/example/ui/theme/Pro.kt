package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

// =========================================================================
// PRO theme: one accent, one typeface, four text styles, outline icons and
// glass on floating layers only. Follows the phone's dark / light setting.
// =========================================================================

@Composable
fun isPro(): Boolean = LocalAppThemeMode.current == AppThemeMode.PRO

/** Pro follows the system setting; every other theme is fixed. */
@Composable
fun AppThemeMode.isDarkNow(): Boolean = if (this == AppThemeMode.PRO) isSystemInDarkTheme() else isDark

/** Semantic colours. Every text / background pair used is at least 4.5:1. */
class ProTokens(
    val surface: Color,
    val surfaceSecondary: Color,
    val surfaceRaised: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val accent: Color,
    val accentForeground: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val errorForeground: Color,
    val live: Color,
    val glass: Color,
    val glassEdge: Color
)

val ProDark = ProTokens(
    surface = Color(0xFF0B0F0D),
    surfaceSecondary = Color(0xFF161C19),
    surfaceRaised = Color(0xFF222B26),
    textPrimary = Color(0xFFF2F5F3),
    textSecondary = Color(0xFFA3B0A8),
    border = Color(0xFF2B352F),
    accent = Color(0xFFCEFA36),
    accentForeground = Color(0xFF0A110D),
    success = Color(0xFF5CCB8A),
    warning = Color(0xFFF0B44C),
    error = Color(0xFFFF7278),
    errorForeground = Color(0xFF0B0F0D),
    live = Color(0xFFFF7A66),
    glass = Color(0xFF1C2420),
    glassEdge = Color(0x24FFFFFF)
)

val ProLight = ProTokens(
    surface = Color(0xFFECF0ED),
    surfaceSecondary = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFE1E7E3),
    textPrimary = Color(0xFF101613),
    textSecondary = Color(0xFF4F5D55),
    border = Color(0xFFC5CEC8),
    accent = Color(0xFF0E6B38),
    accentForeground = Color(0xFFFFFFFF),
    success = Color(0xFF1A7A45),
    warning = Color(0xFF7D5100),
    error = Color(0xFFB3203A),
    errorForeground = Color(0xFFFFFFFF),
    live = Color(0xFFB93A20),
    glass = Color(0xFFFFFFFF),
    glassEdge = Color(0x1A101613)
)

/** Tokens for Pro screens. Only read these inside a Pro branch. */
val pro: ProTokens
    @Composable get() = if (isSystemInDarkTheme()) ProDark else ProLight

object ProSpace {
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
    val xl = 32.dp
    val xxl = 48.dp
}

val ProCardShape = RoundedCornerShape(24.dp)
val ProKeyShape = RoundedCornerShape(16.dp)

internal fun proColorScheme(t: ProTokens, dark: Boolean) =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = t.accent,
        onPrimary = t.accentForeground,
        primaryContainer = t.surfaceRaised,
        onPrimaryContainer = t.textPrimary,
        secondary = t.accent,
        onSecondary = t.accentForeground,
        secondaryContainer = t.accent, // selected chips and rail items
        onSecondaryContainer = t.accentForeground,
        tertiary = t.warning,
        onTertiary = t.errorForeground,
        tertiaryContainer = t.surfaceRaised,
        onTertiaryContainer = t.textPrimary,
        error = t.error,
        onError = t.errorForeground,
        errorContainer = t.surfaceRaised,
        onErrorContainer = t.error,
        background = t.surface,
        onBackground = t.textPrimary,
        surface = t.surface,
        onSurface = t.textPrimary,
        surfaceVariant = t.surfaceSecondary,
        onSurfaceVariant = t.textSecondary,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = t.surface,
        surfaceContainerLow = t.surfaceSecondary,
        surfaceContainer = t.surfaceSecondary,
        surfaceContainerHigh = t.surfaceRaised,
        surfaceContainerHighest = t.surfaceRaised,
        outline = t.border,
        outlineVariant = t.border
    )

internal fun proScoreColors(t: ProTokens) = TurfScoreColors(
    fourAccent = t.accent,
    fourContainer = t.surfaceSecondary,
    sixAccent = t.accent,
    sixOnAccent = t.accentForeground,
    sixContainer = t.surfaceRaised,
    wicketAccent = t.error,
    wicketContainer = t.surfaceRaised,
    extraAccent = t.textSecondary,
    extraContainer = t.surfaceRaised,
    turfAccent = t.accent,
    turfContainer = t.surfaceRaised,
    dotBallSurface = t.surfaceRaised,
    teamAColor = t.accent,
    teamBColor = t.textSecondary,
    playerLinkColor = t.textPrimary,
    overHeaderAccent = t.textPrimary,
    limeAccent = t.accent,
    onLimeAccent = t.accentForeground,
    skyAccent = t.textSecondary,
    skyContainer = t.surfaceRaised,
    amberAccent = t.warning,
    amberContainer = t.surfaceRaised,
    coralAccent = t.error,
    coralContainer = t.surfaceRaised,
    heroDockBg = t.surfaceSecondary,
    heroDockOnBg = t.textPrimary,
    heroDockMuted = t.textSecondary,
    heroBannerBg = t.surfaceSecondary,
    heroBannerStripe = t.surfaceRaised,
    surfaceBorder = t.border,
    navBarBg = t.glass,
    navActivePill = t.accent
)

// ---- Type: Title, Headline, Body, Caption -------------------------------

val ProFontFamily = FontFamily(
    Font(R.font.barlow_semi_condensed_regular, FontWeight.Normal),
    Font(R.font.barlow_semi_condensed_semibold, FontWeight.SemiBold)
)

private fun proStyle(size: Int, line: Int, weight: FontWeight) = TextStyle(
    fontFamily = ProFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontFeatureSettings = "tnum" // scores and stats line up
)

object ProType {
    val title = proStyle(40, 48, FontWeight.SemiBold)
    val headline = proStyle(20, 24, FontWeight.SemiBold)
    val body = proStyle(16, 24, FontWeight.Normal)
    val bodyStrong = proStyle(16, 24, FontWeight.SemiBold)
    val caption = proStyle(14, 20, FontWeight.Normal)
}

/** Every Material style lands on one of the four Pro styles, so shared screens follow along. */
val ProTypography = Typography(
    displayLarge = ProType.title, displayMedium = ProType.title, displaySmall = ProType.title,
    headlineLarge = ProType.title, headlineMedium = ProType.headline, headlineSmall = ProType.headline,
    titleLarge = ProType.headline, titleMedium = ProType.bodyStrong, titleSmall = ProType.bodyStrong,
    bodyLarge = ProType.body, bodyMedium = ProType.body, bodySmall = ProType.caption,
    labelLarge = ProType.bodyStrong, labelMedium = ProType.caption, labelSmall = ProType.caption
)

// ---- Shared component tweaks --------------------------------------------

/** Thin edge for white cards and keys on the light background; dark needs none. */
@Composable
fun proEdge(): BorderStroke? = if (isSystemInDarkTheme()) null else BorderStroke(1.dp, pro.border)

/** Pro cards have no outline in dark unless it carries meaning (selected, warning...). */
@Composable
internal fun proCardBorder(border: BorderStroke?): BorderStroke? {
    if (!isSystemInDarkTheme()) return border
    val plain = LocalTurfScoreColors.current.surfaceBorder
    return border?.takeUnless { (it.brush as? SolidColor)?.value == plain }
}

// ---- Glass, for floating layers only ------------------------------------

/** Space the floating bar covers at the bottom of the main tabs (0 in other themes and on other screens). */
val LocalFloatingBarInset = compositionLocalOf { 0.dp }

class GlassBackdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberGlassBackdrop(): GlassBackdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdrop(layer) }
}

// ponytail: real blur needs Android 12; older phones get a nearly solid bar.
private val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** Put on the content that scrolls behind the glass. */
fun Modifier.glassSource(backdrop: GlassBackdrop): Modifier =
    if (!canBlur) this
    else onGloballyPositioned { backdrop.origin = it.positionInRoot() }
        .drawWithContent {
            backdrop.layer.record { this@drawWithContent.drawContent() }
            drawLayer(backdrop.layer)
        }

/** Blurred, tinted panel with a light edge. */
@Composable
fun GlassPanel(
    backdrop: GlassBackdrop,
    shape: Shape,
    modifier: Modifier = Modifier,
    blur: Dp = 24.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val t = pro
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.clip(shape).onGloballyPositioned { origin = it.positionInRoot() }) {
        if (canBlur) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = BlurEffect(blur.toPx(), blur.toPx(), TileMode.Clamp)
                        clip = true
                    }
                    .background(t.surface)
                    .drawBehind {
                        val d = backdrop.origin - origin
                        translate(d.x, d.y) { drawLayer(backdrop.layer) }
                    }
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(t.glass.copy(alpha = if (canBlur) 0.72f else 0.96f))
                .border(1.dp, t.glassEdge, shape)
        )
        content()
    }
}
