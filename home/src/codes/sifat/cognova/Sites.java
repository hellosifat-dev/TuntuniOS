package codes.sifat.cognova;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.util.Arrays;
import java.util.List;

/** Opens a site in a current browser; the one inside Android 9 is too old for today's web. */
final class Sites {
    /** Brave needs Android 10; Firefox also runs on 9. The first that is there is used. */
    static final List<String> BROWSERS = Arrays.asList("com.brave.browser", "org.mozilla.fennec_fdroid");
    static final String YOUTUBE = "https://m.youtube.com/";

    static boolean installed(Context context, String app) {
        return context.getPackageManager().getLaunchIntentForPackage(app) != null;
    }

    static String browser(Context context) {
        for (String app : BROWSERS) if (installed(context, app)) return app;
        return null;
    }

    static void open(Activity from, String address) {
        Intent site = new Intent(Intent.ACTION_VIEW, Uri.parse(address)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        site.setPackage(browser(from));
        try {
            from.startActivity(site);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(from, R.string.cannot_open, Toast.LENGTH_SHORT).show();
        }
    }

    private Sites() {}
}
