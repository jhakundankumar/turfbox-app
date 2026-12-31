package com.example.ui.theme

import android.content.SharedPreferences
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class AppThemeMode(
    val storageKey: String,
    val title: String,
    val subtitle: String,
    val isDark: Boolean,
    val previewBg: Color,
    val previewCard: Color,
    val previewPrimary: Color,
    val previewSecondary: Color
) {
    NIGHT_STADIUM(
        storageKey = "night_stadium",
        title = "Floodlight",
        subtitle = "Deep obsidian turf & electric lime",
        isDark = true,
        previewBg = FloodlightBg,
        previewCard = FloodlightCardElevated,
        previewPrimary = ElectricLime,
        previewSecondary = SkyBoundary
    ),
    DAYLIGHT_TURF(
        storageKey = "daylight_turf",
        title = "Daylight",
        subtitle = "Crisp turf pine & bright pitch white",
        isDark = false,
        previewBg = DaylightCanvas,
        previewCard = DaylightSurface,
        previewPrimary = DaylightEmerald,
        previewSecondary = DaylightSky
    ),
    CLASSIC_CRICKET(
        storageKey = "classic_cricket",
        title = "Classic",
        subtitle = "Warm pavilion parchment & crimson",
        isDark = false,
        previewBg = ClassicCanvas,
        previewCard = ClassicSurface,
        previewPrimary = ClassicCrimson,
        previewSecondary = ClassicTeal
    ),
    PLAYGROUND(
        storageKey = "playground",
        title = "Playground",
        subtitle = "Sunny sky, sticker icons & 3D buttons",
        isDark = false,
        previewBg = PlaySky,
        previewCard = Color.White,
        previewPrimary = PlayGrass,
        previewSecondary = PlayTangerine
    ),
    PRO(
        storageKey = "pro",
        title = "Pro",
        subtitle = "Clean & focused, follows phone dark/light",
        isDark = true, // use isDarkNow(); Pro follows the system setting
        previewBg = ProDark.surface,
        previewCard = ProDark.surfaceRaised,
        previewPrimary = ProDark.accent,
        previewSecondary = ProDark.textSecondary
    );

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: NIGHT_STADIUM
    }
}

@Immutable
data class TurfAppPrefs(
    val hapticEnabled: Boolean = true,
    val bigMomentCardsEnabled: Boolean = true,
    val defaultOvers: Int = 6,
    val defaultPlayersPerSide: Int = 6,
    val defaultMasterMultiplier: Int = 2,
    val defaultMasterOversCount: Int = 1,
    val soundEnabled: Boolean = true,
    val voiceEnabled: Boolean = false,
    val wagonWheelEnabled: Boolean = false
) {
    val defaultRulesSummary: String
        get() = "$defaultOvers overs · $defaultPlayersPerSide a side" +
            if (defaultMasterOversCount > 0) " · ${defaultMasterMultiplier}× master" else " · no master"

    companion object {
        fun load(prefs: SharedPreferences): TurfAppPrefs = TurfAppPrefs(
            hapticEnabled = prefs.getBoolean("haptic_enabled", true),
            bigMomentCardsEnabled = prefs.getBoolean("big_moment_cards_enabled", true),
            defaultOvers = prefs.getInt("default_overs", 6).coerceIn(1, 50),
            defaultPlayersPerSide = prefs.getInt("default_players", 6).coerceIn(2, 15),
            defaultMasterMultiplier = 2,
            defaultMasterOversCount = prefs.getInt("default_master_count", 1).coerceIn(0, 2),
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            voiceEnabled = prefs.getBoolean("voice_enabled", false),
            wagonWheelEnabled = prefs.getBoolean("wagon_wheel_enabled", false)
        )

        fun save(prefs: SharedPreferences, value: TurfAppPrefs) {
            prefs.edit()
                .putBoolean("haptic_enabled", value.hapticEnabled)
                .putBoolean("big_moment_cards_enabled", value.bigMomentCardsEnabled)
                .putInt("default_overs", value.defaultOvers)
                .putInt("default_players", value.defaultPlayersPerSide)
                .putInt("default_master_mult", 2)
                .putInt("default_master_count", value.defaultMasterOversCount)
                .putBoolean("sound_enabled", value.soundEnabled)
                .putBoolean("voice_enabled", value.voiceEnabled)
                .putBoolean("wagon_wheel_enabled", value.wagonWheelEnabled)
                .apply()
        }
    }
}

