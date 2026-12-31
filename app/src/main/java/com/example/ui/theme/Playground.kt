package com.example.ui.theme

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.Card as M3Card
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.OutlinedButton as M3OutlinedButton

// =========================================================================
// PLAYGROUND theme: kids / game look. Sunny colours, ink outlines, sticker
// icons and chunky 3D buttons. Everything here is a no-op in other themes,
// so Floodlight, Daylight and Classic render exactly as before.
// =========================================================================

val PlayInk = Color(0xFF1F2A44)
val PlaySky = Color(0xFFCDEBFF)
val PlaySunny = Color(0xFFFFC93C)
val PlayGrass = Color(0xFF4CC35B)
val PlayTangerine = Color(0xFFFF8A3D)
val PlayGrape = Color(0xFF7C4DEB)
val PlayCherry = Color(0xFFE8344A)
val PlayOcean = Color(0xFF2F6FE4)
val PlayCream = Color(0xFFFFF4D1)
private val PlayDisabledFill = Color(0xFFE3E8EF)
private val PlayDisabledInk = Color(0xFF5B6478)

internal val PlaygroundColorScheme = lightColorScheme(
    primary = Color(0xFF1E7F3A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F5DA),
    onPrimaryContainer = Color(0xFF0B3D18),
    secondary = PlayOcean,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE8FF),
    onSecondaryContainer = Color(0xFF0B2A66),
    tertiary = Color(0xFFA85B00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF1C7),
    onTertiaryContainer = Color(0xFF4A3000),
    error = Color(0xFFD42A40),
    onError = Color.White,
    errorContainer = Color(0xFFFFE0E4),
    onErrorContainer = Color(0xFF7A0F1E),
    background = PlaySky,
    onBackground = PlayInk,
    surface = Color.White,
    onSurface = PlayInk,
    surfaceVariant = Color(0xFFEEF6FF),
    onSurfaceVariant = Color(0xFF4A5470),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7FBFF),
    surfaceContainer = Color.White,
    surfaceContainerHigh = PlayCream,
    surfaceContainerHighest = Color(0xFFE6F1FF),
    outline = PlayInk,
    outlineVariant = Color(0xFF9FB3CF)
)

internal val PlaygroundScoreColors = TurfScoreColors(
    fourAccent = Color(0xFFB94A0C),
    fourContainer = Color(0xFFFFE3CF),
    sixAccent = PlayGrape,
    sixOnAccent = Color.White,
    sixContainer = Color(0xFFEBE3FF),
    wicketAccent = Color(0xFFD42A40),
    wicketContainer = Color(0xFFFFE0E4),
    extraAccent = PlayOcean,
    extraContainer = Color(0xFFDCE8FF),
    turfAccent = Color(0xFF1E7F3A),
    turfContainer = Color(0xFFD6F5DA),
    dotBallSurface = Color(0xFFEEF6FF),
    teamAColor = Color(0xFF1E7F3A),
    teamBColor = PlayOcean,
    playerLinkColor = PlayInk,
    overHeaderAccent = PlayInk,
    limeAccent = Color(0xFF1E7F3A),
    onLimeAccent = Color.White,
    skyAccent = PlayOcean,
    skyContainer = Color(0xFFDCE8FF),
    amberAccent = Color(0xFFA85B00),
    amberContainer = Color(0xFFFFF1C7),
    coralAccent = PlayCherry,
    coralContainer = Color(0xFFFFE0E4),
    heroDockBg = PlayGrass,
    heroDockOnBg = PlayInk,
    heroDockMuted = Color(0xFF1F4A27),
    heroBannerBg = PlayOcean,
    heroBannerStripe = Color(0xFF2A63CC),
    surfaceBorder = PlayInk,
    navBarBg = Color.White,
    navActivePill = PlaySunny
)

@Composable
fun isPlayground(): Boolean = LocalAppThemeMode.current == AppThemeMode.PLAYGROUND

/** Ink or white, whichever reads on [fill]. */
fun playContentOn(fill: Color): Color = if (fill.luminance() > 0.36f) PlayInk else Color.White

/** Score-pad key fill in Playground (null in other themes). */
@Composable
fun playKeyFill(label: String): Color? {
    if (!isPlayground()) return null
    return when (label) {
        "0" -> Color.White
        "4" -> PlayTangerine
        "6" -> PlayGrape
        "WD", "NB", "LB", "B" -> PlayOcean
        "W", "OUT", "WICKET" -> PlayCherry
        else -> if (label.firstOrNull()?.isDigit() == true) PlaySunny else null
    }
}

