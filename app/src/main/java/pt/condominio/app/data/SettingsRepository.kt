package pt.condominio.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

data class Settings(
    val condominio: String = "",
    val fracao: String = "",
    val numeroGaragem: String = "",
    val reminderEnabled: Boolean = true,
    val duplicateWarningEnabled: Boolean = true,
    val lastBackupMillis: Long = 0L,
    val email: String = "",
    val biometricLock: Boolean = false,
    /** Último mês (AAAAMM) em que o lembrete mensal já foi verificado. */
    val lastReminderCheck: Int = 0,
    /** A permissão de notificações já foi pedida (só se pede uma vez por instalação). */
    val notificationPermissionAsked: Boolean = false,
    /** Mostra o módulo "Luz garagem" (painel, leituras). Desligar não apaga dados. */
    val luzGaragemEnabled: Boolean = true,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val CONDOMINIO = stringPreferencesKey("condominio")
        val FRACAO = stringPreferencesKey("fracao")
        val NUMERO_GARAGEM = stringPreferencesKey("numero_garagem")
        val REMINDER = booleanPreferencesKey("reminder_enabled")
        val DUPLICATE = booleanPreferencesKey("duplicate_warning")
        val LAST_BACKUP = longPreferencesKey("last_backup")
        val EMAIL = stringPreferencesKey("email")
        val BIOMETRIC = booleanPreferencesKey("biometric_lock")
        val LAST_REMINDER_CHECK = intPreferencesKey("last_reminder_check")
        val NOTIFICATION_ASKED = booleanPreferencesKey("notification_permission_asked")
        val LUZ_GARAGEM = booleanPreferencesKey("luz_garagem_enabled")
    }

    val settings: Flow<Settings> = context.settingsDataStore.data.map { prefs ->
        Settings(
            condominio = prefs[Keys.CONDOMINIO] ?: "",
            fracao = prefs[Keys.FRACAO] ?: "",
            numeroGaragem = prefs[Keys.NUMERO_GARAGEM] ?: "",
            reminderEnabled = prefs[Keys.REMINDER] ?: true,
            duplicateWarningEnabled = prefs[Keys.DUPLICATE] ?: true,
            lastBackupMillis = prefs[Keys.LAST_BACKUP] ?: 0L,
            email = prefs[Keys.EMAIL] ?: "",
            biometricLock = prefs[Keys.BIOMETRIC] ?: false,
            lastReminderCheck = prefs[Keys.LAST_REMINDER_CHECK] ?: 0,
            notificationPermissionAsked = prefs[Keys.NOTIFICATION_ASKED] ?: false,
            luzGaragemEnabled = prefs[Keys.LUZ_GARAGEM] ?: true,
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun update(transform: (Settings) -> Settings) {
        val new = transform(current())
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.CONDOMINIO] = new.condominio
            prefs[Keys.FRACAO] = new.fracao
            prefs[Keys.NUMERO_GARAGEM] = new.numeroGaragem
            prefs[Keys.REMINDER] = new.reminderEnabled
            prefs[Keys.DUPLICATE] = new.duplicateWarningEnabled
            prefs[Keys.LAST_BACKUP] = new.lastBackupMillis
            prefs[Keys.EMAIL] = new.email
            prefs[Keys.BIOMETRIC] = new.biometricLock
            prefs[Keys.LAST_REMINDER_CHECK] = new.lastReminderCheck
            prefs[Keys.NOTIFICATION_ASKED] = new.notificationPermissionAsked
            prefs[Keys.LUZ_GARAGEM] = new.luzGaragemEnabled
        }
    }
}
