package com.local.gesturerestorer;

import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

import com.local.gesturerestorer.core.GestureHelper;
import com.local.gesturerestorer.core.GesturePrefs;

public class GestureTileService extends TileService {
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    public void onTileAdded() {
        super.onTileAdded();
        GesturePrefs.setTileAdded(this, true);
        updateTileState();
    }

    @Override
    public void onTileRemoved() {
        super.onTileRemoved();
        GesturePrefs.setTileAdded(this, false);
    }

    @Override
    public void onStartListening() {
        super.onStartListening();
        GesturePrefs.setTileAdded(this, true);
        updateTileState();
    }

    @Override
    public void onClick() {
        super.onClick();
        GestureHelper.Status st = GestureHelper.readStatus(this);
        if (!st.hasPermission) {
            Toast.makeText(getApplicationContext(), "Open Glide -> Settings -> Nav Bar Permission", Toast.LENGTH_SHORT).show();
        } else if (st.gesturesRunning()) {
            GestureHelper.disableGestures(this);
            Toast.makeText(getApplicationContext(), "Glide paused · 3-button nav restored", Toast.LENGTH_SHORT).show();
        } else {
            GestureHelper.applyIfNeeded(this, "tile");
            GestureHelper.syncPeriodicJob(this);
            Toast.makeText(getApplicationContext(), "Glide gestures enabled", Toast.LENGTH_SHORT).show();
        }
        updateTileState();
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                updateTileState();
            }
        }, 450L);
    }

    private void updateTileState() {
        Tile tile = getQsTile();
        if (tile == null) return;
        GestureHelper.Status st = GestureHelper.readStatus(this);
        if (!st.hasPermission) {
            tile.setState(Tile.STATE_INACTIVE);
            if (Build.VERSION.SDK_INT >= 29) tile.setSubtitle("Needs permission");
        } else if (st.gesturesRunning()) {
            tile.setState(Tile.STATE_ACTIVE);
            if (Build.VERSION.SDK_INT >= 29) tile.setSubtitle("Active");
        } else if (st.serviceInA11y && !st.serviceRunning) {
            tile.setState(Tile.STATE_INACTIVE);
            if (Build.VERSION.SDK_INT >= 29) tile.setSubtitle("Paused · Tap to fix");
        } else {
            tile.setState(Tile.STATE_INACTIVE);
            if (Build.VERSION.SDK_INT >= 29) tile.setSubtitle("Off · Tap to enable");
        }
        tile.updateTile();
    }
}
