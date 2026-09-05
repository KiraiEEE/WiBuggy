package com.kiraieee.wibuggy

import android.app.StatusBarManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.google.android.material.button.MaterialButton

class MainActivity : ComponentActivity() {

    private lateinit var titleText: TextView
    private lateinit var statusText: TextView
    private lateinit var commandText: TextView
    private lateinit var primaryButton: MaterialButton
    private lateinit var secondaryButton: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        titleText = findViewById(R.id.titleText)
        statusText = findViewById(R.id.statusText)
        commandText = findViewById(R.id.commandText)
        primaryButton = findViewById(R.id.primaryButton)
        secondaryButton = findViewById(R.id.secondaryButton)

        commandText.text = WirelessDebugging.grantCommand(this)
        secondaryButton.setOnClickListener { openWirelessDebuggingSettings() }
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun render() {
        if (WirelessDebugging.hasPermission(this)) {
            titleText.setText(R.string.ready_title)
            commandText.visibility = View.GONE
            secondaryButton.visibility = View.VISIBLE

            val canRequestTile = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            when {
                // The tile service reports itself as added, so stop nagging.
                TileState.isAdded(this) -> {
                    statusText.setText(R.string.ready_body)
                    primaryButton.visibility = View.GONE
                }
                // requestAddTileService only exists on Android 13+.
                canRequestTile -> {
                    statusText.setText(R.string.ready_body_no_tile)
                    primaryButton.visibility = View.VISIBLE
                    primaryButton.setText(R.string.action_add_tile)
                    primaryButton.setOnClickListener { requestAddTile() }
                }
                else -> {
                    statusText.setText(R.string.ready_body_add_manually)
                    primaryButton.visibility = View.GONE
                }
            }
        } else {
            titleText.setText(R.string.setup_title)
            statusText.setText(R.string.setup_body)
            commandText.visibility = View.VISIBLE
            secondaryButton.visibility = View.GONE

            primaryButton.visibility = View.VISIBLE
            primaryButton.setText(R.string.action_copy)
            primaryButton.setOnClickListener { copyCommand() }
        }
    }

    private fun copyCommand() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(
            ClipData.newPlainText("adb command", WirelessDebugging.grantCommand(this))
        )
        // Android 13+ shows its own copy confirmation, so don't double up.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
        }
    }

    private fun requestAddTile() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val statusBar = getSystemService(StatusBarManager::class.java) ?: return
        statusBar.requestAddTileService(
            ComponentName(this, WifiDebugTileService::class.java),
            getString(R.string.app_name),
            Icon.createWithResource(this, R.drawable.ic_wibuggy),
            mainExecutor
        ) { result ->
            when {
                result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                    result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> {
                    TileState.setAdded(this, true)
                    Toast.makeText(this, R.string.tile_added, Toast.LENGTH_SHORT).show()
                    render()
                }
                // Every TILE_ADD_REQUEST_ERROR_* value is >= MISMATCHED_PACKAGE; the
                // RESULT_* values below it all mean the dialog was shown and declined.
                result >= StatusBarManager.TILE_ADD_REQUEST_ERROR_MISMATCHED_PACKAGE ->
                    Toast.makeText(this, R.string.tile_add_failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openWirelessDebuggingSettings() {
        try {
            startActivity(WirelessDebugging.settingsIntent(this))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.settings_unavailable, Toast.LENGTH_SHORT).show()
        } catch (e: SecurityException) {
            Toast.makeText(this, R.string.settings_unavailable, Toast.LENGTH_SHORT).show()
        }
    }
}