/** Fredoka in Playground, else [default]. For hard-coded score fonts. */
@Composable
fun playFont(default: FontFamily): FontFamily =
    if (isPlayground()) FredokaFontFamily else if (isPro()) ProFontFamily else default

/** Thick ink outline in Playground, else [default]. */
@Composable
fun playBorder(default: BorderStroke?): BorderStroke? = if (isPlayground()) BorderStroke(2.5.dp, PlayInk) else default

/**
 * Chunky 3D look: a solid ink base under the shape that the face sinks into when pressed.
 * Keeps the element's outer size (the face gives up [depth] at the bottom). No-op outside Playground.
 */
@Composable
fun Modifier.play3D(
    shape: Shape,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    depth: Dp = 5.dp
): Modifier {
    if (!isPlayground()) return this
    val src = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sink by animateDpAsState(if (pressed || !enabled) depth else 0.dp, label = "play3dSink")
    return this
        .padding(bottom = depth)
        .offset(y = sink)
        .drawBehind {
            val outline = shape.createOutline(size, layoutDirection, this)
            translate(top = (depth - sink).toPx()) { drawOutline(outline, PlayInk) }
        }
}

/**
 * Drop-in for `.clip(shape).clickable(enabled, onClick)` on custom key surfaces:
 * identical in other themes, 3D and pressable in Playground.
 */
@Composable
fun Modifier.playPressable(shape: Shape, enabled: Boolean, onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    return this
        .play3D(shape, enabled, src)
        .clip(shape)
        .clickable(interactionSource = src, indication = LocalIndication.current, enabled = enabled, onClick = onClick)
}

private val PlayButtonShape = RoundedCornerShape(18.dp)

// ---- Themed drop-ins for Material components (same signatures) -----------

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    elevation: ButtonElevation? = ButtonDefaults.buttonElevation(),
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val src = interactionSource ?: remember { MutableInteractionSource() }
    if (isPro()) {
        val isError = colors.containerColor == MaterialTheme.colorScheme.error
        M3Button(
            onClick, modifier.heightIn(min = 48.dp), enabled, ProCardShape,
            if (isError) colors.copy(contentColor = MaterialTheme.colorScheme.onError) else colors,
            null, border, contentPadding, src, content
        )
        return
    }
    if (!isPlayground()) {
        M3Button(onClick, modifier, enabled, shape, colors, elevation, border, contentPadding, src, content)
        return
    }
    val scheme = MaterialTheme.colorScheme
    val fill = when (colors.containerColor) {
        scheme.primary -> PlayGrass
        scheme.secondary -> PlayOcean
        scheme.error -> PlayCherry
        else -> colors.containerColor.copy(alpha = 1f)
    }
    M3Button(
        onClick = onClick,
        modifier = modifier.play3D(PlayButtonShape, enabled, src),
        enabled = enabled,
        shape = PlayButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = fill,
            contentColor = playContentOn(fill),
            disabledContainerColor = PlayDisabledFill,
            disabledContentColor = PlayDisabledInk
        ),
        elevation = null,
        border = BorderStroke(2.5.dp, if (enabled) PlayInk else PlayDisabledInk),
        contentPadding = contentPadding,
        interactionSource = src,
        content = content
    )
}

@Suppress("DEPRECATION")
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.outlinedShape,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit
) {
    val src = interactionSource ?: remember { MutableInteractionSource() }
    if (isPro()) {
        M3OutlinedButton(
            onClick, modifier.heightIn(min = 48.dp), enabled, ProCardShape, colors, null,
            border ?: BorderStroke(1.dp, MaterialTheme.colorScheme.outline), contentPadding, src, content
        )
        return
    }
    if (!isPlayground()) {
        M3OutlinedButton(onClick, modifier, enabled, shape, colors, elevation, border ?: ButtonDefaults.outlinedButtonBorder, contentPadding, src, content)
        return
    }
    M3OutlinedButton(
        onClick = onClick,
        modifier = modifier.play3D(PlayButtonShape, enabled, src),
        enabled = enabled,
        shape = PlayButtonShape,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White,
            contentColor = PlayInk,
            disabledContainerColor = PlayDisabledFill,
            disabledContentColor = PlayDisabledInk
        ),
        elevation = null,
        border = BorderStroke(2.5.dp, if (enabled) PlayInk else PlayDisabledInk),
        contentPadding = contentPadding,
        interactionSource = src,
        content = content
    )
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = CardDefaults.shape,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (isPro()) {
        M3Card(modifier, shape, colors, CardDefaults.cardElevation(0.dp), proCardBorder(border), content)
        return
    }
    if (!isPlayground()) {
        M3Card(modifier, shape, colors, elevation, border, content)
        return
    }
    M3Card(
        modifier = modifier.play3D(shape, depth = 4.dp),
        shape = shape,
        colors = colors,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(2.dp, PlayInk),
        content = content
    )
}

