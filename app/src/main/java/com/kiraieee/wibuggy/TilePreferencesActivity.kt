package com.kiraieee.wibuggy

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity

/**
 * Handles a long-press on the Quick Settings tile: straight to the wireless
 * debugging screen, or to the setup screen if the permission is still missing.
 */
class TilePreferencesActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val target = if (WirelessDebugging.hasPermission(this)) {
            WirelessDebugging.settingsIntent(this)
        } else {
            Intent(this, MainActivity::class.java)
        }

        try {
            startActivity(target)
        } catch (e: ActivityNotFoundException) {
            openFallback()
        } catch (e: SecurityException) {
            // The explicit Settings component exists but is not exported here.
            openFallback()
        }

        finish()
    }

    private fun openFallback() {
        try {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.settings_unavailable, Toast.LENGTH_SHORT).show()
        }
    }
}
