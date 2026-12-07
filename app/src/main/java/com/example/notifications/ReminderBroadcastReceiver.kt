package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderBroadcastReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val id = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, 1001)
    val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "ClassPlan Reminder"
    val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY) ?: "You have an upcoming class plan."
    val dispatchChannel = intent.getStringExtra(NotificationHelper.EXTRA_DISPATCH_CHANNEL)
    val recipientPhone = intent.getStringExtra(NotificationHelper.EXTRA_RECIPIENT_PHONE)
    val dispatchMessage = intent.getStringExtra(NotificationHelper.EXTRA_DISPATCH_MESSAGE)

    NotificationHelper.showImmediateNotification(
      context = context,
      notificationId = id,
      title = title,
      body = body,
      dispatchChannel = dispatchChannel,
      recipientPhone = recipientPhone,
      dispatchMessage = dispatchMessage,
    )
  }
}
