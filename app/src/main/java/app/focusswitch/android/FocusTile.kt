package app.focusswitch.android

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class FocusTile : TileService() {
    override fun onStartListening() = render()

    override fun onClick() {
        val change = Runnable {
            FocusState.toggle(this)
            render()
        }
        if (isLocked) unlockAndRun(change) else change.run()
    }

    private fun render() {
        val tile = qsTile ?: return
        val work = FocusState.work(this)
        val ready = FocusState.isConnected(this)
        val mode = FocusState.label(work)
        val status = if (ready) "Focus Switch" else "Accessibility unavailable"
        tile.label = if (Build.VERSION.SDK_INT >= 29 || ready) mode else "$mode · Setup needed"
        if (Build.VERSION.SDK_INT >= 29) tile.subtitle = status
        tile.contentDescription = "$mode. $status"
        tile.state = if (work && ready) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
