package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.ScoreTier

private val LightColorScheme = lightColorScheme(
  primary = AccentCharcoal,
  onPrimary = SurfaceCardLight,
  primaryContainer = SurfaceVariantLight,
  onPrimaryContainer = TextPrimaryLight,
  secondary = SecondarySageLight,
  onSecondary = SurfaceCardLight,
  secondaryContainer = SecondaryContainerLight,
  onSecondaryContainer = OnSecondaryContainerLight,
  tertiary = TertiaryBronzeLight,
  onTertiary = SurfaceCardLight,
  tertiaryContainer = TertiaryContainerLight,
  onTertiaryContainer = OnTertiaryContainerLight,
  background = CanvasBackgroundLight,
  onBackground = TextPrimaryLight,
  surface = SurfaceCardLight,
  onSurface = TextPrimaryLight,
  surfaceVariant = SurfaceVariantLight,
  onSurfaceVariant = TextSecondaryLight,
  surfaceTint = SecondarySageLight,
  surfaceContainerLowest = SurfaceCardLight,
  surfaceContainerLow = CanvasBackgroundLight,
  surfaceContainer = SurfaceVariantLight,
  surfaceContainerHigh = SurfaceContainerHighLight,
  surfaceContainerHighest = BorderLight,
  outline = BorderLight,
  outlineVariant = CompletedBorderLight,
  scrim = ScrimLight,
  error = AlertTextLight,
  onError = SurfaceCardLight,
  errorContainer = AlertContainerLight,
  onErrorContainer = AlertStrongTextLight
)

private val DarkColorScheme = darkColorScheme(
  primary = AccentCharcoalDark,
  onPrimary = CanvasBackgroundDark,
  primaryContainer = SurfaceVariantDark,
  onPrimaryContainer = TextPrimaryDark,
  secondary = SecondarySageDark,
  onSecondary = CanvasBackgroundDark,
  secondaryContainer = SecondaryContainerDark,
  onSecondaryContainer = OnSecondaryContainerDark,
  tertiary = TertiaryBronzeDark,
  onTertiary = CanvasBackgroundDark,
  tertiaryContainer = TertiaryContainerDark,
  onTertiaryContainer = OnTertiaryContainerDark,
  background = CanvasBackgroundDark,
  onBackground = TextPrimaryDark,
  surface = SurfaceCardDark,
  onSurface = TextPrimaryDark,
  surfaceVariant = SurfaceVariantDark,
  onSurfaceVariant = TextSecondaryDark,
  surfaceTint = SecondarySageDark,
  surfaceContainerLowest = CanvasBackgroundDark,
  surfaceContainerLow = SurfaceCardDark,
  surfaceContainer = SurfaceVariantDark,
  surfaceContainerHigh = SurfaceContainerHighDark,
  surfaceContainerHighest = BorderDark,
  outline = BorderDark,
  outlineVariant = CompletedBorderDark,
  scrim = ScrimDark,
  error = AlertTextDark,
  onError = CanvasBackgroundDark,
  errorContainer = AlertContainerDark,
  onErrorContainer = AlertStrongTextDark
)

