package com.kiraieee.wibuggy

import android.app.PendingIntent
import android.content.Intent
import android.database.ContentObserver
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class WifiDebugTileService : TileService() {

    /** Keeps the tile honest when something else flips the setting. */
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = updateTile()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        TileState.setAdded(this, true)
        updateTile()
    }

    override fun onTileRemoved() {
        TileState.setAdded(this, false)
        super.onTileRemoved()
    }

    override fun onStartListening() {
        super.onStartListening()
        // Listening at all means the tile is on the user's list, which also
        // catches tiles added before the app started tracking this.
        TileState.setAdded(this, true)
        contentResolver.registerContentObserver(WirelessDebugging.uri, false, observer)
        updateTile()
    }

    override fun onStopListening() {
        contentResolver.unregisterContentObserver(observer)
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        if (!WirelessDebugging.hasPermission(this)) {
            // Nothing to toggle yet - send the user to the setup screen instead.
            launch(Intent(this, MainActivity::class.java))
            return
        }
        WirelessDebugging.setEnabled(this, !WirelessDebugging.isEnabled(this))
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        val granted = WirelessDebugging.hasPermission(this)
        val enabled = granted && WirelessDebugging.isEnabled(this)

        val subtitle = getString(
            when {
                !granted -> R.string.tile_setup
                enabled -> R.string.tile_on
                else -> R.string.tile_off
            }
        )

        tile.icon = Icon.createWithResource(this, R.drawable.ic_wibuggy)
        tile.label = getString(R.string.app_name)
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = subtitle
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tile.stateDescription = subtitle
        }

        tile.updateTile()
    }

    private fun launch(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        unlockAndRun {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // startActivityAndCollapse(Intent) throws on API 34+.
                val pending = PendingIntent.getActivity(
                    this, 0, intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                startActivityAndCollapse(pending)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
    }
}
