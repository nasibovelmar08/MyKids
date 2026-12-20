package az.elmnas.mykids

import android.app.Application
import android.net.Uri
import az.elmnas.mykids.data.KidsDatabase
import az.elmnas.mykids.data.Repository
import az.elmnas.mykids.data.Settings
import az.elmnas.mykids.notify.Reminders
import az.elmnas.mykids.security.AppLock
import kotlinx.coroutines.flow.MutableStateFlow

/** Ручной DI, как в MyWallet. */
class KidsApp : Application() {
    val settings: Settings by lazy { Settings(this) }
    val db: KidsDatabase by lazy { KidsDatabase.create(this) }
    val repository: Repository by lazy { Repository(this, db) }
    val lock: AppLock by lazy { AppLock(settings) }

    /** Файл бэкапа, открытый из другого приложения (WhatsApp, Telegram): ждёт подтверждения восстановления. */
    val incomingBackup = MutableStateFlow<Uri?>(null)

    override fun onCreate() {
        super.onCreate()
        Reminders.createChannel(this)
    }
}
