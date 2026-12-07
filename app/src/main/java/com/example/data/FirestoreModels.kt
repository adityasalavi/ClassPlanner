package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PlanType(val label: String) {
  LECTURE("Lecture"),
  TASK("Task"),
  EXAM("Exam"),
  MEETING("Meeting");

  companion object {
    fun safeValueOf(raw: String?): PlanType =
      entries.firstOrNull { it.name == raw } ?: LECTURE
  }
}

enum class PlanStatus(val label: String) {
  PLANNED("Planned"),
  IN_PROGRESS("In Progress"),
  COMPLETED("Completed");

  companion object {
    fun safeValueOf(raw: String?): PlanStatus =
      entries.firstOrNull { it.name == raw } ?: PLANNED
  }
}

enum class AttendanceStatus(val label: String, val shortLabel: String) {
  PRESENT("Present", "P"),
  ABSENT("Absent", "A"),
  LATE("Late", "L"),
  EXCUSED("Excused", "E");

  companion object {
    fun safeValueOf(raw: String?): AttendanceStatus =
      entries.firstOrNull { it.name == raw } ?: PRESENT
  }
}

enum class NotificationChannel(val label: String) {
  APP("App Alert"),
  WHATSAPP("WhatsApp"),
  SMS("SMS Text");

  companion object {
    fun safeValueOf(raw: String?): NotificationChannel =
      entries.firstOrNull { it.name == raw } ?: WHATSAPP
  }
}

enum class NotificationLogStatus(val label: String) {
  SCHEDULED("Scheduled"),
  DISPATCHED("Sent"),
  CANCELLED("Cancelled");

  companion object {
    fun safeValueOf(raw: String?): NotificationLogStatus =
      entries.firstOrNull { it.name == raw } ?: SCHEDULED
  }
}

@Keep
@IgnoreExtraProperties
data class TeacherProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val schoolName: String = "",
  val subject: String = "",
  val mobileNumber: String = "",
  val mobileVerified: Boolean = false,
  val notificationChannelPref: String = NotificationChannel.WHATSAPP.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TaskCategory(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val colorHex: String = "#14534B",
  val iconKey: String = "lecture",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlannerItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val notes: String = "",
  val dateKey: String = "",
  val startTime: String = "09:00",
  val durationMinutes: Long = 60L,
  val categoryId: String = "",
  val categoryName: String = "Lecture",
  val categoryColorHex: String = "#14534B",
  val classSection: String = "",
  val planType: String = PlanType.LECTURE.name,
  val status: String = PlanStatus.PLANNED.name,
  val reminderEnabled: Boolean = true,
  val reminderMinutesBefore: Long = 15L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Student(
  @DocumentId val id: String = "",
  val userId: String = "",
  val fullName: String = "",
  val rollNumber: String = "",
  val classSection: String = "",
  val parentName: String = "",
  val mobileNumber: String = "",
  val notes: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val studentId: String = "",
  val studentName: String = "",
  val classSection: String = "",
  val dateKey: String = "",
  val status: String = AttendanceStatus.PRESENT.name,
  val remark: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Assessment(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val classSection: String = "",
  val dateKey: String = "",
  val maxScore: Long = 100L,
  val categoryName: String = "Quiz",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GradeEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val assessmentId: String = "",
  val assessmentTitle: String = "",
  val studentId: String = "",
  val studentName: String = "",
  val classSection: String = "",
  val score: Double = 0.0,
  val maxScore: Long = 100L,
  val feedback: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudentNotificationLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val studentId: String = "",
  val studentName: String = "",
  val recipientPhone: String = "",
  val channel: String = NotificationChannel.WHATSAPP.name,
  val message: String = "",
  val scheduledAtMillis: Long = 0L,
  val status: String = NotificationLogStatus.SCHEDULED.name,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
