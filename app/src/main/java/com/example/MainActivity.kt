package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.GoogleAuthHelper
import com.example.data.ClassPlanRepository
import com.example.data.Student
import com.example.notifications.NotificationHelper
import com.example.ui.ClassPlanViewModel
import com.example.ui.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MonthlyPlannerScreen
import com.example.ui.screens.NotificationsAndProfileScreen
import com.example.ui.screens.RosterAndTrackingScreen
import com.example.ui.screens.TeacherProfileSetupSheet
import com.example.ui.theme.ClassPlanTheme
import com.example.util.DateUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
  val title: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  DASHBOARD("Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
  PLANNER("Planner", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
  CLASSES("Classes", Icons.Filled.Groups, Icons.Outlined.Groups),
  ALERTS("Updates", Icons.Filled.Notifications, Icons.Outlined.Notifications),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    NotificationHelper.ensureNotificationChannel(this)
    setContent {
      ClassPlanTheme {
        ClassPlanRoot()
      }
    }
  }
}

@Composable
fun ClassPlanRoot() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null) {
      GoogleAuthHelper.attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = { currentUser = Firebase.auth.currentUser },
    )
  } else {
    key(user.uid) {
      val viewModel: ClassPlanViewModel =
        viewModel(
          key = user.uid,
          factory =
            viewModelFactory {
              initializer {
                val app =
                  checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                  }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ClassPlanViewModel(ClassPlanRepository(db), user.uid)
              }
            },
        )
      MainWorkspace(
        viewModel = viewModel,
        userDisplayName = user.displayName.orEmpty(),
        userEmail = user.email.orEmpty(),
        onSignOut = {
          GoogleAuthHelper.signOut(credentialManager, scope) {
            currentUser = null
          }
        },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainWorkspace(
  viewModel: ClassPlanViewModel,
  userDisplayName: String,
  userEmail: String,
  onSignOut: () -> Unit,
) {
  var currentTab by remember { mutableStateOf(AppTab.DASHBOARD) }
  var classesSubTab by remember { mutableIntStateOf(0) }
  var triggerNewPlanOnPlanner by remember { mutableStateOf(false) }
  var preselectedNotifyStudent by remember { mutableStateOf<Student?>(null) }
  var showProfileSheet by remember { mutableStateOf(false) }

  val profileState by viewModel.profileState.collectAsStateWithLifecycle()
  val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
  val plansState by viewModel.plansState.collectAsStateWithLifecycle()
  val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
  val attendanceState by viewModel.attendanceState.collectAsStateWithLifecycle()
  val assessmentsState by viewModel.assessmentsState.collectAsStateWithLifecycle()
  val gradesState by viewModel.gradesState.collectAsStateWithLifecycle()
  val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
  val analytics by viewModel.dashboardAnalytics.collectAsStateWithLifecycle()
  val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()
  val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
  val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
  val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
  val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(feedbackMessage) {
    feedbackMessage?.let { msg ->
      snackbarHostState.showSnackbar(msg)
      viewModel.clearFeedback()
    }
  }

  val profile = (profileState as? UiState.Success)?.data
  val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
  val plans = (plansState as? UiState.Success)?.data.orEmpty()
  val students = (studentsState as? UiState.Success)?.data.orEmpty()
  val attendance = (attendanceState as? UiState.Success)?.data.orEmpty()
  val assessments = (assessmentsState as? UiState.Success)?.data.orEmpty()
  val grades = (gradesState as? UiState.Success)?.data.orEmpty()
  val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()

  if (currentTab != AppTab.DASHBOARD) {
    BackHandler { currentTab = AppTab.DASHBOARD }
  }
  if (showProfileSheet) {
    BackHandler { showProfileSheet = false }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Text(
              text =
                when (currentTab) {
                  AppTab.DASHBOARD -> "ClassPlan"
                  AppTab.PLANNER -> "Monthly Planner"
                  AppTab.CLASSES -> "Students & Grades"
                  AppTab.ALERTS -> "Updates & Account"
                },
              style = MaterialTheme.typography.headlineSmall,
            )
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.background,
            ),
        )
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar {
            AppTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.title,
                  )
                },
                label = { Text(tab.title) },
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (useRail) {
          NavigationRail {
            AppTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.title,
                  )
                },
                label = { Text(tab.title) },
                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          if (plansState is UiState.Loading && studentsState is UiState.Loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              CircularProgressIndicator()
            }
          } else {
            when (currentTab) {
              AppTab.DASHBOARD -> {
                val today = DateUtils.todayKey()
                val todayPlans = plans.filter { it.dateKey == today }.sortedBy { it.startTime }
                DashboardScreen(
                  profile = profile,
                  fallbackName = userDisplayName,
                  analytics = analytics,
                  todayPlans = todayPlans,
                  onOpenPlanner = { currentTab = AppTab.PLANNER },
                  onNewPlan = {
                    viewModel.selectDate(today)
                    triggerNewPlanOnPlanner = true
                    currentTab = AppTab.PLANNER
                  },
                  onOpenAttendance = {
                    classesSubTab = 1
                    currentTab = AppTab.CLASSES
                  },
                  onSendStudentUpdate = { student ->
                    preselectedNotifyStudent = student
                    currentTab = AppTab.ALERTS
                  },
                  onSetupProfile = { showProfileSheet = true },
                )
              }
              AppTab.PLANNER -> {
                MonthlyPlannerScreen(
                  year = selectedYear,
                  monthZeroBased = selectedMonth,
                  selectedDateKey = selectedDateKey,
                  plans = plans,
                  categories = categories,
                  isSaving = isSaving,
                  showNewPlanSheetOnStart = triggerNewPlanOnPlanner,
                  onClearNewPlanTrigger = { triggerNewPlanOnPlanner = false },
                  onSelectDate = viewModel::selectDate,
                  onChangeMonth = viewModel::changeMonth,
                  onSavePlan = { existingId, title, notes, dateKey, startTime, duration, cat, section, type, status, reminderOn, reminderMins, onDone ->
                    viewModel.savePlan(
                      existingId,
                      title,
                      notes,
                      dateKey,
                      startTime,
                      duration,
                      cat,
                      section,
                      type,
                      status,
                      reminderOn,
                      reminderMins,
                      onDone,
                    )
                  },
                  onCycleStatus = viewModel::cyclePlanStatus,
                  onDeletePlan = viewModel::deletePlan,
                  onAddCategory = viewModel::addCategory,
                  onShowMessage = viewModel::showFeedback,
                )
              }
              AppTab.CLASSES -> {
                RosterAndTrackingScreen(
                  students = students,
                  studentSummaries = analytics.studentSummaries,
                  attendanceRecords = attendance,
                  assessments = assessments,
                  grades = grades,
                  initialSubTab = classesSubTab,
                  isSaving = isSaving,
                  onSaveStudent = viewModel::saveStudent,
                  onDeleteStudent = viewModel::deleteStudent,
                  onMarkAttendance = viewModel::markAttendance,
                  onAddAssessment = viewModel::addAssessment,
                  onSaveGrade = viewModel::saveGrade,
                  onNotifyStudent = { student ->
                    preselectedNotifyStudent = student
                    currentTab = AppTab.ALERTS
                  },
                )
              }
              AppTab.ALERTS -> {
                NotificationsAndProfileScreen(
                  profile = profile,
                  fallbackName = userDisplayName,
                  fallbackEmail = userEmail,
                  studentSummaries = analytics.studentSummaries,
                  notifications = notifications,
                  preselectedStudent = preselectedNotifyStudent,
                  isSaving = isSaving,
                  onLogAndSchedule = viewModel::logAndMaybeScheduleNotification,
                  onMarkNotificationStatus = viewModel::markNotificationStatus,
                  onDeleteNotification = viewModel::deleteNotificationLog,
                  onEditProfile = { showProfileSheet = true },
                  onSignOut = onSignOut,
                  onShowMessage = viewModel::showFeedback,
                )
              }
            }
          }
        }
      }
    }
  }

  if (showProfileSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showProfileSheet = false },
      sheetState = sheetState,
    ) {
      TeacherProfileSetupSheet(
        initialProfile = profile,
        defaultName = userDisplayName,
        defaultEmail = userEmail,
        isSaving = isSaving,
        onSave = { name, email, school, subject, phone, verified, channel ->
          viewModel.saveTeacherProfile(
            displayName = name,
            email = email,
            schoolName = school,
            subject = subject,
            mobileNumber = phone,
            mobileVerified = verified,
            channelPref = channel,
            onSaved = { showProfileSheet = false },
          )
        },
        onDismiss = { showProfileSheet = false },
      )
    }
  }
}
