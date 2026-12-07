package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.NotificationChannel
import com.example.data.NotificationLogStatus
import com.example.data.Student
import com.example.data.StudentNotificationLog
import com.example.data.TeacherProfile
import com.example.notifications.NotificationHelper
import com.example.ui.StudentPerformanceSummary
import com.example.ui.theme.StatusPresentGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationsAndProfileScreen(
  profile: TeacherProfile?,
  fallbackName: String,
  fallbackEmail: String,
  studentSummaries: List<StudentPerformanceSummary>,
  notifications: List<StudentNotificationLog>,
  preselectedStudent: Student?,
  isSaving: Boolean,
  onLogAndSchedule: (
    studentId: String,
    studentName: String,
    recipientPhone: String,
    channel: NotificationChannel,
    message: String,
    scheduledAtMillis: Long,
    status: NotificationLogStatus,
    onLogged: (String) -> Unit,
  ) -> Unit,
  onMarkNotificationStatus: (String, NotificationLogStatus) -> Unit,
  onDeleteNotification: (String) -> Unit,
  onEditProfile: () -> Unit,
  onSignOut: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  var selectedStudentId by remember(preselectedStudent) {
    mutableStateOf(preselectedStudent?.id ?: studentSummaries.firstOrNull()?.student?.id.orEmpty())
  }
  val activeSummary = studentSummaries.firstOrNull { it.student.id == selectedStudentId }

  var recipientPhone by remember(activeSummary, profile) {
    mutableStateOf(
      activeSummary?.student?.mobileNumber?.ifBlank { profile?.mobileNumber.orEmpty() }
        ?: profile?.mobileNumber.orEmpty()
    )
  }
  var selectedChannel by remember(profile) {
    mutableStateOf(NotificationChannel.safeValueOf(profile?.notificationChannelPref))
  }
  var messageText by remember(activeSummary) {
    mutableStateOf(
      if (activeSummary != null) {
        buildStudentProgressMessage(activeSummary)
      } else {
        "Hello! Here is a quick ClassPlan progress update for this week."
      }
    )
  }

  val scheduleOptions =
    listOf(
      "Now" to 0L,
      "In 15 min" to 15L * 60_000L,
      "In 1 hour" to 60L * 60_000L,
      "Tomorrow" to 24L * 60L * 60_000L,
    )
  var selectedDelayMillis by remember { mutableLongStateOf(0L) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Card(
        modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                Icons.Default.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
              )
              Column {
                Text(
                  text = profile?.displayName?.ifBlank { fallbackName } ?: fallbackName.ifBlank { "Teacher" },
                  style = MaterialTheme.typography.titleLarge,
                )
                Text(
                  text = listOf(profile?.subject.orEmpty(), profile?.schoolName.orEmpty(), fallbackEmail)
                    .filter { it.isNotBlank() }
                    .joinToString(" • "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            OutlinedButton(onClick = onEditProfile, modifier = Modifier.testTag("edit_profile_button")) {
              Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Edit")
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "Registered Mobile: ${profile?.mobileNumber?.ifBlank { "Not set" } ?: "Not set"}",
                style = MaterialTheme.typography.bodyMedium,
              )
              if (profile?.mobileVerified == true) {
                Icon(
                  Icons.Default.CheckCircle,
                  contentDescription = "Verified",
                  tint = StatusPresentGreen,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            OutlinedButton(
              onClick = {
                NotificationHelper.showImmediateNotification(
                  context = context,
                  notificationId = 9991,
                  title = "ClassPlan Alert Ready",
                  body = "Scheduled lecture & student update reminders are active.",
                )
                onShowMessage("Test notification sent (check status bar if permission granted).")
              },
            ) {
              Text("Test Alert")
            }
          }
        }
      }
    }

    item {
      Card(
        modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
              Icons.Default.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
            )
            Text("Send or Schedule Student Update", style = MaterialTheme.typography.titleLarge)
          }

          if (studentSummaries.isNotEmpty()) {
            Text("Select Student", style = MaterialTheme.typography.labelLarge)
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              studentSummaries.forEach { summary ->
                FilterChip(
                  selected = selectedStudentId == summary.student.id,
                  onClick = {
                    selectedStudentId = summary.student.id
                    recipientPhone =
                      summary.student.mobileNumber.ifBlank { profile?.mobileNumber.orEmpty() }
                    messageText = buildStudentProgressMessage(summary)
                  },
                  label = { Text(summary.student.fullName) },
                )
              }
            }
          }

          Text("Channel", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NotificationChannel.entries.forEach { ch ->
              FilterChip(
                selected = selectedChannel == ch,
                onClick = { selectedChannel = ch },
                label = { Text(ch.label) },
              )
            }
          }

          OutlinedTextField(
            value = recipientPhone,
            onValueChange = { recipientPhone = it },
            label = { Text("Recipient Mobile Number") },
            placeholder = { Text("+1 555 234 5678") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("notify_phone_input"),
          )

          OutlinedTextField(
            value = messageText,
            onValueChange = { messageText = it },
            label = { Text("Update Message *") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth().testTag("notify_message_input"),
          )

          Text("Schedule Timing", style = MaterialTheme.typography.labelLarge)
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            scheduleOptions.forEach { (label, delayMs) ->
              FilterChip(
                selected = selectedDelayMillis == delayMs,
                onClick = { selectedDelayMillis = delayMs },
                label = { Text(label) },
              )
            }
          }

          Button(
            onClick = {
              if (messageText.isBlank()) {
                onShowMessage("Please enter an update message.")
                return@Button
              }
              if (selectedChannel != NotificationChannel.APP && recipientPhone.filter { it.isDigit() }.length < 6) {
                onShowMessage("Enter a valid mobile number for ${selectedChannel.label}.")
                return@Button
              }
              val targetName = activeSummary?.student?.fullName ?: "Student Update"
              val targetId = activeSummary?.student?.id.orEmpty()
              val isImmediate = selectedDelayMillis == 0L
              val triggerMillis = System.currentTimeMillis() + selectedDelayMillis

              onLogAndSchedule(
                targetId,
                targetName,
                recipientPhone.trim(),
                selectedChannel,
                messageText.trim(),
                triggerMillis,
                if (isImmediate) NotificationLogStatus.DISPATCHED else NotificationLogStatus.SCHEDULED,
              ) { logId ->
                if (isImmediate) {
                  val launched =
                    NotificationHelper.launchExternalDispatch(
                      context = context,
                      channel = selectedChannel,
                      phoneNumber = recipientPhone.trim(),
                      message = messageText.trim(),
                      studentName = targetName,
                    )
                  if (!launched) {
                    onShowMessage("Could not open ${selectedChannel.label} app on this device.")
                  }
                } else {
                  NotificationHelper.scheduleReminder(
                    context = context,
                    requestCode = logId.hashCode(),
                    triggerAtMillis = triggerMillis,
                    title = "Scheduled ${selectedChannel.label} Update: $targetName",
                    body = messageText.trim(),
                    dispatchChannel = selectedChannel.name,
                    recipientPhone = recipientPhone.trim(),
                    dispatchMessage = messageText.trim(),
                  )
                }
              }
            },
            enabled = !isSaving,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("dispatch_update_button"),
          ) {
            Icon(
              imageVector =
                if (selectedDelayMillis == 0L) Icons.AutoMirrored.Filled.Send else Icons.Default.Schedule,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              if (selectedDelayMillis == 0L) "Send Now via ${selectedChannel.label}"
              else "Schedule ${selectedChannel.label} Reminder",
            )
          }
        }
      }
    }

    item {
      Box(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
        Text("Scheduled & Sent Updates", style = MaterialTheme.typography.titleLarge)
      }
    }

    if (notifications.isEmpty()) {
      item {
        Box(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth()) {
          EmptySectionCard(
            icon = Icons.Default.NotificationsActive,
            title = "No updates sent or scheduled",
            subtitle = "Use the composer above to dispatch WhatsApp, SMS, or in-app student progress reminders.",
          )
        }
      }
    } else {
      items(notifications.sortedByDescending { it.scheduledAtMillis }, key = { it.id }) { log ->
        val ch = NotificationChannel.safeValueOf(log.channel)
        val st = NotificationLogStatus.safeValueOf(log.status)
        Card(
          modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("${log.studentName} • ${ch.label}", style = MaterialTheme.typography.titleSmall)
              Surface(
                color =
                  if (st == NotificationLogStatus.DISPATCHED) StatusPresentGreen.copy(alpha = 0.16f)
                  else MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = st.label,
                  style = MaterialTheme.typography.labelSmall,
                  color =
                    if (st == NotificationLogStatus.DISPATCHED) StatusPresentGreen
                    else MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
            Text(log.message, style = MaterialTheme.typography.bodySmall)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = formatMillis(log.scheduledAtMillis),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                if (st == NotificationLogStatus.SCHEDULED) {
                  FilledTonalButton(
                    onClick = {
                      NotificationHelper.launchExternalDispatch(
                        context = context,
                        channel = ch,
                        phoneNumber = log.recipientPhone,
                        message = log.message,
                        studentName = log.studentName,
                      )
                      onMarkNotificationStatus(log.id, NotificationLogStatus.DISPATCHED)
                    },
                    modifier = Modifier.height(34.dp),
                  ) {
                    Text("Send Now")
                  }
                }
                IconButton(onClick = { onDeleteNotification(log.id) }) {
                  Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete update log",
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      Box(modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth().padding(top = 8.dp, bottom = 24.dp)) {
        OutlinedButton(
          onClick = onSignOut,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text("Sign Out")
        }
      }
    }
  }
}

private fun buildStudentProgressMessage(summary: StudentPerformanceSummary): String {
  val att =
    if (summary.totalAttendanceDays > 0) "${summary.attendancePercent.toInt()}%"
    else "N/A"
  val avg =
    if (summary.gradedCount > 0) "${summary.averageGradePercent.toInt()}%"
    else "N/A"
  return "Hello ${summary.student.parentName.ifBlank { "Parent" }}, progress update for ${summary.student.fullName} (${summary.student.classSection}): Attendance $att, Average Grade $avg. Sent via ClassPlan."
}

private fun formatMillis(millis: Long): String {
  if (millis <= 0L) return ""
  return SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault()).format(Date(millis))
}
