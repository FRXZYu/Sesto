package com.example.ui.screens

import android.util.Patterns
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.EquilibrioRestorationSkeleton
import com.example.ui.components.bouncyScale
import com.example.ui.components.rememberBounceInteractionSource
import com.example.ui.theme.EditorialSerif
import com.example.ui.theme.equilibrioColors
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class EmailAuthMode {
  SIGN_IN,
  SIGN_UP
}

@Composable
fun EmailAuthScreen(
  onBack: () -> Unit,
  onAuthSuccess: () -> Unit,
  isExternalLoading: Boolean = false,
  externalError: String? = null,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val haptic = LocalHapticFeedback.current
  val focusManager = LocalFocusManager.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var mode by remember { mutableStateOf(EmailAuthMode.SIGN_IN) }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var infoMessage by remember { mutableStateOf<String?>(null) }

  val combinedLoading = isLoading || isExternalLoading
  val combinedError = errorMessage ?: externalError

  val submitInteraction = rememberBounceInteractionSource()
  val backInteraction = rememberBounceInteractionSource()

  val submitAuth: () -> Unit = {
    focusManager.clearFocus()
    val trimmedEmail = email.trim()
    when {
      trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() -> {
        errorMessage = "Ingresa un correo electrónico válido."
      }
      password.length < 6 -> {
        errorMessage = "La contraseña debe tener al menos 6 caracteres."
      }
      mode == EmailAuthMode.SIGN_UP && password != confirmPassword -> {
        errorMessage = "Las contraseñas no coinciden."
      }
      !runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }.getOrDefault(false) -> {
        errorMessage = "Firebase no está inicializado en este dispositivo."
      }
      else -> {
        isLoading = true
        errorMessage = null
        infoMessage = null
        scope.launch {
          try {
            val auth = FirebaseAuth.getInstance()
            if (mode == EmailAuthMode.SIGN_IN) {
              auth.signInWithEmailAndPassword(trimmedEmail, password).await()
            } else {
              auth.createUserWithEmailAndPassword(trimmedEmail, password).await()
            }
            isLoading = false
            onAuthSuccess()
          } catch (e: Exception) {
            isLoading = false
            errorMessage = mapFirebaseAuthError(e)
          }
        }
      }
    }
  }

  val sendPasswordReset: () -> Unit = {
    focusManager.clearFocus()
    val trimmedEmail = email.trim()
    if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
      errorMessage = "Escribe primero tu correo electrónico para enviarte el enlace de recuperación."
    } else if (!runCatching { FirebaseApp.getApps(context.applicationContext).isNotEmpty() }.getOrDefault(false)) {
      errorMessage = "Firebase no está inicializado en este dispositivo."
    } else {
      isLoading = true
      errorMessage = null
      infoMessage = null
      scope.launch {
        try {
          FirebaseAuth.getInstance().sendPasswordResetEmail(trimmedEmail).await()
          isLoading = false
          infoMessage = "Te enviamos un correo para restablecer tu contraseña a $trimmedEmail."
        } catch (e: Exception) {
          isLoading = false
          errorMessage = mapFirebaseAuthError(e)
        }
      }
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(eqColors.loginCanvas)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding()
      .testTag("email_auth_screen")
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 500.dp)
      ) {
        // Barra superior con botón de regreso elástico
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(
            onClick = {
              if (!combinedLoading) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onBack()
              }
            },
            interactionSource = backInteraction,
            shape = CircleShape,
            color = eqColors.surfaceCard,
            modifier = Modifier
              .size(48.dp)
              .bouncyScale(backInteraction, scaleDown = 0.88f)
              .testTag("btn_email_auth_back")
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Volver a opciones de acceso",
                tint = eqColors.textPrimary,
                modifier = Modifier.size(22.dp)
              )
            }
          }

          Spacer(modifier = Modifier.width(14.dp))

          Text(
            text = "Equilibrio",
            fontFamily = EditorialSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = eqColors.loginInk
          )
        }

        Spacer(modifier = Modifier.height(26.dp))

        AnimatedContent(
          targetState = mode,
          transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
          label = "email_auth_header_transition"
        ) { activeMode ->
          Column {
            Text(
              text = if (activeMode == EmailAuthMode.SIGN_IN) {
                "Inicia sesión\ncon tu correo"
              } else {
                "Crea tu cuenta\ncon correo"
              },
              fontFamily = EditorialSerif,
              fontWeight = FontWeight.Medium,
              fontSize = 32.sp,
              lineHeight = 38.sp,
              letterSpacing = (-0.5).sp,
              color = eqColors.loginInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = if (activeMode == EmailAuthMode.SIGN_IN) {
                "Recupera automáticamente tu progreso, hábitos y metas guardados en la nube."
              } else {
                "Sincroniza todo tu progreso en Firebase Firestore para no perder nada si cambias de dispositivo."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = eqColors.textSecondary
            )
          }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Selector de modo: Iniciar sesión / Crear cuenta
        Surface(
          shape = CircleShape,
          color = eqColors.surfaceVariant,
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            ModePillButton(
              label = "Iniciar sesión",
              selected = mode == EmailAuthMode.SIGN_IN,
              enabled = !combinedLoading,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                mode = EmailAuthMode.SIGN_IN
                errorMessage = null
                infoMessage = null
              },
              modifier = Modifier
                .weight(1f)
                .testTag("tab_email_sign_in")
            )
            ModePillButton(
              label = "Crear cuenta",
              selected = mode == EmailAuthMode.SIGN_UP,
              enabled = !combinedLoading,
              onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                mode = EmailAuthMode.SIGN_UP
                errorMessage = null
                infoMessage = null
              },
              modifier = Modifier
                .weight(1f)
                .testTag("tab_email_sign_up")
            )
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Tarjeta del formulario
        Surface(
          shape = RoundedCornerShape(26.dp),
          color = eqColors.surfaceCard,
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            OutlinedTextField(
              value = email,
              onValueChange = {
                email = it
                errorMessage = null
              },
              label = { Text("Correo electrónico") },
              placeholder = { Text("tucorreo@ejemplo.com") },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Outlined.AlternateEmail,
                  contentDescription = null,
                  tint = eqColors.accentPrimary
                )
              },
              enabled = !combinedLoading,
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
              ),
              shape = RoundedCornerShape(18.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                focusedContainerColor = eqColors.surfaceElevated,
                unfocusedContainerColor = eqColors.surfaceVariant,
                disabledContainerColor = eqColors.surfaceVariant,
                focusedTextColor = eqColors.textPrimary,
                unfocusedTextColor = eqColors.textPrimary,
                focusedLabelColor = eqColors.accentPrimary,
                unfocusedLabelColor = eqColors.textSecondary,
                cursorColor = eqColors.accentPrimary
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_email_auth_address")
            )

            OutlinedTextField(
              value = password,
              onValueChange = {
                password = it
                errorMessage = null
              },
              label = { Text("Contraseña") },
              placeholder = { Text("Mínimo 6 caracteres") },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Outlined.Lock,
                  contentDescription = null,
                  tint = eqColors.accentPrimary
                )
              },
              trailingIcon = {
                IconButton(
                  onClick = { passwordVisible = !passwordVisible },
                  modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                  Icon(
                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                    tint = eqColors.textSecondary
                  )
                }
              },
              enabled = !combinedLoading,
              singleLine = true,
              visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = if (mode == EmailAuthMode.SIGN_UP) ImeAction.Next else ImeAction.Done
              ),
              keyboardActions = KeyboardActions(
                onDone = {
                  if (mode == EmailAuthMode.SIGN_IN) submitAuth()
                }
              ),
              shape = RoundedCornerShape(18.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                focusedContainerColor = eqColors.surfaceElevated,
                unfocusedContainerColor = eqColors.surfaceVariant,
                disabledContainerColor = eqColors.surfaceVariant,
                focusedTextColor = eqColors.textPrimary,
                unfocusedTextColor = eqColors.textPrimary,
                focusedLabelColor = eqColors.accentPrimary,
                unfocusedLabelColor = eqColors.textSecondary,
                cursorColor = eqColors.accentPrimary
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_email_auth_password")
            )

            AnimatedVisibility(visible = mode == EmailAuthMode.SIGN_UP) {
              OutlinedTextField(
                value = confirmPassword,
                onValueChange = {
                  confirmPassword = it
                  errorMessage = null
                },
                label = { Text("Confirmar contraseña") },
                placeholder = { Text("Repite tu contraseña") },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = eqColors.accentPrimary
                  )
                },
                enabled = !combinedLoading,
                singleLine = true,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                  keyboardType = KeyboardType.Password,
                  imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                  onDone = { submitAuth() }
                ),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = Color.Transparent,
                  unfocusedBorderColor = Color.Transparent,
                  disabledBorderColor = Color.Transparent,
                  focusedContainerColor = eqColors.surfaceElevated,
                  unfocusedContainerColor = eqColors.surfaceVariant,
                  disabledContainerColor = eqColors.surfaceVariant,
                  focusedTextColor = eqColors.textPrimary,
                  unfocusedTextColor = eqColors.textPrimary,
                  focusedLabelColor = eqColors.accentPrimary,
                  unfocusedLabelColor = eqColors.textSecondary,
                  cursorColor = eqColors.accentPrimary
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_email_auth_confirm_password")
              )
            }

            if (mode == EmailAuthMode.SIGN_IN) {
              Box(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                  onClick = sendPasswordReset,
                  enabled = !combinedLoading,
                  modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .minimumInteractiveComponentSize()
                    .testTag("btn_forgot_password")
                ) {
                  Text(
                    text = "¿Olvidaste tu contraseña?",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = eqColors.accentPrimary
                  )
                }
              }
            }

            AnimatedVisibility(visible = combinedError != null) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("email_auth_error_banner")
              ) {
                Text(
                  text = combinedError.orEmpty(),
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                  color = MaterialTheme.colorScheme.onErrorContainer,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
              }
            }

            AnimatedVisibility(visible = infoMessage != null) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = eqColors.successContainer,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("email_auth_info_banner")
              ) {
                Text(
                  text = infoMessage.orEmpty(),
                  style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                  color = eqColors.successStrongText,
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
              }
            }

            AnimatedVisibility(visible = isExternalLoading) {
              EquilibrioRestorationSkeleton()
            }

            Button(
              onClick = {
                if (!combinedLoading) {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  submitAuth()
                }
              },
              enabled = !combinedLoading,
              interactionSource = submitInteraction,
              shape = CircleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = eqColors.loginInk,
                contentColor = eqColors.loginOnInk
              ),
              elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
              contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .minimumInteractiveComponentSize()
                .bouncyScale(submitInteraction, scaleDown = 0.95f)
                .testTag("btn_email_auth_submit")
            ) {
              if (combinedLoading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  color = eqColors.loginOnInk,
                  strokeWidth = 2.5.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                  text = if (isExternalLoading) "Restaurando tu cuenta..." else "Conectando...",
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                  ),
                  color = eqColors.loginOnInk
                )
              } else {
                Text(
                  text = if (mode == EmailAuthMode.SIGN_IN) "Iniciar sesión" else "Crear cuenta",
                  style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold
                  ),
                  color = eqColors.loginOnInk
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                  contentDescription = null,
                  tint = eqColors.loginOnInk.copy(alpha = 0.85f),
                  modifier = Modifier.size(18.dp)
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
        ) {
          Icon(
            imageVector = Icons.Outlined.CloudSync,
            contentDescription = null,
            tint = eqColors.textSecondary,
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Tus datos se sincronizan en la nube con Firebase Firestore igual que con Google.",
            style = MaterialTheme.typography.bodySmall,
            color = eqColors.textSecondary
          )
        }
      }
    }
  }
}

