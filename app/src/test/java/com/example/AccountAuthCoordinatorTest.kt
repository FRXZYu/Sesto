package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccountAuthCoordinator
import com.example.data.AssessmentRepository
import com.example.data.CloudSyncGateway
import com.example.data.CloudSyncHelper
import com.example.data.CloudUserBackup
import com.example.data.EmailSignUpCollisionDecision
import com.example.data.GooglePrecheckDecision
import com.example.data.ProfilePhotoStorage
import com.example.ui.AppScreenState
import com.example.ui.MainViewModel
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AccountAuthCoordinatorTest {

  private lateinit var app: Application
  private lateinit var repository: AssessmentRepository
  private val testDispatcher = UnconfinedTestDispatcher()

  private class FakeCloudSyncGateway : CloudSyncGateway {
    var syncCount = 0
    override fun currentUserUid(context: Context): String? = null
    override fun currentUserDisplayName(context: Context): String? = null
    override fun currentUserEmail(context: Context): String? = null
    override fun currentUserPhotoUrl(context: Context): String? = null
    override suspend fun fetchFullUserBackup(context: Context, uid: String): Result<CloudUserBackup?> =
      Result.success(null)
    override suspend fun restoreFullBackupToLocal(context: Context, backup: CloudUserBackup) = Unit
    override suspend fun syncFullLocalStateToCloud(context: Context): Result<Unit> {
      syncCount += 1
      return Result.success(Unit)
    }
  }

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
    app = ApplicationProvider.getApplicationContext()
    repository = AssessmentRepository(app)
    runBlocking { CloudSyncHelper.clearLocalUserData(app) }
  }

  @After
  fun tearDown() {
    ProfilePhotoStorage.clearLocalProfilePhotos(app)
    Dispatchers.resetMain()
  }

  @Test
  fun emailNormalizationAndComparison_matchesCaseAndWhitespaceAndRejectsBlanks() {
    assertEquals("usuario@equilibrio.app", AccountAuthCoordinator.normalizeEmail("  Usuario@Equilibrio.APP "))
    assertTrue(AccountAuthCoordinator.areSameAccountEmail("  Test@Gmail.com", "test@gmail.com "))
    assertFalse(AccountAuthCoordinator.areSameAccountEmail("", ""))
    assertFalse(AccountAuthCoordinator.areSameAccountEmail("a@b.com", "c@b.com"))
  }

  @Test
  fun googleSignInPrecheck_requiresPasswordLinkOnlyWhenPasswordExistsWithoutGoogle() {
    assertEquals(
      GooglePrecheckDecision.REQUIRE_PASSWORD_LINK,
      AccountAuthCoordinator.decideGoogleSignInPrecheck(listOf(EmailAuthProvider.PROVIDER_ID))
    )
    assertEquals(
      GooglePrecheckDecision.SIGN_IN_DIRECTLY,
      AccountAuthCoordinator.decideGoogleSignInPrecheck(
        listOf(EmailAuthProvider.PROVIDER_ID, GoogleAuthProvider.PROVIDER_ID)
      )
    )
    assertEquals(
      GooglePrecheckDecision.SIGN_IN_DIRECTLY,
      AccountAuthCoordinator.decideGoogleSignInPrecheck(listOf(GoogleAuthProvider.PROVIDER_ID))
    )
    assertEquals(
      GooglePrecheckDecision.SIGN_IN_DIRECTLY,
      AccountAuthCoordinator.decideGoogleSignInPrecheck(emptyList())
    )
  }

  @Test
  fun emailSignUpCollision_suggestsGoogleLinkWhenAccountUsesGoogleOnly() {
    assertEquals(
      EmailSignUpCollisionDecision.SUGGEST_LINK_WITH_GOOGLE,
      AccountAuthCoordinator.decideEmailSignUpCollision(listOf(GoogleAuthProvider.PROVIDER_ID))
    )
    assertEquals(
      EmailSignUpCollisionDecision.SUGGEST_SIGN_IN_WITH_PASSWORD,
      AccountAuthCoordinator.decideEmailSignUpCollision(listOf(EmailAuthProvider.PROVIDER_ID))
    )
    assertEquals(
      EmailSignUpCollisionDecision.SUGGEST_SIGN_IN_WITH_PASSWORD,
      AccountAuthCoordinator.decideEmailSignUpCollision(
        listOf(GoogleAuthProvider.PROVIDER_ID, EmailAuthProvider.PROVIDER_ID)
      )
    )
    assertEquals(
      EmailSignUpCollisionDecision.PROCEED_CREATE,
      AccountAuthCoordinator.decideEmailSignUpCollision(emptyList())
    )
  }

  @Test
  fun viewModel_persistsBirthDateAndUpdatesProfilePhotoFromHome() {
    val vm = MainViewModel(app, FakeCloudSyncGateway())

    vm.onContinueWithGoogle()
    vm.onLoadingFinished()
    assertTrue(vm.uiState.value is AppScreenState.BirthDateSelection)

    vm.onBirthDateSubmitted(
      day = 5,
      month = 9,
      year = 1995,
      zodiacSign = "Virgo",
      zodiacSymbol = "♍",
      googleName = "Elena"
    )
    vm.onLoadingFinished()
    assertTrue(vm.uiState.value is AppScreenState.NameInput)

    vm.onNameSubmitted("Elena")
    vm.onLoadingFinished()
    assertTrue(vm.uiState.value is AppScreenState.ProfilePhoto)

    val tempPhoto = File(app.cacheDir, "vm_photo_test.jpg")
    val bmp = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888)
    FileOutputStream(tempPhoto).use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 85, out) }
    bmp.recycle()

    try {
      vm.onPhotoConfirmed(Uri.fromFile(tempPhoto).toString())
      vm.onLoadingFinished()
      vm.onZodiacAndGoalFinished("Virgo", "♍", "Priorizar mi descanso")
      vm.onLoadingFinished()
      assertTrue(vm.uiState.value is AppScreenState.Questionnaire)

      for (step in 0 until 6) {
        vm.onScoreChanged(step, 8)
        vm.nextQuestion()
      }
      val transitioning = vm.uiState.value as AppScreenState.TransitioningToReport
      vm.onTransitionComplete(transitioning.scores)
      vm.continueFromReport()
      vm.onLoadingFinished()

      val home = vm.uiState.value as AppScreenState.Home
      assertEquals("05/09/1995", home.userProfile.birthDate)
      assertNotNull(home.userProfile.photoUri)

      // Actualiza la foto directamente desde Home/Ajustes
      val secondPhoto = File(app.cacheDir, "vm_photo_test_2.jpg")
      val bmp2 = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
      FileOutputStream(secondPhoto).use { out -> bmp2.compress(Bitmap.CompressFormat.JPEG, 85, out) }
      bmp2.recycle()
      try {
        vm.onUpdateProfilePhoto(Uri.fromFile(secondPhoto).toString())
        val updatedHome = vm.uiState.value as AppScreenState.Home
        assertNotNull(updatedHome.userProfile.photoUri)
        assertTrue(File(Uri.parse(updatedHome.userProfile.photoUri).path!!).exists())
      } finally {
        secondPhoto.delete()
      }
    } finally {
      tempPhoto.delete()
    }
  }

  @Test
  fun webClientIdValidation_acceptsValidGoogleClientIdsAndRejectsBlanksOrPlaceholders() {
    assertTrue(
      AccountAuthCoordinator.isValidWebClientId(
        "774613179311-gcrt9j6ra6jgg147r4lvagaq47rs1j24.apps.googleusercontent.com"
      )
    )
    assertFalse(AccountAuthCoordinator.isValidWebClientId(""))
    assertFalse(AccountAuthCoordinator.isValidWebClientId("   "))
    assertFalse(AccountAuthCoordinator.isValidWebClientId("remixed-client.apps.googleusercontent.com"))
    assertFalse(AccountAuthCoordinator.isValidWebClientId("invalid-id"))
  }

  @Test
  fun mapCredentialExceptionMessage_returnsSpecificDiagnosticsForEachErrorType() {
    val noCredMsg = AccountAuthCoordinator.mapCredentialExceptionMessage(NoCredentialException())
    assertTrue(noCredMsg.contains("Google", ignoreCase = true))

    val configMsg = AccountAuthCoordinator.mapCredentialExceptionMessage(
      GetCredentialProviderConfigurationException()
    )
    assertTrue(configMsg.contains("SHA-1", ignoreCase = true))

    val unsupportedMsg = AccountAuthCoordinator.mapCredentialExceptionMessage(
      GetCredentialUnsupportedException()
    )
    assertTrue(unsupportedMsg.contains("compatible", ignoreCase = true))

    val interruptedMsg = AccountAuthCoordinator.mapCredentialExceptionMessage(
      GetCredentialInterruptedException()
    )
    assertTrue(interruptedMsg.contains("interrumpió", ignoreCase = true))
  }
}