@Immutable
data class EquilibrioColors(
  val canvasBackground: Color,
  val surfaceCard: Color,
  val surfaceVariant: Color,
  val border: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val textTertiary: Color,
  val accentPrimary: Color,
  val onAccentPrimary: Color,
  val secondaryAccent: Color,
  val secondaryContainer: Color,
  val onSecondaryContainer: Color,
  val heroSurface: Color,
  val onHeroSurface: Color,
  val heroBorder: Color,
  val completedCard: Color,
  val offDayCard: Color,
  val completedBorder: Color,
  val completedBadge: Color,
  val completedContent: Color,
  val completedTitle: Color,
  val completedSubtitle: Color,
  val successContainer: Color,
  val successBadge: Color,
  val successBorder: Color,
  val successText: Color,
  val successStrongText: Color,
  val successBodyText: Color,
  val warningContainer: Color,
  val warningBorder: Color,
  val warningText: Color,
  val warningAccent: Color,
  val streakFlame: Color,
  val infoContainer: Color,
  val infoBorder: Color,
  val infoIcon: Color,
  val infoText: Color,
  val alertContainer: Color,
  val alertBadge: Color,
  val alertBorder: Color,
  val alertText: Color,
  val alertStrongText: Color,
  val alertSubtitle: Color,
  val radarDashed: Color,
  val radarLegendDashed: Color,
  val radarVertexRing: Color,
  val scrim: Color,
  val iconChipBg: Color,
  val avatarWarmBg: Color,
  val avatarWarmFg: Color,
  val heroGold: Color,
  val heroFrost: Color,
  val loginCanvas: Color,
  val loginSquare: Color,
  val loginInk: Color,
  val loginOnInk: Color,
  val loginMuted: Color,
  val dimAutoestima: Color,
  val dimEjercicio: Color,
  val dimDescanso: Color,
  val dimRelaciones: Color,
  val dimHobbies: Color,
  val dimExcelencia: Color,
  val tierCritical: Color,
  val tierDeveloping: Color,
  val tierSolid: Color,
  val tierExceptional: Color
) {
  fun dimensionColor(index: Int): Color = when (index) {
    0 -> dimAutoestima
    1 -> dimEjercicio
    2 -> dimDescanso
    3 -> dimRelaciones
    4 -> dimHobbies
    5 -> dimExcelencia
    else -> accentPrimary
  }

  fun scoreTierColor(tier: ScoreTier): Color = when (tier) {
    ScoreTier.CRITICAL -> tierCritical
    ScoreTier.DEVELOPING -> tierDeveloping
    ScoreTier.SOLID -> tierSolid
    ScoreTier.EXCEPTIONAL -> tierExceptional
  }
}

private val LightEquilibrioColors = EquilibrioColors(
  canvasBackground = CanvasBackgroundLight,
  surfaceCard = SurfaceCardLight,
  surfaceVariant = SurfaceVariantLight,
  border = BorderLight,
  textPrimary = TextPrimaryLight,
  textSecondary = TextSecondaryLight,
  textTertiary = TextTertiaryLight,
  accentPrimary = AccentCharcoal,
  onAccentPrimary = SurfaceCardLight,
  secondaryAccent = SecondarySageLight,
  secondaryContainer = SecondaryContainerLight,
  onSecondaryContainer = OnSecondaryContainerLight,
  heroSurface = HeroSurfaceLight,
  onHeroSurface = OnHeroSurfaceLight,
  heroBorder = Color.Transparent,
  completedCard = CompletedCardLight,
  offDayCard = OffDayCardLight,
  completedBorder = CompletedBorderLight,
  completedBadge = CompletedBadgeBgLight,
  completedContent = CompletedContentLight,
  completedTitle = CompletedTitleLight,
  completedSubtitle = CompletedSubtitleLight,
  successContainer = SuccessContainerLight,
  successBadge = SuccessBadgeLight,
  successBorder = SuccessBorderLight,
  successText = SuccessTextLight,
  successStrongText = SuccessStrongTextLight,
  successBodyText = SuccessBodyTextLight,
  warningContainer = WarningContainerLight,
  warningBorder = WarningBorderLight,
  warningText = WarningTextLight,
  warningAccent = WarningAccentLight,
  streakFlame = StreakFlameLight,
  infoContainer = InfoContainerLight,
  infoBorder = InfoBorderLight,
  infoIcon = InfoIconLight,
  infoText = InfoTextLight,
  alertContainer = AlertContainerLight,
  alertBadge = AlertBadgeLight,
  alertBorder = AlertBorderLight,
  alertText = AlertTextLight,
  alertStrongText = AlertStrongTextLight,
  alertSubtitle = AlertSubtitleLight,
  radarDashed = RadarDashedLight,
  radarLegendDashed = RadarLegendDashedLight,
  radarVertexRing = RadarVertexRingLight,
  scrim = ScrimLight,
  iconChipBg = IconChipBgLight,
  avatarWarmBg = AvatarWarmBgLight,
  avatarWarmFg = AvatarWarmFgLight,
  heroGold = HeroGold,
  heroFrost = HeroFrost,
  loginCanvas = LoginEditorialCanvasLight,
  loginSquare = LoginEditorialSquareLight,
  loginInk = LoginEditorialInkLight,
  loginOnInk = LoginEditorialOnInkLight,
  loginMuted = LoginEditorialMutedLight,
  dimAutoestima = ColorAutoestima,
  dimEjercicio = ColorEjercicio,
  dimDescanso = ColorDescanso,
  dimRelaciones = ColorRelaciones,
  dimHobbies = ColorHobbies,
  dimExcelencia = ColorExcelencia,
  tierCritical = TierCriticalLight,
  tierDeveloping = TierDevelopingLight,
  tierSolid = TierSolidLight,
  tierExceptional = TierExceptionalLight
)

