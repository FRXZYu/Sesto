package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import com.example.model.GamificationStats
import com.example.model.UserProfile
import com.example.ui.components.MorphCheckBadge
import com.example.ui.components.equilibrioSpring
import com.example.ui.components.equilibrioTween
import com.example.ui.components.rememberAnimatorDurationScale
import com.example.ui.theme.equilibrioColors
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

private data class AchievementBadgeItem(
  val id: String,
  val title: String,
  val description: String,
  val icon: ImageVector,
  val unlocked: Boolean,
  val progressLabel: String
)

private fun buildAchievementBadges(
  completionsCount: Int,
  activeStreakDays: Int,
  customMissionsCount: Int,
  liveHarmonyPercentage: Int,
  realScores: Map<Int, Int>
): List<AchievementBadgeItem> {
  val safeCompletions = completionsCount.coerceAtLeast(0)
  val safeStreak = activeStreakDays.coerceAtLeast(0)
  val safeCustom = customMissionsCount.coerceAtLeast(0)
  val safeHarmony = liveHarmonyPercentage.coerceIn(0, 100)
  val allDimsActive = (0..5).all { (realScores[it] ?: 0) >= 3 }

  return listOf(
    AchievementBadgeItem(
      id = "first_mission",
      title = "Primer Paso",
      description = "Completa tu primera misión en cualquier área",
      icon = Icons.Outlined.Flag,
      unlocked = safeCompletions >= 1,
      progressLabel = "${minOf(safeCompletions, 1)} / 1"
    ),
    AchievementBadgeItem(
      id = "streak_3",
      title = "Ritmo Constante",
      description = "Mantén una racha activa de 3 días seguidos",
      icon = Icons.Outlined.LocalFireDepartment,
      unlocked = safeStreak >= 3,
      progressLabel = "${minOf(safeStreak, 3)} / 3 días"
    ),
    AchievementBadgeItem(
      id = "streak_7",
      title = "Semana Imparable",
      description = "Alcanza 7 días consecutivos cuidando tu equilibrio",
      icon = Icons.Outlined.DateRange,
      unlocked = safeStreak >= 7,
      progressLabel = "${minOf(safeStreak, 7)} / 7 días"
    ),
    AchievementBadgeItem(
      id = "custom_creator",
      title = "Arquitecto Personal",
      description = "Crea tu propia misión o hábito personalizado",
      icon = Icons.Outlined.AutoAwesome,
      unlocked = safeCustom >= 1,
      progressLabel = "${minOf(safeCustom, 1)} / 1"
    ),
    AchievementBadgeItem(
      id = "ten_missions",
      title = "Disciplina Activa",
      description = "Completa 10 misiones registradas en tu historial",
      icon = Icons.Outlined.EmojiEvents,
      unlocked = safeCompletions >= 10,
      progressLabel = "${minOf(safeCompletions, 10)} / 10"
    ),
    AchievementBadgeItem(
      id = "balanced_hex",
      title = "Armonía Viva",
      description = "Llega a 75% de armonía o 3/10 real en las 6 áreas",
      icon = Icons.Outlined.Hexagon,
      unlocked = safeHarmony >= 75 || allDimsActive,
      progressLabel = "$safeHarmony%"
    )
  )
}

/**
 * Apartado Logros (pestaña 2):
 * Muestra únicamente la tarjeta de nivel con su progreso e insignias reales.
 */
