package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.GoogleAuthHelper
import com.example.data.NotificationChannel
import com.example.data.TeacherProfile

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              MaterialTheme.colorScheme.background,
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
            )
          )
        )
        .systemBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 520.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
      ) {
        Column {
          Image(
            painter = painterResource(id = R.drawable.img_teacher_banner_1796654318109),
            contentDescription = "Teacher planner desk illustration",
            modifier = Modifier.fillMaxWidth().height(190.dp),
            contentScale = ContentScale.Crop,
          )
          Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(50),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.School,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "TEACHER WORKSPACE",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }

            Text(
              text = "ClassPlan",
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
              text =
                "Plan monthly lectures, manage student rosters, track attendance & grades, and schedule WhatsApp, SMS, or app notifications in real-time encrypted cloud sync.",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            FeatureHighlightRow(
              icon = Icons.Default.CalendarMonth,
              text = "Monthly planner with custom categories & Calendar export",
            )
            FeatureHighlightRow(
              icon = Icons.Default.Groups,
              text = "Student roster, 1-tap attendance & grading analytics",
            )
            FeatureHighlightRow(
              icon = Icons.Default.NotificationsActive,
              text = "Scheduled app alerts plus WhatsApp & SMS student updates",
            )
            FeatureHighlightRow(
              icon = Icons.Default.Security,
              text = "Encrypted Cloud Firestore sync isolated to your account",
            )

            if (errorMessage != null) {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
              ) {
                Text(
                  text = errorMessage ?: "",
                  color = MaterialTheme.colorScheme.error,
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
              }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
              onClick = {
                errorMessage = null
                isLoading = true
                GoogleAuthHelper.onGoogleSignInClicked(
                  context = context,
                  credentialManager = credentialManager,
                  onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                  },
                  onAuthError = { msg ->
                    isLoading = false
                    errorMessage = msg
                  },
                  scope = scope,
                  onAuthCancelled = { isLoading = false },
                )
              },
              enabled = !isLoading,
              modifier = Modifier.fillMaxWidth().height(54.dp).testTag("google_sign_in_button"),
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
              if (isLoading) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  color = MaterialTheme.colorScheme.onPrimary,
                  strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Signing in...", style = MaterialTheme.typography.labelLarge)
              } else {
                Icon(
                  imageVector = Icons.Default.VerifiedUser,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Sign in with Google", style = MaterialTheme.typography.labelLarge)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FeatureHighlightRow(icon: ImageVector, text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier =
        Modifier.size(32.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
fun TeacherProfileSetupSheet(
  initialProfile: TeacherProfile?,
  defaultName: String,
  defaultEmail: String,
  isSaving: Boolean,
  onSave: (
    displayName: String,
    email: String,
    schoolName: String,
    subject: String,
    mobileNumber: String,
    mobileVerified: Boolean,
    channel: NotificationChannel,
  ) -> Unit,
  onDismiss: (() -> Unit)? = null,
) {
  var displayName by remember(initialProfile) {
    mutableStateOf(initialProfile?.displayName?.ifBlank { defaultName } ?: defaultName)
  }
  var schoolName by remember(initialProfile) {
    mutableStateOf(initialProfile?.schoolName ?: "")
  }
  var subject by remember(initialProfile) {
    mutableStateOf(initialProfile?.subject ?: "")
  }
  var mobileNumber by remember(initialProfile) {
    mutableStateOf(initialProfile?.mobileNumber ?: "")
  }
  var selectedChannel by remember(initialProfile) {
    mutableStateOf(NotificationChannel.safeValueOf(initialProfile?.notificationChannelPref))
  }
  var verificationStepActive by remember { mutableStateOf(false) }
  var generatedPin by remember { mutableStateOf("") }
  var enteredPin by remember { mutableStateOf("") }
  var mobileVerified by remember(initialProfile) {
    mutableStateOf(initialProfile?.mobileVerified ?: false)
  }
  var formError by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      Icon(
        imageVector = Icons.Default.PhoneAndroid,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = if (initialProfile == null) "Complete Teacher Setup" else "Teacher Profile & Mobile",
        style = MaterialTheme.typography.headlineSmall,
      )
    }

    Text(
      text =
        "Add your teaching details and register your mobile number for quick WhatsApp, SMS, and scheduled app alerts.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    OutlinedTextField(
      value = displayName,
      onValueChange = { displayName = it },
      label = { Text("Teacher Full Name *") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
    )

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
      OutlinedTextField(
        value = schoolName,
        onValueChange = { schoolName = it },
        label = { Text("School / Institution") },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("profile_school_input"),
      )
      OutlinedTextField(
        value = subject,
        onValueChange = { subject = it },
        label = { Text("Primary Subject") },
        singleLine = true,
        modifier = Modifier.weight(1f).testTag("profile_subject_input"),
      )
    }

    OutlinedTextField(
      value = mobileNumber,
      onValueChange = {
        mobileNumber = it
        if (mobileVerified && it != initialProfile?.mobileNumber) {
          mobileVerified = false
        }
      },
      label = { Text("Registered Mobile Number (with country code)") },
      placeholder = { Text("+1 555 234 5678") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
      singleLine = true,
      trailingIcon = {
        if (mobileVerified) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = "Mobile confirmed",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      },
      modifier = Modifier.fillMaxWidth().testTag("profile_mobile_input"),
    )

    if (!mobileVerified && mobileNumber.filter { it.isDigit() }.length >= 7) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (!verificationStepActive) {
            Text(
              text = "Confirm your registered mobile number with a quick 6-digit verification code.",
              style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(
              onClick = {
                generatedPin = (100000..999999).random().toString()
                enteredPin = ""
                verificationStepActive = true
              },
              modifier = Modifier.testTag("generate_otp_button"),
            ) {
              Text("Generate Confirmation Code")
            }
          } else {
            Text(
              text = "Demo Confirmation Code: $generatedPin (enter below to verify)",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = enteredPin,
                onValueChange = { enteredPin = it.filter { ch -> ch.isDigit() }.take(6) },
                label = { Text("6-digit Code") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("otp_code_input"),
              )
              Button(
                onClick = {
                  if (enteredPin == generatedPin) {
                    mobileVerified = true
                    verificationStepActive = false
                    formError = null
                  } else {
                    formError = "Confirmation code did not match. Please try again."
                  }
                },
                modifier = Modifier.height(52.dp).testTag("verify_otp_button"),
              ) {
                Text("Verify")
              }
            }
          }
        }
      }
    }

    Text("Default Update Channel", style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      NotificationChannel.entries.forEach { ch ->
        FilterChip(
          selected = selectedChannel == ch,
          onClick = { selectedChannel = ch },
          label = { Text(ch.label) },
        )
      }
    }

    if (formError != null) {
      Text(
        text = formError ?: "",
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
    ) {
      if (onDismiss != null) {
        OutlinedButton(onClick = onDismiss, enabled = !isSaving) {
          Text("Cancel")
        }
      }
      Button(
        onClick = {
          if (displayName.isBlank()) {
            formError = "Please enter your name."
            return@Button
          }
          onSave(
            displayName.trim(),
            defaultEmail,
            schoolName.trim(),
            subject.trim(),
            mobileNumber.trim(),
            mobileVerified,
            selectedChannel,
          )
        },
        enabled = !isSaving,
        modifier = Modifier.height(48.dp).testTag("save_profile_button"),
      ) {
        if (isSaving) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          Spacer(Modifier.width(8.dp))
        }
        Text("Save Profile")
      }
    }
  }
}
