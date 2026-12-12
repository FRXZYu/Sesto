package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.model.AssessmentReport
import com.example.model.BalanceMission
import com.example.model.DimensionsProvider
import com.example.model.GamificationStats
import com.example.ui.components.EquilibrioCardSkeleton
import com.example.ui.components.MorphCheckBadge
import com.example.ui.components.WeeklyChallengeCard
import com.example.ui.components.bouncyScale
import com.example.ui.components.equilibrioSpring
import com.example.ui.components.equilibrioTween
import com.example.ui.components.rememberAnimatorDurationScale
import com.example.ui.components.rememberBounceInteractionSource
import com.example.ui.theme.equilibrioColors
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * Apartado Explorar (pestaña 1):
 * Catálogo agrupado, chips de filtro funcionales y tarjetas compactas con borde hairline.
 */
@Composable
fun MissionsSection(
  report: AssessmentReport,
  missions: List<BalanceMission>,
  gamificationStats: GamificationStats,
  onViewMissionDetails: (BalanceMission) -> Unit,
  onOpenReport: () -> Unit,
  onOpenCreateMission: () -> Unit,
  weeklyChallenge: BalanceMission? = null,
  isWeeklyChallengeAccepted: Boolean = false,
  onAcceptWeeklyChallenge: (BalanceMission) -> Unit = {},
  onScrolledChanged: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier
) {
  var selectedCategoryIndex by remember { mutableIntStateOf(0) }
  val animScale = rememberAnimatorDurationScale()

  val categories = remember {
    listOf(
      "Todas",
      "1.5x Enfoque",
      "Autoestima",
      "Ejercicio",
      "Descanso",
      "Relaciones",
      "Hobbies",
      "Excelencia",
      "Guardadas",
      "Tus creaciones"
    )
  }

  val safeCategoryIndex = selectedCategoryIndex.coerceIn(0, categories.lastIndex)
  var acceptChallengeTapped by remember(weeklyChallenge?.id, isWeeklyChallengeAccepted) {
    mutableStateOf(false)
  }

  val weakDimensions = remember(report.scores) {
    report.scores.entries
      .sortedBy { it.value }
      .take(2)
      .map { it.key }
      .toSet()
  }

  val filteredMissions = remember(safeCategoryIndex, missions, weakDimensions) {
    val baseList = when (safeCategoryIndex) {
      0 -> missions
      1 -> missions.filter { it.isWeaknessFocus || it.isPriorityFocus || it.dimensionIndex in weakDimensions }
        .ifEmpty { missions }
      in 2..7 -> missions.filter { it.dimensionIndex == safeCategoryIndex - 2 }
      8 -> missions.filter { it.isSavedForLater }
      9 -> missions.filter { it.isCustom || it.isHabit }
      else -> missions
    }
    baseList.sortedWith(
      compareBy<BalanceMission> { it.isCompleted }
        .thenBy { it.isHabit && !it.isHabitScheduledToday }
        .thenByDescending { it.hasMultiplier }
    )
  }

  val priorityGroup = remember(filteredMissions, safeCategoryIndex, weakDimensions) {
    if (safeCategoryIndex != 0) {
      emptyList()
    } else {
      filteredMissions
        .filter { !it.isCompleted && (it.hasMultiplier || it.isWeaknessFocus || it.dimensionIndex in weakDimensions) }
        .take(4)
    }
  }

  val priorityIds = remember(priorityGroup) { priorityGroup.map { it.id }.toSet() }

  val groupedByDimension = remember(filteredMissions, priorityIds, safeCategoryIndex) {
    if (safeCategoryIndex != 0) {
      emptyList()
    } else {
      DimensionsProvider.dimensions.mapNotNull { dim ->
        val dimMissions = filteredMissions.filter {
          !it.isCompleted && it.dimensionIndex == dim.index && it.id !in priorityIds
        }
        if (dimMissions.isEmpty()) null else dim to dimMissions
      }
    }
  }

  val completedGroup = remember(filteredMissions, safeCategoryIndex) {
    if (safeCategoryIndex != 0) emptyList() else filteredMissions.filter { it.isCompleted }
  }

  val dailyCapProgress by animateFloatAsState(
    targetValue = (gamificationStats.expToday.toFloat() / GamificationStats.DAILY_EXP_CAP.toFloat()).coerceIn(0f, 1f),
    animationSpec = equilibrioTween(460, animScale),
    label = "missions_daily_cap"
  )

  val listState = rememberLazyListState()
  val heroHazeState = rememberHazeState()
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val density = LocalDensity.current

  val expandedHeroHeight = 84.dp
  val compactHeroHeight = 56.dp
  val collapseRangePx = with(density) { 88.dp.toPx() }.coerceAtLeast(1f)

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
    label = "explorar_hero_collapse"
  )
  val p = collapseProgress.coerceIn(0f, 1f)
  val subtitleAlpha = (1f - p * 2.4f).coerceIn(0f, 1f)

  val isScrolled by remember {
    derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24 }
  }
  LaunchedEffect(isScrolled) {
    onScrolledChanged(isScrolled)
  }

  val eqColors = MaterialTheme.equilibrioColors
  val createBtnInteraction = rememberBounceInteractionSource()
  val summaryCardInteraction = rememberBounceInteractionSource()

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = heroHazeState) else Modifier)
        .padding(horizontal = 20.dp)
        .testTag("missions_lazy_list"),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(top = 8.dp, bottom = 124.dp)
    ) {
      item(key = "missions_header") {
        Column(modifier = Modifier.statusBarsPadding()) {
          Spacer(modifier = Modifier.height(expandedHeroHeight))

        // Tarjeta compacta de EXP diaria + Racha
        Surface(
          onClick = onOpenReport,
          interactionSource = summaryCardInteraction,
          shape = RoundedCornerShape(22.dp),
          color = eqColors.surfaceCard,
          border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
          modifier = Modifier
            .fillMaxWidth()
            .bouncyScale(summaryCardInteraction, scaleDown = 0.98f)
            .testTag("btn_missions_open_report")
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(eqColors.surfaceVariant),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = eqColors.accentPrimary,
                    modifier = Modifier.size(18.dp)
                  )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = "${gamificationStats.expToday} / ${GamificationStats.DAILY_EXP_CAP} EXP hoy",
                    style = MaterialTheme.typography.titleMedium.copy(
                      fontWeight = FontWeight.Bold,
                      fontFeatureSettings = "tnum"
                    ),
                    color = eqColors.textPrimary
                  )
                  Text(
                    text = if (gamificationStats.isDailyCapReached) {
                      "Tope diario alcanzado · Sigue sumando al hexágono"
                    } else {
                      "Nivel ${gamificationStats.level} · 1.5x en áreas prioritarias"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = eqColors.textSecondary
                  )
                }
              }

              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = eqColors.surfaceVariant,
                  border = BorderStroke(0.8.dp, eqColors.hairlineBorder)
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.LocalFireDepartment,
                      contentDescription = "Racha",
                      tint = if (gamificationStats.activeStreakDays > 0) eqColors.streakFlame else eqColors.textTertiary,
                      modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                      text = "${gamificationStats.activeStreakDays}d",
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                      ),
                      color = eqColors.textPrimary
                    )
                  }
                }
                Icon(
                  imageVector = Icons.Outlined.Hexagon,
                  contentDescription = "Ver diagnóstico",
                  tint = eqColors.textSecondary,
                  modifier = Modifier.size(18.dp)
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(eqColors.surfaceVariant)
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth(dailyCapProgress)
                  .height(5.dp)
                  .clip(RoundedCornerShape(3.dp))
                  .background(if (gamificationStats.isDailyCapReached) eqColors.successText else eqColors.accentPrimary)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Chips de filtro funcionales (sin hápticos secundarios)
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          itemsIndexed(categories) { index, catName ->
            val isSelected = safeCategoryIndex == index
            val chipInteraction = rememberBounceInteractionSource()
            val chipBg by animateColorAsState(
              targetValue = if (isSelected) eqColors.ctaPill else eqColors.surfaceCard,
              animationSpec = equilibrioSpring(animScale),
              label = "cat_bg_$index"
            )
            val chipTextColor by animateColorAsState(
              targetValue = if (isSelected) eqColors.onCtaPill else eqColors.textSecondary,
              animationSpec = equilibrioTween(160, animScale),
              label = "cat_text_$index"
            )

            Surface(
              onClick = { selectedCategoryIndex = index.coerceIn(0, categories.lastIndex) },
              interactionSource = chipInteraction,
              shape = RoundedCornerShape(50),
              color = chipBg,
              border = BorderStroke(0.8.dp, if (isSelected) eqColors.ctaPill else eqColors.hairlineBorder),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .bouncyScale(chipInteraction, scaleDown = 0.94f)
                .testTag("mission_category_$index")
            ) {
              Text(
                text = catName,
                style = MaterialTheme.typography.labelMedium.copy(
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = chipTextColor,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        when (safeCategoryIndex) {
          8 -> if (filteredMissions.isEmpty()) {
            EmptyExploreNote("Aún no tienes misiones guardadas. Abre cualquier detalle y toca 'Guardar para más tarde'.")
          }
          9 -> if (filteredMissions.isEmpty()) {
            EmptyExploreNote("Crea tus propias acciones o hábitos desde el botón 'Crear'.")
          }
        }
      }
    }

    if (missions.isEmpty()) {
      item(key = "missions_loading_skeleton") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          EquilibrioCardSkeleton()
          EquilibrioCardSkeleton()
        }
      }
    } else if (safeCategoryIndex == 0) {
      if (weeklyChallenge != null) {
        item(key = "weekly_challenge_featured") {
          WeeklyChallengeCard(
            challenge = weeklyChallenge,
            isAccepted = isWeeklyChallengeAccepted,
            isCompleted = weeklyChallenge.isCompleted,
            onAcceptChallenge = {
              if (!acceptChallengeTapped && !isWeeklyChallengeAccepted) {
                acceptChallengeTapped = true
                onAcceptWeeklyChallenge(weeklyChallenge)
              }
            },
            onViewDetails = { onViewMissionDetails(weeklyChallenge) }
          )
        }
      }

      if (priorityGroup.isNotEmpty()) {
        item(key = "group_header_priority") {
          CatalogGroupHeader(
            title = "Enfoque prioritario",
            count = priorityGroup.size
          )
        }
        itemsIndexed(priorityGroup, key = { idx, it -> "prio_${idx}_${it.id}" }) { _, mission ->
          CompactMissionCard(
            mission = mission,
            onContinue = { onViewMissionDetails(mission) }
          )
        }
      }

      groupedByDimension.forEach { (dim, dimMissions) ->
        item(key = "group_header_dim_${dim.index}") {
          CatalogGroupHeader(
            title = dim.title,
            count = dimMissions.size
          )
        }
        itemsIndexed(dimMissions, key = { idx, it -> "dim_${dim.index}_${idx}_${it.id}" }) { _, mission ->
          CompactMissionCard(
            mission = mission,
            onContinue = { onViewMissionDetails(mission) }
          )
        }
      }

      if (completedGroup.isNotEmpty()) {
        item(key = "group_header_completed") {
          CatalogGroupHeader(
            title = "Completadas hoy",
            count = completedGroup.size
          )
        }
        itemsIndexed(completedGroup, key = { idx, it -> "done_${idx}_${it.id}" }) { _, mission ->
          CompactMissionCard(
            mission = mission,
            onContinue = { onViewMissionDetails(mission) }
          )
        }
      }
    } else {
      itemsIndexed(filteredMissions, key = { idx, it -> "filtered_${safeCategoryIndex}_${idx}_${it.id}" }) { _, mission ->
        CompactMissionCard(
          mission = mission,
          onContinue = { onViewMissionDetails(mission) }
        )
      }
    }

    item(key = "bottom_space") {
      Spacer(modifier = Modifier.navigationBarsPadding().height(8.dp))
    }
  }

    // Hero colapsable de árbol único (SOLO título y botón "Crear")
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

      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .statusBarsPadding()
          .padding(horizontal = 20.dp)
          .height(animatedHeroHeight)
      ) {
        val maxTitleWidth = (maxWidth - 104.dp).coerceAtLeast(160.dp)
        Column(
          modifier = Modifier
            .align(Alignment.TopStart)
            .widthIn(max = maxTitleWidth)
            .graphicsLayer {
              transformOrigin = TransformOrigin(0f, 0f)
              val titleScale = lerp(1f, 0.66f, p)
              scaleX = titleScale
              scaleY = titleScale
              translationY = with(density) { lerp(10.dp.toPx(), 15.dp.toPx(), p) }
            }
        ) {
          Text(
            text = "Explorar misiones",
            style = MaterialTheme.typography.displayLarge,
            color = eqColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("explorar_hero_title")
          )
          if (subtitleAlpha > 0.01f) {
            Text(
              text = "Catálogo por dimensión y enfoque diario",
              style = MaterialTheme.typography.bodyMedium,
              color = eqColors.textSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.graphicsLayer { alpha = subtitleAlpha }
            )
          }
        }

        Surface(
          onClick = onOpenCreateMission,
          interactionSource = createBtnInteraction,
          color = eqColors.ctaPill,
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .graphicsLayer {
              transformOrigin = TransformOrigin(1f, 0f)
              val btnScale = lerp(1f, 0.90f, p)
              scaleX = btnScale
              scaleY = btnScale
              translationY = with(density) { lerp(12.dp.toPx(), 8.dp.toPx(), p) }
            }
            .minimumInteractiveComponentSize()
            .bouncyScale(createBtnInteraction, scaleDown = 0.93f)
            .testTag("btn_missions_create")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = null,
              tint = eqColors.onCtaPill,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Crear",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = eqColors.onCtaPill
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CatalogGroupHeader(
  title: String,
  count: Int
) {
  val eqColors = MaterialTheme.equilibrioColors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 8.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
      color = eqColors.textPrimary
    )
    Text(
      text = "$count",
      style = MaterialTheme.typography.labelMedium.copy(
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
      ),
      color = eqColors.textTertiary
    )
  }
}

