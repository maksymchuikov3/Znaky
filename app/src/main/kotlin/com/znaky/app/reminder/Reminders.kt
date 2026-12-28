package com.znaky.app.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.znaky.app.MainActivity
import com.znaky.app.R
import com.znaky.core.domain.reminder.ReminderScheduler
import com.znaky.core.domain.reminder.scheduleSaved
import com.znaky.core.domain.reminder.scheduleSavedDaily
import com.znaky.core.domain.reminder.scheduleSavedEvening
import com.znaky.core.domain.repository.ProgressRepository
import com.znaky.core.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One alarm at a time: the receiver sets the next day's one. A repeating alarm may come hours late, this one comes
 * within ten minutes of the chosen time without the exact-alarm permission.
 */
@Singleton
class AlarmReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : ReminderScheduler {
    override fun schedule(minuteOfDay: Int?) = set(REQUEST_CODE, minuteOfDay, evening = false)

    override fun scheduleEvening(minuteOfDay: Int?) = set(EVENING_CODE, minuteOfDay, evening = true)

    private fun set(code: Int, minuteOfDay: Int?, evening: Boolean) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = PendingIntent.getBroadcast(
            context,
            code,
            Intent(context, ReminderReceiver::class.java).putExtra(ReminderReceiver.EXTRA_EVENING, evening),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarms.cancel(intent)
        if (minuteOfDay == null) return
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minuteOfDay / 60)
            set(Calendar.MINUTE, minuteOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        alarms.setWindow(AlarmManager.RTC_WAKEUP, next.timeInMillis, WINDOW_MILLIS, intent)
    }

    private companion object {
        const val REQUEST_CODE = 19
        const val EVENING_CODE = 20

        /** The shortest window Android 12 and later allow. */
        const val WINDOW_MILLIS = 10 * 60 * 1000L
    }
}

/**
 * Shows the reminder notification on the chosen days of the week; tapping it opens the app.
 * Three days before the exam the text says so, when the learner asked for it.
 * The evening one comes only when the chosen course has mistakes to go over.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val evening = intent.getBooleanExtra(EXTRA_EVENING, false)
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, ReminderEntryPoint::class.java)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = entry.settings()
                // The next alarm first: it has to be there whatever today's reminder does. Only this one: the other
                // reminder may be due within its own window right now and would be moved to tomorrow.
                if (evening) entry.scheduler().scheduleSavedEvening(settings) else entry.scheduler().scheduleSavedDaily(settings)
                if (Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    return@launch
                }
                val today = LocalDate.now()
                val dayBit = 1 shl (today.dayOfWeek.value - 1)
                if ((settings.reminderDays.first() and dayBit) == 0) return@launch
                // The boat course has no whole exam and no repetition of questions.
                val water = settings.licenseCategory.first().isWater
                if (water && evening) return@launch
                if (evening && entry.progress().observeMistakes().first().isEmpty()) return@launch
                val examDate = settings.examDate.first().takeIf { !water }
                val examSoon = !evening && settings.examAlert.first() && examDate != null && examDate - today.toEpochDay() == 3L
                val (title, text) = when {
                    examSoon -> "Іспит у ТСЦ через 3 дні 🏁" to "Час для пробних іспитів. До іспиту залишилося небагато."
                    water -> "Зелене світло для 10 хвилин 🚦" to "Час для наступного уроку курсу судноводія."
                    evening -> "Вечірній повтор помилок 🌙" to "П’ять хвилин на питання, де були помилки."
                    else -> "Зелене світло для 10 хвилин 🚦" to "Кілька питань чекають на повтор. Поїхали?"
                }
                notify(context, title, text, if (evening) NOTIFICATION_ID + 1 else NOTIFICATION_ID)
            } finally {
                pending.finish()
            }
        }
    }

    private fun notify(context: Context, title: String, text: String, id: Int) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Нагадування", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(id, notification)
    }

    companion object {
        const val EXTRA_EVENING = "evening"
        private const val CHANNEL = "reminders"
        private const val NOTIFICATION_ID = 19
    }
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderEntryPoint {
    fun settings(): SettingsRepository
    fun scheduler(): ReminderScheduler
    fun progress(): ProgressRepository
}

/** Alarms are cleared on reboot; this puts the reminders back. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, ReminderEntryPoint::class.java)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                entry.scheduler().scheduleSaved(entry.settings())
            } finally {
                pending.finish()
            }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ReminderModule {
    @Binds
    abstract fun bindReminderScheduler(impl: AlarmReminderScheduler): ReminderScheduler
}
