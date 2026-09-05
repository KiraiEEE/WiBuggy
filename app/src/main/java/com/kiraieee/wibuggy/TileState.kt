package com.kiraieee.wibuggy

import android.content.Context

/**
 * Whether the Quick Settings tile is currently on the user's tile list.
 *
 * There is no API to ask SystemUI this, so the tile itself records it:
 * onTileAdded fires when it is added, onStartListening whenever it is visible
 * in the shade (which covers tiles added before this app knew to track it),
 * and onTileRemoved when it goes away.
 */
object TileState {

    private const val PREFS = "wibuggy"
    private const val KEY_ADDED = "tile_added"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isAdded(context: Context): Boolean = prefs(context).getBoolean(KEY_ADDED, false)

    fun setAdded(context: Context, added: Boolean) {
        prefs(context).edit().putBoolean(KEY_ADDED, added).apply()
    }
}
