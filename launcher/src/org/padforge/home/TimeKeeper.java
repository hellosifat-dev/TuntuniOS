package org.padforge.home;

import android.app.ActivityManager;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.widget.Toast;

/**
 * Counts screen time while the child lock is on, and closes the apps when today's time is used up.
 * Time on the parent screen, on the lock screen or with the screen off is not counted.
 */
public class TimeKeeper extends Service {
    private static final long TICK_MS = 5_000;
    private static final long SOON_MS = 5 * TimeLimit.MINUTE;

    static boolean parentOpen;
    /** Set by the home screen while it is showing, so it can redraw. */
    static Runnable changed;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tick;
    private long last;
    private long shownMinutes = -1;
    private boolean closed;
    private boolean warned;

    /** Runs the counter only while there is something to count. */
    static void sync(Context context) {
        Intent keeper = new Intent(context, TimeKeeper.class);
        if (Lockdown.isOn(context) && TimeLimit.minutes(context) > 0) {
            context.startForegroundService(keeper);
        } else {
            context.stopService(keeper);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationChannel channel = new NotificationChannel(
                "time", getString(R.string.time_counting), NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
        startForeground(1, new Notification.Builder(this, "time")
                .setSmallIcon(R.drawable.ic_launcher)
                .setContentTitle(getString(R.string.time_counting))
                .build());
        last = SystemClock.elapsedRealtime();
        handler.postDelayed(tick, TICK_MS);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void tick() {
        handler.postDelayed(tick, TICK_MS);
        long now = SystemClock.elapsedRealtime();
        // A long gap means the device slept; none of that was screen time.
        long passed = Math.min(now - last, 2 * TICK_MS);
        last = now;

        boolean inUse = getSystemService(PowerManager.class).isInteractive()
                && !getSystemService(KeyguardManager.class).isKeyguardLocked();
        boolean locked = getSystemService(ActivityManager.class).getLockTaskModeState()
                == ActivityManager.LOCK_TASK_MODE_LOCKED;
        // Nothing more is added once the time is up, so "used today" stays within the allowance.
        if (inUse && locked && !parentOpen && TimeLimit.left(this) > 0) TimeLimit.use(this, passed);

        long left = TimeLimit.left(this);
        if (left > SOON_MS) warned = false;
        if (left > 0 && left <= SOON_MS && !warned && inUse && !parentOpen) {
            warned = true;
            Toast.makeText(this, R.string.time_soon, Toast.LENGTH_LONG).show();
        }

        boolean up = left == 0;
        if (up != closed && locked && !parentOpen) {
            closed = up;
            Lockdown.apply(this);
            if (up) {
                // A device owner may bring its own screen forward from the background.
                startActivity(new Intent(this, HomeActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
            shownMinutes = -1;
        }
        long minutes = (left + TimeLimit.MINUTE - 1) / TimeLimit.MINUTE;
        if (changed != null && minutes != shownMinutes) {
            shownMinutes = minutes;
            changed.run();
        }
    }
}
