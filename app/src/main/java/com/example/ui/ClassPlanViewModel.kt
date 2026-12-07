package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Assessment
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.ClassPlanRepository
import com.example.data.GradeEntry
import com.example.data.NotificationChannel
import com.example.data.NotificationLogStatus
import com.example.data.PlanStatus
import com.example.data.PlanType
import com.example.data.PlannerItem
import com.example.data.Student
import com.example.data.StudentNotificationLog
import com.example.data.TaskCategory
import com.example.data.TeacherProfile
import com.example.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class StudentPerformanceSummary(
  val student: Student,
  val presentDays: Int,
  val totalAttendanceDays: Int,
  val attendancePercent: Float,
  val averageGradePercent: Float,
  val gradedCount: Int,
)

data class DashboardAnalytics(
  val totalStudents: Int = 0,
  val todayLecturesCount: Int = 0,
  val monthPlansTotal: Int = 0,
  val monthPlansCompleted: Int = 0,
  val overallAttendancePercent: Float = 0f,
  val presentCount: Int = 0,
  val absentCount: Int = 0,
  val lateCount: Int = 0,
  val excusedCount: Int = 0,
  val classAverageGradePercent: Float = 0f,
  val gradeBandA: Int = 0,
  val gradeBandB: Int = 0,
  val gradeBandC: Int = 0,
  val gradeBandDF: Int = 0,
  val studentSummaries: List<StudentPerformanceSummary> = emptyList(),
)

