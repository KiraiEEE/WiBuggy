package com.kiraieee.wibuggy

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings

/**
 * Everything the app knows about the hidden `adb_wifi_enabled` global setting.
 *
 * Writing it needs WRITE_SECURE_SETTINGS, which can only be granted over adb.
 */
object WirelessDebugging {

    private const val SETTING = "adb_wifi_enabled"

    /** Notifies when wireless debugging is toggled from anywhere, not just this app. */
    val uri: Uri = Settings.Global.getUriFor(SETTING)

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    fun isEnabled(context: Context): Boolean =
        Settings.Global.getInt(context.contentResolver, SETTING, 0) == 1

    /** @return true if the write went through. */
    fun setEnabled(context: Context, enabled: Boolean): Boolean = try {
        Settings.Global.putInt(context.contentResolver, SETTING, if (enabled) 1 else 0)
    } catch (e: SecurityException) {
        false
    }

    fun grantCommand(context: Context): String =
        "adb shell pm grant ${context.packageName} " +
            "android.permission.WRITE_SECURE_SETTINGS"

    /**
     * Best available route to the wireless debugging screen. The dedicated screen is
     * not part of the public SDK and OEMs move or drop it, so this walks a list of
     * candidates and falls back to Developer options, then to Settings itself.
     */
    fun settingsIntent(context: Context): Intent {
        val pm = context.packageManager
        val candidates = listOf(
            Intent("android.settings.WIRELESS_DEBUGGING_SETTINGS"),
            Intent().setComponent(
                ComponentName(
                    "com.android.settings",
                    "com.android.settings.Settings\$WirelessDebuggingActivity"
                )
            ),
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
        )
        return candidates.firstOrNull { pm.resolveActivity(it, 0) != null }
            ?: Intent(Settings.ACTION_SETTINGS)
    }
}
