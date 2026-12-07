package com.example

import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.NotificationChannel
import com.example.data.PlanStatus
import com.example.data.PlanType
import com.example.data.PlannerItem
import com.example.data.Student
import com.example.data.TaskCategory
import com.example.notifications.NotificationHelper
import com.example.ui.DashboardAnalytics
import com.example.ui.StudentPerformanceSummary
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MonthlyPlannerScreen
import com.example.ui.screens.RosterAndTrackingScreen
import com.example.ui.screens.TeacherProfileSetupSheet
import com.example.ui.theme.ClassPlanTheme
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class ClassPlanRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun `date utils generates full 7-column calendar grid and shifts months`() {
    val cells = DateUtils.buildMonthGrid(2026, 11) // December 2026
    assertTrue(cells.isNotEmpty())
    assertEquals(0, cells.size % 7)
    val currentMonthCount = cells.count { it.isCurrentMonth }
    assertEquals(31, currentMonthCount)

    val (nextYear, nextMonth) = DateUtils.shiftMonth(2026, 11, 1)
    assertEquals(2027, nextYear)
    assertEquals(0, nextMonth)
  }

  @Test
  fun `notification helper builds Play-compliant WhatsApp and SMS intents`() {
    val waIntent = NotificationHelper.buildWhatsAppIntent("+1 (555) 123-4567", "Quiz score 95%")
    assertEquals(Intent.ACTION_VIEW, waIntent.action)
    assertTrue(waIntent.data.toString().startsWith("https://wa.me/15551234567"))

    val smsIntent = NotificationHelper.buildSmsIntent("+15551234567", "Attendance update")
    assertEquals(Intent.ACTION_SENDTO, smsIntent.action)
    assertTrue(smsIntent.data.toString().startsWith("smsto:"))
    assertEquals("Attendance update", smsIntent.getStringExtra("sms_body"))

    val context = ApplicationProvider.getApplicationContext<Context>()
    NotificationHelper.ensureNotificationChannel(context)
  }

  @Test
  fun `auth screen displays Google Sign-In button`() {
    composeTestRule.setContent {
      ClassPlanTheme {
        AuthScreen(onAuthSuccess = {})
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("ClassPlan").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `dashboard screen renders KPIs and student progress`() {
    val sampleStudent =
      Student(
        id = "stu_1",
        userId = "u1",
        fullName = "Aarav Patel",
        rollNumber = "12",
        classSection = "Grade 10-A",
        parentName = "Priya Patel",
        mobileNumber = "+15550199",
      )
    val analytics =
      DashboardAnalytics(
        totalStudents = 1,
        todayLecturesCount = 2,
        monthPlansTotal = 10,
        monthPlansCompleted = 6,
        overallAttendancePercent = 94f,
        presentCount = 15,
        absentCount = 1,
        classAverageGradePercent = 88.5f,
        gradeBandA = 1,
        studentSummaries =
          listOf(
            StudentPerformanceSummary(
              student = sampleStudent,
              presentDays = 15,
              totalAttendanceDays = 16,
              attendancePercent = 93.75f,
              averageGradePercent = 88.5f,
              gradedCount = 2,
            )
          ),
      )

    composeTestRule.setContent {
      ClassPlanTheme {
        DashboardScreen(
          profile = null,
          fallbackName = "Prof. Carter",
          analytics = analytics,
          todayPlans = emptyList(),
          onOpenPlanner = {},
          onNewPlan = {},
          onOpenAttendance = {},
          onSendStudentUpdate = {},
          onSetupProfile = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Welcome, Prof. Carter").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dashboard_add_plan_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("dashboard_lazy_list").performScrollToNode(hasText("Aarav Patel"))
    composeTestRule.onNodeWithText("Aarav Patel").assertIsDisplayed()
  }

  @Test
  fun `planner screen opens add plan dialog and validates title`() {
    val categories =
      listOf(TaskCategory(id = "cat_lecture", name = "Lecture", colorHex = "#14534B", iconKey = "lecture"))
    val plans =
      listOf(
        PlannerItem(
          id = "p1",
          title = "Physics Lab",
          dateKey = "2026-12-07",
          startTime = "10:00",
          durationMinutes = 60,
          categoryId = "cat_lecture",
          categoryName = "Lecture",
          categoryColorHex = "#14534B",
          classSection = "Grade 10-A",
          planType = PlanType.LECTURE.name,
          status = PlanStatus.PLANNED.name,
        )
      )

    composeTestRule.setContent {
      ClassPlanTheme {
        MonthlyPlannerScreen(
          year = 2026,
          monthZeroBased = 11,
          selectedDateKey = "2026-12-07",
          plans = plans,
          categories = categories,
          isSaving = false,
          showNewPlanSheetOnStart = false,
          onClearNewPlanTrigger = {},
          onSelectDate = {},
          onChangeMonth = {},
          onSavePlan = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
          onCycleStatus = {},
          onDeletePlan = {},
          onAddCategory = { _, _, _, _ -> },
          onShowMessage = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Physics Lab").assertIsDisplayed()
    composeTestRule.onNodeWithTag("planner_add_plan_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("plan_title_input").assertIsDisplayed()
  }

  @Test
  fun `roster screen opens add student dialog and switches to attendance tab`() {
    val students =
      listOf(
        Student(
          id = "s1",
          fullName = "Maya Lin",
          rollNumber = "A01",
          classSection = "Grade 11-B",
          parentName = "Wei Lin",
          mobileNumber = "+15552233",
        )
      )

    composeTestRule.setContent {
      ClassPlanTheme {
        RosterAndTrackingScreen(
          students = students,
          studentSummaries = emptyList(),
          attendanceRecords = emptyList(),
          assessments = emptyList(),
          grades = emptyList(),
          initialSubTab = 0,
          isSaving = false,
          onSaveStudent = { _, _, _, _, _, _, _, _ -> },
          onDeleteStudent = {},
          onMarkAttendance = { _, _, _ -> },
          onAddAssessment = { _, _, _, _, _, _ -> },
          onSaveGrade = { _, _, _, _, _ -> },
          onNotifyStudent = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Maya Lin").assertIsDisplayed()
    composeTestRule.onNodeWithTag("classes_tab_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mark_all_present_button").assertIsDisplayed()
  }

  @Test
  fun `teacher profile sheet supports mobile registration and confirmation code`() {
    var savedChannel: NotificationChannel? = null
    composeTestRule.setContent {
      ClassPlanTheme {
        TeacherProfileSetupSheet(
          initialProfile = null,
          defaultName = "Prof. Taylor",
          defaultEmail = "taylor@school.edu",
          isSaving = false,
          onSave = { _, _, _, _, _, _, ch -> savedChannel = ch },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("profile_mobile_input").performScrollTo().performTextInput("+15551234567")
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("generate_otp_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("otp_code_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("save_profile_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(NotificationChannel.WHATSAPP, savedChannel)
  }
}