/** Material Icon, swapped for a colour sticker in Playground and a Lucide outline in Pro when one exists. */
@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val sticker = if (isPlayground()) PlaygroundIcons.forMaterial(imageVector.name) else null
    if (sticker != null) M3Icon(sticker, contentDescription, modifier, tint = Color.Unspecified)
    else {
        val vector = if (isPro()) LucideIcons.forMaterial(imageVector.name) ?: imageVector else imageVector
        M3Icon(vector, contentDescription, modifier, tint)
    }
}

// ---- Sticker icons -------------------------------------------------------

private class Part(val d: String, val fill: Color?, val width: Float = 1.6f, val stroke: Color = PlayInk)

private fun c(cx: Float, cy: Float, r: Float) =
    "M${cx - r},$cy a$r,$r 0 1,0 ${2 * r},0 a$r,$r 0 1,0 ${-2 * r},0 Z"

private fun rr(x: Float, y: Float, w: Float, h: Float, r: Float) =
    "M${x + r},$y h${w - 2 * r} a$r,$r 0 0 1 $r,$r v${h - 2 * r} a$r,$r 0 0 1 -$r,$r " +
        "h${-(w - 2 * r)} a$r,$r 0 0 1 -$r,-$r v${-(h - 2 * r)} a$r,$r 0 0 1 $r,-$r Z"

private fun sticker(name: String, vararg parts: Part): ImageVector =
    ImageVector.Builder(name = "Play.$name", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            parts.forEach {
                addPath(
                    pathData = addPathNodes(it.d),
                    fill = it.fill?.let(::SolidColor),
                    stroke = SolidColor(it.stroke),
                    strokeLineWidth = it.width,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                )
            }
        }
        .build()

