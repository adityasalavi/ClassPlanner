package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlanStatus
import com.example.data.PlannerItem
import com.example.data.Student
import com.example.data.TeacherProfile
import com.example.notifications.NotificationHelper
import com.example.ui.DashboardAnalytics
import com.example.ui.StudentPerformanceSummary
import com.example.ui.theme.StatusAbsentRed
import com.example.ui.theme.StatusExcusedBlue
import com.example.ui.theme.StatusLateAmber
import com.example.ui.theme.StatusPresentGreen
import com.example.util.DateUtils
import java.util.Locale

@Composable
fun DashboardScreen(
  profile: TeacherProfile?,
  fallbackName: String,
  analytics: DashboardAnalytics,
  todayPlans: List<PlannerItem>,
  onOpenPlanner: () -> Unit,
  onNewPlan: () -> Unit,
  onOpenAttendance: () -> Unit,
  onSendStudentUpdate: (Student?) -> Unit,
  onSetupProfile: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var hasNotifPermission by remember {
    mutableStateOf(NotificationHelper.hasPostNotificationPermission(context))
  }
  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotifPermission = granted
    }

  val teacherName =
    profile?.displayName?.ifBlank { fallbackName } ?: fallbackName.ifBlank { "Teacher" }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWide = maxWidth >= 720.dp
    LazyColumn(
      modifier = Modifier.fillMaxSize().testTag("dashboard_lazy_list"),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        Box(modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth()) {
          HeroBannerCard(
            teacherName = teacherName,
            subject = profile?.subject.orEmpty(),
            school = profile?.schoolName.orEmpty(),
            mobileVerified = profile?.mobileVerified == true,
            onNewPlan = onNewPlan,
            onOpenAttendance = onOpenAttendance,
            onSetupProfile = onSetupProfile,
          )
        }
      }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
        item {
          Box(modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth()) {
            NotificationPermissionCard(
              onEnableClick = {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            )
          }
        }
      }

      item {
        Box(modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth()) {
          KpiMetricsGrid(analytics = analytics, isWide = isWide)
        }
      }

      item {
        Box(modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth()) {
          if (isWide) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              AttendanceRingCard(analytics = analytics, modifier = Modifier.weight(1f))
              GradeDistributionCard(analytics = analytics, modifier = Modifier.weight(1f))
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
              AttendanceRingCard(analytics = analytics, modifier = Modifier.fillMaxWidth())
              GradeDistributionCard(analytics = analytics, modifier = Modifier.fillMaxWidth())
            }
          }
        }
      }

      item {
        Box(modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth()) {
          TodayScheduleSection(
            todayPlans = todayPlans,
            onOpenPlanner = onOpenPlanner,
            onNewPlan = onNewPlan,
          )
        }
      }

      item {
        Box(modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Student Progress Overview",
              style = MaterialTheme.typography.titleLarge,
            )
            FilledTonalButton(
              onClick = { onSendStudentUpdate(null) },
              modifier = Modifier.testTag("dashboard_send_update_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text("Notify")
            }
          }
        }
      }

      if (analytics.studentSummaries.isEmpty()) {
        item {
          Box(modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth()) {
            EmptySectionCard(
              icon = Icons.Default.Groups,
              title = "No students in your roster yet",
              subtitle =
                "Add students in the Classes tab to track attendance streaks, grading progress, and send parent updates.",
            )
          }
        }
      } else {
        items(analytics.studentSummaries.take(8), key = { it.student.id }) { summary ->
          Box(modifier = Modifier.widthIn(max = 1080.dp).fillMaxWidth()) {
            StudentSummaryRowCard(
              summary = summary,
              onSendUpdate = { onSendStudentUpdate(summary.student) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HeroBannerCard(
  teacherName: String,
  subject: String,
  school: String,
  mobileVerified: Boolean,
  onNewPlan: () -> Unit,
  onOpenAttendance: () -> Unit,
  onSetupProfile: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_teacher_banner_1796654318109),
        contentDescription = "Classroom desk hero illustration",
        modifier = Modifier.fillMaxWidth().height(172.dp),
        contentScale = ContentScale.Crop,
      )
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(172.dp)
            .background(
              Brush.horizontalGradient(
                listOf(
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                  Color.Transparent,
                )
              )
            )
      )
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = DateUtils.formatReadableDate(DateUtils.todayKey()),
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.85f),
        )
        Text(
          text = "Welcome, $teacherName",
          style = MaterialTheme.typography.headlineSmall,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val subtitle =
          listOf(subject, school).filter { it.isNotBlank() }.joinToString(" • ").ifBlank {
            "Plan lectures, track attendance & grade progress"
          }
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.9f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          Button(
            onClick = onNewPlan,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(44.dp).testTag("dashboard_add_plan_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Plan Lecture")
          }
          FilledTonalButton(
            onClick = onOpenAttendance,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(44.dp).testTag("dashboard_attendance_button"),
          ) {
            Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Attendance")
          }
          if (!mobileVerified) {
            OutlinedButton(
              onClick = onSetupProfile,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.height(44.dp),
            ) {
              Text("Verify Mobile", color = Color.White)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun NotificationPermissionCard(onEnableClick: () -> Unit) {
  Surface(
    color = MaterialTheme.colorScheme.tertiaryContainer,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = Icons.Default.NotificationsActive,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onTertiaryContainer,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Enable Push Reminders",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Text(
          text = "Receive timely alerts before lectures and scheduled student updates.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
      }
      Button(onClick = onEnableClick, modifier = Modifier.testTag("enable_notifications_button")) {
        Text("Allow")
      }
    }
  }
}

@Composable
private fun KpiMetricsGrid(analytics: DashboardAnalytics, isWide: Boolean) {
  val items =
    listOf(
      Triple("Today's Lectures", analytics.todayLecturesCount.toString(), Icons.Default.CalendarMonth),
      Triple(
        "Month Progress",
        "${analytics.monthPlansCompleted}/${analytics.monthPlansTotal}",
        Icons.Default.CheckCircle,
      ),
      Triple(
        "Attendance Rate",
        String.format(Locale.US, "%.0f%%", analytics.overallAttendancePercent),
        Icons.Default.FactCheck,
      ),
      Triple(
        "Class Grade Avg",
        String.format(Locale.US, "%.0f%%", analytics.classAverageGradePercent),
        Icons.Default.Grade,
      ),
    )
  if (isWide) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
      items.forEachIndexed { idx, (label, value, icon) ->
        KpiCard(
          label = label,
          value = value,
          icon = icon,
          accentIndex = idx,
          modifier = Modifier.weight(1f),
        )
      }
    }
  } else {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        KpiCard(items[0].first, items[0].second, items[0].third, 0, Modifier.weight(1f))
        KpiCard(items[1].first, items[1].second, items[1].third, 1, Modifier.weight(1f))
      }
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        KpiCard(items[2].first, items[2].second, items[2].third, 2, Modifier.weight(1f))
        KpiCard(items[3].first, items[3].second, items[3].third, 3, Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun KpiCard(
  label: String,
  value: String,
  icon: ImageVector,
  accentIndex: Int,
  modifier: Modifier = Modifier,
) {
  val tint =
    when (accentIndex) {
      0 -> MaterialTheme.colorScheme.primary
      1 -> StatusPresentGreen
      2 -> MaterialTheme.colorScheme.secondary
      else -> MaterialTheme.colorScheme.tertiary
    }
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun AttendanceRingCard(analytics: DashboardAnalytics, modifier: Modifier = Modifier) {
  val total =
    analytics.presentCount + analytics.absentCount + analytics.lateCount + analytics.excusedCount
  val trackBg = MaterialTheme.colorScheme.surfaceVariant
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text("Attendance Analytics", style = MaterialTheme.typography.titleMedium)
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
              color = trackBg,
              startAngle = 0f,
              sweepAngle = 360f,
              useCenter = false,
              style = stroke,
            )
            if (total > 0) {
              val segments =
                listOf(
                  StatusPresentGreen to analytics.presentCount,
                  StatusLateAmber to analytics.lateCount,
                  StatusExcusedBlue to analytics.excusedCount,
                  StatusAbsentRed to analytics.absentCount,
                )
              var start = -90f
              for ((color, count) in segments) {
                if (count > 0) {
                  val sweep = (count.toFloat() / total.toFloat()) * 360f
                  drawArc(
                    color = color,
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    style = stroke,
                  )
                  start += sweep
                }
              }
            }
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = String.format(Locale.US, "%.0f%%", analytics.overallAttendancePercent),
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = "$total logs",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
          LegendDotRow("Present", analytics.presentCount, StatusPresentGreen)
          LegendDotRow("Late", analytics.lateCount, StatusLateAmber)
          LegendDotRow("Excused", analytics.excusedCount, StatusExcusedBlue)
          LegendDotRow("Absent", analytics.absentCount, StatusAbsentRed)
        }
      }
    }
  }
}

