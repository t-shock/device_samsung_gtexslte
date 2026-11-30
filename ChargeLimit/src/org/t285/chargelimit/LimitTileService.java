package org.t285.chargelimit;

import android.graphics.drawable.Icon;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Quick Settings tile: tap toggles the limit on/off at the last chosen level. */
public class LimitTileService extends TileService {
    @Override public void onStartListening() { refresh(); }

    @Override public void onClick() {
        ChargeLimit.apply(!ChargeLimit.isOn(), ChargeLimit.chosen());
        refresh();
    }

    private void refresh() {
        Tile t = getQsTile();
        if (t == null) return;
        boolean on = ChargeLimit.isOn();
        t.setIcon(Icon.createWithResource(this, R.drawable.ic_tile));
        t.setLabel(on ? getString(R.string.tile_on, ChargeLimit.chosen()) : getString(R.string.tile_label));
        t.setState(ChargeLimit.kernelValue() < 0 ? Tile.STATE_UNAVAILABLE
                : on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.updateTile();
    }
}
