package com.rotationcontroller.app;

import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class RotationTileService extends TileService {
    @Override public void onStartListening() {
        super.onStartListening();
        updateTile();
    }

    @Override public void onClick() {
        super.onClick();
        boolean active = getSharedPreferences(RotationService.PREFS, MODE_PRIVATE)
                .getBoolean(RotationService.KEY_ACTIVE, false);
        if (active) {
            RotationService.stop(this);
        } else {
            RotationService.setMode(this, RotationService.MODE_AUTO);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && getQsTile() != null) {
            getQsTile().setState(active ? Tile.STATE_INACTIVE : Tile.STATE_ACTIVE);
            getQsTile().setLabel(active ? "Rotation off" : "Auto rotation");
            getQsTile().updateTile();
        }
    }

    private void updateTile() {
        if (getQsTile() == null) return;
        boolean active = getSharedPreferences(RotationService.PREFS, MODE_PRIVATE)
                .getBoolean(RotationService.KEY_ACTIVE, false);
        String mode = getSharedPreferences(RotationService.PREFS, MODE_PRIVATE)
                .getString(RotationService.KEY_MODE, RotationService.MODE_AUTO);
        getQsTile().setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        getQsTile().setLabel(active ? RotationService.labelForMode(mode) : "Rotation off");
        getQsTile().updateTile();
    }
}
