package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Assessment
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.GradeEntry
import com.example.data.Student
import com.example.ui.StudentPerformanceSummary
import com.example.ui.theme.StatusAbsentRed
import com.example.ui.theme.StatusExcusedBlue
import com.example.ui.theme.StatusLateAmber
import com.example.ui.theme.StatusPresentGreen
import com.example.util.DateUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun RosterAndTrackingScreen(
  students: List<Student>,
  studentSummaries: List<StudentPerformanceSummary>,
  attendanceRecords: List<AttendanceRecord>,
  assessments: List<Assessment>,
  grades: List<GradeEntry>,
  initialSubTab: Int,
  isSaving: Boolean,
  onSaveStudent: (
    existingId: String?,
    fullName: String,
    rollNumber: String,
    classSection: String,
    parentName: String,
    mobileNumber: String,
    notes: String,
    onDone: () -> Unit,
  ) -> Unit,
  onDeleteStudent: (String) -> Unit,
  onMarkAttendance: (Student, String, AttendanceStatus) -> Unit,
  onAddAssessment: (
    title: String,
    classSection: String,
    dateKey: String,
    maxScore: Long,
    categoryName: String,
    onCreated: (String) -> Unit,
  ) -> Unit,
  onSaveGrade: (Assessment, Student, Double, String, () -> Unit) -> Unit,
  onNotifyStudent: (Student) -> Unit,
  modifier: Modifier = Modifier,
) {
  var subTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedSection by remember { mutableStateOf<String?>(null) }

  var isStudentDialogOpen by remember { mutableStateOf(false) }
  var editingStudent by remember { mutableStateOf<Student?>(null) }
  var isAssessmentDialogOpen by remember { mutableStateOf(false) }
  var gradingTarget by remember { mutableStateOf<Pair<Assessment, Student>?>(null) }

  if (isStudentDialogOpen) BackHandler { isStudentDialogOpen = false; editingStudent = null }
  if (isAssessmentDialogOpen) BackHandler { isAssessmentDialogOpen = false }
  if (gradingTarget != null) BackHandler { gradingTarget = null }

  val sections =
    remember(students) {
      students.map { it.classSection }.filter { it.isNotBlank() }.distinct().sorted()
    }
  val filteredStudents =
    remember(students, searchQuery, selectedSection) {
      students
        .filter { stu ->
          (selectedSection == null || stu.classSection == selectedSection) &&
            (searchQuery.isBlank() ||
              stu.fullName.contains(searchQuery, ignoreCase = true) ||
              stu.rollNumber.contains(searchQuery, ignoreCase = true))
        }
        .sortedBy { it.fullName.lowercase() }
    }
  val summaryMap = remember(studentSummaries) { studentSummaries.associateBy { it.student.id } }

  Column(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        listOf("Roster", "Attendance", "Grades").forEachIndexed { idx, label ->
          SegmentedButton(
            selected = subTab == idx,
            onClick = { subTab = idx },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
            modifier = Modifier.testTag("classes_tab_$idx"),
          ) {
            Text(label)
          }
        }
      }

      if (sections.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = selectedSection == null,
            onClick = { selectedSection = null },
            label = { Text("All Classes (${students.size})") },
          )
          sections.forEach { sec ->
            FilterChip(
              selected = selectedSection == sec,
              onClick = { selectedSection = if (selectedSection == sec) null else sec },
              label = { Text(sec) },
            )
          }
        }
      }
    }

    when (subTab) {
      0 -> {
        RosterSubTab(
          students = filteredStudents,
          summaryMap = summaryMap,
          searchQuery = searchQuery,
          onSearchChange = { searchQuery = it },
          onAddStudentClick = {
            editingStudent = null
            isStudentDialogOpen = true
          },
          onEditStudent = {
            editingStudent = it
            isStudentDialogOpen = true
          },
          onDeleteStudent = onDeleteStudent,
          onNotifyStudent = onNotifyStudent,
        )
      }
      1 -> {
        AttendanceSubTab(
          students = filteredStudents,
          attendanceRecords = attendanceRecords,
          onMarkAttendance = onMarkAttendance,
        )
      }
      else -> {
        GradesSubTab(
          students = filteredStudents,
          assessments = assessments,
          grades = grades,
          onAddAssessmentClick = { isAssessmentDialogOpen = true },
          onSelectStudentToGrade = { assessment, student ->
            gradingTarget = assessment to student
          },
        )
      }
    }
  }

  if (isStudentDialogOpen) {
    StudentEditorDialog(
      initialStudent = editingStudent,
      isSaving = isSaving,
      onDismiss = {
        isStudentDialogOpen = false
        editingStudent = null
      },
      onSave = { name, roll, sec, parent, phone, notes ->
        onSaveStudent(editingStudent?.id, name, roll, sec, parent, phone, notes) {
          isStudentDialogOpen = false
          editingStudent = null
        }
      },
    )
  }

  if (isAssessmentDialogOpen) {
    CreateAssessmentDialog(
      defaultSection = selectedSection ?: sections.firstOrNull().orEmpty(),
      isSaving = isSaving,
      onDismiss = { isAssessmentDialogOpen = false },
      onCreate = { title, section, dateKey, maxScore, category ->
        onAddAssessment(title, section, dateKey, maxScore, category) {
          isAssessmentDialogOpen = false
        }
      },
    )
  }

  gradingTarget?.let { (assessment, student) ->
    val existingGrade =
      grades.firstOrNull { it.assessmentId == assessment.id && it.studentId == student.id }
    GradeEntryDialog(
      assessment = assessment,
      student = student,
      existingGrade = existingGrade,
      isSaving = isSaving,
      onDismiss = { gradingTarget = null },
      onSave = { score, feedback ->
        onSaveGrade(assessment, student, score, feedback) { gradingTarget = null }
      },
    )
  }
}

