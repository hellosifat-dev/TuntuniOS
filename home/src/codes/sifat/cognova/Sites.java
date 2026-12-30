package codes.sifat.cognova;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

/** Opens a site in the current browser; the one inside Android 9 is too old for today's web. */
final class Sites {
    static final String BROWSER = "org.mozilla.fennec_fdroid";
    static final String YOUTUBE = "https://m.youtube.com/";

    static boolean installed(Context context, String app) {
        return context.getPackageManager().getLaunchIntentForPackage(app) != null;
    }

    static void open(Activity from, String address) {
        Intent site = new Intent(Intent.ACTION_VIEW, Uri.parse(address)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (installed(from, BROWSER)) site.setPackage(BROWSER);
        try {
            from.startActivity(site);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(from, R.string.cannot_open, Toast.LENGTH_SHORT).show();
        }
    }

    private Sites() {}
}
