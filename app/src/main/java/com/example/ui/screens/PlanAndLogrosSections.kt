package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.data.FirstDayOfWeek
import com.example.data.NotificationPreferences
import com.example.domain.CompletionRecord
import com.example.domain.DayKey
import com.example.domain.HexagonCalculator
import com.example.model.AssessmentReport
import com.example.model.BalanceMission
import com.example.model.DimensionsProvider
import com.example.model.UserProfile
import com.example.ui.components.EmptyReflectionsCard
import com.example.ui.components.NotificationsSettingsCard
import com.example.ui.components.ReflectionDiaryEntryCard
import com.example.ui.components.bouncyScale
import com.example.ui.components.equilibrioSpring
import com.example.ui.components.rememberAnimatorDurationScale
import com.example.ui.components.rememberBounceInteractionSource
import com.example.ui.theme.equilibrioColors
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DayActivitySummary(
  val dateKey: String,
  val dayLetter: String,
  val dayNumber: String,
  val isToday: Boolean,
  val isFuture: Boolean,
  val completedCount: Int
)

object WeeklyCalendarStripBuilder {
  fun buildWeekDays(
    firstDayOfWeek: FirstDayOfWeek,
    completions: List<CompletionRecord>,
    dayKey: DayKey = DayKey.DEFAULT
  ): List<DayActivitySummary> {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val todayKey = dayKey.today()
    val countByDate = completions.groupingBy { it.date }.eachCount()

    val cal = Calendar.getInstance()
    val todayParsed = runCatching { formatter.parse(todayKey) }.getOrNull()
    if (todayParsed != null) {
      cal.time = todayParsed
    }

    val startCalendarDay = if (firstDayOfWeek == FirstDayOfWeek.SUNDAY) {
      Calendar.SUNDAY
    } else {
      Calendar.MONDAY
    }
    val currentDow = cal.get(Calendar.DAY_OF_WEEK)
    val offsetFromStart = (currentDow - startCalendarDay + 7) % 7
    cal.add(Calendar.DAY_OF_YEAR, -offsetFromStart)

    return (0..6).map { _ ->
      val key = formatter.format(cal.time)
      val letter = dayLetterForCalendarDow(cal.get(Calendar.DAY_OF_WEEK))
      val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()
      val summary = DayActivitySummary(
        dateKey = key,
        dayLetter = letter,
        dayNumber = dayNum,
        isToday = key == todayKey,
        isFuture = key > todayKey,
        completedCount = countByDate[key] ?: 0
      )
      cal.add(Calendar.DAY_OF_YEAR, 1)
      summary
    }
  }

  /**
   * Construye una matriz de [weekCount] semanas (de 7 días cada una) alineada al primer día
   * de la semana elegido por el usuario, terminando en la semana actual.
   */
  fun buildDotMatrixWeeks(
    firstDayOfWeek: FirstDayOfWeek,
    completions: List<CompletionRecord>,
    weekCount: Int = 5,
    dayKey: DayKey = DayKey.DEFAULT
  ): List<List<DayActivitySummary>> {
    val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val todayKey = dayKey.today()
    val countByDate = completions.groupingBy { it.date }.eachCount()

    val cal = Calendar.getInstance()
    val todayParsed = runCatching { formatter.parse(todayKey) }.getOrNull()
    if (todayParsed != null) {
      cal.time = todayParsed
    }

    val startCalendarDay = if (firstDayOfWeek == FirstDayOfWeek.SUNDAY) {
      Calendar.SUNDAY
    } else {
      Calendar.MONDAY
    }
    val currentDow = cal.get(Calendar.DAY_OF_WEEK)
    val offsetFromStart = (currentDow - startCalendarDay + 7) % 7
    val safeWeekCount = weekCount.coerceIn(1, 52)
    // Retrocedemos al inicio de la semana actual y luego (safeWeekCount - 1) semanas atrás
    cal.add(Calendar.DAY_OF_YEAR, -offsetFromStart - ((safeWeekCount - 1) * 7))

    return (0 until safeWeekCount).map { _ ->
      (0..6).map { _ ->
        val key = formatter.format(cal.time)
        val letter = dayLetterForCalendarDow(cal.get(Calendar.DAY_OF_WEEK))
        val dayNum = cal.get(Calendar.DAY_OF_MONTH).toString()
        val summary = DayActivitySummary(
          dateKey = key,
          dayLetter = letter,
          dayNumber = dayNum,
          isToday = key == todayKey,
          isFuture = key > todayKey,
          completedCount = countByDate[key] ?: 0
        )
        cal.add(Calendar.DAY_OF_YEAR, 1)
        summary
      }
    }
  }

