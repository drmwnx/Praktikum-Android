package com.moneytrack.core.notifications

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.moneytrack.MainActivity
import com.moneytrack.core.database.DatabaseProvider
import com.moneytrack.core.database.tables.BillRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Pengingat tagihan H-1 dan hari H pukul 09.00 memakai AlarmManager.
 * Alarm tidak "exact" (bisa mundur beberapa menit), jadi tidak butuh izin khusus.
 */
object BillReminders {
    private const val CHANNEL = "moneytrack_bills"

    /** Batalkan semua jadwal lama lalu pasang ulang untuk tagihan yang belum lunas. */
    fun sync(context: Context, rows: List<BillRow>) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val prefs = context.getSharedPreferences("bill_reminders", Context.MODE_PRIVATE)
        prefs.getStringSet("keys", emptySet()).orEmpty().forEach { alarms.cancel(pending(context, it, "", "")) }

        val keys = mutableSetOf<String>()
        val now = System.currentTimeMillis()
        rows.filterNot { it.paid }.forEach { row ->
            listOf(1, 0).forEach { daysBefore ->
                val time = Calendar.getInstance().apply {
                    timeInMillis = row.bill.dueDate
                    add(Calendar.DAY_OF_MONTH, -daysBefore)
                    set(Calendar.HOUR_OF_DAY, 9)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }.timeInMillis
                if (time > now) {
                    val key = "moneytrack://bill/${row.bill.id}/$daysBefore"
                    val text = row.bill.title + if (daysBefore == 1) " jatuh tempo besok" else " jatuh tempo hari ini"
                    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pending(context, key, "Pengingat tagihan", text))
                    keys.add(key)
                }
            }
        }
        prefs.edit().putStringSet("keys", keys).apply()
    }

    /** Data URI membuat tiap PendingIntent unik (tanpa risiko tabrakan hash). */
    private fun pending(context: Context, key: String, title: String, text: String): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0,
            Intent(context, BillReminderReceiver::class.java)
                .setData(Uri.parse(key))
                .putExtra("title", title)
                .putExtra("text", text),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun show(context: Context, id: Int, title: String, text: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Tagihan MoneyTrack", NotificationManager.IMPORTANCE_HIGH)
            )
            Notification.Builder(context, CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        manager.notify(
            id,
            builder.setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title).setContentText(text)
                .setContentIntent(open).setAutoCancel(true)
                .build()
        )
    }
}

class BillReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        BillReminders.show(
            context, intent.dataString.hashCode(),
            intent.getStringExtra("title").orEmpty(), intent.getStringExtra("text").orEmpty()
        )
    }
}

/** Alarm hilang saat HP restart / app diperbarui, jadi dipasang ulang. */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                BillReminders.sync(context, DatabaseProvider.get(context).obligationDao().watchAllBills().first())
            } finally {
                result.finish()
            }
        }
    }
}