@Composable
private fun RosterSubTab(
  students: List<Student>,
  summaryMap: Map<String, StudentPerformanceSummary>,
  searchQuery: String,
  onSearchChange: (String) -> Unit,
  onAddStudentClick: () -> Unit,
  onEditStudent: (Student) -> Unit,
  onDeleteStudent: (String) -> Unit,
  onNotifyStudent: (Student) -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Row(
        modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = onSearchChange,
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          placeholder = { Text("Search name or roll #") },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("roster_search_input"),
        )
        Button(
          onClick = onAddStudentClick,
          modifier = Modifier.height(54.dp).testTag("add_student_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Student")
        }
      }
    }

    if (students.isEmpty()) {
      item {
        Box(modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth()) {
          EmptySectionCard(
            icon = Icons.Default.Groups,
            title = "No matching students",
            subtitle = "Tap + Student to build your class roster with parent/guardian contact numbers.",
          )
        }
      }
    } else {
      items(students, key = { it.id }) { student ->
        val summary = summaryMap[student.id]
        Card(
          modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(student.fullName, style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "${student.classSection} • Roll ${student.rollNumber}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row {
                IconButton(onClick = { onNotifyStudent(student) }, modifier = Modifier.size(42.dp)) {
                  Icon(
                    Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send student update",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                IconButton(onClick = { onEditStudent(student) }, modifier = Modifier.size(42.dp)) {
                  Icon(Icons.Default.Edit, contentDescription = "Edit student")
                }
                IconButton(onClick = { onDeleteStudent(student.id) }, modifier = Modifier.size(42.dp)) {
                  Icon(
                    Icons.Default.Delete,
                    contentDescription = "Remove student",
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
              if (student.parentName.isNotBlank() || student.mobileNumber.isNotBlank()) {
                Text(
                  text = listOf(student.parentName, student.mobileNumber).filter { it.isNotBlank() }.joinToString(" • "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              }
              if (summary != null) {
                Text(
                  text =
                    "Att ${if (summary.totalAttendanceDays > 0) "${summary.attendancePercent.toInt()}%" else "--"} • Avg ${if (summary.gradedCount > 0) "${summary.averageGradePercent.toInt()}%" else "--"}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AttendanceSubTab(
  students: List<Student>,
  attendanceRecords: List<AttendanceRecord>,
  onMarkAttendance: (Student, String, AttendanceStatus) -> Unit,
) {
  var dateKey by remember { mutableStateOf(DateUtils.todayKey()) }
  val recordMap =
    remember(attendanceRecords, dateKey) {
      attendanceRecords.filter { it.dateKey == dateKey }.associateBy { it.studentId }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Card(
        modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { dateKey = shiftDateKey(dateKey, -1) }) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day")
            }
            Text(DateUtils.formatReadableDate(dateKey), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { dateKey = shiftDateKey(dateKey, 1) }) {
              Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
            }
          }
          if (students.isNotEmpty()) {
            FilledTonalButton(
              onClick = {
                students.forEach { stu -> onMarkAttendance(stu, dateKey, AttendanceStatus.PRESENT) }
              },
              modifier = Modifier.testTag("mark_all_present_button"),
            ) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("All Present")
            }
          }
        }
      }
    }

    if (students.isEmpty()) {
      item {
        Box(modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth()) {
          EmptySectionCard(
            icon = Icons.Default.FactCheck,
            title = "No students to mark",
            subtitle = "Add students in the Roster tab to start taking daily attendance.",
          )
        }
      }
    } else {
      items(students, key = { it.id }) { student ->
        val currentStatus = recordMap[student.id]?.let { AttendanceStatus.safeValueOf(it.status) }
        Card(
          modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(student.fullName, style = MaterialTheme.typography.titleMedium)
                Text(
                  "${student.classSection} • Roll ${student.rollNumber}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (currentStatus != null) {
                Text(
                  text = currentStatus.label,
                  style = MaterialTheme.typography.labelMedium,
                  color = attendanceColor(currentStatus),
                )
              }
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AttendanceStatus.entries.forEach { st ->
                val selected = currentStatus == st
                val tint = attendanceColor(st)
                FilterChip(
                  selected = selected,
                  onClick = { onMarkAttendance(student, dateKey, st) },
                  label = { Text(st.label, maxLines = 1) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = tint.copy(alpha = 0.18f),
                      selectedLabelColor = tint,
                    ),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun GradesSubTab(
  students: List<Student>,
  assessments: List<Assessment>,
  grades: List<GradeEntry>,
  onAddAssessmentClick: () -> Unit,
  onSelectStudentToGrade: (Assessment, Student) -> Unit,
) {
  var selectedAssessmentId by remember(assessments) {
    mutableStateOf(assessments.firstOrNull()?.id)
  }
  val activeAssessment = assessments.firstOrNull { it.id == selectedAssessmentId } ?: assessments.firstOrNull()
  val gradeMap =
    remember(grades, activeAssessment) {
      if (activeAssessment == null) emptyMap()
      else grades.filter { it.assessmentId == activeAssessment.id }.associateBy { it.studentId }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Row(
        modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Assessments & Exams", style = MaterialTheme.typography.titleLarge)
        Button(
          onClick = onAddAssessmentClick,
          modifier = Modifier.testTag("new_assessment_button"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Assessment")
        }
      }
    }

    if (assessments.isEmpty()) {
      item {
        Box(modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth()) {
          EmptySectionCard(
            icon = Icons.Default.Grade,
            title = "No assessments yet",
            subtitle = "Create a quiz, assignment, or exam to record student grades and progress.",
          )
        }
      }
    } else {
      item {
        Row(
          modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          assessments.forEach { asm ->
            FilterChip(
              selected = activeAssessment?.id == asm.id,
              onClick = { selectedAssessmentId = asm.id },
              label = { Text("${asm.title} (${asm.maxScore} pts)") },
            )
          }
        }
      }

      if (activeAssessment != null) {
        val targetStudents =
          students.filter {
            activeAssessment.classSection.isBlank() ||
              it.classSection.equals(activeAssessment.classSection, ignoreCase = true)
          }.ifEmpty { students }

        items(targetStudents, key = { "${activeAssessment.id}_${it.id}" }) { stu ->
          val entry = gradeMap[stu.id]
          Card(
            modifier = Modifier.widthIn(max = 960.dp).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(stu.fullName, style = MaterialTheme.typography.titleMedium)
                Text(
                  text =
                    if (entry != null) {
                      val pct =
                        if (entry.maxScore > 0) (entry.score / entry.maxScore.toDouble()) * 100.0 else 0.0
                      String.format(
                        Locale.US,
                        "Score: %.1f / %d (%.0f%% • %s)",
                        entry.score,
                        entry.maxScore,
                        pct,
                        letterGrade(pct),
                      )
                    } else {
                      "Not graded yet • Max ${activeAssessment.maxScore}"
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color =
                    if (entry != null) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              FilledTonalButton(
                onClick = { onSelectStudentToGrade(activeAssessment, stu) },
              ) {
                Text(if (entry == null) "Grade" else "Edit")
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StudentEditorDialog(
  initialStudent: Student?,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    fullName: String,
    rollNumber: String,
    classSection: String,
    parentName: String,
    mobileNumber: String,
    notes: String,
  ) -> Unit,
) {
  var fullName by remember(initialStudent) { mutableStateOf(initialStudent?.fullName ?: "") }
  var rollNumber by remember(initialStudent) { mutableStateOf(initialStudent?.rollNumber ?: "") }
  var classSection by remember(initialStudent) { mutableStateOf(initialStudent?.classSection ?: "Grade 10-A") }
  var parentName by remember(initialStudent) { mutableStateOf(initialStudent?.parentName ?: "") }
  var mobileNumber by remember(initialStudent) { mutableStateOf(initialStudent?.mobileNumber ?: "") }
  var notes by remember(initialStudent) { mutableStateOf(initialStudent?.notes ?: "") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initialStudent == null) "Add Student" else "Edit Student") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("Student Full Name *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("student_name_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = rollNumber,
            onValueChange = { rollNumber = it },
            label = { Text("Roll / ID *") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("student_roll_input"),
          )
          OutlinedTextField(
            value = classSection,
            onValueChange = { classSection = it },
            label = { Text("Class *") },
            singleLine = true,
            modifier = Modifier.weight(1.2f).testTag("student_section_input"),
          )
        }
        OutlinedTextField(
          value = parentName,
          onValueChange = { parentName = it },
          label = { Text("Parent / Guardian Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = mobileNumber,
          onValueChange = { mobileNumber = it },
          label = { Text("Mobile Number (WhatsApp / SMS)") },
          placeholder = { Text("+1 555 010 2233") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("student_mobile_input"),
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Teacher Notes") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorText != null) {
          Text(errorText ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (fullName.isBlank() || rollNumber.isBlank() || classSection.isBlank()) {
            errorText = "Name, roll number, and class section are required."
            return@Button
          }
          onSave(
            fullName.trim(),
            rollNumber.trim(),
            classSection.trim(),
            parentName.trim(),
            mobileNumber.trim(),
            notes.trim(),
          )
        },
        enabled = !isSaving,
        modifier = Modifier.testTag("save_student_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel") }
    },
  )
}

@Composable
private fun CreateAssessmentDialog(
  defaultSection: String,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onCreate: (title: String, classSection: String, dateKey: String, maxScore: Long, categoryName: String) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var classSection by remember { mutableStateOf(defaultSection.ifBlank { "Grade 10-A" }) }
  var maxScoreText by remember { mutableStateOf("100") }
  var categoryName by remember { mutableStateOf("Quiz") }
  val dateKey = remember { DateUtils.todayKey() }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("New Assessment") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Assessment Title *") },
          placeholder = { Text("e.g. Midterm Algebra") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("assessment_title_input"),
        )
        OutlinedTextField(
          value = classSection,
          onValueChange = { classSection = it },
          label = { Text("Class Section *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = maxScoreText,
            onValueChange = { maxScoreText = it.filter { ch -> ch.isDigit() } },
            label = { Text("Max Score") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = categoryName,
            onValueChange = { categoryName = it },
            label = { Text("Type (Quiz/Exam)") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val max = maxScoreText.toLongOrNull()?.coerceIn(1L, 1000L) ?: 100L
          if (title.isNotBlank() && classSection.isNotBlank()) {
            onCreate(title.trim(), classSection.trim(), dateKey, max, categoryName.trim().ifBlank { "Quiz" })
          }
        },
        enabled = !isSaving && title.isNotBlank() && classSection.isNotBlank(),
        modifier = Modifier.testTag("save_assessment_button"),
      ) {
        Text("Create")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel") }
    },
  )
}

@Composable
private fun GradeEntryDialog(
  assessment: Assessment,
  student: Student,
  existingGrade: GradeEntry?,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onSave: (Double, String) -> Unit,
) {
  var scoreText by remember(existingGrade) {
    mutableStateOf(existingGrade?.score?.toString() ?: "")
  }
  var feedback by remember(existingGrade) { mutableStateOf(existingGrade?.feedback ?: "") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Grade ${student.fullName}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "${assessment.title} (Max ${assessment.maxScore} pts)",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = scoreText,
          onValueChange = { scoreText = it },
          label = { Text("Score *") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("grade_score_input"),
        )
        OutlinedTextField(
          value = feedback,
          onValueChange = { feedback = it },
          label = { Text("Feedback / Remark") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorText != null) {
          Text(errorText ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val score = scoreText.toDoubleOrNull()
          if (score == null || score < 0.0 || score > assessment.maxScore.toDouble()) {
            errorText = "Enter a valid score between 0 and ${assessment.maxScore}."
            return@Button
          }
          onSave(score, feedback.trim())
        },
        enabled = !isSaving,
        modifier = Modifier.testTag("save_grade_button"),
      ) {
        Text("Save Grade")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancel") }
    },
  )
}

private fun attendanceColor(status: AttendanceStatus): Color {
  return when (status) {
    AttendanceStatus.PRESENT -> StatusPresentGreen
    AttendanceStatus.ABSENT -> StatusAbsentRed
    AttendanceStatus.LATE -> StatusLateAmber
    AttendanceStatus.EXCUSED -> StatusExcusedBlue
  }
}

private fun letterGrade(percent: Double): String {
  return when {
    percent >= 90.0 -> "A"
    percent >= 80.0 -> "B"
    percent >= 70.0 -> "C"
    percent >= 60.0 -> "D"
    else -> "F"
  }
}

private fun shiftDateKey(dateKey: String, deltaDays: Int): String {
  return try {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val parsed = fmt.parse(dateKey) ?: return dateKey
    val cal = Calendar.getInstance().apply {
      time = parsed
      add(Calendar.DAY_OF_MONTH, deltaDays)
    }
    fmt.format(cal.time)
  } catch (_: Exception) {
    dateKey
  }
}
