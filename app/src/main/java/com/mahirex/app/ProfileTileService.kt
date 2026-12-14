package com.mahirex.app

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick Settings tile: opens the "Phone profile & region" page. Additive - no existing component is touched. */
class ProfileTileService : TileService() {
    override fun onStartListening() {
        val t = qsTile ?: return
        t.state = Tile.STATE_INACTIVE
        t.label = getString(R.string.tile_profile)
        t.updateTile()
    }

    @Suppress("DEPRECATION")
    override fun onClick() {
        // reuses the app's existing "open a page" intent (HomeWidgets.ACTION_OPEN + dest)
        val i = Intent(this, MainActivity::class.java).apply {
            action = HomeWidgets.ACTION_OPEN
            putExtra(HomeWidgets.EXTRA_DEST, "profile")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            startActivityAndCollapse(i)
        }
    }
}
