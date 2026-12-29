package pt.condominio.app

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import pt.condominio.app.notifications.Notifications
import pt.condominio.app.notifications.Reminders

class CondominioApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(this)
        Notifications.createChannel(this)
        Reminders.schedule(this)
    }
}
