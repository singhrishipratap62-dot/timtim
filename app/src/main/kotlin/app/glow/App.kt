package app.glow

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.res.Configuration
import app.glow.data.History
import app.glow.data.Store
import app.glow.device.Device
import app.glow.money.Ads
import app.glow.money.Billing
import app.glow.money.createBilling
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class App : Application() {
    /** Everything long-lived, wired by hand. There is no dependency injection library. */
    class Graph(app: Application) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val store = Store(app)
        val history = History(app)
        val device = Device(app)
        val engine = Engine(store, history, device)
        val billing: Billing = createBilling(app, scope) { pro -> store.update { it.copy(isPro = pro) } }
        val ads = Ads(app, store)
    }

    lateinit var graph: Graph
        private set

    override fun onCreate() {
        super.onCreate()
        theApp = this
        graph = Graph(this)
        nameChannels()
    }

    /** The language can change while we run, and Android keeps the old channel names until told. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        nameChannels()
    }

    private fun nameChannels() {
        getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_GUARD, tr(R.string.channel_guard), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) },
                NotificationChannel(CHANNEL_NEWS, tr(R.string.channel_news), NotificationManager.IMPORTANCE_DEFAULT),
            ),
        )
    }

    companion object {
        const val CHANNEL_GUARD = "guard"
        const val CHANNEL_NEWS = "news"
    }
}

val android.content.Context.graph: App.Graph get() = (applicationContext as App).graph