@Composable
private fun EmptyExploreNote(message: String) {
  val eqColors = MaterialTheme.equilibrioColors
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = eqColors.surfaceCard,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = Modifier.fillMaxWidth()
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = eqColors.textSecondary,
      modifier = Modifier.padding(16.dp)
    )
  }
}

@Composable
internal fun CompactMissionCard(
  mission: BalanceMission,
  onContinue: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val animScale = rememberAnimatorDurationScale()
  val cardInteraction = rememberBounceInteractionSource()
  val btnInteraction = rememberBounceInteractionSource()

  val isOffDayHabit = mission.isHabit && !mission.isHabitScheduledToday && !mission.isCompleted

  val cardBg by animateColorAsState(
    targetValue = when {
      mission.isCompleted -> eqColors.completedCard
      isOffDayHabit -> eqColors.offDayCard
      else -> eqColors.surfaceCard
    },
    animationSpec = equilibrioTween(220, animScale),
    label = "card_bg_${mission.id}"
  )
  val borderColor by animateColorAsState(
    targetValue = if (mission.isCompleted) eqColors.completedBorder else eqColors.hairlineBorder,
    animationSpec = equilibrioTween(220, animScale),
    label = "card_border_${mission.id}"
  )

  Surface(
    onClick = onContinue,
    interactionSource = cardInteraction,
    shape = RoundedCornerShape(20.dp),
    color = cardBg,
    border = BorderStroke(0.8.dp, borderColor),
    modifier = Modifier
      .fillMaxWidth()
      .alpha(if (isOffDayHabit) 0.64f else 1f)
      .bouncyScale(cardInteraction, scaleDown = 0.98f)
      .testTag("mission_card_${mission.id}")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (mission.isCompleted) {
            MorphCheckBadge(
              checked = true,
              size = 16.dp,
              checkedContainerColor = eqColors.completedBadge,
              checkedMarkColor = eqColors.completedTitle
            )
          }

          Text(
            text = mission.dimensionTitle.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.5.sp
            ),
            color = if (mission.isCompleted || isOffDayHabit) eqColors.completedSubtitle else eqColors.accentText
          )

          if (mission.isHabit || mission.isCustom) {
            Text(
              text = if (mission.isHabit) "· Hábito" else "· Propia",
              style = MaterialTheme.typography.labelSmall,
              color = eqColors.textTertiary
            )
          }

          if (mission.isSavedForLater && !mission.isCompleted) {
            Icon(
              imageVector = Icons.Default.Bookmark,
              contentDescription = "Guardada",
              tint = eqColors.accentPrimary,
              modifier = Modifier.size(12.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
          text = mission.title,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
          color = if (mission.isCompleted || isOffDayHabit) eqColors.completedTitle else eqColors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(3.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Icon(
            imageVector = if (isOffDayHabit) Icons.Outlined.EventRepeat else Icons.Default.Timer,
            contentDescription = null,
            tint = eqColors.textTertiary,
            modifier = Modifier.size(12.dp)
          )
          Text(
            text = when {
              mission.isCompleted -> "Completada hoy"
              isOffDayHabit -> "Vuelve el ${mission.nextHabitDayLabel ?: "pronto"}"
              else -> "${mission.durationLabel} · +${mission.expReward} EXP" + if (mission.hasMultiplier) " (1.5x)" else ""
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (mission.isCompleted || isOffDayHabit) eqColors.completedSubtitle else eqColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      if (!mission.isCompleted && !isOffDayHabit) {
        Button(
          onClick = onContinue,
          interactionSource = btnInteraction,
          shape = RoundedCornerShape(50),
          elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = eqColors.surfaceVariant,
            contentColor = eqColors.textPrimary
          ),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .height(36.dp)
            .bouncyScale(btnInteraction, scaleDown = 0.94f)
            .testTag("btn_continue_mission_${mission.id}")
        ) {
          Text(
            text = "Ver detalles",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(13.dp)
          )
        }
      }
    }
  }
}