private val DarkEquilibrioColors = EquilibrioColors(
  canvasBackground = CanvasBackgroundDark,
  surfaceCard = SurfaceCardDark,
  surfaceVariant = SurfaceVariantDark,
  border = BorderDark,
  textPrimary = TextPrimaryDark,
  textSecondary = TextSecondaryDark,
  textTertiary = TextTertiaryDark,
  accentPrimary = AccentCharcoalDark,
  onAccentPrimary = CanvasBackgroundDark,
  secondaryAccent = SecondarySageDark,
  secondaryContainer = SecondaryContainerDark,
  onSecondaryContainer = OnSecondaryContainerDark,
  heroSurface = HeroSurfaceDark,
  onHeroSurface = OnHeroSurfaceDark,
  heroBorder = BorderDark,
  completedCard = CompletedCardDark,
  offDayCard = OffDayCardDark,
  completedBorder = CompletedBorderDark,
  completedBadge = CompletedBadgeBgDark,
  completedContent = CompletedContentDark,
  completedTitle = CompletedTitleDark,
  completedSubtitle = CompletedSubtitleDark,
  successContainer = SuccessContainerDark,
  successBadge = SuccessBadgeDark,
  successBorder = SuccessBorderDark,
  successText = SuccessTextDark,
  successStrongText = SuccessStrongTextDark,
  successBodyText = SuccessBodyTextDark,
  warningContainer = WarningContainerDark,
  warningBorder = WarningBorderDark,
  warningText = WarningTextDark,
  warningAccent = WarningAccentDark,
  streakFlame = StreakFlameDark,
  infoContainer = InfoContainerDark,
  infoBorder = InfoBorderDark,
  infoIcon = InfoIconDark,
  infoText = InfoTextDark,
  alertContainer = AlertContainerDark,
  alertBadge = AlertBadgeDark,
  alertBorder = AlertBorderDark,
  alertText = AlertTextDark,
  alertStrongText = AlertStrongTextDark,
  alertSubtitle = AlertSubtitleDark,
  radarDashed = RadarDashedDark,
  radarLegendDashed = RadarLegendDashedDark,
  radarVertexRing = RadarVertexRingDark,
  scrim = ScrimDark,
  iconChipBg = IconChipBgDark,
  avatarWarmBg = AvatarWarmBgDark,
  avatarWarmFg = AvatarWarmFgDark,
  heroGold = HeroGold,
  heroFrost = HeroFrost,
  loginCanvas = LoginEditorialCanvasDark,
  loginSquare = LoginEditorialSquareDark,
  loginInk = LoginEditorialInkDark,
  loginOnInk = LoginEditorialOnInkDark,
  loginMuted = LoginEditorialMutedDark,
  dimAutoestima = ColorAutoestimaDark,
  dimEjercicio = ColorEjercicioDark,
  dimDescanso = ColorDescansoDark,
  dimRelaciones = ColorRelacionesDark,
  dimHobbies = ColorHobbiesDark,
  dimExcelencia = ColorExcelenciaDark,
  tierCritical = TierCriticalDark,
  tierDeveloping = TierDevelopingDark,
  tierSolid = TierSolidDark,
  tierExceptional = TierExceptionalDark
)

val LocalEquilibrioColors = staticCompositionLocalOf { LightEquilibrioColors }

val MaterialTheme.equilibrioColors: EquilibrioColors
  @Composable
  @ReadOnlyComposable
  get() = LocalEquilibrioColors.current

val AppShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(26.dp),
  extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Keep cohesive editorial palette consistent
  content: @Composable () -> Unit,
) {
  val colorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> DarkColorScheme
    else -> LightColorScheme
  }
  val semanticColors = if (darkTheme) DarkEquilibrioColors else LightEquilibrioColors

  CompositionLocalProvider(LocalEquilibrioColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      shapes = AppShapes,
      content = content
    )
  }
}