@Immutable
data class TurfScoreColors(
    val fourAccent: Color,
    val fourContainer: Color,
    val sixAccent: Color,
    val sixOnAccent: Color,
    val sixContainer: Color,
    val wicketAccent: Color,
    val wicketContainer: Color,
    val extraAccent: Color,
    val extraContainer: Color,
    val turfAccent: Color,
    val turfContainer: Color,
    val dotBallSurface: Color,
    val teamAColor: Color,
    val teamBColor: Color,
    val playerLinkColor: Color,
    val overHeaderAccent: Color,
    val limeAccent: Color,
    val onLimeAccent: Color,
    val skyAccent: Color,
    val skyContainer: Color,
    val amberAccent: Color,
    val amberContainer: Color,
    val coralAccent: Color,
    val coralContainer: Color,
    val heroDockBg: Color,
    val heroDockOnBg: Color,
    val heroDockMuted: Color,
    val heroBannerBg: Color,
    val heroBannerStripe: Color,
    val surfaceBorder: Color,
    val navBarBg: Color,
    val navActivePill: Color
)

private val FloodlightScoreColors = TurfScoreColors(
    fourAccent = SkyBoundary,
    fourContainer = SkyBoundaryContainer,
    sixAccent = ElectricLime,
    sixOnAccent = ElectricLimeInk,
    sixContainer = ElectricLimeContainer,
    wicketAccent = CoralWicket,
    wicketContainer = CoralWicketContainer,
    extraAccent = MasterAmber,
    extraContainer = MasterAmberContainer,
    turfAccent = ElectricLime,
    turfContainer = ElectricLimeContainer,
    dotBallSurface = FloodlightCardElevated,
    teamAColor = ElectricLime,
    teamBColor = SkyBoundary,
    playerLinkColor = ChalkWhite,
    overHeaderAccent = ChalkWhite,
    limeAccent = ElectricLime,
    onLimeAccent = ElectricLimeInk,
    skyAccent = SkyBoundary,
    skyContainer = SkyBoundaryContainer,
    amberAccent = MasterAmber,
    amberContainer = MasterAmberContainer,
    coralAccent = CoralWicket,
    coralContainer = CoralWicketContainer,
    heroDockBg = IvoryDockBg,
    heroDockOnBg = IvoryDockInk,
    heroDockMuted = IvoryDockMuted,
    heroBannerBg = FloodlightSurface,
    heroBannerStripe = FloodlightCard,
    surfaceBorder = FloodlightBorder,
    navBarBg = Color(0xFF101814),
    navActivePill = Color(0xFF1A2820)
)

private val DaylightScoreColors = TurfScoreColors(
    fourAccent = DaylightSky,
    fourContainer = DaylightSkyContainer,
    sixAccent = DaylightEmerald,
    sixOnAccent = Color.White,
    sixContainer = DaylightEmeraldContainer,
    wicketAccent = DaylightCrimson,
    wicketContainer = DaylightCrimsonContainer,
    extraAccent = DaylightAmber,
    extraContainer = DaylightAmberContainer,
    turfAccent = DaylightEmerald,
    turfContainer = DaylightEmeraldContainer,
    dotBallSurface = DaylightSurfaceVariant,
    teamAColor = DaylightEmerald,
    teamBColor = DaylightSky,
    playerLinkColor = InkDark,
    overHeaderAccent = InkDark,
    limeAccent = DaylightEmerald,
    onLimeAccent = Color.White,
    skyAccent = DaylightSky,
    skyContainer = DaylightSkyContainer,
    amberAccent = DaylightAmber,
    amberContainer = DaylightAmberContainer,
    coralAccent = DaylightCrimson,
    coralContainer = DaylightCrimsonContainer,
    heroDockBg = DaylightPineBanner,
    heroDockOnBg = Color.White,
    heroDockMuted = Color(0xFFBBDCC8),
    heroBannerBg = DaylightPineBanner,
    heroBannerStripe = DaylightPineStripe,
    surfaceBorder = DaylightOutline,
    navBarBg = Color(0xFFFFFFFF),
    navActivePill = DaylightEmeraldContainer
)

