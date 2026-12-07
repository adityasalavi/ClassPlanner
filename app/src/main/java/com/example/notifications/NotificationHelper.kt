package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.CalendarContract
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.NotificationChannel as AppDispatchChannel
import com.example.data.PlannerItem

object NotificationHelper {
  const val CHANNEL_ID = "classplan_reminders"
  const val EXTRA_TITLE = "extra_title"
  const val EXTRA_BODY = "extra_body"
  const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
  const val EXTRA_DISPATCH_CHANNEL = "extra_dispatch_channel"
  const val EXTRA_RECIPIENT_PHONE = "extra_recipient_phone"
  const val EXTRA_DISPATCH_MESSAGE = "extra_dispatch_message"

  fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = context.getString(R.string.notification_channel_desc)
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasPostNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun showImmediateNotification(
    context: Context,
    notificationId: Int,
    title: String,
    body: String,
    dispatchChannel: String? = null,
    recipientPhone: String? = null,
    dispatchMessage: String? = null,
  ) {
    ensureNotificationChannel(context)
    if (!hasPostNotificationPermission(context)) return

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (!dispatchMessage.isNullOrBlank()) {
          putExtra(EXTRA_DISPATCH_CHANNEL, dispatchChannel)
          putExtra(EXTRA_RECIPIENT_PHONE, recipientPhone)
          putExtra(EXTRA_DISPATCH_MESSAGE, dispatchMessage)
        }
      }
    val contentPendingIntent =
      PendingIntent.getActivity(
        context,
        notificationId,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val builder =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)

    if (!dispatchMessage.isNullOrBlank() && !recipientPhone.isNullOrBlank()) {
      val actionIntent =
        when (dispatchChannel) {
          AppDispatchChannel.WHATSAPP.name -> buildWhatsAppIntent(recipientPhone, dispatchMessage)
          AppDispatchChannel.SMS.name -> buildSmsIntent(recipientPhone, dispatchMessage)
          else -> null
        }
      if (actionIntent != null) {
        val actionPendingIntent =
          PendingIntent.getActivity(
            context,
            notificationId + 10000,
            actionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
          )
        val label =
          if (dispatchChannel == AppDispatchChannel.WHATSAPP.name) "Send WhatsApp" else "Send SMS"
        builder.addAction(0, label, actionPendingIntent)
      }
    }

    try {
      NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    } catch (_: SecurityException) {
      // Permission was revoked between check and notify
    }
  }

  fun scheduleReminder(
    context: Context,
    requestCode: Int,
    triggerAtMillis: Long,
    title: String,
    body: String,
    dispatchChannel: String? = null,
    recipientPhone: String? = null,
    dispatchMessage: String? = null,
  ) {
    ensureNotificationChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val intent =
      Intent(context, ReminderBroadcastReceiver::class.java).apply {
        putExtra(EXTRA_NOTIFICATION_ID, requestCode)
        putExtra(EXTRA_TITLE, title)
        putExtra(EXTRA_BODY, body)
        putExtra(EXTRA_DISPATCH_CHANNEL, dispatchChannel)
        putExtra(EXTRA_RECIPIENT_PHONE, recipientPhone)
        putExtra(EXTRA_DISPATCH_MESSAGE, dispatchMessage)
      }
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 3_000L)
    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
  }

  fun openCalendarInsert(context: Context, plan: PlannerItem, startMillis: Long): Boolean {
    val endMillis = startMillis + (plan.durationMinutes.coerceAtLeast(15L) * 60_000L)
    val intent =
      Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
        putExtra(CalendarContract.Events.TITLE, "${plan.categoryName}: ${plan.title}")
        putExtra(
          CalendarContract.Events.DESCRIPTION,
          buildString {
            if (plan.classSection.isNotBlank()) append("Class: ${plan.classSection}\n")
            if (plan.notes.isNotBlank()) append(plan.notes)
          },
        )
        if (plan.classSection.isNotBlank()) {
          putExtra(CalendarContract.Events.EVENT_LOCATION, plan.classSection)
        }
      }
    return try {
      context.startActivity(intent)
      true
    } catch (_: Exception) {
      false
    }
  }

  fun buildWhatsAppIntent(phoneNumber: String, message: String): Intent {
    val digits = phoneNumber.filter { it.isDigit() }
    val uri =
      if (digits.isNotBlank()) {
        Uri.parse("https://wa.me/$digits?text=${Uri.encode(message)}")
      } else {
        Uri.parse("https://api.whatsapp.com/send?text=${Uri.encode(message)}")
      }
    return Intent(Intent.ACTION_VIEW, uri).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
  }

  fun buildSmsIntent(phoneNumber: String, message: String): Intent {
    val cleanPhone = phoneNumber.trim()
    return Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(cleanPhone)}")).apply {
      putExtra("sms_body", message)
      flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
  }

  fun launchExternalDispatch(
    context: Context,
    channel: AppDispatchChannel,
    phoneNumber: String,
    message: String,
    studentName: String,
  ): Boolean {
    return when (channel) {
      AppDispatchChannel.WHATSAPP -> {
        try {
          context.startActivity(buildWhatsAppIntent(phoneNumber, message))
          true
        } catch (_: Exception) {
          false
        }
      }
      AppDispatchChannel.SMS -> {
        try {
          context.startActivity(buildSmsIntent(phoneNumber, message))
          true
        } catch (_: Exception) {
          false
        }
      }
      AppDispatchChannel.APP -> {
        showImmediateNotification(
          context = context,
          notificationId = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
          title = "Student Update: $studentName",
          body = message,
        )
        true
      }
    }
  }
}