class ClassPlanViewModel(
  private val repository: ClassPlanRepository,
  val currentUserId: String,
) : ViewModel() {

  private val _feedbackMessage = MutableStateFlow<String?>(null)
  val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  private val initialMonthYear = DateUtils.currentMonthYear()
  private val _selectedYear = MutableStateFlow(initialMonthYear.first)
  val selectedYear: StateFlow<Int> = _selectedYear.asStateFlow()

  private val _selectedMonth = MutableStateFlow(initialMonthYear.second)
  val selectedMonth: StateFlow<Int> = _selectedMonth.asStateFlow()

  private val _selectedDateKey = MutableStateFlow(DateUtils.todayKey())
  val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

  private var seededCategoriesOnce = false

  private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> {
    return this.map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "$tag stream error", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )
  }

  val profileState: StateFlow<UiState<TeacherProfile?>> =
    repository.observeProfile(currentUserId).toUiState("Profile", "Unable to load teacher profile")

  val categoriesState: StateFlow<UiState<List<TaskCategory>>> =
    repository
      .observeCategories(currentUserId)
      .onEach { list ->
        if (list.isEmpty() && !seededCategoriesOnce) {
          seededCategoriesOnce = true
          viewModelScope.launch { repository.seedDefaultCategoriesIfEmpty(list) }
        }
      }
      .toUiState("Categories", "Unable to load task categories")

  val plansState: StateFlow<UiState<List<PlannerItem>>> =
    repository.observePlans(currentUserId).toUiState("Plans", "Unable to load monthly plans")

  val studentsState: StateFlow<UiState<List<Student>>> =
    repository.observeStudents(currentUserId).toUiState("Students", "Unable to load student roster")

  val attendanceState: StateFlow<UiState<List<AttendanceRecord>>> =
    repository.observeAttendance(currentUserId).toUiState("Attendance", "Unable to load attendance")

  val assessmentsState: StateFlow<UiState<List<Assessment>>> =
    repository.observeAssessments(currentUserId).toUiState("Assessments", "Unable to load assessments")

  val gradesState: StateFlow<UiState<List<GradeEntry>>> =
    repository.observeGrades(currentUserId).toUiState("Grades", "Unable to load grades")

  val notificationsState: StateFlow<UiState<List<StudentNotificationLog>>> =
    repository
      .observeNotifications(currentUserId)
      .toUiState("Notifications", "Unable to load notification logs")

  val dashboardAnalytics: StateFlow<DashboardAnalytics> =
    combine(
      plansState,
      studentsState,
      attendanceState,
      gradesState,
      _selectedYear,
      _selectedMonth,
    ) { values ->
      @Suppress("UNCHECKED_CAST")
      val plans = (values[0] as? UiState.Success<List<PlannerItem>>)?.data.orEmpty()
      @Suppress("UNCHECKED_CAST")
      val students = (values[1] as? UiState.Success<List<Student>>)?.data.orEmpty()
      @Suppress("UNCHECKED_CAST")
      val attendance = (values[2] as? UiState.Success<List<AttendanceRecord>>)?.data.orEmpty()
      @Suppress("UNCHECKED_CAST")
      val grades = (values[3] as? UiState.Success<List<GradeEntry>>)?.data.orEmpty()
      val year = values[4] as Int
      val month = values[5] as Int

      computeAnalytics(plans, students, attendance, grades, year, month)
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = DashboardAnalytics(),
    )

  private fun computeAnalytics(
    plans: List<PlannerItem>,
    students: List<Student>,
    attendance: List<AttendanceRecord>,
    grades: List<GradeEntry>,
    year: Int,
    month: Int,
  ): DashboardAnalytics {
    val today = DateUtils.todayKey()
    val monthPrefix = DateUtils.monthPrefix(year, month)
    val monthPlans = plans.filter { it.dateKey.startsWith(monthPrefix) }
    val todayLectures =
      plans.count { it.dateKey == today && PlanType.safeValueOf(it.planType) == PlanType.LECTURE }
    val completedMonth =
      monthPlans.count { PlanStatus.safeValueOf(it.status) == PlanStatus.COMPLETED }

    var present = 0
    var absent = 0
    var late = 0
    var excused = 0
    for (rec in attendance) {
      when (AttendanceStatus.safeValueOf(rec.status)) {
        AttendanceStatus.PRESENT -> present++
        AttendanceStatus.ABSENT -> absent++
        AttendanceStatus.LATE -> late++
        AttendanceStatus.EXCUSED -> excused++
      }
    }
    val totalAtt = attendance.size
    val attRate =
      if (totalAtt > 0) ((present + late * 0.5f) / totalAtt.toFloat()) * 100f else 0f

    val percents =
      grades.mapNotNull { g ->
        if (g.maxScore > 0) ((g.score / g.maxScore.toDouble()) * 100.0).toFloat() else null
      }
    val avgGrade = if (percents.isNotEmpty()) percents.average().toFloat() else 0f
    var bandA = 0
    var bandB = 0
    var bandC = 0
    var bandDF = 0
    for (p in percents) {
      when {
        p >= 90f -> bandA++
        p >= 80f -> bandB++
        p >= 70f -> bandC++
        else -> bandDF++
      }
    }

    val attByStudent = attendance.groupBy { it.studentId }
    val gradesByStudent = grades.groupBy { it.studentId }
    val summaries =
      students
        .sortedBy { it.fullName.lowercase() }
        .map { stu ->
          val stuAtt = attByStudent[stu.id].orEmpty()
          val stuPresent =
            stuAtt.count {
              val st = AttendanceStatus.safeValueOf(it.status)
              st == AttendanceStatus.PRESENT || st == AttendanceStatus.LATE
            }
          val stuAttPct =
            if (stuAtt.isNotEmpty()) (stuPresent.toFloat() / stuAtt.size.toFloat()) * 100f else 0f

          val stuGrades = gradesByStudent[stu.id].orEmpty()
          val stuPercents =
            stuGrades.mapNotNull { g ->
              if (g.maxScore > 0) ((g.score / g.maxScore.toDouble()) * 100.0).toFloat() else null
            }
          val stuAvg = if (stuPercents.isNotEmpty()) stuPercents.average().toFloat() else 0f

          StudentPerformanceSummary(
            student = stu,
            presentDays = stuPresent,
            totalAttendanceDays = stuAtt.size,
            attendancePercent = stuAttPct,
            averageGradePercent = stuAvg,
            gradedCount = stuGrades.size,
          )
        }

    return DashboardAnalytics(
      totalStudents = students.size,
      todayLecturesCount = todayLectures,
      monthPlansTotal = monthPlans.size,
      monthPlansCompleted = completedMonth,
      overallAttendancePercent = attRate,
      presentCount = present,
      absentCount = absent,
      lateCount = late,
      excusedCount = excused,
      classAverageGradePercent = avgGrade,
      gradeBandA = bandA,
      gradeBandB = bandB,
      gradeBandC = bandC,
      gradeBandDF = bandDF,
      studentSummaries = summaries,
    )
  }

  fun selectDate(dateKey: String) {
    _selectedDateKey.value = dateKey
  }

  fun changeMonth(delta: Int) {
    val (newYear, newMonth) = DateUtils.shiftMonth(_selectedYear.value, _selectedMonth.value, delta)
    _selectedYear.value = newYear
    _selectedMonth.value = newMonth
  }

  fun clearFeedback() {
    _feedbackMessage.value = null
  }

  fun showFeedback(message: String) {
    _feedbackMessage.value = message
  }

  fun saveTeacherProfile(
    displayName: String,
    email: String,
    schoolName: String,
    subject: String,
    mobileNumber: String,
    mobileVerified: Boolean,
    channelPref: NotificationChannel,
    onSaved: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val res =
        repository.saveTeacherProfile(
          displayName = displayName,
          email = email,
          schoolName = schoolName,
          subject = subject,
          mobileNumber = mobileNumber,
          mobileVerified = mobileVerified,
          channelPref = channelPref,
        )
      _isSaving.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "Teacher profile saved & synced."
          onSaved()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "Failed to save profile."
        }
    }
  }

  fun addCategory(name: String, colorHex: String, iconKey: String, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      _isSaving.value = true
      val res = repository.addCategory(name, colorHex, iconKey)
      _isSaving.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "Category \"$name\" created."
          onDone()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "Could not create category."
        }
    }
  }

  fun deleteCategory(categoryId: String) {
    viewModelScope.launch {
      repository.deleteCategory(categoryId).onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Failed to delete category."
      }
    }
  }

  fun savePlan(
    existingId: String?,
    title: String,
    notes: String,
    dateKey: String,
    startTime: String,
    durationMinutes: Long,
    category: TaskCategory,
    classSection: String,
    planType: PlanType,
    status: PlanStatus,
    reminderEnabled: Boolean,
    reminderMinutesBefore: Long,
    onSaved: (String) -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val res =
        repository.savePlan(
          existingId = existingId,
          title = title,
          notes = notes,
          dateKey = dateKey,
          startTime = startTime,
          durationMinutes = durationMinutes,
          category = category,
          classSection = classSection,
          planType = planType,
          status = status,
          reminderEnabled = reminderEnabled,
          reminderMinutesBefore = reminderMinutesBefore,
        )
      _isSaving.value = false
      res
        .onSuccess { savedId ->
          _feedbackMessage.value =
            if (existingId.isNullOrBlank()) "Plan added to $dateKey." else "Plan updated."
          onSaved(savedId)
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "Failed to save plan."
        }
    }
  }

  fun cyclePlanStatus(plan: PlannerItem) {
    val next =
      when (PlanStatus.safeValueOf(plan.status)) {
        PlanStatus.PLANNED -> PlanStatus.IN_PROGRESS
        PlanStatus.IN_PROGRESS -> PlanStatus.COMPLETED
        PlanStatus.COMPLETED -> PlanStatus.PLANNED
      }
    viewModelScope.launch {
      repository.updatePlanStatus(plan.id, next).onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Failed to update status."
      }
    }
  }

  fun deletePlan(planId: String) {
    viewModelScope.launch {
      repository
        .deletePlan(planId)
        .onSuccess { _feedbackMessage.value = "Plan removed." }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "Failed to remove plan."
        }
    }
  }

  fun saveStudent(
    existingId: String?,
    fullName: String,
    rollNumber: String,
    classSection: String,
    parentName: String,
    mobileNumber: String,
    notes: String,
    onSaved: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val res =
        repository.saveStudent(
          existingId = existingId,
          fullName = fullName,
          rollNumber = rollNumber,
          classSection = classSection,
          parentName = parentName,
          mobileNumber = mobileNumber,
          notes = notes,
        )
      _isSaving.value = false
      res
        .onSuccess {
          _feedbackMessage.value =
            if (existingId.isNullOrBlank()) "$fullName added to roster." else "$fullName updated."
          onSaved()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "Failed to save student."
        }
    }
  }

  fun deleteStudent(studentId: String) {
    viewModelScope.launch {
      repository
        .deleteStudent(studentId)
        .onSuccess { _feedbackMessage.value = "Student removed." }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "Failed to delete student."
        }
    }
  }

  fun markAttendance(student: Student, dateKey: String, status: AttendanceStatus) {
    viewModelScope.launch {
      repository.upsertAttendance(student, dateKey, status).onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Failed to save attendance."
      }
    }
  }

  fun addAssessment(
    title: String,
    classSection: String,
    dateKey: String,
    maxScore: Long,
    categoryName: String,
    onCreated: (String) -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val res = repository.addAssessment(title, classSection, dateKey, maxScore, categoryName)
      _isSaving.value = false
      res
        .onSuccess { id ->
          _feedbackMessage.value = "Assessment \"$title\" created."
          onCreated(id)
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "Failed to create assessment."
        }
    }
  }

  fun saveGrade(
    assessment: Assessment,
    student: Student,
    score: Double,
    feedback: String,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val res = repository.upsertGrade(assessment, student, score, feedback)
      _isSaving.value = false
      res
        .onSuccess {
          _feedbackMessage.value = "Saved ${student.fullName}'s score."
          onDone()
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "Failed to save grade."
        }
    }
  }

  fun logAndMaybeScheduleNotification(
    studentId: String,
    studentName: String,
    recipientPhone: String,
    channel: NotificationChannel,
    message: String,
    scheduledAtMillis: Long,
    status: NotificationLogStatus,
    onLogged: (String) -> Unit = {},
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val res =
        repository.createNotificationLog(
          studentId = studentId,
          studentName = studentName,
          recipientPhone = recipientPhone,
          channel = channel,
          message = message,
          scheduledAtMillis = scheduledAtMillis,
          status = status,
        )
      _isSaving.value = false
      res
        .onSuccess { id ->
          _feedbackMessage.value =
            if (status == NotificationLogStatus.SCHEDULED) "Update reminder scheduled."
            else "Student update logged."
          onLogged(id)
        }
        .onFailure { err ->
          _feedbackMessage.value = err.localizedMessage ?: "Failed to log notification."
        }
    }
  }

  fun markNotificationStatus(notificationId: String, status: NotificationLogStatus) {
    viewModelScope.launch {
      repository.markNotificationLogStatus(notificationId, status).onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Failed to update notification."
      }
    }
  }

  fun deleteNotificationLog(notificationId: String) {
    viewModelScope.launch {
      repository.deleteNotificationLog(notificationId).onFailure { err ->
        _feedbackMessage.value = err.localizedMessage ?: "Failed to delete log."
      }
    }
  }

  private companion object {
    const val TAG = "ClassPlanVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