  private fun dayLetterForCalendarDow(dow: Int): String = when (dow) {
    Calendar.MONDAY -> "L"
    Calendar.TUESDAY -> "M"
    Calendar.WEDNESDAY -> "X"
    Calendar.THURSDAY -> "J"
    Calendar.FRIDAY -> "V"
    Calendar.SATURDAY -> "S"
    Calendar.SUNDAY -> "D"
    else -> ""
  }
}

/**
 * Apartado Semana (pestaña 3):
 * Calendario de puntos de 5 semanas, fila compacta de racha/congelación, meta mensual,
 * hábitos propios, recordatorios amables, prioridades recomendadas y diario de reflexiones.
 */
@Composable
fun PlanSection(
  userProfile: UserProfile,
  report: AssessmentReport,
  realScores: Map<Int, Int>,
  completionsLast14Days: List<CompletionRecord>,
  allMissions: List<BalanceMission>,
  onViewMissionDetails: (BalanceMission) -> Unit,
  onOpenCreateMission: () -> Unit,
  onEditGoal: () -> Unit,
  allCompletions: List<CompletionRecord> = completionsLast14Days,
  acceptedWeeklyChallenge: BalanceMission? = null,
  notificationPrefs: NotificationPreferences = NotificationPreferences(),
  firstDayOfWeek: FirstDayOfWeek = FirstDayOfWeek.MONDAY,
  isFrozenToday: Boolean = false,
  freezeMessage: String? = null,
  isFreezingStreak: Boolean = false,
  onUpdateNotificationPrefs: (NotificationPreferences) -> Unit = {},
  onFreezeStreak: () -> Unit = {},
  onEditReflection: (CompletionRecord) -> Unit = {},
  onResolveMissionById: (String) -> BalanceMission? = { id -> allMissions.find { it.id == id } },
  onScrolledChanged: (Boolean) -> Unit = {},
  modifier: Modifier = Modifier
) {
  val dotMatrixWeeks = remember(allCompletions, firstDayOfWeek) {
    WeeklyCalendarStripBuilder.buildDotMatrixWeeks(
      firstDayOfWeek = firstDayOfWeek,
      completions = allCompletions,
      weekCount = 5,
      dayKey = DayKey.DEFAULT
    )
  }

  val currentWeekDays = remember(dotMatrixWeeks) {
    dotMatrixWeeks.lastOrNull().orEmpty()
  }

  val activeDaysInWeek = remember(currentWeekDays) {
    currentWeekDays.count { it.completedCount > 0 }
  }

  val totalActionsLast14Days = completionsLast14Days.size

  val customAndHabitMissions = remember(allMissions) {
    allMissions.filter { it.isCustom || it.isHabit }
  }

  val lowestDimIndex = remember(realScores, report.scores) {
    HexagonCalculator.findLowestRealDimension(realScores, report.scores)
  }

  val priorityPlanMissions = remember(allMissions, lowestDimIndex) {
    val lowestList = allMissions.filter { it.dimensionIndex == lowestDimIndex }
    val others = allMissions.filter { it.dimensionIndex != lowestDimIndex && it.isWeaknessFocus }
    (lowestList + others).distinctBy { it.id }.take(4)
  }

  val reflectionEntries = remember(allCompletions) {
    allCompletions
      .filter { it.reflectionNote.isNotBlank() || it.helpfulness != null }
      .sortedByDescending { it.completedAtMillis }
  }

  val animScale = rememberAnimatorDurationScale()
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
    label = "semana_hero_collapse"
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
  val createInteraction = rememberBounceInteractionSource()
  val editGoalInteraction = rememberBounceInteractionSource()

  Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = heroHazeState) else Modifier)
        .padding(horizontal = 20.dp)
        .testTag("plan_lazy_list"),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      contentPadding = PaddingValues(top = 8.dp, bottom = 124.dp)
    ) {
      // Espacio para el hero superior expandido
      item(key = "plan_header") {
        Spacer(
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(expandedHeroHeight)
        )
      }

    // Calendario de puntos (5 semanas) + resumen de semana actual
    item(key = "plan_weekly_strip") {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = eqColors.surfaceCard,
        border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("card_plan_dot_matrix")
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Outlined.CalendarMonth,
                  contentDescription = null,
                  tint = eqColors.accentPrimary,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (firstDayOfWeek == FirstDayOfWeek.SUNDAY) "Ritmo · Dom – Sáb" else "Ritmo · Lun – Dom",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = eqColors.textSecondary
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Row(verticalAlignment = Alignment.Bottom) {
                Text(
                  text = "$activeDaysInWeek",
                  style = MaterialTheme.typography.displayMedium.copy(
                    fontFeatureSettings = "tnum"
                  ),
                  color = eqColors.textPrimary
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = "/ 7 días activos",
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontFeatureSettings = "tnum"
                  ),
                  color = eqColors.textSecondary,
                  modifier = Modifier.padding(bottom = 5.dp)
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(50),
              color = eqColors.surfaceVariant,
              border = BorderStroke(0.8.dp, eqColors.hairlineBorder)
            ) {
              Text(
                text = "$totalActionsLast14Days acciones · 14d",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.SemiBold,
                  fontFeatureSettings = "tnum"
                ),
                color = if (totalActionsLast14Days > 0) eqColors.accentText else eqColors.textSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
              )
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // Encabezados de días de la semana
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            currentWeekDays.forEach { day ->
              Text(
                text = day.dayLetter,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (day.isToday) eqColors.accentPrimary else eqColors.textTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
              )
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Matriz de puntos (5 semanas = 35 días)
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            dotMatrixWeeks.forEach { week ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                week.forEach { day ->
                  Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                  ) {
                    DotMatrixDayCell(day = day)
                  }
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Leyenda discreta + números de la semana actual
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Últimas 5 semanas",
              style = MaterialTheme.typography.labelSmall,
              color = eqColors.textTertiary
            )

            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              DotLegendItem(dotColor = eqColors.surfaceVariant, label = "0")
              DotLegendItem(dotColor = eqColors.accentPrimary, label = "1")
              DotLegendItem(dotColor = eqColors.textPrimary, label = "2+")
            }
          }
        }
      }
    }

    // Fila compacta de racha y congelación (movida desde Logros)
    item(key = "plan_streak_compact_row") {
      val safeStreak = userProfile.activeStreakDays.coerceAtLeast(0)
      val safeExp = userProfile.exp.coerceAtLeast(0)
      val canFreezeStreak = safeStreak >= 2 && safeExp >= 100
      val freezeInteraction = rememberBounceInteractionSource()

      Surface(
        shape = RoundedCornerShape(20.dp),
        color = eqColors.surfaceCard,
        border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("card_semana_streak_freeze")
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(eqColors.surfaceVariant),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Outlined.LocalFireDepartment,
                contentDescription = "Racha",
                tint = if (safeStreak > 0) eqColors.streakFlame else eqColors.textTertiary,
                modifier = Modifier.size(18.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "Racha de $safeStreak ${if (safeStreak == 1) "día" else "días"}",
                style = MaterialTheme.typography.titleSmall.copy(
                  fontWeight = FontWeight.Bold,
                  fontFeatureSettings = "tnum"
                ),
                color = eqColors.textPrimary
              )
              Text(
                text = when {
                  isFrozenToday -> freezeMessage ?: "Protegida hoy. Mañana te esperamos"
                  !freezeMessage.isNullOrBlank() -> freezeMessage
                  canFreezeStreak -> "Puedes protegerla hoy por 100 EXP"
                  else -> "Disponible desde 2 días de racha y 100 EXP"
                },
                style = MaterialTheme.typography.labelSmall,
                color = eqColors.textSecondary
              )
            }
          }

          Spacer(modifier = Modifier.width(10.dp))

          if (isFrozenToday) {
            Surface(
              shape = RoundedCornerShape(50),
              color = eqColors.infoContainer,
              border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
              modifier = Modifier.testTag("semana_frozen_banner")
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Outlined.AcUnit,
                  contentDescription = null,
                  tint = eqColors.accentPrimary,
                  modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = "Protegida",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = eqColors.textPrimary
                )
              }
            }
          } else {
            OutlinedButton(
              onClick = onFreezeStreak,
              enabled = canFreezeStreak && !isFreezingStreak,
              interactionSource = freezeInteraction,
              shape = RoundedCornerShape(50),
              border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = eqColors.surfaceVariant,
                contentColor = eqColors.textPrimary,
                disabledContainerColor = eqColors.surfaceVariant.copy(alpha = 0.45f),
                disabledContentColor = eqColors.textTertiary
              ),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .then(
                  if (canFreezeStreak && !isFreezingStreak) {
                    Modifier.bouncyScale(freezeInteraction, scaleDown = 0.93f)
                  } else {
                    Modifier
                  }
                )
                .testTag("btn_freeze_streak_semana")
            ) {
              Icon(
                imageVector = Icons.Outlined.AcUnit,
                contentDescription = null,
                tint = if (canFreezeStreak) eqColors.accentPrimary else eqColors.textTertiary,
                modifier = Modifier.size(15.dp)
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = "Congelar",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
              )
            }
          }
        }
      }
    }

    // Meta del mes editable
    item(key = "plan_monthly_goal") {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = eqColors.surfaceCard,
        border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(eqColors.surfaceVariant),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Outlined.Flag,
                contentDescription = null,
                tint = eqColors.accentPrimary,
                modifier = Modifier.size(18.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "META DEL MES",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.6.sp
                ),
                color = eqColors.textTertiary
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = userProfile.monthlyGoal.ifBlank { "Quiero ser mi mejor versión" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = eqColors.textPrimary
              )
            }
          }

          Spacer(modifier = Modifier.width(10.dp))

          Surface(
            onClick = onEditGoal,
            interactionSource = editGoalInteraction,
            shape = RoundedCornerShape(50),
            color = eqColors.surfaceVariant,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .bouncyScale(editGoalInteraction, scaleDown = 0.93f)
              .testTag("btn_plan_edit_goal")
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Editar meta",
                tint = eqColors.textPrimary,
                modifier = Modifier.size(14.dp)
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = "Editar",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = eqColors.textPrimary
              )
            }
          }
        }
      }
    }

    // Recordatorios amables y Guardián de racha (WorkManager)
    item(key = "plan_notifications_settings") {
      NotificationsSettingsCard(
        prefs = notificationPrefs,
        activeStreakDays = userProfile.activeStreakDays,
        totalExp = userProfile.exp,
        isFrozenToday = isFrozenToday,
        freezeMessage = freezeMessage,
        onUpdatePrefs = onUpdateNotificationPrefs,
        onFreezeStreak = onFreezeStreak
      )
    }

    // Reto de la semana aceptado (si el usuario lo añadió desde Explorar)
    if (acceptedWeeklyChallenge != null) {
      item(key = "plan_accepted_weekly_header") {
        Text(
          text = "Reto de la semana en curso",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = eqColors.textPrimary,
          modifier = Modifier.padding(top = 4.dp)
        )
      }
      item(key = "plan_accepted_weekly_card") {
        CompactMissionCard(
          mission = acceptedWeeklyChallenge,
          onContinue = { onViewMissionDetails(acceptedWeeklyChallenge) }
        )
      }
    }

    // Sección: Tus Hábitos y Misiones Personalizadas
    item(key = "plan_custom_header") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Tus hábitos y misiones",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = eqColors.textPrimary
        )
        Text(
          text = "${customAndHabitMissions.size}",
          style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontFeatureSettings = "tnum"
          ),
          color = eqColors.textTertiary
        )
      }
    }

    if (customAndHabitMissions.isEmpty()) {
      item(key = "plan_custom_empty") {
        val emptyCreateInteraction = rememberBounceInteractionSource()
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = eqColors.surfaceCard,
          border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_custom_empty_card")
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
          ) {
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(eqColors.surfaceVariant)
                .border(0.8.dp, eqColors.hairlineBorder, CircleShape),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Outlined.EventRepeat,
                contentDescription = null,
                tint = eqColors.accentPrimary,
                modifier = Modifier.size(22.dp)
              )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Tu rutina semanal empieza aquí",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
              color = eqColors.textPrimary,
              textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Diseña un hábito diario o en días específicos para llenar tu calendario de puntos con acciones reales.",
              style = MaterialTheme.typography.bodyMedium,
              color = eqColors.textSecondary,
              textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
              onClick = onOpenCreateMission,
              interactionSource = emptyCreateInteraction,
              shape = RoundedCornerShape(50),
              colors = ButtonDefaults.buttonColors(
                containerColor = eqColors.ctaPill,
                contentColor = eqColors.onCtaPill
              ),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
              contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
              modifier = Modifier
                .height(48.dp)
                .bouncyScale(emptyCreateInteraction, scaleDown = 0.94f)
                .testTag("btn_plan_empty_create")
            ) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Crear mi primer hábito",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
              )
            }
          }
        }
      }
    } else {
      itemsIndexed(customAndHabitMissions, key = { idx, it -> "plan_custom_${idx}_${it.id}" }) { _, mission ->
        CompactMissionCard(
          mission = mission,
          onContinue = { onViewMissionDetails(mission) }
        )
      }
    }

    // Sección: Enfoque Prioritario de Hoy
    item(key = "plan_priority_header") {
      val focusDim = DimensionsProvider.dimensions.getOrNull(lowestDimIndex)
      Column(modifier = Modifier.padding(top = 6.dp)) {
        Text(
          text = "Plan recomendado · ${focusDim?.title ?: "Equilibrio"}",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = eqColors.textPrimary
        )
        Text(
          text = "Actividades seleccionadas según tu puntaje real de los últimos 14 días.",
          style = MaterialTheme.typography.bodySmall,
          color = eqColors.textSecondary
        )
      }
    }

    itemsIndexed(priorityPlanMissions, key = { idx, it -> "plan_prio_${idx}_${it.id}" }) { _, mission ->
      CompactMissionCard(
        mission = mission,
        onContinue = { onViewMissionDetails(mission) }
      )
    }

    // Sección: Tus reflexiones (Diario cronológico inverso editable)
    item(key = "plan_reflections_header") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Tus reflexiones",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = eqColors.textPrimary
          )
          Text(
            text = "Toca una nota para editar tu valoración o aprendizaje",
            style = MaterialTheme.typography.bodySmall,
            color = eqColors.textSecondary
          )
        }
        if (reflectionEntries.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(50),
            color = eqColors.surfaceVariant,
            border = BorderStroke(0.8.dp, eqColors.hairlineBorder)
          ) {
            Text(
              text = "${reflectionEntries.size}",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
              ),
              color = eqColors.accentText,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            )
          }
        }
      }
    }

    if (reflectionEntries.isEmpty()) {
      item(key = "plan_reflections_empty") {
        EmptyReflectionsCard()
      }
    } else {
      itemsIndexed(reflectionEntries, key = { idx, it -> "refl_${idx}_${it.id}_${it.missionId}_${it.date}" }) { _, record ->
        ReflectionDiaryEntryCard(
          record = record,
          mission = onResolveMissionById(record.missionId),
          onEditReflection = onEditReflection
        )
      }
    }

      item(key = "plan_bottom_space") {
        Spacer(modifier = Modifier.navigationBarsPadding().height(8.dp))
      }
    }

    // Hero colapsable de árbol único (SOLO título "Tu semana" y botón "Nuevo")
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
            text = "Tu semana",
            style = MaterialTheme.typography.displayLarge,
            color = eqColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("semana_hero_title")
          )
          if (subtitleAlpha > 0.01f) {
            Text(
              text = "Consistencia diaria para transformar tu hexágono",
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
          interactionSource = createInteraction,
          shape = RoundedCornerShape(50),
          color = eqColors.ctaPill,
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
            .bouncyScale(createInteraction, scaleDown = 0.93f)
            .testTag("btn_plan_create_mission")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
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
              text = "Nuevo",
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
private fun DotMatrixDayCell(day: DayActivitySummary) {
  val eqColors = MaterialTheme.equilibrioColors
  val dotSize = if (day.isToday) 14.dp else 12.dp
  val dotColor = when {
    day.isFuture -> eqColors.surfaceCard
    day.completedCount >= 2 -> eqColors.textPrimary
    day.completedCount == 1 -> eqColors.accentPrimary
    else -> eqColors.surfaceVariant
  }

  Box(
    modifier = Modifier.size(22.dp),
    contentAlignment = Alignment.Center
  ) {
    if (day.isToday) {
      Box(
        modifier = Modifier
          .size(20.dp)
          .clip(CircleShape)
          .border(1.1.dp, eqColors.accentPrimary, CircleShape)
      )
    }
    Box(
      modifier = Modifier
        .size(dotSize)
        .clip(CircleShape)
        .background(dotColor)
        .then(
          if (day.isFuture) {
            Modifier.border(0.8.dp, eqColors.hairlineBorder, CircleShape)
          } else {
            Modifier
          }
        )
    )
  }
}

@Composable
private fun DotLegendItem(
  dotColor: androidx.compose.ui.graphics.Color,
  label: String
) {
  val eqColors = MaterialTheme.equilibrioColors
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(8.dp)
        .clip(CircleShape)
        .background(dotColor)
    )
    Spacer(modifier = Modifier.width(4.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
      color = eqColors.textTertiary
    )
  }
}
