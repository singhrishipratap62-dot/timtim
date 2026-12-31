package app.glow.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import app.glow.R
import app.glow.theApp
import app.glow.core.RestrictedSettings
import app.glow.graph
import app.glow.service.FeedService
import app.glow.tr

data class AccessState(val usage: Boolean, val overlay: Boolean, val notes: Boolean, val battery: Boolean, val showRestrictedHelp: Boolean) {
    val essentials get() = usage && overlay
}

/** Set when we send the person to one of Android's two access pages. Kept for as long as the app runs. */
private var sentToSettings = false

/** Re-read every time the person comes back from Android's settings. */
@Composable
fun rememberAccess(): AccessState {
    val c = LocalContext.current
    fun read(): AccessState {
        val device = c.graph.device
        val usage = device.hasUsageAccess()
        val overlay = device.canDrawOver()
        return AccessState(
            usage, overlay, NotificationManagerCompat.from(c).areNotificationsEnabled(), device.ignoresBatteryLimits(),
            RestrictedSettings.showHelp(Build.VERSION.SDK_INT, device.installer(), sentToSettings, usage && overlay),
        )
    }
    var a by remember { mutableStateOf(read()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { a = read() }
    return a
}

/** [on] is Android's switch for our accessibility service. */
data class FeedAccess(val on: Boolean, val showRestrictedHelp: Boolean)

@Composable
fun rememberFeedAccess(): FeedAccess {
    val c = LocalContext.current
    fun read() = c.graph.device.let { d -> val on = d.feedServiceOn(); FeedAccess(on, RestrictedSettings.showHelp(Build.VERSION.SDK_INT, d.installer(), sentToSettings, on)) }
    var a by remember { mutableStateOf(read()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { a = read() }
    return a
}

private fun Context.open(vararg tries: Intent) {
    for (i in tries) if (runCatching { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
    Toast.makeText(this, tr(R.string.settings_not_found), Toast.LENGTH_LONG).show()
}

private fun Context.openAccess(vararg tries: Intent) {
    sentToSettings = true
    open(*tries)
}

fun openUsageAccess(c: Context) = c.openAccess(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:${c.packageName}")), Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
fun openOverlayAccess(c: Context) = c.openAccess(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${c.packageName}")), Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))

/** Call only after the person agreed to the notice in [Feeds]. Google Play requires that order. */
fun openFeedAccess(c: Context) {
    val me = ComponentName(c, FeedService::class.java).flattenToString()
    // Some phones scroll to our row and light it up when these are set; the others ignore them
    val list = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).putExtra(":settings:fragment_args_key", me)
        .putExtra(":settings:show_fragment_args", android.os.Bundle().apply { putString(":settings:fragment_args_key", me) })
    c.openAccess(list, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
}

/** Android 13 and up keep a language per app. Before that the app follows the phone. */
fun canPickLanguage(): Boolean = Build.VERSION.SDK_INT >= 33 && theApp.resources.getBoolean(R.bool.more_languages)
fun openLanguage(c: Context) {
    if (Build.VERSION.SDK_INT >= 33) c.open(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.parse("package:${c.packageName}")))
}

/** The app's own settings page: the person sets battery use to "Unrestricted" there. We never ask to be exempt with a pop-up. */
fun openAppSettings(c: Context) = c.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}")))

@Composable
fun rememberNotificationAsk(): () -> Unit {
    val c = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (!ok) openAppSettings(c) }
    return { if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else openAppSettings(c) }
}
