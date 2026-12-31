package app.glow.ui

import android.Manifest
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
import app.glow.graph

data class AccessState(val usage: Boolean, val overlay: Boolean, val notes: Boolean, val battery: Boolean) {
    val essentials get() = usage && overlay
}

/** Re-read every time the person comes back from Android's settings. */
@Composable
fun rememberAccess(): AccessState {
    val c = LocalContext.current
    fun read() = AccessState(c.graph.device.hasUsageAccess(), c.graph.device.canDrawOver(), NotificationManagerCompat.from(c).areNotificationsEnabled(), c.graph.device.ignoresBatteryLimits())
    var a by remember { mutableStateOf(read()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { a = read() }
    return a
}

private fun Context.open(vararg tries: Intent) {
    for (i in tries) if (runCatching { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess) return
    Toast.makeText(this, "Please open Android Settings and search for it there", Toast.LENGTH_LONG).show()
}

fun openUsageAccess(c: Context) = c.open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:${c.packageName}")), Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
fun openOverlayAccess(c: Context) = c.open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${c.packageName}")), Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))

/** The app's own settings page: the person sets battery use to "Unrestricted" there. We never ask to be exempt with a pop-up. */
fun openAppSettings(c: Context) = c.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}")))

@Composable
fun rememberNotificationAsk(): () -> Unit {
    val c = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (!ok) openAppSettings(c) }
    return { if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else openAppSettings(c) }
}