@Composable
private fun LegendDotRow(label: String, count: Int, color: Color) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
      Text(label, style = MaterialTheme.typography.bodySmall)
    }
    Text(count.toString(), style = MaterialTheme.typography.labelMedium)
  }
}

@Composable
private fun GradeDistributionCard(analytics: DashboardAnalytics, modifier: Modifier = Modifier) {
  val bands =
    listOf(
      Triple("A (90+)", analytics.gradeBandA, StatusPresentGreen),
      Triple("B (80-89)", analytics.gradeBandB, MaterialTheme.colorScheme.primary),
      Triple("C (70-79)", analytics.gradeBandC, StatusLateAmber),
      Triple("D/F (<70)", analytics.gradeBandDF, StatusAbsentRed),
    )
  val maxCount = bands.maxOf { it.second }.coerceAtLeast(1)
  val trackBg = MaterialTheme.colorScheme.surfaceVariant
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Grading Distribution", style = MaterialTheme.typography.titleMedium)
        Text(
          text = String.format(Locale.US, "Avg %.1f%%", analytics.classAverageGradePercent),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      bands.forEach { (label, count, barColor) ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(72.dp),
          )
          Canvas(modifier = Modifier.weight(1f).height(14.dp)) {
            drawRoundRect(
              color = trackBg,
              topLeft = Offset.Zero,
              size = size,
              cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
            )
            val fraction = count.toFloat() / maxCount.toFloat()
            if (count > 0) {
              drawRoundRect(
                color = barColor,
                topLeft = Offset.Zero,
                size = Size(width = size.width * fraction.coerceAtLeast(0.06f), height = size.height),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
              )
            }
          }
          Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.width(24.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun TodayScheduleSection(
  todayPlans: List<PlannerItem>,
  onOpenPlanner: () -> Unit,
  onNewPlan: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Today's Lectures & Plans", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = onOpenPlanner, modifier = Modifier.height(36.dp)) {
          Text("Full Month", style = MaterialTheme.typography.labelLarge)
          Spacer(Modifier.width(4.dp))
          Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
        }
      }
      if (todayPlans.isEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "No lectures or tasks scheduled for today.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
          )
          FilledTonalButton(onClick = onNewPlan) {
            Text("+ Add")
          }
        }
      } else {
        todayPlans.take(4).forEach { plan ->
          val status = PlanStatus.safeValueOf(plan.status)
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = plan.startTime,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(plan.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(
                text = listOf(plan.categoryName, plan.classSection).filter { it.isNotBlank() }.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Surface(
              color =
                if (status == PlanStatus.COMPLETED) StatusPresentGreen.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.primaryContainer,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (status == PlanStatus.COMPLETED) StatusPresentGreen else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StudentSummaryRowCard(
  summary: StudentPerformanceSummary,
  onSendUpdate: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(summary.student.fullName, style = MaterialTheme.typography.titleMedium)
          Text(
            text = "${summary.student.classSection} • Roll ${summary.student.rollNumber}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        FilledTonalButton(onClick = onSendUpdate, modifier = Modifier.height(38.dp)) {
          Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(14.dp))
          Spacer(Modifier.width(6.dp))
          Text("Update")
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              if (summary.totalAttendanceDays > 0)
                String.format(Locale.US, "Attendance: %.0f%%", summary.attendancePercent)
              else "Attendance: --",
            style = MaterialTheme.typography.labelSmall,
          )
          Spacer(Modifier.height(4.dp))
          LinearProgressIndicator(
            progress = { (summary.attendancePercent / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              if (summary.gradedCount > 0)
                String.format(Locale.US, "Grade Avg: %.0f%%", summary.averageGradePercent)
              else "Grade Avg: --",
            style = MaterialTheme.typography.labelSmall,
          )
          Spacer(Modifier.height(4.dp))
          LinearProgressIndicator(
            progress = { (summary.averageGradePercent / 100f).coerceIn(0f, 1f) },
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
          )
        }
      }
    }
  }
}

@Composable
fun EmptySectionCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp),
      )
      Text(title, style = MaterialTheme.typography.titleMedium)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