@Composable
fun LogrosSection(
  userProfile: UserProfile,
  realScores: Map<Int, Int>,
  liveHarmonyPercentage: Int,
  completionsCount: Int,
  customMissionsCount: Int,
  onScrolledChanged: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val animScale = rememberAnimatorDurationScale()
  val eqColors = MaterialTheme.equilibrioColors

  val expPerLevel = GamificationStats.EXP_PER_LEVEL.coerceAtLeast(1)
  val safeTotalExp = userProfile.exp.coerceAtLeast(0)
  val expInCurrentLevel = safeTotalExp % expPerLevel
  val levelProgress = (expInCurrentLevel.toFloat() / expPerLevel.toFloat()).coerceIn(0f, 1f)

  val badges = remember(
    completionsCount,
    userProfile.activeStreakDays,
    customMissionsCount,
    liveHarmonyPercentage,
    realScores
  ) {
    buildAchievementBadges(
      completionsCount = completionsCount,
      activeStreakDays = userProfile.activeStreakDays,
      customMissionsCount = customMissionsCount,
      liveHarmonyPercentage = liveHarmonyPercentage,
      realScores = realScores
    )
  }
  val unlockedCount = remember(badges) { badges.count { it.unlocked } }

  val animatedLevelProgress by animateFloatAsState(
    targetValue = levelProgress,
    animationSpec = equilibrioTween(580, animScale),
    label = "logros_level_progress"
  )
  val animatedTotalExp by animateIntAsState(
    targetValue = safeTotalExp,
    animationSpec = equilibrioTween(520, animScale),
    label = "logros_total_exp"
  )

  val listState = rememberLazyListState()
  val heroHazeState = rememberHazeState()
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val density = LocalDensity.current

  val expandedHeroHeight = 82.dp
  val compactHeroHeight = 54.dp
  val collapseRangePx = with(density) { 84.dp.toPx() }.coerceAtLeast(1f)

  val rawCollapse by remember(collapseRangePx) {
    derivedStateOf {
      if (listState.firstVisibleItemIndex > 0) {
        1f
      } else {
        (listState.firstVisibleItemScrollOffset / collapseRangePx).coerceIn(0f, 1f)
      }
    }
  }
  val collapseProgress by animateFloatAsState(
    targetValue = rawCollapse,
    animationSpec = equilibrioSpring(animScale, dampingRatio = 0.78f, stiffness = 420f),
    label = "logros_hero_collapse"
  )
  val p = collapseProgress.coerceIn(0f, 1f)
  val subtitleAlpha = (1f - p * 2.4f).coerceIn(0f, 1f)

  val isScrolled by remember {
    derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24 }
  }
  LaunchedEffect(isScrolled) {
    onScrolledChanged(isScrolled)
  }

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = heroHazeState) else Modifier)
        .padding(horizontal = 20.dp)
        .testTag("logros_lazy_list"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(top = 8.dp, bottom = 124.dp)
    ) {
      item(key = "logros_header") {
        Spacer(
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(expandedHeroHeight)
        )
      }

    // Tarjeta Hero de Nivel y EXP
    item(key = "logros_level_hero") {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = eqColors.surfaceCard,
        border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("card_logros_level")
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(46.dp)
                  .clip(CircleShape)
                  .background(eqColors.surfaceVariant)
                  .border(0.8.dp, eqColors.hairlineBorder, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Outlined.WorkspacePremium,
                  contentDescription = null,
                  tint = eqColors.accentPrimary,
                  modifier = Modifier.size(22.dp)
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column {
                Text(
                  text = "Nivel ${userProfile.level.coerceAtLeast(1)}",
                  style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                  ),
                  color = eqColors.textPrimary
                )
                Text(
                  text = userProfile.rank,
                  style = MaterialTheme.typography.labelLarge,
                  color = eqColors.textSecondary
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(50),
              color = eqColors.surfaceVariant,
              border = BorderStroke(0.8.dp, eqColors.hairlineBorder)
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Default.ElectricBolt,
                  contentDescription = null,
                  tint = eqColors.accentPrimary,
                  modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "$animatedTotalExp EXP",
                  style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                  ),
                  color = eqColors.textPrimary
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "Progreso al Nivel ${userProfile.level.coerceAtLeast(1) + 1}",
              style = MaterialTheme.typography.labelSmall,
              color = eqColors.textSecondary
            )
            Text(
              text = "$expInCurrentLevel / $expPerLevel EXP",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
              ),
              color = eqColors.textPrimary
            )
          }

          Spacer(modifier = Modifier.height(7.dp))

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(50))
              .background(eqColors.surfaceVariant)
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(animatedLevelProgress)
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(eqColors.accentPrimary)
            )
          }

          Spacer(modifier = Modifier.height(16.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            LogrosMetricPill(
              label = "Completadas",
              value = "${completionsCount.coerceAtLeast(0)}",
              modifier = Modifier.weight(1f)
            )
            LogrosMetricPill(
              label = "Insignias",
              value = "$unlockedCount/${badges.size}",
              modifier = Modifier.weight(1f)
            )
            LogrosMetricPill(
              label = "Armonía",
              value = "${liveHarmonyPercentage.coerceIn(0, 100)}%",
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
    }

    // Cabecera de Insignias
    item(key = "logros_badges_header") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Insignias de Equilibrio",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = eqColors.textPrimary
        )
        Text(
          text = "$unlockedCount / ${badges.size} logradas",
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum"
          ),
          color = eqColors.accentText
        )
      }
    }

    items(badges, key = { "badge_${it.id}" }) { badge ->
      val cardBg by animateColorAsState(
        targetValue = if (badge.unlocked) eqColors.surfaceCard else eqColors.offDayCard,
        animationSpec = equilibrioTween(220, animScale),
        label = "badge_bg_${badge.id}"
      )
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(
          0.8.dp,
          if (badge.unlocked) eqColors.accentPrimary.copy(alpha = 0.4f) else eqColors.hairlineBorder
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("logros_badge_${badge.id}")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(42.dp)
              .clip(CircleShape)
              .background(if (badge.unlocked) eqColors.accentPrimary else eqColors.surfaceVariant),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (badge.unlocked) badge.icon else Icons.Default.Lock,
              contentDescription = null,
              tint = if (badge.unlocked) eqColors.onAccentPrimary else eqColors.textTertiary,
              modifier = Modifier.size(20.dp)
            )
          }

          Spacer(modifier = Modifier.width(14.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = badge.title,
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              color = if (badge.unlocked) eqColors.textPrimary else eqColors.textSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = badge.description,
              style = MaterialTheme.typography.bodySmall,
              color = if (badge.unlocked) eqColors.textSecondary else eqColors.textTertiary
            )
          }

          Spacer(modifier = Modifier.width(8.dp))

          Surface(
            shape = RoundedCornerShape(50),
            color = if (badge.unlocked) eqColors.successBadge else eqColors.surfaceVariant
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (badge.unlocked) {
                MorphCheckBadge(
                  checked = true,
                  size = 14.dp,
                  checkedContainerColor = eqColors.accentPrimary,
                  checkedMarkColor = eqColors.onAccentPrimary
                )
                Spacer(modifier = Modifier.width(4.dp))
              }
              Text(
                text = if (badge.unlocked) "Lograda" else badge.progressLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  fontFeatureSettings = "tnum"
                ),
                color = if (badge.unlocked) eqColors.successText else eqColors.textSecondary
              )
            }
          }
        }
      }
    }

      item(key = "logros_bottom_space") {
        Spacer(modifier = Modifier.navigationBarsPadding().height(8.dp))
      }
    }

    // Hero colapsable de árbol único (SOLO título "Logros")
    val animatedHeroHeight = lerp(expandedHeroHeight, compactHeroHeight, p)
    val heroBlurStyle = HazeStyle(
      backgroundColor = eqColors.canvasBackground.copy(alpha = 0.78f * p),
      tint = HazeTint(eqColors.canvasBackground.copy(alpha = 0.64f * p)),
      blurRadius = 22.dp
    )

    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .scrollable(
          state = listState,
          orientation = Orientation.Vertical,
          reverseDirection = true
        ),
      contentAlignment = Alignment.TopCenter
    ) {
      if (p > 0.01f) {
        Box(
          modifier = Modifier
            .matchParentSize()
            .graphicsLayer { alpha = p }
            .then(
              if (supportsNativeBlur) {
                Modifier.hazeEffect(state = heroHazeState, style = heroBlurStyle)
              } else {
                Modifier.background(eqColors.canvasBackground.copy(alpha = 0.94f))
              }
            )
        ) {
          HorizontalDivider(
            thickness = 0.8.dp,
            color = eqColors.hairlineBorder.copy(alpha = 0.85f),
            modifier = Modifier.align(Alignment.BottomCenter)
          )
        }
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .statusBarsPadding()
          .padding(horizontal = 20.dp)
          .height(animatedHeroHeight)
      ) {
        Column(
          modifier = Modifier
            .align(Alignment.TopStart)
            .graphicsLayer {
              transformOrigin = TransformOrigin(0f, 0f)
              val titleScale = lerp(1f, 0.66f, p)
              scaleX = titleScale
              scaleY = titleScale
              translationY = with(density) { lerp(10.dp.toPx(), 14.dp.toPx(), p) }
            }
        ) {
          Text(
            text = "Logros",
            style = MaterialTheme.typography.displayLarge,
            color = eqColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("logros_hero_title")
          )
          if (subtitleAlpha > 0.01f) {
            Text(
              text = "Tus avances reales reflejados en nivel e insignias",
              style = MaterialTheme.typography.bodyMedium,
              color = eqColors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.graphicsLayer { alpha = subtitleAlpha }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun LogrosMetricPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = eqColors.surfaceVariant,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = modifier
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.copy(
          fontWeight = FontWeight.Bold,
          fontFeatureSettings = "tnum"
        ),
        color = eqColors.textPrimary
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = eqColors.textSecondary
      )
    }
  }
}
