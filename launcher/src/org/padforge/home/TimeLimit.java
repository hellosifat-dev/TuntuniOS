package org.padforge.home;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;

/** How long the device may be used in a day. It only holds while the child lock is on. */
final class TimeLimit {
    static final int[] CHOICES = {0, 15, 30, 45, 60, 90, 120, 180};  // minutes; 0 is no limit
    static final long MINUTE = 60_000;

    static int minutes(Context context) {
        return today(context).getInt("minutes", 0);
    }

    static void setMinutes(Context context, int minutes) {
        today(context).edit().putInt("minutes", minutes).apply();
    }

    static long used(Context context) {
        return today(context).getLong("used", 0);
    }

    /** Today's limit, with whatever a parent added. */
    static long allowance(Context context) {
        return minutes(context) * MINUTE + today(context).getLong("extra", 0);
    }

    static long left(Context context) {
        if (minutes(context) == 0) return Long.MAX_VALUE;
        return Math.max(0, allowance(context) - used(context));
    }

    static boolean isUp(Context context) {
        return Lockdown.isOn(context) && left(context) == 0;
    }

    static void use(Context context, long millis) {
        today(context).edit().putLong("used", used(context) + millis).apply();
    }

    /** More time for today only. Counts from now, even if the limit was lowered below what is used. */
    static void giveMore(Context context, int minutes) {
        long over = Math.max(0, used(context) - allowance(context));
        SharedPreferences prefs = today(context);
        prefs.edit().putLong("extra", prefs.getLong("extra", 0) + over + minutes * MINUTE).apply();
    }

    /** A new day starts with nothing used. */
    private static SharedPreferences today(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("time", Context.MODE_PRIVATE);
        String day = LocalDate.now().toString();
        if (!day.equals(prefs.getString("day", ""))) {
            prefs.edit().putString("day", day).putLong("used", 0).putLong("extra", 0).apply();
        }
        return prefs;
    }

    private TimeLimit() {}
}