object PlaygroundIcons {
    val Arena = sticker("Arena", Part("M3 11L12 3.8 21 11v9H3z", PlaySunny), Part(rr(9.5f, 13f, 5f, 7f, 1f), PlayTangerine))
    val Players = sticker(
        "Players",
        Part(c(8.5f, 8f, 3.2f), PlaySunny), Part("M2.5 20c0-4 2.7-6.5 6-6.5s6 2.5 6 6.5z", PlayOcean),
        Part(c(16.5f, 9f, 2.7f), PlaySunny), Part("M14.8 14.2c.6-.3 1.1-.4 1.7-.4 2.8 0 5 2.2 5 6.2h-5", PlayGrass)
    )
    val Person = sticker("Person", Part(c(12f, 8f, 4f), PlaySunny), Part("M4.5 21c0-4.5 3.4-7.5 7.5-7.5s7.5 3 7.5 7.5z", PlayOcean))
    val Clock = sticker("Clock", Part(c(12f, 12f, 9f), PlaySky), Part("M12 7v5l3.5 2.2", null, 2f))
    val Stats = sticker(
        "Stats",
        Part(rr(3f, 12f, 5f, 9f, 1.2f), PlayGrass), Part(rr(9.5f, 7f, 5f, 14f, 1.2f), PlaySunny), Part(rr(16f, 3f, 5f, 18f, 1.2f), PlayTangerine)
    )
    val Trophy = sticker(
        "Trophy",
        Part("M7 3h10v5a5 5 0 0 1-10 0z", PlaySunny),
        Part("M7 5H4v1.5A3.5 3.5 0 0 0 7.5 10M17 5h3v1.5A3.5 3.5 0 0 1 16.5 10", null),
        Part("M12 13v4", null), Part(rr(7.5f, 17f, 9f, 4f, 1f), PlayTangerine)
    )
    val Live = sticker(
        "Live",
        Part(c(12f, 12f, 3f), PlayCherry),
        Part("M7.5 7.5a6.4 6.4 0 0 0 0 9M16.5 7.5a6.4 6.4 0 0 1 0 9M4.6 4.6a10.5 10.5 0 0 0 0 14.8M19.4 4.6a10.5 10.5 0 0 1 0 14.8", null, 1.8f)
    )
    val Undo = sticker("Undo", Part("M9 4L3.5 9 9 14V11c5 0 8 1.5 10.5 6 0-6-3.5-10-10.5-10z", PlaySunny))
    val Refresh = sticker("Refresh", Part("M19.5 9.5a8 8 0 1 0 .5 5", null, 2f), Part("M20.5 3.5v6h-6z", PlayGrass))
    val Scorecard = sticker(
        "Scorecard",
        Part(rr(4.5f, 4f, 15f, 17.5f, 2f), Color.White), Part(rr(8.5f, 2.5f, 7f, 3.5f, 1f), PlayOcean),
        Part("M8 10.5h8M8 14h8M8 17.5h5", null)
    )
    val BatBall = sticker(
        "BatBall",
        Part("M13.86 2.01L17.14 4.31 8.54 16.59 5.26 14.29Z", PlayTangerine), Part("M5.6 17.6l-2 2.8", null, 2.2f),
        Part(c(17.5f, 17.5f, 3.6f), PlayCherry)
    )
    val Qr = sticker(
        "Qr",
        Part(rr(3f, 3f, 7f, 7f, 1.5f), PlaySunny), Part(rr(14f, 3f, 7f, 7f, 1.5f), PlaySunny), Part(rr(3f, 14f, 7f, 7f, 1.5f), PlaySunny),
        Part("M14 14h3v3h-3zM18 18h3v3h-3z", PlayInk)
    )
    val Palette = sticker(
        "Palette",
        Part("M12 3a9 9 0 1 0 0 18c1.5 0 2-1 2-2s-1-1.5-1-2.5 1-1.5 2-1.5h2a4 4 0 0 0 4-4c0-4.5-4-8-9-8z", PlayCream),
        Part(c(7.5f, 11f, 1.6f), PlayCherry), Part(c(10f, 7f, 1.6f), PlayGrass), Part(c(15f, 7f, 1.6f), PlayOcean)
    )
    val AddPlayer = sticker(
        "AddPlayer",
        Part(c(9f, 8f, 3.5f), PlaySunny), Part("M2.5 20.5c0-4 2.9-7 6.5-7s6.5 3 6.5 7z", PlayOcean),
        Part(c(18.5f, 12.5f, 4f), PlayGrass), Part("M18.5 10.5v4M16.5 12.5h4", null, 1.8f)
    )
    val Swap = sticker(
        "Swap",
        Part("M4 8h14l-3.5-3.5", null, 2f), Part("M20 16H6l3.5 3.5", null, 2f),
        Part(c(4f, 8f, 2f), PlayTangerine), Part(c(20f, 16f, 2f), PlayOcean)
    )
    val Star = sticker("Star", Part("M12 2.8l2.8 5.7 6.2.9-4.5 4.4 1.1 6.2-5.6-3-5.6 3 1.1-6.2L3 9.4l6.2-.9z", PlaySunny))
    val Settings = sticker(
        "Settings",
        Part("M4 7h16M4 12h16M4 17h16", null, 1.8f),
        Part(c(9f, 7f, 2.3f), PlaySunny), Part(c(15f, 12f, 2.3f), PlayGrass), Part(c(8f, 17f, 2.3f), PlayTangerine)
    )
    val Bolt = sticker("Bolt", Part("M13.5 2.5L5 13.5h6l-1.5 8 8.5-11h-6z", PlaySunny))
    val Add = sticker("Add", Part(c(12f, 12f, 9f), PlayGrass), Part("M12 7.5v9M7.5 12h9", null, 2.2f))
    val Remove = sticker("Remove", Part(c(12f, 12f, 9f), PlayCherry), Part("M7.5 12h9", null, 2.2f))
    val Edit = sticker("Edit", Part("M15.5 4l4.5 4.5L9 19.5 3.5 20.5 4.5 15z", PlaySunny), Part("M13 6.5l4.5 4.5", null))
    val Delete = sticker(
        "Delete",
        Part("M5.5 7h13l-1.2 13a1.5 1.5 0 0 1-1.5 1.4H8.2a1.5 1.5 0 0 1-1.5-1.4z", PlayCherry),
        Part("M3.5 7h17M9 7V4.5h6V7M10 11v6M14 11v6", null, 1.8f)
    )
    val Share = sticker(
        "Share",
        Part("M9 10.6l6-3.6M9 13.4l6 3.6", null),
        Part(c(17.5f, 5.5f, 2.8f), PlayOcean), Part(c(6.5f, 12f, 2.8f), PlayGrass), Part(c(17.5f, 18.5f, 2.8f), PlayTangerine)
    )
    val Check = sticker("Check", Part(c(12f, 12f, 9f), PlayGrass), Part("M7.5 12.5l3 3 6-6.5", null, 2.2f))
    val Close = sticker("Close", Part(c(12f, 12f, 9f), PlayCherry), Part("M8.5 8.5l7 7M15.5 8.5l-7 7", null, 2.2f))
    val Error = sticker("Error", Part(c(12f, 12f, 9f), PlayCherry), Part("M12 7v6", null, 2.2f), Part(c(12f, 16.5f, 1.2f), PlayInk))
    val Timer = sticker("Timer", Part(c(12f, 13f, 8f), PlaySky), Part("M12 9v4l2.5 1.5M9.5 2.5h5", null, 2f))
    val Stop = sticker("Stop", Part(c(12f, 12f, 9f), PlayCherry), Part(rr(8.5f, 8.5f, 7f, 7f, 1.2f), Color.White))
    val Play = sticker("Play", Part(c(12f, 12f, 9f), PlayGrass), Part("M10 8l6 4-6 4z", Color.White))
    val Flag = sticker("Flag", Part("M5 4h12l-2.5 4 2.5 4H5z", PlayCherry), Part("M5 21V3.5", null, 2f))
    val Eye = sticker(
        "Eye",
        Part("M2 12s3.5-6.5 10-6.5S22 12 22 12s-3.5 6.5-10 6.5S2 12 2 12z", Color.White), Part(c(12f, 12f, 3.2f), PlayOcean)
    )
    val Lock = sticker("Lock", Part(rr(5f, 10.5f, 14f, 10.5f, 2f), PlaySunny), Part("M8 10.5V8a4 4 0 0 1 8 0v2.5", null, 1.8f))
    val Wifi = sticker(
        "Wifi",
        Part("M2.5 9a14 14 0 0 1 19 0M5.5 12.5a9.5 9.5 0 0 1 13 0M8.6 15.8a5 5 0 0 1 6.8 0", null, 2f),
        Part(c(12f, 19f, 1.6f), PlayOcean)
    )
    val Search = sticker("Search", Part(c(10.5f, 10.5f, 6.5f), PlaySky), Part("M15.5 15.5l5 5", null, 2.6f))
    val Copy = sticker("Copy", Part(rr(3.5f, 3.5f, 12.5f, 12.5f, 2f), Color.White), Part(rr(8f, 8f, 12.5f, 12.5f, 2f), PlaySunny))
    val MoreVert = sticker("MoreVert", Part(c(12f, 5f, 2.2f), PlayCherry), Part(c(12f, 12f, 2.2f), PlaySunny), Part(c(12f, 19f, 2.2f), PlayOcean))
    val MoreHoriz = sticker("MoreHoriz", Part(c(5f, 12f, 2.2f), PlayCherry), Part(c(12f, 12f, 2.2f), PlaySunny), Part(c(19f, 12f, 2.2f), PlayOcean))
    val Bluetooth = sticker(
        "Bluetooth",
        Part(rr(4f, 2.5f, 16f, 19f, 6f), PlayOcean), Part("M8.5 8l7 7-3.5 3V6l3.5 3-7 7", null, 1.8f, Color.White)
    )
    val Moon = sticker("Moon", Part("M20 14.5A8.5 8.5 0 0 1 9.5 4a8.5 8.5 0 1 0 10.5 10.5z", PlaySunny))

