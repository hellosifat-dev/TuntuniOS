package codes.sifat.cognova;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The apps on the tablet, and which of them stand on the home screen. */
final class Apps {
    static final int ON_HOME = 5;
    /** What the system brings along: plain Android 9 the first, LineageOS 18.1 the second. */
    private static final List<String> PLAIN_BROWSERS = Arrays.asList("org.chromium.webview_shell", "org.lineageos.jelly");

    static final class Entry {
        final ComponentName name;
        final String label;
        final Tile icon;
        final boolean removable;

        Entry(ComponentName name, String label, Tile icon, boolean removable) {
            this.name = name;
            this.label = label;
            this.icon = icon;
            this.removable = removable;
        }

        Intent intent() {
            return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        }
    }

    /** Drawn signs for the apps that come with Android. */
    private static final Map<String, Integer> SIGNS = new HashMap<>();
    private static final Map<String, Integer> NAMES = new HashMap<>();
    static {
        SIGNS.put("org.chromium.webview_shell", R.drawable.ic_browser);
        SIGNS.put("org.lineageos.jelly", R.drawable.ic_browser);
        SIGNS.put("com.android.camera2", R.drawable.ic_camera);
        SIGNS.put("com.android.gallery3d", R.drawable.ic_photos);
        SIGNS.put("com.android.documentsui", R.drawable.ic_files);
        SIGNS.put("com.android.music", R.drawable.ic_music);
        SIGNS.put("com.android.calendar", R.drawable.ic_calendar);
        SIGNS.put("org.lineageos.eleven", R.drawable.ic_music);
        SIGNS.put("org.lineageos.etar", R.drawable.ic_calendar);
        SIGNS.put("org.lineageos.recorder", R.drawable.ic_recorder);
        SIGNS.put("org.lineageos.audiofx", R.drawable.ic_sound);
        SIGNS.put("com.android.deskclock", R.drawable.ic_clock);
        SIGNS.put("com.android.settings", R.drawable.ic_settings);
        SIGNS.put("com.android.calculator2", R.drawable.ic_calculator);
        SIGNS.put("com.android.contacts", R.drawable.ic_contacts);
        SIGNS.put("com.android.messaging", R.drawable.ic_messages);
        SIGNS.put("com.android.email", R.drawable.ic_email);
        SIGNS.put("com.android.dialer", R.drawable.ic_phone);
        SIGNS.put("com.android.stk", R.drawable.ic_sim);
        SIGNS.put("com.android.quicksearchbox", R.drawable.ic_search);
        SIGNS.put("codes.sifat.cognova", R.drawable.cog);
        SIGNS.put(VideoActivity.class.getName(), R.drawable.ic_video);
        SIGNS.put(LearnActivity.class.getName(), R.drawable.ic_learn);
        for (String app : Sites.BROWSERS) SIGNS.put(app, R.drawable.ic_browser);
        NAMES.put("org.chromium.webview_shell", R.string.browser);
        NAMES.put("com.android.documentsui", R.string.files);
        NAMES.put("com.android.gallery3d", R.string.photos);
    }

    private static final List<String> FIRST = Arrays.asList(
            Sites.BROWSERS.get(0), Sites.BROWSERS.get(1), VideoActivity.class.getName(), LearnActivity.class.getName(),
            "com.android.gallery3d", "com.android.settings", "com.android.camera2");

    static List<Entry> all(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<Entry> entries = new ArrayList<>();
        String browser = Sites.browser(context);
        for (ResolveInfo info : pm.queryIntentActivities(launcher, 0)) {
            String app = info.activityInfo.packageName;
            if (browser != null && PLAIN_BROWSERS.contains(app)) continue;     // two would both be called Browser
            Integer sign = SIGNS.get(info.activityInfo.name), name = NAMES.get(app);
            if (sign == null) sign = SIGNS.get(app);
            Drawable icon = sign == null ? info.loadIcon(pm) : context.getDrawable(sign);
            if (app.equals(browser)) name = R.string.browser;     // a second one keeps its own name
            String label = name == null ? info.loadLabel(pm).toString() : context.getString(name);
            boolean removable = (info.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0;
            entries.add(new Entry(new ComponentName(app, info.activityInfo.name), label,
                    new Tile(context, icon, sign != null), removable));
        }
        Collections.sort(entries, (a, b) -> a.label.compareToIgnoreCase(b.label));
        return entries;
    }

    private static SharedPreferences kept(Context context) {
        return context.getSharedPreferences("home", Context.MODE_PRIVATE);
    }

    /** What the owner chose, in order; until then the first set. Apps that are gone are left out. */
    static List<Entry> onHome(Context context, List<Entry> all) {
        String chosen = kept(context).getString("apps", null);
        List<Entry> home = new ArrayList<>();
        for (String name : chosen == null ? FIRST : Arrays.asList(chosen.split("\n"))) {
            if (home.size() == ON_HOME) break;
            if (chosen == null && Sites.BROWSERS.contains(name) && !name.equals(Sites.browser(context))) continue;
            for (Entry entry : all) {
                if (name.equals(entry.name.flattenToString()) || name.equals(entry.name.getPackageName())
                        || name.equals(entry.name.getClassName())) {
                    home.add(entry);
                    break;
                }
            }
        }
        return home;
    }

    static void keepOnHome(Context context, List<Entry> home) {
        StringBuilder names = new StringBuilder();
        for (Entry entry : home) names.append(entry.name.flattenToString()).append('\n');
        kept(context).edit().putString("apps", names.toString()).apply();
    }

    private Apps() {}
}