private val ClassicCricketScoreColors = TurfScoreColors(
    fourAccent = ClassicTeal,
    fourContainer = ClassicTealWash,
    sixAccent = ClassicCrimson,
    sixOnAccent = Color.White,
    sixContainer = ClassicCrimsonSoft,
    wicketAccent = ClassicCrimson,
    wicketContainer = ClassicCrimsonSoft,
    extraAccent = ClassicFourInk,
    extraContainer = ClassicFourSoft,
    turfAccent = ClassicTeal,
    turfContainer = ClassicTealWash,
    dotBallSurface = ClassicDotPill,
    teamAColor = ClassicCrimson,
    teamBColor = ClassicTeal,
    playerLinkColor = ClassicInkPrimary,
    overHeaderAccent = ClassicInkPrimary,
    limeAccent = ClassicCrimson,
    onLimeAccent = Color.White,
    skyAccent = ClassicTeal,
    skyContainer = ClassicTealWash,
    amberAccent = ClassicFourInk,
    amberContainer = ClassicFourSoft,
    coralAccent = ClassicCrimson,
    coralContainer = ClassicCrimsonSoft,
    heroDockBg = Color(0xFF241612),
    heroDockOnBg = Color(0xFFFFFDF9),
    heroDockMuted = Color(0xFFCBBDB2),
    heroBannerBg = Color(0xFF241612),
    heroBannerStripe = Color(0xFF2F1E19),
    surfaceBorder = ClassicOutline,
    navBarBg = ClassicSurface,
    navActivePill = ClassicCrimsonSoft
)

val LocalTurfScoreColors = staticCompositionLocalOf { FloodlightScoreColors }
val LocalAppThemeMode = staticCompositionLocalOf { AppThemeMode.NIGHT_STADIUM }
val LocalTurfAppPrefs = staticCompositionLocalOf { TurfAppPrefs() }

private val FloodlightColorScheme = darkColorScheme(
    primary = ElectricLime,
    onPrimary = ElectricLimeInk,
    primaryContainer = ElectricLimeContainer,
    onPrimaryContainer = ElectricLimeOnContainer,
    secondary = SkyBoundary,
    onSecondary = Color(0xFF061B2B),
    secondaryContainer = SkyBoundaryContainer,
    onSecondaryContainer = SkyBoundaryOnContainer,
    tertiary = MasterAmber,
    onTertiary = MasterAmberInk,
    tertiaryContainer = MasterAmberContainer,
    onTertiaryContainer = MasterAmberOnContainer,
    error = CoralWicket,
    onError = Color.White,
    errorContainer = CoralWicketContainer,
    onErrorContainer = CoralWicketOnContainer,
    background = FloodlightBg,
    onBackground = ChalkWhite,
    surface = FloodlightSurface,
    onSurface = ChalkWhite,
    surfaceVariant = FloodlightCard,
    onSurfaceVariant = ChalkMuted,
    surfaceContainerLowest = FloodlightBg,
    surfaceContainerLow = FloodlightSurface,
    surfaceContainer = FloodlightCard,
    surfaceContainerHigh = FloodlightCardElevated,
    surfaceContainerHighest = FloodlightCardHighest,
    outline = FloodlightBorder,
    outlineVariant = FloodlightDivider
)

private val DaylightColorScheme = lightColorScheme(
    primary = DaylightEmerald,
    onPrimary = Color.White,
    primaryContainer = DaylightEmeraldContainer,
    onPrimaryContainer = DaylightEmeraldOnContainer,
    secondary = DaylightSky,
    onSecondary = Color.White,
    secondaryContainer = DaylightSkyContainer,
    onSecondaryContainer = Color(0xFF0A3264),
    tertiary = DaylightAmber,
    onTertiary = Color.White,
    tertiaryContainer = DaylightAmberContainer,
    onTertiaryContainer = Color(0xFF4F2E00),
    error = DaylightCrimson,
    onError = Color.White,
    errorContainer = DaylightCrimsonContainer,
    onErrorContainer = Color(0xFF7D0D1F),
    background = DaylightCanvas,
    onBackground = InkDark,
    surface = DaylightSurface,
    onSurface = InkDark,
    surfaceVariant = DaylightSurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = DaylightSurface,
    surfaceContainerLow = Color(0xFFFAFBF8),
    surfaceContainer = DaylightSurface,
    surfaceContainerHigh = DaylightSurfaceVariant,
    surfaceContainerHighest = DaylightCardHigh,
    outline = DaylightOutline,
    outlineVariant = DaylightDivider
)

