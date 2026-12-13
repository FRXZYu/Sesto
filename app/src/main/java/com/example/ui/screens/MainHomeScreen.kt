package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.BalanceRepository
import com.example.data.ProfilePhotoStorage
import com.example.data.StreakFreezeResult
import com.example.data.db.MissionEntity
import com.example.domain.CompletionRecord
import com.example.domain.HabitScheduleEvaluator
import com.example.domain.HexagonCalculator
import com.example.domain.WeeklyChallengeProvider
import com.example.model.AssessmentReport
import com.example.model.BalanceMission
import com.example.model.DimensionsProvider
import com.example.model.GamificationStats
import com.example.model.MissionRewardResult
import com.example.model.MissionsProvider
import com.example.model.UserProfile
import com.example.notifications.NotificationScheduler
import com.example.ui.HomeTab
import com.example.ui.components.LevelUpCelebrationOverlay
import com.example.ui.components.bouncyScale
import com.example.ui.components.equilibrioSpring
import com.example.ui.components.equilibrioTween
import com.example.ui.components.formatReadableReflectionDate
import com.example.ui.components.rememberAnimatorDurationScale
import com.example.ui.components.rememberBounceInteractionSource
import com.example.ui.theme.equilibrioColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun MainHomeScreen(
  userProfile: UserProfile,
  report: AssessmentReport,
  onOpenReport: () -> Unit,
  onUpdateGoal: (String) -> Unit,
  selectedTab: Int = HomeTab.DEFAULT.index,
  onSelectTab: ((Int) -> Unit)? = null,
  onUpdateGoalWithReason: (String, String) -> Unit = { goal, _ -> onUpdateGoal(goal) },
  onUpdateProfileIdentity: (String, String, String) -> Unit = { _, _, _ -> },
  onUpdateProfilePhoto: (String?) -> Unit = {},
  onSyncNow: (onComplete: (Boolean, String) -> Unit) -> Unit = { cb -> cb(true, "Sincronizado") },
  onSignOut: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  var fallbackTab by remember { mutableIntStateOf(selectedTab.coerceIn(0, 3)) }
  val currentTab = (if (onSelectTab != null) selectedTab else fallbackTab).coerceIn(0, 3)
  val setTab: (Int) -> Unit = { tab ->
    val clamped = tab.coerceIn(0, 3)
    if (onSelectTab != null) onSelectTab(clamped) else fallbackTab = clamped
  }

  var showEditGoalDialog by remember { mutableStateOf(false) }
  var editedGoal by remember(userProfile.monthlyGoal) { mutableStateOf(userProfile.monthlyGoal) }
  var goalChangeReason by remember { mutableStateOf("") }

  var isFabExpanded by remember { mutableStateOf(false) }
  var showCreateMissionDialog by remember { mutableStateOf(false) }
  var showSettingsScreen by remember { mutableStateOf(false) }
  var pendingHabitToConfirm by remember { mutableStateOf<BalanceMission?>(null) }

  val context = LocalContext.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val balanceRepository = remember { BalanceRepository(context) }
  val animScale = rememberAnimatorDurationScale()
  val supportsNativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
  val hazeState = rememberHazeState()

  val liveProfile by balanceRepository.userProfileFlow.collectAsStateWithLifecycle(initialValue = userProfile)
  val syncedProfile = remember(liveProfile, userProfile) {
    liveProfile.copy(
      name = userProfile.name.ifBlank { liveProfile.name },
      photoUri = if (liveProfile.name.isNotBlank()) liveProfile.photoUri else userProfile.photoUri,
      zodiacSign = userProfile.zodiacSign.ifBlank { liveProfile.zodiacSign },
      zodiacSymbol = userProfile.zodiacSymbol.ifBlank { liveProfile.zodiacSymbol },
      monthlyGoal = userProfile.monthlyGoal.ifBlank { liveProfile.monthlyGoal }
    )
  }

  val realScoresFloat by balanceRepository.realScoresFloat.collectAsStateWithLifecycle(initialValue = emptyMap())
  val realScores by balanceRepository.realScores.collectAsStateWithLifecycle(initialValue = emptyMap())
  val expByDimension14d by balanceRepository.expByDimension14d.collectAsStateWithLifecycle(initialValue = emptyMap())
  val completionsLast14Days by balanceRepository.completionsLast14Days.collectAsStateWithLifecycle(initialValue = emptyList())
  val allCompletions by balanceRepository.allCompletions.collectAsStateWithLifecycle(initialValue = emptyList())
  val actionsByDimension14d by balanceRepository.actionsByDimension14d.collectAsStateWithLifecycle(initialValue = emptyMap())
  val todayCompletions by balanceRepository.todayCompletions.collectAsStateWithLifecycle(initialValue = emptyList())
  val todayCompletedIds by balanceRepository.todayCompletedMissionIds.collectAsStateWithLifecycle(initialValue = emptySet())
  val savedMissionIds by balanceRepository.savedMissionIds.collectAsStateWithLifecycle(initialValue = emptySet())
  val customMissionsEntities by balanceRepository.customMissions.collectAsStateWithLifecycle(initialValue = emptyList())
  val dailyPlanEntries by balanceRepository.todayDailyPlan.collectAsStateWithLifecycle(initialValue = emptyList())
  val currentDayKey by balanceRepository.currentDayKey.collectAsStateWithLifecycle()
  val isFrozenToday by balanceRepository.isFrozenToday.collectAsStateWithLifecycle(initialValue = false)
  val acceptedWeeklyChallengeId by balanceRepository.acceptedWeeklyChallengeId.collectAsStateWithLifecycle(initialValue = null)
  val notificationPrefs by balanceRepository.notificationPreferences.collectAsStateWithLifecycle(
    initialValue = balanceRepository.readNotificationPreferences()
  )
  val appPrefs by balanceRepository.appPreferences.collectAsStateWithLifecycle(
    initialValue = balanceRepository.readAppPreferences()
  )

  var freezeFeedbackMessage by remember { mutableStateOf<String?>(null) }
  var transientToastMessage by remember { mutableStateOf<String?>(null) }
  var inFlightMissionIds by remember { mutableStateOf(emptySet<String>()) }
  var inFlightSwapSlots by remember { mutableStateOf(emptySet<Int>()) }
  var isFreezingStreak by remember { mutableStateOf(false) }

  LaunchedEffect(transientToastMessage) {
    if (transientToastMessage != null) {
      delay(2600L)
      transientToastMessage = null
    }
  }

  LaunchedEffect(currentTab, report.scores, appPrefs.dailyGoalCount) {
    withContext(Dispatchers.IO) {
      runCatching {
        balanceRepository.refreshDayIfNeeded()
        if (currentTab == HomeTab.HOY.index) {
          balanceRepository.ensureDailyPlanForToday(report.scores)
        }
      }
    }
  }

  val liveHarmonyPercentage = remember(realScores, report.scores) {
    HexagonCalculator.calculateLiveHarmonyPercentage(realScores, report.scores)
  }

  var selectedDimensionForDetail by remember { mutableStateOf<Int?>(null) }
  var activeDetailMissionId by remember { mutableStateOf<String?>(null) }
  var editingReflectionRecord by remember { mutableStateOf<CompletionRecord?>(null) }
  var levelUpCelebration by remember { mutableStateOf<MissionRewardResult?>(null) }

  fun executeMissionCompletion(mission: BalanceMission) {
    if (mission.id.isBlank() || mission.id in inFlightMissionIds) return
    inFlightMissionIds = inFlightMissionIds + mission.id
    // Háptico reservado exclusivamente para el CTA principal de completar
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    scope.launch {
      try {
        val result = withContext(Dispatchers.IO) {
          runCatching {
            balanceRepository.completeMissionWithReward(
              missionId = mission.id,
              dimensionIndex = mission.dimensionIndex.coerceIn(0, 5),
              expAwarded = mission.expReward.coerceAtLeast(0),
              countsTowardDailyCap = mission.countsTowardDailyCap
            )
          }.getOrNull()
        }
        if (result?.leveledUp == true) {
          levelUpCelebration = result
        }
      } finally {
        inFlightMissionIds = inFlightMissionIds - mission.id
      }
    }
  }

  fun attemptCompleteMission(mission: BalanceMission) {
    val isAlreadyCompleted = todayCompletedIds.contains(mission.id)
    if (mission.isHabit && !mission.isHabitScheduledToday && !isAlreadyCompleted) {
      return
    }
    if (mission.isHabit && !isAlreadyCompleted && appPrefs.confirmHabitCompletion) {
      pendingHabitToConfirm = mission
    } else {
      executeMissionCompletion(mission)
    }
  }

  BackHandler(enabled = levelUpCelebration != null) {
    levelUpCelebration = null
  }
  BackHandler(
    enabled = currentTab != HomeTab.HOY.index &&
      !isFabExpanded &&
      levelUpCelebration == null &&
      !showSettingsScreen &&
      pendingHabitToConfirm == null &&
      !showCreateMissionDialog &&
      !showEditGoalDialog &&
      selectedDimensionForDetail == null &&
      activeDetailMissionId == null &&
      editingReflectionRecord == null
  ) {
    setTab(HomeTab.HOY.index)
  }
  BackHandler(enabled = isFabExpanded && levelUpCelebration == null && !showSettingsScreen) {
    isFabExpanded = false
  }

  val allMissions = remember(
    report.scores,
    realScores,
    customMissionsEntities,
    todayCompletedIds,
    todayCompletions,
    savedMissionIds,
    currentDayKey
  ) {
    val weakDimensionIndices = DimensionsProvider.dimensions
      .sortedBy { report.scores[it.index] ?: 5 }
      .mapIndexedNotNull { rank, dim ->
        val score = report.scores[dim.index] ?: 5
        val realScore = realScores[dim.index] ?: 0
        if ((score <= 6 || rank < 2) && realScore < 8) dim.index else null
      }
      .toSet()

    val base = MissionsProvider.generateMissionsForUser(report.scores)
    val custom = customMissionsEntities.map { entity ->
      val dim = DimensionsProvider.dimensions.getOrNull(entity.dimensionIndex) ?: DimensionsProvider.dimensions[0]
      val isWeak = weakDimensionIndices.contains(entity.dimensionIndex)
      val boostedExp = if (isWeak) (entity.expReward * 1.5).toInt() else entity.expReward

      BalanceMission(
        id = entity.id,
        dimensionIndex = entity.dimensionIndex,
        dimensionTitle = dim.title,
        title = entity.title,
        summary = entity.description.take(70),
        description = entity.description,
        steps = listOf(
          "Paso 1 (Preparación): Define tu espacio y propósito para ${entity.title}.",
          "Paso 2 (Ejecución): Realiza la actividad con presencia durante ${entity.durationLabel}.",
          "Paso 3 (Reflexión): Agradece tu compromiso con tu bienestar integral."
        ),
        benefit = entity.benefit,
        durationLabel = entity.durationLabel,
        durationMinutes = entity.durationMinutes,
        baseExpReward = entity.expReward,
        isWeaknessFocus = isWeak,
        hasMultiplier = isWeak,
        expReward = boostedExp,
        isCompleted = false,
        isSavedForLater = false,
        isCustom = true,
        difficulty = entity.difficulty,
        frequency = entity.frequency,
        isHabit = entity.isHabit,
        habitDays = HabitScheduleEvaluator.parseHabitDays(entity.habitDays),
        habitRepeatWeeks = entity.habitRepeatWeeks.coerceIn(1, 8),
        habitEndRule = entity.habitEndRule,
        createdAtMillis = entity.createdAtMillis
      ).withHabitSchedule(balanceRepository.dayKey)
    }.filter { !it.isHabitExpired }

    val todayCompletionMap = todayCompletions.associateBy { it.missionId }
    (custom + base).map { m ->
      val todayRecord = todayCompletionMap[m.id]
      m.copy(
        isCompleted = todayCompletedIds.contains(m.id),
        isSavedForLater = savedMissionIds.contains(m.id),
        helpfulRating = todayRecord?.helpfulness,
        reflectionNote = todayRecord?.reflectionNote ?: ""
      )
    }
  }

  val todayCompletionMap = remember(todayCompletions) {
    todayCompletions.associateBy { it.missionId }
  }

  val weeklyChallenge = remember(realScores, report.scores, currentDayKey, todayCompletedIds, todayCompletionMap, savedMissionIds) {
    val baseChallenge = WeeklyChallengeProvider.getChallengeForWeek(
      realScores = realScores,
      perceivedScores = report.scores,
      dayKey = balanceRepository.dayKey
    )
    val todayRecord = todayCompletionMap[baseChallenge.id]
    baseChallenge.copy(
      isCompleted = todayCompletedIds.contains(baseChallenge.id),
      isSavedForLater = savedMissionIds.contains(baseChallenge.id),
      helpfulRating = todayRecord?.helpfulness,
      reflectionNote = todayRecord?.reflectionNote ?: ""
    )
  }

  val isWeeklyChallengeAccepted = remember(acceptedWeeklyChallengeId, weeklyChallenge.id) {
    acceptedWeeklyChallengeId == weeklyChallenge.id
  }

  val acceptedWeeklyChallenge = remember(isWeeklyChallengeAccepted, weeklyChallenge) {
    if (isWeeklyChallengeAccepted) weeklyChallenge else null
  }

  fun resolveMissionById(missionId: String): BalanceMission? {
    if (missionId == weeklyChallenge.id) return weeklyChallenge
    return allMissions.find { it.id == missionId }
      ?: WeeklyChallengeProvider.findById(missionId)
  }

  val currentDetailMission = remember(activeDetailMissionId, editingReflectionRecord, allMissions, weeklyChallenge) {
    val record = editingReflectionRecord
    if (record != null) {
      val resolved = resolveMissionById(record.missionId)
        ?: BalanceMission(
          id = record.missionId,
          dimensionIndex = record.dimensionIndex,
          dimensionTitle = DimensionsProvider.dimensions.getOrNull(record.dimensionIndex)?.title ?: "Equilibrio",
          title = "Acción de equilibrio",
          description = "Reflexión guardada de tu jornada.",
          benefit = "Registrar cómo te sientes ayuda a personalizar tu camino.",
          durationLabel = "10 min"
        )
      resolved.copy(
        isCompleted = true,
        helpfulRating = record.helpfulness,
        reflectionNote = record.reflectionNote
      )
    } else {
      activeDetailMissionId?.let { resolveMissionById(it) }
    }
  }

  LaunchedEffect(activeDetailMissionId, editingReflectionRecord, currentDetailMission) {
    if (activeDetailMissionId != null && editingReflectionRecord == null && currentDetailMission == null) {
      activeDetailMissionId = null
    }
  }

  val handleFreezeStreak: () -> Unit = {
    if (!isFreezingStreak) {
      isFreezingStreak = true
      scope.launch {
        try {
          val result = withContext(Dispatchers.IO) {
            runCatching { balanceRepository.freezeStreakToday() }
              .getOrElse { StreakFreezeResult(false, "No se pudo proteger la racha ahora.") }
          }
          freezeFeedbackMessage = result.message
          transientToastMessage = result.message
        } finally {
          isFreezingStreak = false
        }
      }
    }
  }

  val eqColors = MaterialTheme.equilibrioColors
  val fabPillInteraction = rememberBounceInteractionSource()
  val fabGoalPillInteraction = rememberBounceInteractionSource()

  val gamificationStats = remember(
    syncedProfile.exp,
    syncedProfile.expToday,
    syncedProfile.completedMissions,
    syncedProfile.activeStreakDays,
    todayCompletedIds,
    savedMissionIds
  ) {
    GamificationStats(
      totalExp = syncedProfile.exp,
      expToday = syncedProfile.expToday,
      completedMissionsCount = syncedProfile.completedMissions,
      activeStreakDays = syncedProfile.activeStreakDays,
      completedMissionIds = todayCompletedIds,
      savedMissionIds = savedMissionIds
    )
  }
  val customMissionsCount = remember(allMissions) { allMissions.count { it.isCustom } }

  // Lienzo raíz con SharedTransitionLayout (avatar -> tarjeta de perfil) y soporte de blur real nativo en Android 12+
  SharedTransitionLayout {
    val sharedTransitionScope = this
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(eqColors.canvasBackground)
    ) {
    // 1. Contenido principal desplazable (registrado como hazeSource para blur real bajo nav pill)
    Box(
      modifier = Modifier
        .fillMaxSize()
        .then(if (supportsNativeBlur) Modifier.hazeSource(state = hazeState) else Modifier)
    ) {
      AnimatedContent(
        targetState = currentTab,
        contentKey = { tab -> tab },
        transitionSpec = {
          val forward = targetState >= initialState
          val slideSpec = equilibrioTween<IntOffset>(
            durationMillis = 280,
            animatorScale = animScale,
            easing = FastOutSlowInEasing
          )
          val enterFadeSpec = equilibrioTween<Float>(
            durationMillis = 190,
            animatorScale = animScale,
            easing = FastOutSlowInEasing
          )
          val exitFadeSpec = equilibrioTween<Float>(
            durationMillis = 160,
            animatorScale = animScale,
            easing = FastOutSlowInEasing
          )
          val enter = slideInHorizontally(animationSpec = slideSpec) { fullWidth ->
            val travel = (fullWidth * 0.35f).toInt().coerceAtLeast(1)
            if (forward) -travel else travel
          } + fadeIn(animationSpec = enterFadeSpec)
          val exit = slideOutHorizontally(animationSpec = slideSpec) { fullWidth ->
            val travel = (fullWidth * 0.35f).toInt().coerceAtLeast(1)
            if (forward) -travel else travel
          } + fadeOut(animationSpec = exitFadeSpec)
          (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        modifier = Modifier.fillMaxSize(),
        label = "home_tab_transition"
      ) { tab ->
        when (tab) {
          HomeTab.HOY.index -> {
            HoySection(
              userProfile = syncedProfile,
              report = report,
              realScores = realScores,
              realScoresFloat = realScoresFloat,
              todayCompletedIds = todayCompletedIds,
              allMissions = allMissions,
              selectedDimensionForDetail = selectedDimensionForDetail,
              onSelectDimension = { selectedDimensionForDetail = it },
              onToggleCompleteMission = { mission ->
                attemptCompleteMission(mission)
              },
              onViewMissionDetails = { mission ->
                editingReflectionRecord = null
                activeDetailMissionId = mission.id
              },
              liveHarmonyPercentage = liveHarmonyPercentage,
              onOpenFullReport = onOpenReport,
              onEditGoal = {
                editedGoal = syncedProfile.monthlyGoal
                goalChangeReason = ""
                showEditGoalDialog = true
              },
              onOpenSettings = {
                isFabExpanded = false
                showSettingsScreen = true
              },
              dailyGoalCount = appPrefs.dailyGoalCount,
              dailyPlanEntries = dailyPlanEntries,
              onSwapDailyMission = { slotIndex ->
                if (slotIndex >= 0 && slotIndex !in inFlightSwapSlots) {
                  inFlightSwapSlots = inFlightSwapSlots + slotIndex
                  scope.launch {
                    try {
                      withContext(Dispatchers.IO) {
                        runCatching { balanceRepository.swapDailyMission(slotIndex, report.scores) }
                      }
                    } finally {
                      inFlightSwapSlots = inFlightSwapSlots - slotIndex
                    }
                  }
                }
              },
              onQuickRateMission = { mission, rating ->
                scope.launch {
                  withContext(Dispatchers.IO) {
                    runCatching {
                      balanceRepository.saveReflectionFeedback(
                        missionId = mission.id,
                        dimensionIndex = mission.dimensionIndex.coerceIn(0, 5),
                        rating = rating,
                        reflectionNote = mission.reflectionNote,
                        expAwarded = mission.expReward.coerceAtLeast(0),
                        countsTowardDailyCap = mission.countsTowardDailyCap
                      )
                    }
                  }
                }
              },
              acceptedWeeklyChallenge = acceptedWeeklyChallenge,
              isProfilePanelOpen = showSettingsScreen,
              sharedTransitionScope = sharedTransitionScope
            )
          }

          HomeTab.EXPLORAR.index -> {
            MissionsSection(
              report = report,
              missions = allMissions,
              gamificationStats = gamificationStats,
              onViewMissionDetails = { mission ->
                editingReflectionRecord = null
                activeDetailMissionId = mission.id
              },
              onOpenReport = onOpenReport,
              onOpenCreateMission = { showCreateMissionDialog = true },
              weeklyChallenge = weeklyChallenge,
              isWeeklyChallengeAccepted = isWeeklyChallengeAccepted,
              onAcceptWeeklyChallenge = { challenge ->
                scope.launch {
                  withContext(Dispatchers.IO) {
                    runCatching { balanceRepository.acceptWeeklyChallenge(challenge) }
                  }
                  transientToastMessage = "Reto de la semana añadido a Hoy y Plan"
                }
              }
            )
          }

          HomeTab.LOGROS.index -> {
            LogrosSection(
              userProfile = syncedProfile,
              realScores = realScores,
              liveHarmonyPercentage = liveHarmonyPercentage,
              completionsCount = syncedProfile.completedMissions,
              customMissionsCount = customMissionsCount
            )
          }

          else -> {
            PlanSection(
              userProfile = syncedProfile,
              report = report,
              realScores = realScores,
              completionsLast14Days = completionsLast14Days,
              allMissions = allMissions,
              onViewMissionDetails = { mission ->
                editingReflectionRecord = null
                activeDetailMissionId = mission.id
              },
              onOpenCreateMission = {
                showCreateMissionDialog = true
              },
              onEditGoal = {
                editedGoal = syncedProfile.monthlyGoal
                goalChangeReason = ""
                showEditGoalDialog = true
              },
              allCompletions = allCompletions,
              acceptedWeeklyChallenge = acceptedWeeklyChallenge,
              notificationPrefs = notificationPrefs,
              firstDayOfWeek = appPrefs.firstDayOfWeek,
              isFrozenToday = isFrozenToday,
              isFreezingStreak = isFreezingStreak,
              freezeMessage = freezeFeedbackMessage,
              onUpdateNotificationPrefs = { updatedPrefs ->
                scope.launch {
                  withContext(Dispatchers.IO) {
                    runCatching {
                      balanceRepository.updateNotificationPreferences(updatedPrefs)
                      NotificationScheduler.syncSchedules(context, updatedPrefs)
                    }
                  }
                }
              },
              onFreezeStreak = handleFreezeStreak,
              onEditReflection = { record ->
                activeDetailMissionId = null
                editingReflectionRecord = record
              },
              onResolveMissionById = { missionId ->
                resolveMissionById(missionId)
              }
            )
          }
        }
      }
    }

    // 2. Barra flotante tipo píldora (4 destinos) con Blur real nativo en Android 12+ y fallback en Android 11 o inferior
    EquilibrioFloatingNavBar(
      currentTab = currentTab,
      animatorScale = animScale,
      supportsNativeBlur = supportsNativeBlur,
      hazeState = hazeState,
      onSelectTab = { targetTab ->
        isFabExpanded = false
        setTab(targetTab)
      },
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp)
    )

    // 4. FLOATING ACTION BUTTON (+) CON PÍLDORAS DESPLEGABLES
    Column(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .navigationBarsPadding()
        .padding(bottom = 92.dp, end = 20.dp),
      horizontalAlignment = Alignment.End
    ) {
      AnimatedVisibility(
        visible = isFabExpanded,
        enter = fadeIn(equilibrioTween(180, animScale)) +
          scaleIn(equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)) +
          slideInVertically(equilibrioTween(200, animScale)) { it / 2 },
        exit = fadeOut(equilibrioTween(140, animScale)) + scaleOut(equilibrioTween(140, animScale)) + slideOutVertically { it / 2 }
      ) {
        Surface(
          onClick = {
            isFabExpanded = false
            editedGoal = syncedProfile.monthlyGoal
            goalChangeReason = ""
            showEditGoalDialog = true
          },
          interactionSource = fabGoalPillInteraction,
          shape = RoundedCornerShape(26.dp),
          color = eqColors.surfaceCard,
          border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
          modifier = Modifier
            .padding(bottom = 10.dp)
            .bouncyScale(fabGoalPillInteraction, scaleDown = 0.92f)
            .testTag("fab_new_monthly_goal_pill")
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.Flag,
              contentDescription = null,
              tint = eqColors.accentPrimary,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Nueva meta del mes",
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
              ),
              color = eqColors.textPrimary
            )
          }
        }
      }

      AnimatedVisibility(
        visible = isFabExpanded,
        enter = fadeIn(equilibrioTween(180, animScale)) +
          scaleIn(equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f)) +
          slideInVertically(equilibrioTween(200, animScale)) { it / 2 },
        exit = fadeOut(equilibrioTween(140, animScale)) + scaleOut(equilibrioTween(140, animScale)) + slideOutVertically { it / 2 }
      ) {
        Surface(
          onClick = {
            isFabExpanded = false
            showCreateMissionDialog = true
          },
          interactionSource = fabPillInteraction,
          shape = RoundedCornerShape(26.dp),
          color = eqColors.ctaPill,
          modifier = Modifier
            .padding(bottom = 12.dp)
            .bouncyScale(fabPillInteraction, scaleDown = 0.92f)
            .testTag("fab_mission_pill")
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
          ) {
            Icon(
              imageVector = Icons.Outlined.Checklist,
              contentDescription = null,
              tint = eqColors.onCtaPill,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Misión",
              style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
              ),
              color = eqColors.onCtaPill
            )
          }
        }
      }

      val fabInteractionSource = remember { MutableInteractionSource() }
      val isFabPressed by fabInteractionSource.collectIsPressedAsState()
      val fabScale by animateFloatAsState(
        targetValue = if (isFabPressed && animScale > 0f) 0.90f else 1f,
        animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
        label = "fab_bounce"
      )

      val rotationDegree by animateFloatAsState(
        targetValue = if (isFabExpanded) 45f else 0f,
        animationSpec = equilibrioSpring(animScale, dampingRatio = 0.75f, stiffness = 400f),
        label = "fab_rotation"
      )

      FloatingActionButton(
        onClick = {
          isFabExpanded = !isFabExpanded
        },
        interactionSource = fabInteractionSource,
        containerColor = eqColors.heroSurface,
        contentColor = eqColors.onHeroSurface,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
        shape = CircleShape,
        modifier = Modifier
          .size(50.dp)
          .graphicsLayer {
            scaleX = fabScale
            scaleY = fabScale
          }
          .border(0.8.dp, eqColors.hairlineBorder, CircleShape)
          .testTag("fab_add_mission")
      ) {
        Icon(
          imageVector = Icons.Default.Add,
          contentDescription = if (isFabExpanded) "Cerrar" else "Añadir misión",
          modifier = Modifier
            .size(22.dp)
            .rotate(rotationDegree)
        )
      }
    }

    // 5. Panel de Perfil y Ajustes con transición compartida avatar <-> tarjeta
    AnimatedVisibility(
      visible = showSettingsScreen,
      enter = fadeIn(equilibrioTween(300, animScale)),
      exit = fadeOut(equilibrioTween(320, animScale))
    ) {
      SettingsScreen(
        userProfile = syncedProfile,
        appPreferences = appPrefs,
        notificationPreferences = notificationPrefs,
        isFrozenToday = isFrozenToday,
        freezeMessage = freezeFeedbackMessage,
        onBack = { showSettingsScreen = false },
        onUpdateAppPreferences = { updatedPrefs ->
          val dailyCountChanged = updatedPrefs.dailyGoalCount != appPrefs.dailyGoalCount
          scope.launch {
            withContext(Dispatchers.IO) {
              runCatching {
                balanceRepository.updateAppPreferences(updatedPrefs)
                if (dailyCountChanged) {
                  balanceRepository.ensureDailyPlanForToday(report.scores)
                }
              }
            }
          }
        },
        onUpdateNotificationPreferences = { updatedPrefs ->
          scope.launch {
            withContext(Dispatchers.IO) {
              runCatching {
                balanceRepository.updateNotificationPreferences(updatedPrefs)
                NotificationScheduler.syncSchedules(context, updatedPrefs)
              }
            }
          }
        },
        onFreezeStreak = handleFreezeStreak,
        onUpdateProfileIdentity = { name, zodiacSign, zodiacSymbol ->
          onUpdateProfileIdentity(name, zodiacSign, zodiacSymbol)
        },
        onUpdateProfilePhoto = { newPhotoUri ->
          onUpdateProfilePhoto(newPhotoUri)
        },
        onOpenEditMonthlyGoal = {
          editedGoal = syncedProfile.monthlyGoal
          goalChangeReason = ""
          showEditGoalDialog = true
        },
        onShowFeedback = { message ->
          transientToastMessage = message
        },
        onSyncNow = onSyncNow,
        onSignOut = onSignOut,
        onUpdateGoalWithReason = onUpdateGoalWithReason,
        sharedTransitionScope = sharedTransitionScope,
        settingsAnimatedVisibilityScope = this@AnimatedVisibility
      )
    }

    // Banner sereno de confirmación
    AnimatedVisibility(
      visible = transientToastMessage != null,
      enter = fadeIn(equilibrioTween(200, animScale)) + slideInVertically(equilibrioTween(200, animScale)) { -it },
      exit = fadeOut(equilibrioTween(160, animScale)) + slideOutVertically(equilibrioTween(160, animScale)) { -it },
      modifier = Modifier
        .align(Alignment.TopCenter)
        .statusBarsPadding()
        .padding(top = 12.dp, start = 20.dp, end = 20.dp)
    ) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = eqColors.heroSurface,
        border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
        modifier = Modifier.testTag("equilibrio_toast_banner")
      ) {
        Text(
          text = transientToastMessage.orEmpty(),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = eqColors.onHeroSurface,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
      }
    }

    levelUpCelebration?.let { reward ->
      LevelUpCelebrationOverlay(
        reward = reward,
        onDismiss = { levelUpCelebration = null }
      )
    }
    }
  }

  if (showCreateMissionDialog) {
    CreateMissionDialog(
      onDismiss = { showCreateMissionDialog = false },
      onMissionCreated = { newMission ->
        scope.launch {
          withContext(Dispatchers.IO) {
            runCatching {
              balanceRepository.insertCustomMission(
                MissionEntity(
                  id = newMission.id,
                  dimensionIndex = newMission.dimensionIndex.coerceIn(0, 5),
                  title = newMission.title,
                  description = newMission.description,
                  benefit = newMission.benefit,
                  durationLabel = newMission.durationLabel,
                  durationMinutes = newMission.durationMinutes,
                  frequency = newMission.frequency,
                  isHabit = newMission.isHabit,
                  expReward = newMission.expReward.coerceAtLeast(0),
                  difficulty = newMission.difficulty,
                  habitDays = HabitScheduleEvaluator.serializeHabitDays(newMission.habitDays),
                  habitEndRule = newMission.habitEndRule,
                  createdAtMillis = newMission.createdAtMillis,
                  habitRepeatWeeks = newMission.habitRepeatWeeks.coerceIn(1, 8)
                )
              )
              balanceRepository.ensureDailyPlanForToday(report.scores)
            }
          }
        }
        showCreateMissionDialog = false
        setTab(if (newMission.isHabit) HomeTab.SEMANA.index else HomeTab.EXPLORAR.index)
      }
    )
  }

  selectedDimensionForDetail?.let { dimIdx ->
    DimensionDetailDialog(
      dimensionIndex = dimIdx,
      report = report,
      realScore = realScores[dimIdx] ?: 0,
      actionsLast14d = actionsByDimension14d[dimIdx] ?: 0,
      isChosenFocus = dimIdx in syncedProfile.chosenFocusDimensions,
      onToggleFocus = {
        scope.launch {
          withContext(Dispatchers.IO) {
            runCatching { balanceRepository.toggleFocusDimension(dimIdx) }
          }
        }
      },
      onDismiss = { selectedDimensionForDetail = null }
    )
  }

  if (currentDetailMission != null) {
    val activeRecord = editingReflectionRecord
    val modalDateLabel = remember(activeRecord) {
      if (activeRecord != null) {
        formatReadableReflectionDate(activeRecord.date, balanceRepository.dayKey)
      } else {
        "Hoy"
      }
    }
    MissionDetailModal(
      mission = currentDetailMission,
      stats = GamificationStats(
        totalExp = syncedProfile.exp,
        expToday = syncedProfile.expToday,
        completedMissionsCount = syncedProfile.completedMissions,
        activeStreakDays = syncedProfile.activeStreakDays,
        completedMissionIds = todayCompletedIds,
        savedMissionIds = savedMissionIds
      ),
      initialDateLabel = modalDateLabel,
      onDismiss = {
        activeDetailMissionId = null
        editingReflectionRecord = null
      },
      onMarkCompleted = {
        attemptCompleteMission(currentDetailMission)
      },
      onUnmarkCompleted = {
        val missionId = currentDetailMission.id
        val targetDate = activeRecord?.date ?: balanceRepository.dayKey.today()
        activeDetailMissionId = null
        editingReflectionRecord = null
        scope.launch {
          withContext(Dispatchers.IO) {
            runCatching { balanceRepository.deleteCompletion(missionId, date = targetDate) }
          }
        }
      },
      onSaveReflection = { rating, note ->
        val missionId = currentDetailMission.id
        val dimIndex = currentDetailMission.dimensionIndex.coerceIn(0, 5)
        val exp = currentDetailMission.expReward.coerceAtLeast(0)
        val countsCap = currentDetailMission.countsTowardDailyCap
        val targetDate = activeRecord?.date ?: balanceRepository.dayKey.today()
        activeDetailMissionId = null
        editingReflectionRecord = null
        scope.launch {
          withContext(Dispatchers.IO) {
            runCatching {
              balanceRepository.saveReflectionFeedback(
                missionId = missionId,
                dimensionIndex = dimIndex,
                rating = rating,
                reflectionNote = note,
                date = targetDate,
                expAwarded = exp,
                countsTowardDailyCap = countsCap
              )
            }
          }
        }
      },
      onSaveForLater = {
        val missionId = currentDetailMission.id
        activeDetailMissionId = null
        editingReflectionRecord = null
        scope.launch {
          withContext(Dispatchers.IO) {
            runCatching { balanceRepository.toggleSaveMissionForLater(missionId) }
          }
        }
      }
    )
  }

  pendingHabitToConfirm?.let { habit ->
    val confirmHabitInteraction = rememberBounceInteractionSource()
    val cancelHabitInteraction = rememberBounceInteractionSource()
    AlertDialog(
      onDismissRequest = { pendingHabitToConfirm = null },
      containerColor = eqColors.surfaceCard,
      shape = RoundedCornerShape(26.dp),
      icon = {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(eqColors.surfaceVariant),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Outlined.Verified,
            contentDescription = null,
            tint = eqColors.accentPrimary,
            modifier = Modifier.size(24.dp)
          )
        }
      },
      title = {
        Text(
          text = "¿Completaste este hábito?",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          color = eqColors.textPrimary
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Vas a marcar «${habit.title}» como completado hoy.",
            style = MaterialTheme.typography.bodyMedium,
            color = eqColors.textPrimary
          )
          Text(
            text = "Puedes desactivar esta confirmación en Ajustes > Hábitos.",
            style = MaterialTheme.typography.bodySmall,
            color = eqColors.textSecondary
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            pendingHabitToConfirm = null
            executeMissionCompletion(habit)
          },
          interactionSource = confirmHabitInteraction,
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(
            containerColor = eqColors.ctaPill,
            contentColor = eqColors.onCtaPill
          ),
          modifier = Modifier
            .bouncyScale(confirmHabitInteraction, scaleDown = 0.92f)
            .testTag("btn_confirm_habit_yes")
        ) {
          Text("Confirmar", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { pendingHabitToConfirm = null },
          interactionSource = cancelHabitInteraction,
          modifier = Modifier
            .bouncyScale(cancelHabitInteraction)
            .testTag("btn_confirm_habit_no")
        ) {
          Text("Cancelar", color = eqColors.textSecondary)
        }
      },
      modifier = Modifier.testTag("dialog_confirm_habit")
    )
  }

  if (showEditGoalDialog) {
    val saveGoalInteraction = rememberBounceInteractionSource()
    val cancelGoalInteraction = rememberBounceInteractionSource()
    var isSavingGoal by remember(showEditGoalDialog) { mutableStateOf(false) }
    val quickReasons = listOf(
      "Cambió mi prioridad",
      "Hacerla más realista",
      "Ya logré la anterior"
    )
    Dialog(
      onDismissRequest = { showEditGoalDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(eqColors.scrim)
          .padding(16.dp),
        contentAlignment = Alignment.Center
      ) {
        Surface(
          shape = RoundedCornerShape(26.dp),
          color = eqColors.surfaceCard,
          border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .heightIn(max = 640.dp)
            .testTag("edit_goal_dialog")
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 22.dp, vertical = 20.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
              ) {
                Box(
                  modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(eqColors.surfaceVariant),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Flag,
                    contentDescription = null,
                    tint = eqColors.accentPrimary,
                    modifier = Modifier.size(20.dp)
                  )
                }
                Text(
                  text = "Nueva meta del mes",
                  style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                  color = eqColors.textPrimary
                )
              }

              IconButton(
                onClick = { showEditGoalDialog = false },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .size(40.dp)
                  .clip(CircleShape)
                  .background(eqColors.surfaceVariant)
              ) {
                Icon(
                  imageVector = Icons.Default.Close,
                  contentDescription = "Cerrar",
                  tint = eqColors.textPrimary,
                  modifier = Modifier.size(18.dp)
                )
              }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
              modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = "Ajusta tu propósito mensual y cuéntanos por qué decidiste cambiarlo.",
                style = MaterialTheme.typography.bodyMedium,
                color = eqColors.textSecondary
              )
              OutlinedTextField(
                value = editedGoal,
                onValueChange = { editedGoal = it },
                label = { Text("Meta del mes") },
                placeholder = { Text("¿Cuál es tu nuevo propósito?") },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = eqColors.accentPrimary,
                  unfocusedBorderColor = eqColors.border,
                  focusedContainerColor = eqColors.surfaceCard,
                  unfocusedContainerColor = eqColors.surfaceCard,
                  focusedTextColor = eqColors.textPrimary,
                  unfocusedTextColor = eqColors.textPrimary,
                  focusedLabelColor = eqColors.accentPrimary,
                  unfocusedLabelColor = eqColors.textSecondary,
                  focusedPlaceholderColor = eqColors.textTertiary,
                  unfocusedPlaceholderColor = eqColors.textTertiary,
                  cursorColor = eqColors.accentPrimary
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_monthly_goal")
              )
              OutlinedTextField(
                value = goalChangeReason,
                onValueChange = { goalChangeReason = it },
                label = { Text("¿Por qué decidiste cambiarla?") },
                placeholder = { Text("Ej. Quiero priorizar mi descanso o ajustar el ritmo") },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = eqColors.accentPrimary,
                  unfocusedBorderColor = eqColors.border,
                  focusedContainerColor = eqColors.surfaceCard,
                  unfocusedContainerColor = eqColors.surfaceCard,
                  focusedTextColor = eqColors.textPrimary,
                  unfocusedTextColor = eqColors.textPrimary,
                  focusedLabelColor = eqColors.accentPrimary,
                  unfocusedLabelColor = eqColors.textSecondary,
                  focusedPlaceholderColor = eqColors.textTertiary,
                  unfocusedPlaceholderColor = eqColors.textTertiary,
                  cursorColor = eqColors.accentPrimary
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_monthly_goal_reason")
              )
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                quickReasons.forEach { reasonChip ->
                  val isChosen = goalChangeReason.equals(reasonChip, ignoreCase = true)
                  val chipInteraction = rememberBounceInteractionSource()
                  Surface(
                    onClick = {
                      goalChangeReason = reasonChip
                    },
                    interactionSource = chipInteraction,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isChosen) eqColors.ctaPill else eqColors.surfaceVariant,
                    border = BorderStroke(0.8.dp, if (isChosen) eqColors.ctaPill else eqColors.hairlineBorder),
                    modifier = Modifier.bouncyScale(chipInteraction, scaleDown = 0.92f)
                  ) {
                    Text(
                      text = reasonChip,
                      style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                      ),
                      color = if (isChosen) eqColors.onCtaPill else eqColors.textPrimary,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
              verticalAlignment = Alignment.CenterVertically
            ) {
              TextButton(
                onClick = { showEditGoalDialog = false },
                interactionSource = cancelGoalInteraction,
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .bouncyScale(cancelGoalInteraction)
              ) {
                Text("Cancelar", color = eqColors.textSecondary)
              }
              Button(
                onClick = {
                  if (!isSavingGoal && editedGoal.isNotBlank()) {
                    isSavingGoal = true
                    onUpdateGoalWithReason(editedGoal.trim(), goalChangeReason.trim())
                    transientToastMessage = "Meta del mes actualizada"
                    showEditGoalDialog = false
                  }
                },
                enabled = !isSavingGoal && editedGoal.isNotBlank(),
                interactionSource = saveGoalInteraction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                  containerColor = eqColors.ctaPill,
                  contentColor = eqColors.onCtaPill
                ),
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .bouncyScale(saveGoalInteraction, scaleDown = 0.92f)
                  .testTag("btn_save_monthly_goal")
              ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun UserAvatarButton(
  photoUri: String?,
  name: String,
  onClick: () -> Unit,
  sizeDp: Int = 38,
  testTag: String = "btn_open_settings",
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val context = LocalContext.current
  val interaction = rememberBounceInteractionSource()
  val initial = name.trim().firstOrNull()?.uppercase() ?: "E"
  val resolvedPhotoUri = remember(photoUri) {
    ProfilePhotoStorage.resolveHighResPhotoUrl(photoUri)
  }
  var imageLoadFailed by remember(resolvedPhotoUri) { mutableStateOf(false) }

  Surface(
    onClick = onClick,
    interactionSource = interaction,
    shape = CircleShape,
    color = eqColors.surfaceCard,
    border = BorderStroke(0.8.dp, eqColors.hairlineBorder),
    modifier = modifier
      .size(sizeDp.dp)
      .bouncyScale(interaction, scaleDown = 0.92f)
      .testTag(testTag)
  ) {
    Box(contentAlignment = Alignment.Center) {
      if (!resolvedPhotoUri.isNullOrBlank() && !imageLoadFailed) {
        AsyncImage(
          model = remember(context, resolvedPhotoUri) {
            coil.request.ImageRequest.Builder(context)
              .data(resolvedPhotoUri)
              .crossfade(false)
              .build()
          },
          contentDescription = "Ajustes y perfil",
          contentScale = ContentScale.Crop,
          alignment = BiasAlignment(0f, -0.35f),
          onError = { imageLoadFailed = true },
          modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
        )
      } else {
        Text(
          text = initial,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
          color = eqColors.textPrimary
        )
      }
    }
  }
}

private data class NavDestinationSpec(
  val tab: HomeTab,
  val icon: ImageVector,
  val label: String
)

private val NAV_DESTINATIONS = listOf(
  NavDestinationSpec(HomeTab.HOY, Icons.Outlined.Home, "Hoy"),
  NavDestinationSpec(HomeTab.EXPLORAR, Icons.Outlined.Explore, "Explorar"),
  NavDestinationSpec(HomeTab.LOGROS, Icons.Outlined.EmojiEvents, "Logros"),
  NavDestinationSpec(HomeTab.SEMANA, Icons.Outlined.CalendarMonth, "Semana")
)

@Composable
private fun EquilibrioFloatingNavBar(
  currentTab: Int,
  animatorScale: Float,
  supportsNativeBlur: Boolean,
  hazeState: HazeState,
  onSelectTab: (Int) -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val navShape = RoundedCornerShape(32.dp)
  val pillShape = RoundedCornerShape(24.dp)
  val navBlurStyle = remember(eqColors.heroSurface) {
    HazeStyle(
      backgroundColor = eqColors.heroSurface.copy(alpha = 0.72f),
      tint = HazeTint(eqColors.heroSurface.copy(alpha = 0.62f)),
      blurRadius = 24.dp
    )
  }

  // Una sola animación para la píldora activa: se desplaza y hace morph horizontal con spring
  val animatedPillIndexState = animateFloatAsState(
    targetValue = currentTab.coerceIn(0, NAV_DESTINATIONS.lastIndex).toFloat(),
    animationSpec = equilibrioSpring(
      animatorScale = animatorScale,
      dampingRatio = 0.72f,
      stiffness = 360f
    ),
    label = "nav_active_pill"
  )

  Box(
    modifier = modifier,
    contentAlignment = Alignment.Center
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(navShape)
        .then(
          if (supportsNativeBlur) {
            Modifier.hazeEffect(state = hazeState, style = navBlurStyle)
          } else {
            Modifier.background(eqColors.heroSurface.copy(alpha = 0.95f))
          }
        )
        .border(0.8.dp, eqColors.hairlineBorder, navShape)
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 6.dp, vertical = 6.dp)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(1f / NAV_DESTINATIONS.size)
            .height(50.dp)
            .graphicsLayer {
              val idx = animatedPillIndexState.value
              val travelDelta = abs(idx - currentTab).coerceIn(0f, 1f)
              translationX = idx * size.width
              scaleX = 1f + travelDelta * 0.08f
              scaleY = 1f - travelDelta * 0.04f
            }
            .clip(pillShape)
            .background(eqColors.surfaceElevated.copy(alpha = 0.92f))
            .border(0.6.dp, eqColors.hairlineBorder.copy(alpha = 0.7f), pillShape)
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically
        ) {
          NAV_DESTINATIONS.forEach { dest ->
            NavBottomItem(
              icon = dest.icon,
              label = dest.label,
              isSelected = currentTab == dest.tab.index,
              animatorScale = animatorScale,
              modifier = Modifier.weight(1f),
              onClick = { onSelectTab(dest.tab.index) }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NavBottomItem(
  icon: ImageVector,
  label: String,
  isSelected: Boolean,
  animatorScale: Float,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interactionSource = remember { MutableInteractionSource() }
  val contentColor = if (isSelected) eqColors.onHeroSurface else eqColors.textSecondary
  val iconRestOffsetPx = with(LocalDensity.current) { 6.dp.toPx() }

  // Una sola animación para el icono: overshoot suave (dampingRatio 0.6, stiffness 350)
  val iconScaleState = animateFloatAsState(
    targetValue = if (isSelected) 1.08f else 0.96f,
    animationSpec = equilibrioSpring(
      animatorScale = animatorScale,
      dampingRatio = 0.6f,
      stiffness = 350f
    ),
    label = "nav_icon_scale_$label"
  )

  // Una sola animación para la etiqueta: fade + scale
  val labelProgressState = animateFloatAsState(
    targetValue = if (isSelected) 1f else 0f,
    animationSpec = equilibrioTween(
      durationMillis = 200,
      animatorScale = animatorScale,
      easing = FastOutSlowInEasing
    ),
    label = "nav_label_progress_$label"
  )

  Box(
    modifier = modifier
      .height(50.dp)
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(24.dp))
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      )
      .semantics {
        role = Role.Tab
        selected = isSelected
      }
      .padding(horizontal = 4.dp, vertical = 4.dp)
      .testTag("nav_tab_${label.lowercase()}"),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier
          .size(20.dp)
          .graphicsLayer {
            val scale = iconScaleState.value
            scaleX = scale
            scaleY = scale
            translationY = (1f - labelProgressState.value) * iconRestOffsetPx
          }
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = 11.sp,
          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        ),
        color = contentColor,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
        modifier = Modifier.graphicsLayer {
          val progress = labelProgressState.value.coerceIn(0f, 1f)
          alpha = progress
          val labelScale = 0.78f + 0.22f * progress
          scaleX = labelScale
          scaleY = labelScale
        }
      )
    }
  }
}
