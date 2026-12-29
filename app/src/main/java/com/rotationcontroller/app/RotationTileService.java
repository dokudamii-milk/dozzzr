package com.rotationcontroller.app;

import android.service.quicksettings.Tile;
import android.graphics.drawable.Icon;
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
        updateTile();
    }

    @Override public void onTileAdded() {
        super.onTileAdded();
        updateTile();
    }

    private void updateTile() {
        if (getQsTile() == null) return;
        boolean active = getSharedPreferences(RotationService.PREFS, MODE_PRIVATE)
                .getBoolean(RotationService.KEY_ACTIVE, false);
        String mode = getSharedPreferences(RotationService.PREFS, MODE_PRIVATE)
                .getString(RotationService.KEY_MODE, RotationService.MODE_AUTO);
        getQsTile().setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        getQsTile().setLabel(active ? RotationService.labelForMode(mode) : "Rotation off");
        int iconId = getResources().getIdentifier(
                active ? "dozzzr_active" : "dozzzr_inactive",
                "drawable", getPackageName());
        if (iconId == 0) iconId = android.R.drawable.ic_menu_rotate;
        getQsTile().setIcon(Icon.createWithResource(this, iconId));
        getQsTile().updateTile();
        RotationService.updateLauncherIcon(this, active);
    }
}
