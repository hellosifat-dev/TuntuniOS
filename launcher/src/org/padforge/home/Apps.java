package org.padforge.home;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The apps on the device, and the ones a parent has allowed. */
final class Apps {
    static final class Entry {
        final String packageName;
        final String label;
        final Drawable icon;

        Entry(String packageName, String label, Drawable icon) {
            this.packageName = packageName;
            this.label = label;
            this.icon = icon;
        }
    }

    private static final String PREFS = "apps";
    private static final String ALLOWED = "allowed";

    static List<Entry> launchable(Context context) {
        PackageManager pm = context.getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<Entry> entries = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo info : pm.queryIntentActivities(launcher, 0)) {
            String name = info.activityInfo.packageName;
            if (name.equals(context.getPackageName()) || !seen.add(name)) continue;
            entries.add(new Entry(name, info.loadLabel(pm).toString(), info.loadIcon(pm)));
        }
        Collections.sort(entries, (a, b) -> a.label.compareToIgnoreCase(b.label));
        return entries;
    }

    /** Always a copy: SharedPreferences sets must not be edited in place. */
    static Set<String> allowed(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return new HashSet<>(prefs.getStringSet(ALLOWED, Collections.emptySet()));
    }

    static void setAllowed(Context context, String packageName, boolean allow) {
        Set<String> allowed = allowed(context);
        if (allow) allowed.add(packageName); else allowed.remove(packageName);
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putStringSet(ALLOWED, allowed).apply();
    }

    private Apps() {}
}