    /** Sticker for a Material icon name such as "Filled.Home", or null to keep the Material icon. */
    fun forMaterial(name: String): ImageVector? = when (name.substringAfterLast('.')) {
        "Home" -> Arena
        "Groups", "People" -> Players
        "Person" -> Person
        "History" -> Clock
        "BarChart" -> Stats
        "EmojiEvents" -> Trophy
        "Podcasts", "WifiTethering" -> Live
        "Undo", "Replay" -> Undo
        "Refresh", "RestoreFromTrash" -> Refresh
        "SportsCricket" -> BatBall
        "QrCode", "QrCodeScanner" -> Qr
        "Palette" -> Palette
        "PersonAdd" -> AddPlayer
        "SwapHoriz" -> Swap
        "Star", "StarOutline" -> Star
        "Tune", "Settings" -> Settings
        "Bolt" -> Bolt
        "Add" -> Add
        "Remove" -> Remove
        "Edit" -> Edit
        "Delete", "DeleteOutline", "DeleteForever" -> Delete
        "Share" -> Share
        "Check", "CheckCircle" -> Check
        "Close" -> Close
        "ErrorOutline" -> Error
        "Timer" -> Timer
        "StopCircle" -> Stop
        "PlayArrow" -> Play
        "Flag" -> Flag
        "Visibility" -> Eye
        "Lock" -> Lock
        "Wifi" -> Wifi
        "Search" -> Search
        "ContentCopy" -> Copy
        "MoreVert" -> MoreVert
        "MoreHoriz" -> MoreHoriz
        "Bluetooth", "BluetoothSearching", "BluetoothConnected" -> Bluetooth
        "NightsStay" -> Moon
        else -> null // arrows, chevrons etc. stay Material, drawn in ink
    }
}
