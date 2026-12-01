package com.example.core

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.GymMember
import com.example.data.model.formatCurrency
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object NotificationHelper {
    private const val CHANNEL_ID = "ironpulse_transactions"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_transactions),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_transactions_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showOwnerAlert(
        context: Context,
        title: String,
        message: String,
        notificationId: Int = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
    ) {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return
        try {
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun launchEmailComposer(context: Context, recipientEmail: String, subject: String, body: String): Boolean {
        return try {
            val uri = Uri.parse(
                "mailto:${Uri.encode(recipientEmail)}?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}"
            )
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun launchWhatsAppUpiReminder(
        context: Context,
        member: GymMember,
        upiId: String,
        gymName: String,
        currencySymbol: String,
        dueAmountCents: Long = member.monthlyFeeCents
    ): Boolean {
        val expiryFmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            .format(Date(if (member.expiryEpochMs > 0L) member.expiryEpochMs else System.currentTimeMillis()))
        val amountFormatted = formatCurrency(dueAmountCents, currencySymbol)
        val amountNumber = String.format(Locale.US, "%.2f", dueAmountCents / 100.0)
        val cleanUpi = upiId.trim()
        val upiLine = if (cleanUpi.isNotEmpty()) {
            val upiDeepLink = "upi://pay?pa=${Uri.encode(cleanUpi)}&pn=${Uri.encode(gymName)}&am=$amountNumber&cu=INR"
            "\n\nPay easily via UPI ID: $cleanUpi\nUPI Link: $upiDeepLink"
        } else {
            ""
        }
        val message = "Hello ${member.fullName}, reminder from $gymName: your ${member.planName} membership expires on $expiryFmt. Please clear your pending fee of $amountFormatted to stay active.$upiLine"

        val digits = member.phone.filter { it.isDigit() }
        val waUrl = if (digits.isNotEmpty()) {
            "https://wa.me/$digits?text=${Uri.encode(message)}"
        } else {
            "https://wa.me/?text=${Uri.encode(message)}"
        }

        return try {
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(viewIntent)
            true
        } catch (_: Exception) {
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Send WhatsApp Reminder").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun launchWhatsAppCustomMessage(
        context: Context,
        phone: String,
        message: String
    ): Boolean {
        val digits = phone.filter { it.isDigit() }
        val waUrl = if (digits.isNotEmpty()) {
            "https://wa.me/$digits?text=${Uri.encode(message)}"
        } else {
            "https://wa.me/?text=${Uri.encode(message)}"
        }
        return try {
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(viewIntent)
            true
        } catch (_: Exception) {
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, message)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Send Customer Message").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openUrl(context: Context, url: String): Boolean {
        if (url.isBlank()) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