private val ClassicCricketColorScheme = lightColorScheme(
    primary = ClassicCrimson,
    onPrimary = Color.White,
    primaryContainer = ClassicCrimsonSoft,
    onPrimaryContainer = ClassicCrimsonInk,
    secondary = ClassicTeal,
    onSecondary = Color.White,
    secondaryContainer = ClassicTealWash,
    onSecondaryContainer = ClassicTealDark,
    tertiary = ClassicFourInk,
    onTertiary = Color.White,
    tertiaryContainer = ClassicFourSoft,
    onTertiaryContainer = Color(0xFF5C3700),
    error = ClassicCrimson,
    onError = Color.White,
    errorContainer = ClassicCrimsonSoft,
    onErrorContainer = ClassicCrimsonInk,
    background = ClassicCanvas,
    onBackground = ClassicInkPrimary,
    surface = ClassicSurface,
    onSurface = ClassicInkPrimary,
    surfaceVariant = ClassicSurfaceVariant,
    onSurfaceVariant = ClassicInkSecondary,
    surfaceContainerLowest = ClassicSurface,
    surfaceContainerLow = ClassicSurfaceSubtle,
    surfaceContainer = ClassicSurface,
    surfaceContainerHigh = ClassicSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE6DDD0),
    outline = ClassicOutline,
    outlineVariant = ClassicDivider
)

val TurfBoxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TurfBoxTheme(
    themeMode: AppThemeMode = AppThemeMode.NIGHT_STADIUM,
    appPrefs: TurfAppPrefs = TurfAppPrefs(),
    content: @Composable () -> Unit
) {
    val proTokens = pro
    val colorScheme = when (themeMode) {
        AppThemeMode.NIGHT_STADIUM -> FloodlightColorScheme
        AppThemeMode.CLASSIC_CRICKET -> ClassicCricketColorScheme
        AppThemeMode.DAYLIGHT_TURF -> DaylightColorScheme
        AppThemeMode.PLAYGROUND -> PlaygroundColorScheme
        AppThemeMode.PRO -> remember(proTokens) { proColorScheme(proTokens, dark = proTokens === ProDark) }
    }
    val scoreColors = when (themeMode) {
        AppThemeMode.NIGHT_STADIUM -> FloodlightScoreColors
        AppThemeMode.CLASSIC_CRICKET -> ClassicCricketScoreColors
        AppThemeMode.DAYLIGHT_TURF -> DaylightScoreColors
        AppThemeMode.PLAYGROUND -> PlaygroundScoreColors
        AppThemeMode.PRO -> remember(proTokens) { proScoreColors(proTokens) }
    }

    CompositionLocalProvider(
        LocalTurfScoreColors provides scoreColors,
        LocalAppThemeMode provides themeMode,
        LocalTurfAppPrefs provides appPrefs
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = when (themeMode) {
                AppThemeMode.PLAYGROUND -> PlaygroundTypography
                AppThemeMode.PRO -> ProTypography
                else -> TurfBoxTypography
            },
            shapes = TurfBoxShapes,
            content = content
        )
    }
}

@Composable
fun ThemePickerDialog(
    currentTheme: AppThemeMode,
    onSelectTheme: (AppThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text("Scoring & App Theme", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Switch anytime during a match or scorecard.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AppThemeMode.entries.forEach { mode ->
                    val selected = mode == currentTheme
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectTheme(mode)
                                onDismiss()
                            }
                            .testTag("theme_option_${mode.storageKey}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .width(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(mode.previewBg)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                        .padding(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(mode.previewPrimary)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(mode.previewCard)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(mode.previewSecondary)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = mode.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = mode.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
