package org.padforge.home;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.SystemClock;
import android.os.UserManager;

import java.util.HashSet;
import java.util.Set;

/**
 * The child lock. It works on any Android device where PadForge has been made the device
 * owner, without root or an unlocked bootloader.
 */
final class Lockdown {
    private static final String[] RESTRICTIONS = {
            UserManager.DISALLOW_INSTALL_APPS,
            UserManager.DISALLOW_UNINSTALL_APPS,
            UserManager.DISALLOW_SAFE_BOOT,
            UserManager.DISALLOW_ADD_USER,
            // Changing the date would hand out a new day's screen time.
            UserManager.DISALLOW_CONFIG_DATE_TIME,
    };

    // Ending the lock can bounce the home screen to the front for a moment. It must not
    // lock again then, or the parent steps out into a half-locked device.
    private static final long BOUNCE_MS = 3_000;
    private static long steppedOutAt = -BOUNCE_MS;

    static boolean available(Context context) {
        return policy(context).isDeviceOwnerApp(context.getPackageName());
    }

    static boolean isOn(Context context) {
        return context.getSharedPreferences("lock", Context.MODE_PRIVATE).getBoolean("child_lock", false)
                && available(context);
    }

    static void set(Context context, boolean on) {
        context.getSharedPreferences("lock", Context.MODE_PRIVATE)
                .edit().putBoolean("child_lock", on).apply();
        if (on) apply(context); else release(context);
        TimeKeeper.sync(context);
    }

    /** Brings Android's policy in line with the allowed apps. Safe to call often. */
    static void apply(Context context) {
        if (!isOn(context)) return;
        DevicePolicyManager policy = policy(context);
        ComponentName admin = admin(context);

        // With today's time used up, only PadForge itself may run.
        Set<String> packages = TimeLimit.isUp(context) ? new HashSet<>() : Apps.allowed(context);
        packages.add(context.getPackageName());
        policy.setLockTaskPackages(admin, packages.toArray(new String[0]));
        // Home, the clock and battery, and the power menu. Notifications stay shut. The screen
        // lock stays as the owner set it: without KEYGUARD Android would not ask for it here.
        policy.setLockTaskFeatures(admin, DevicePolicyManager.LOCK_TASK_FEATURE_HOME
                | DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO
                | DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS
                | DevicePolicyManager.LOCK_TASK_FEATURE_KEYGUARD);

        IntentFilter home = new IntentFilter(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        home.addCategory(Intent.CATEGORY_DEFAULT);
        policy.addPersistentPreferredActivity(admin, home,
                new ComponentName(context, HomeActivity.class));
        for (String restriction : RESTRICTIONS) policy.addUserRestriction(admin, restriction);
    }

    /** Call from the home screen: locks it in place if the lock is on. */
    static void hold(Activity home) {
        apply(home);
        ActivityManager activities = home.getSystemService(ActivityManager.class);
        if (isOn(home)
                && SystemClock.elapsedRealtime() - steppedOutAt >= BOUNCE_MS
                && activities.getLockTaskModeState() == ActivityManager.LOCK_TASK_MODE_NONE) {
            home.startLockTask();
        }
    }

    /** The Home button was pressed: whoever stepped out is back. */
    static void cameHome() {
        steppedOutAt = -BOUNCE_MS;
    }

    /** Lets a parent step out to Android. The home screen locks again when it returns. */
    static void stepOut(Activity activity) {
        ActivityManager activities = activity.getSystemService(ActivityManager.class);
        if (activities.getLockTaskModeState() == ActivityManager.LOCK_TASK_MODE_LOCKED) {
            steppedOutAt = SystemClock.elapsedRealtime();
            activity.stopLockTask();
        }
    }

    /** Gives up device ownership, after which PadForge can be uninstalled. */
    @SuppressWarnings("deprecation")
    static void giveUp(Activity activity) {
        stepOut(activity);
        set(activity, false);
        policy(activity).clearDeviceOwnerApp(activity.getPackageName());
    }

    private static void release(Context context) {
        if (!available(context)) return;
        DevicePolicyManager policy = policy(context);
        ComponentName admin = admin(context);
        for (String restriction : RESTRICTIONS) policy.clearUserRestriction(admin, restriction);
        policy.clearPackagePersistentPreferredActivities(admin, context.getPackageName());
        policy.setLockTaskPackages(admin, new String[0]);
    }

    private static DevicePolicyManager policy(Context context) {
        return context.getSystemService(DevicePolicyManager.class);
    }

    private static ComponentName admin(Context context) {
        return new ComponentName(context, AdminReceiver.class);
    }

    private Lockdown() {}
}
