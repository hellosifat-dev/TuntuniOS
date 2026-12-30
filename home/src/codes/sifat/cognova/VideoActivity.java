package codes.sifat.cognova;

import android.app.Activity;
import android.os.Bundle;

/** YouTube among the apps: it has no screen of its own and opens the site. */
public final class VideoActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Sites.open(this, Sites.YOUTUBE);
        finish();
    }
}
