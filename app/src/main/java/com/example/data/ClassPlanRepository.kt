package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ClassPlanRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  private fun <T> observeUserSubcollection(
    userId: String,
    collectionName: String,
    clazz: Class<T>,
  ): Flow<List<T>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Authenticated user mismatch." }
    val path = "users/$uid/$collectionName"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection(collectionName)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeProfile(userId: String): Flow<TeacherProfile?> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Authenticated user mismatch." }
    val path = "users/$uid"
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              TeacherProfile::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeCategories(userId: String): Flow<List<TaskCategory>> =
    observeUserSubcollection(userId, "categories", TaskCategory::class.java)

  fun observePlans(userId: String): Flow<List<PlannerItem>> =
    observeUserSubcollection(userId, "plans", PlannerItem::class.java)

  fun observeStudents(userId: String): Flow<List<Student>> =
    observeUserSubcollection(userId, "students", Student::class.java)

  fun observeAttendance(userId: String): Flow<List<AttendanceRecord>> =
    observeUserSubcollection(userId, "attendance", AttendanceRecord::class.java)

  fun observeAssessments(userId: String): Flow<List<Assessment>> =
    observeUserSubcollection(userId, "assessments", Assessment::class.java)

  fun observeGrades(userId: String): Flow<List<GradeEntry>> =
    observeUserSubcollection(userId, "grades", GradeEntry::class.java)

  fun observeNotifications(userId: String): Flow<List<StudentNotificationLog>> =
    observeUserSubcollection(userId, "notifications", StudentNotificationLog::class.java)

  suspend fun saveTeacherProfile(
    displayName: String,
    email: String,
    schoolName: String,
    subject: String,
    mobileNumber: String,
    mobileVerified: Boolean,
    channelPref: NotificationChannel,
  ): Result<Unit> {
    var docPath = "users/unknown"
    return try {
      val uid = requireUserId()
      val cleanName = displayName.trim().take(80)
      require(cleanName.isNotEmpty()) { "Display name is required." }
      val cleanSchool = schoolName.trim().take(100)
      val cleanSubject = subject.trim().take(80)
      val cleanPhone = mobileNumber.trim().take(25)
      val cleanEmail = email.trim().take(120)

      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val existing = docRef.get().await()
      if (!existing.exists()) {
        val payload =
          mapOf(
            "userId" to uid,
            "displayName" to cleanName,
            "email" to cleanEmail,
            "schoolName" to cleanSchool,
            "subject" to cleanSubject,
            "mobileNumber" to cleanPhone,
            "mobileVerified" to mobileVerified,
            "notificationChannelPref" to channelPref.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
      } else {
        docRef
          .update(
            mapOf(
              "displayName" to cleanName,
              "email" to cleanEmail,
              "schoolName" to cleanSchool,
              "subject" to cleanSubject,
              "mobileNumber" to cleanPhone,
              "mobileVerified" to mobileVerified,
              "notificationChannelPref" to channelPref.name,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun seedDefaultCategoriesIfEmpty(currentCategories: List<TaskCategory>): Result<Unit> {
    if (currentCategories.isNotEmpty()) return Result.success(Unit)
    var path = "users/unknown/categories"
    return try {
      val uid = requireUserId()
      path = "users/$uid/categories"
      val defaults =
        listOf(
          Triple("cat_lecture", "Lecture", "#14534B" to "lecture"),
          Triple("cat_lab", "Lab & Practical", "#0E7490" to "lab"),
          Triple("cat_grading", "Grading", "#D96B43" to "grading"),
          Triple("cat_exam", "Exam Prep", "#B45309" to "exam"),
          Triple("cat_meeting", "Parent Call", "#6D28D9" to "meeting"),
        )
      val existingSnap = db.collection("users").document(uid).collection("categories").get().await()
      if (!existingSnap.isEmpty) return Result.success(Unit)
      val batch = db.batch()
      for ((docId, name, style) in defaults) {
        val ref = db.collection("users").document(uid).collection("categories").document(docId)
        batch.set(
          ref,
          mapOf(
            "userId" to uid,
            "name" to name,
            "colorHex" to style.first,
            "iconKey" to style.second,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun addCategory(name: String, colorHex: String, iconKey: String): Result<Unit> {
    var docPath = "users/unknown/categories"
    return try {
      val uid = requireUserId()
      val cleanName = name.trim().take(40)
      require(cleanName.isNotEmpty()) { "Category name cannot be empty." }
      val validIcon =
        if (iconKey in setOf("lecture", "lab", "grading", "meeting", "exam", "custom")) iconKey
        else "custom"
      val validColor = if (colorHex.length in 4..9 && colorHex.startsWith("#")) colorHex else "#14534B"
      val docRef = db.collection("users").document(uid).collection("categories").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "name" to cleanName,
            "colorHex" to validColor,
            "iconKey" to validIcon,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteCategory(categoryId: String): Result<Unit> {
    var docPath = "users/unknown/categories/$categoryId"
    return try {
      val uid = requireUserId()
      require(categoryId.isNotBlank())
      val docRef = db.collection("users").document(uid).collection("categories").document(categoryId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun savePlan(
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
  ): Result<String> {
    var docPath = "users/unknown/plans"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim().take(120)
      require(cleanTitle.isNotEmpty()) { "Plan title is required." }
      require(dateKey.length == 10) { "Invalid date key." }
      val cleanStart = if (startTime.length == 5) startTime else "09:00"
      val validDuration = durationMinutes.coerceIn(5L, 480L)
      val validReminder = reminderMinutesBefore.coerceIn(0L, 1440L)

      val collectionRef = db.collection("users").document(uid).collection("plans")
      val docRef =
        if (!existingId.isNullOrBlank()) collectionRef.document(existingId) else collectionRef.document()
      docPath = docRef.path

      if (existingId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "title" to cleanTitle,
              "notes" to notes.trim().take(500),
              "dateKey" to dateKey,
              "startTime" to cleanStart,
              "durationMinutes" to validDuration,
              "categoryId" to category.id.ifBlank { "default" },
              "categoryName" to category.name.ifBlank { "Lecture" }.take(40),
              "categoryColorHex" to category.colorHex.ifBlank { "#14534B" }.take(9),
              "classSection" to classSection.trim().take(60),
              "planType" to planType.name,
              "status" to status.name,
              "reminderEnabled" to reminderEnabled,
              "reminderMinutesBefore" to validReminder,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "title" to cleanTitle,
              "notes" to notes.trim().take(500),
              "dateKey" to dateKey,
              "startTime" to cleanStart,
              "durationMinutes" to validDuration,
              "categoryId" to category.id.ifBlank { "default" },
              "categoryName" to category.name.ifBlank { "Lecture" }.take(40),
              "categoryColorHex" to category.colorHex.ifBlank { "#14534B" }.take(9),
              "classSection" to classSection.trim().take(60),
              "planType" to planType.name,
              "status" to status.name,
              "reminderEnabled" to reminderEnabled,
              "reminderMinutesBefore" to validReminder,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updatePlanStatus(planId: String, status: PlanStatus): Result<Unit> {
    var docPath = "users/unknown/plans/$planId"
    return try {
      val uid = requireUserId()
      require(planId.isNotBlank())
      val docRef = db.collection("users").document(uid).collection("plans").document(planId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "status" to status.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deletePlan(planId: String): Result<Unit> {
    var docPath = "users/unknown/plans/$planId"
    return try {
      val uid = requireUserId()
      require(planId.isNotBlank())
      val docRef = db.collection("users").document(uid).collection("plans").document(planId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveStudent(
    existingId: String?,
    fullName: String,
    rollNumber: String,
    classSection: String,
    parentName: String,
    mobileNumber: String,
    notes: String,
  ): Result<Unit> {
    var docPath = "users/unknown/students"
    return try {
      val uid = requireUserId()
      val cleanName = fullName.trim().take(80)
      val cleanRoll = rollNumber.trim().take(30)
      val cleanSection = classSection.trim().take(60)
      require(cleanName.isNotEmpty() && cleanRoll.isNotEmpty() && cleanSection.isNotEmpty()) {
        "Student name, roll number, and class section are required."
      }
      val collectionRef = db.collection("users").document(uid).collection("students")
      val docRef =
        if (!existingId.isNullOrBlank()) collectionRef.document(existingId) else collectionRef.document()
      docPath = docRef.path

      if (existingId.isNullOrBlank()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "fullName" to cleanName,
              "rollNumber" to cleanRoll,
              "classSection" to cleanSection,
              "parentName" to parentName.trim().take(80),
              "mobileNumber" to mobileNumber.trim().take(25),
              "notes" to notes.trim().take(300),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "fullName" to cleanName,
              "rollNumber" to cleanRoll,
              "classSection" to cleanSection,
              "parentName" to parentName.trim().take(80),
              "mobileNumber" to mobileNumber.trim().take(25),
              "notes" to notes.trim().take(300),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteStudent(studentId: String): Result<Unit> {
    var docPath = "users/unknown/students/$studentId"
    return try {
      val uid = requireUserId()
      require(studentId.isNotBlank())
      val docRef = db.collection("users").document(uid).collection("students").document(studentId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun upsertAttendance(
    student: Student,
    dateKey: String,
    status: AttendanceStatus,
    remark: String = "",
  ): Result<Unit> {
    val recordId = "${dateKey}_${student.id}"
    var docPath = "users/unknown/attendance/$recordId"
    return try {
      val uid = requireUserId()
      require(student.id.isNotBlank() && dateKey.length == 10)
      val docRef = db.collection("users").document(uid).collection("attendance").document(recordId)
      docPath = docRef.path
      val existing = docRef.get().await()
      if (!existing.exists()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "studentId" to student.id,
              "studentName" to student.fullName.take(80),
              "classSection" to student.classSection.take(60),
              "dateKey" to dateKey,
              "status" to status.name,
              "remark" to remark.trim().take(200),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "studentName" to student.fullName.take(80),
              "classSection" to student.classSection.take(60),
              "status" to status.name,
              "remark" to remark.trim().take(200),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun addAssessment(
    title: String,
    classSection: String,
    dateKey: String,
    maxScore: Long,
    categoryName: String,
  ): Result<String> {
    var docPath = "users/unknown/assessments"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim().take(100)
      val cleanSection = classSection.trim().take(60)
      require(cleanTitle.isNotEmpty() && cleanSection.isNotEmpty()) {
        "Assessment title and class section are required."
      }
      val validMax = maxScore.coerceIn(1L, 1000L)
      val docRef = db.collection("users").document(uid).collection("assessments").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "title" to cleanTitle,
            "classSection" to cleanSection,
            "dateKey" to dateKey,
            "maxScore" to validMax,
            "categoryName" to categoryName.trim().ifEmpty { "Quiz" }.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun upsertGrade(
    assessment: Assessment,
    student: Student,
    score: Double,
    feedback: String,
  ): Result<Unit> {
    val gradeId = "${assessment.id}_${student.id}"
    var docPath = "users/unknown/grades/$gradeId"
    return try {
      val uid = requireUserId()
      val boundedScore = score.coerceIn(0.0, assessment.maxScore.toDouble())
      val docRef = db.collection("users").document(uid).collection("grades").document(gradeId)
      docPath = docRef.path
      val existing = docRef.get().await()
      if (!existing.exists()) {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "assessmentId" to assessment.id,
              "assessmentTitle" to assessment.title.take(100),
              "studentId" to student.id,
              "studentName" to student.fullName.take(80),
              "classSection" to student.classSection.take(60),
              "score" to boundedScore,
              "maxScore" to assessment.maxScore,
              "feedback" to feedback.trim().take(300),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "assessmentTitle" to assessment.title.take(100),
              "studentName" to student.fullName.take(80),
              "classSection" to student.classSection.take(60),
              "score" to boundedScore,
              "maxScore" to assessment.maxScore,
              "feedback" to feedback.trim().take(300),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createNotificationLog(
    studentId: String,
    studentName: String,
    recipientPhone: String,
    channel: NotificationChannel,
    message: String,
    scheduledAtMillis: Long,
    status: NotificationLogStatus,
  ): Result<String> {
    var docPath = "users/unknown/notifications"
    return try {
      val uid = requireUserId()
      val cleanMsg = message.trim().take(600)
      val cleanName = studentName.trim().ifEmpty { "Student Update" }.take(80)
      require(cleanMsg.isNotEmpty()) { "Notification message cannot be empty." }
      val docRef = db.collection("users").document(uid).collection("notifications").document()
      docPath = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "studentId" to studentId.take(128),
            "studentName" to cleanName,
            "recipientPhone" to recipientPhone.trim().take(25),
            "channel" to channel.name,
            "message" to cleanMsg,
            "scheduledAtMillis" to scheduledAtMillis.coerceAtLeast(0L),
            "status" to status.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun markNotificationLogStatus(
    notificationId: String,
    newStatus: NotificationLogStatus,
  ): Result<Unit> {
    var docPath = "users/unknown/notifications/$notificationId"
    return try {
      val uid = requireUserId()
      require(notificationId.isNotBlank())
      val docRef =
        db.collection("users").document(uid).collection("notifications").document(notificationId)
      docPath = docRef.path
      docRef
        .update(
          mapOf(
            "status" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteNotificationLog(notificationId: String): Result<Unit> {
    var docPath = "users/unknown/notifications/$notificationId"
    return try {
      val uid = requireUserId()
      require(notificationId.isNotBlank())
      val docRef =
        db.collection("users").document(uid).collection("notifications").document(notificationId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }
}
