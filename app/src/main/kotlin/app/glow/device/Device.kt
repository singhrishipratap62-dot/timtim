package app.glow.device

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.provider.Telephony
import android.telecom.TelecomManager
import androidx.core.graphics.drawable.toBitmap
import app.glow.core.Stamp
import app.glow.core.UsageEvent
import app.glow.core.UsageEventType
import app.glow.service.FeedService

data class InstalledApp(val packageName: String, val label: String)

/** Everything read from Android. Nothing here leaves the phone. */
class Device(private val context: Context) {
    private val usage = context.getSystemService(UsageStatsManager::class.java)
    private val pm: PackageManager = context.packageManager

    fun stamp() = Stamp(System.currentTimeMillis(), SystemClock.elapsedRealtime(), Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0))

    val screenOn: Boolean get() = context.getSystemService(PowerManager::class.java).isInteractive

    fun hasUsageAccess(): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION") // the replacement needs API 29
        val mode = ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            context.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) == PackageManager.PERMISSION_GRANTED
        } else mode == AppOpsManager.MODE_ALLOWED
    }

    fun canDrawOver(): Boolean = Settings.canDrawOverlays(context)

    /** Whether the person turned on our accessibility service, which only covers short-video feeds. */
    fun feedServiceOn(): Boolean {
        val me = ComponentName(context, FeedService::class.java)
        return Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
            .split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    fun installed(pkg: String): Boolean = pm.getLaunchIntentForPackage(pkg) != null

    /** Which app installed us: the Play Store, a browser, a file manager, or null when Android doesn't know. */
    fun installer(): String? = runCatching {
        if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(context.packageName).installingPackageName
        else @Suppress("DEPRECATION") pm.getInstallerPackageName(context.packageName)
    }.getOrNull()

    fun ignoresBatteryLimits(): Boolean = context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    fun events(fromMs: Long, toMs: Long): List<UsageEvent> {
        val raw = runCatching { usage.queryEvents(fromMs, toMs) }.getOrNull() ?: return emptyList()
        val out = ArrayList<UsageEvent>()
        val e = UsageEvents.Event()
        while (raw.getNextEvent(e)) {
            @Suppress("DEPRECATION") // same values as ACTIVITY_RESUMED / ACTIVITY_PAUSED, which need API 29
            val type = when (e.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> UsageEventType.RESUMED
                UsageEvents.Event.MOVE_TO_BACKGROUND -> UsageEventType.PAUSED
                SCREEN_NON_INTERACTIVE, DEVICE_SHUTDOWN -> UsageEventType.SCREEN_OFF
                else -> null
            } ?: continue
            out += UsageEvent(e.timeStamp, e.packageName.orEmpty(), type)
        }
        return out
    }

    /**
     * Never blocked whatever was chosen: calls, messages, settings, the home screen, payments.
     * Someone must always be able to phone, pay and change their mind.
     */
    fun neverBlock(): Set<String> {
        val out = hashSetOf(context.packageName, "com.android.settings", "com.android.systemui", "com.google.android.permissioncontroller", "com.android.permissioncontroller", "com.android.vending")
        runCatching { context.getSystemService(TelecomManager::class.java).defaultDialerPackage }.getOrNull()?.let { out += it }
        runCatching { Telephony.Sms.getDefaultSmsPackage(context) }.getOrNull()?.let { out += it }
        fun add(i: Intent) = pm.queryIntentActivities(i, 0).forEach { out += it.activityInfo.packageName }
        add(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
        add(Intent(Intent.ACTION_DIAL))
        add(Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay")))
        // Chat apps can also take UPI payments. They are a real source of scrolling, so they stay choosable.
        out -= CHOOSABLE_ANYWAY
        return out
    }

    fun apps(): List<InstalledApp> {
        val blocked = neverBlock()
        return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .filter { it.packageName !in blocked }
            .distinctBy { it.packageName }
            .sortedWith(compareBy({ SUGGESTED.indexOf(it.packageName).let { i -> if (i < 0) SUGGESTED.size else i } }, { it.label.lowercase() }))
    }

    fun label(pkg: String): String = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)

    fun icon(pkg: String, px: Int): Bitmap? = runCatching { pm.getApplicationIcon(pkg).toBitmap(px, px) }.getOrNull()

    companion object {
        private const val SCREEN_NON_INTERACTIVE = 16
        private const val DEVICE_SHUTDOWN = 26
        private val CHOOSABLE_ANYWAY = setOf("com.whatsapp", "com.whatsapp.w4b")

        /** Shown first in the picker. */
        val SUGGESTED = listOf(
            "com.instagram.android", "com.google.android.youtube", "com.snapchat.android", "com.facebook.katana",
            "com.twitter.android", "com.reddit.frontpage", "com.whatsapp", "org.telegram.messenger", "com.netflix.mediaclient",
            "in.startv.hotstar", "com.sharechat.android", "in.mohalla.video", "com.dts.freefireth", "com.pubg.imobile",
        )
    }
}