@Composable
private fun ModePillButton(
  label: String,
  selected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val eqColors = MaterialTheme.equilibrioColors
  val interaction = rememberBounceInteractionSource()
  val bg by animateColorAsState(
    targetValue = if (selected) eqColors.surfaceCard else eqColors.surfaceVariant,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "email_mode_pill_$label"
  )

  Surface(
    onClick = onClick,
    enabled = enabled,
    interactionSource = interaction,
    shape = CircleShape,
    color = bg,
    modifier = modifier
      .minimumInteractiveComponentSize()
      .bouncyScale(interaction, scaleDown = 0.96f)
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        ),
        color = if (selected) eqColors.textPrimary else eqColors.textSecondary
      )
    }
  }
}

private fun mapFirebaseAuthError(exception: Exception): String {
  val code = (exception as? FirebaseAuthException)?.errorCode.orEmpty()
  return when (code) {
    "ERROR_INVALID_EMAIL" -> "El formato del correo electrónico no es válido."
    "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
      "Correo o contraseña incorrectos. Verifica tus datos o usa «¿Olvidaste tu contraseña?»."
    "ERROR_USER_NOT_FOUND" ->
      "No encontramos una cuenta con ese correo. Puedes crear una desde la pestaña «Crear cuenta»."
    "ERROR_EMAIL_ALREADY_IN_USE" ->
      "Ya existe una cuenta registrada con este correo. Cambia a «Iniciar sesión»."
    "ERROR_WEAK_PASSWORD" ->
      "La contraseña es muy débil. Usa al menos 6 caracteres."
    "ERROR_USER_DISABLED" ->
      "Esta cuenta ha sido deshabilitada."
    "ERROR_TOO_MANY_REQUESTS" ->
      "Demasiados intentos seguidos. Espera unos minutos e inténtalo de nuevo."
    "ERROR_OPERATION_NOT_ALLOWED" ->
      "El acceso con correo y contraseña aún no está habilitado en Firebase Authentication."
    else -> exception.localizedMessage?.takeIf { it.isNotBlank() }
      ?: "No se pudo completar la autenticación por correo."
  }
}
