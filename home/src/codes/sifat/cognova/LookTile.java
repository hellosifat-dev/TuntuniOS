package codes.sifat.cognova;

import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Changes between light and dark from the panel at the top of the screen. */
public final class LookTile extends TileService {
    @Override
    public void onStartListening() {
        show(Look.dark(this));
    }

    @Override
    public void onClick() {
        boolean dark = !Look.dark(this);
        show(dark);
        Look.choose(this, dark);
    }

    private void show(boolean dark) {
        Tile tile = getQsTile();
        if (tile == null) return;
        tile.setState(dark ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        tile.setLabel(getString(R.string.look_dark));
        tile.updateTile();
    }
}
