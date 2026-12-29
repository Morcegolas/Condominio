package pt.condominio.app.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import pt.condominio.app.data.SettingsRepository
import pt.condominio.app.data.db.AppDatabase
import pt.condominio.app.domain.reminderPlan
import pt.condominio.app.domain.ym
import java.time.LocalDate

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val settingsRepo = SettingsRepository(context)
        val settings = settingsRepo.current()
        if (!settings.reminderEnabled) return Result.success()

        // Uma verificação por mês, no primeiro run do mês. O WorkManager não é
        // exato (o run do dia 1 pode atrasar para o dia 2 ou 3), por isso não
        // exigimos o dia 1: guardamos o mês já verificado e só repetimos a
        // verificação no mês seguinte.
        val today = LocalDate.now()
        val month = ym(today.year, today.monthValue)
        if (settings.lastReminderCheck == month) return Result.success()

        val payments = AppDatabase.get(context).paymentDao().getAll()
        val message = reminderPlan(today, payments).message()
        if (message != null) {
            Notifications.show(context, message)
        }
        settingsRepo.update { it.copy(lastReminderCheck = month) }
        return Result.success()
    }
}
