package org.padforge.home;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Set;

/** Behind the PIN, if there is one: which apps are allowed, and the way out to Android. */
public class ParentActivity extends Activity {
    private ParentLock lock;
    private PinPad pad;
    private long stayUntil;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        lock = new ParentLock(this);
        pad = new PinPad(this, this::finish);
        setContentView(pad);
        if (lock.isSet()) askPin(); else if (lock.isRemoved()) showScreen(); else makePin();
    }

    @Override
    protected void onResume() {
        super.onResume();
        TimeKeeper.parentOpen = true;
    }

    @Override
    protected void onPause() {
        super.onPause();
        TimeKeeper.parentOpen = false;
    }

    /** Lock again as soon as the parent leaves. */
    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations() && SystemClock.elapsedRealtime() > stayUntil) finish();
    }

    private void askPin() {
        pad.ask(R.string.pin_enter, pin -> {
            if (lock.check(pin)) {
                showScreen();
                return;
            }
            askPin();
            int wait = lock.waitSeconds();
            pad.say(wait > 0 ? getString(R.string.pin_wait, wait) : getString(R.string.pin_wrong));
        });
    }

    private void makePin() {
        pad.ask(R.string.pin_new, first -> pad.ask(R.string.pin_again, second -> {
            if (first.equals(second)) {
                lock.set(first);
                showScreen();
            } else {
                makePin();
                pad.say(getString(R.string.pin_mismatch));
            }
        }));
        // The first time, the owner may say they want none.
        if (!lock.isSet() && !lock.isRemoved()) {
            pad.offerNoPin(() -> {
                lock.remove();
                showScreen();
            });
        }
    }

    private void showScreen() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int side = Ui.dp(this, 24);
        list.setPadding(side, side, side, side);

        list.addView(Ui.text(this, getString(R.string.parents), 30, R.color.ink));
        if (!lock.isSet()) {
            TextView open = Ui.text(this, getString(R.string.no_pin_note), 16, R.color.quiet);
            open.setPadding(0, Ui.dp(this, 8), 0, 0);
            list.addView(open);
        }
        addChildLock(list);
        TextView heading = Ui.text(this, getString(R.string.allowed_apps), 18, R.color.quiet);
        heading.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 12));
        list.addView(heading);

        Set<String> allowed = Apps.allowed(this);
        int icon = Ui.dp(this, 44);
        for (Apps.Entry entry : Apps.launchable(this)) {
            Switch row = new Switch(this);
            row.setText(entry.label);
            row.setTextSize(18);
            entry.icon.setBounds(0, 0, icon, icon);
            row.setCompoundDrawables(entry.icon, null, null, null);
            row.setCompoundDrawablePadding(Ui.dp(this, 16));
            row.setMinHeight(Ui.dp(this, 68));
            row.setChecked(allowed.contains(entry.packageName));
            row.setOnCheckedChangeListener((button, on) -> Apps.setAllowed(this, entry.packageName, on));
            list.addView(row);
            list.addView(line());
        }

        list.addView(action(R.string.android_settings, () -> {
            Lockdown.stepOut(this);
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }));
        list.addView(line());
        list.addView(action(R.string.home_settings, () -> {
            Lockdown.stepOut(this);
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        }));
        list.addView(line());
        list.addView(action(R.string.screen_password, () -> {
            Lockdown.stepOut(this);
            startActivity(new Intent(DevicePolicyManager.ACTION_SET_NEW_PASSWORD));
        }));
        list.addView(line());
        list.addView(action(lock.isSet() ? R.string.change_pin : R.string.set_pin, () -> {
            setContentView(pad);
            makePin();
        }));
        list.addView(line());
        if (lock.isSet()) {
            list.addView(action(R.string.remove_pin, this::confirmRemovePin));
            list.addView(line());
        }
        if (Lockdown.available(this)) {
            list.addView(action(R.string.give_up_control, this::confirmGiveUp));
            list.addView(line());
        }

        TextView about = Ui.text(this, getString(R.string.about_device), 18, R.color.ink);
        about.setPadding(0, side, 0, Ui.dp(this, 8));
        list.addView(about);
        list.addView(Ui.text(this, DeviceFacts.describe(this), 16, R.color.quiet));

        TextView close = Ui.text(this, getString(R.string.done), 18, R.color.surface);
        close.setGravity(Gravity.CENTER);
        close.setBackgroundResource(R.drawable.primary);
        close.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams wide = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 56));
        wide.topMargin = side;
        list.addView(close, wide);

        // One readable column, also in landscape.
        FrameLayout centre = new FrameLayout(this);
        int width = Math.min(Ui.dp(this, 600), getResources().getDisplayMetrics().widthPixels);
        centre.addView(list, new FrameLayout.LayoutParams(
                width, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        ScrollView scroll = new ScrollView(this);
        scroll.addView(centre);
        setContentView(scroll);
    }

    private void addChildLock(LinearLayout list) {
        TextView about = Ui.text(this, getString(R.string.child_lock_about), 16, R.color.quiet);
        about.setPadding(0, 0, 0, Ui.dp(this, 24));
        if (!Lockdown.available(this)) {
            about.setText(R.string.child_lock_unavailable);
            about.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 24));
            list.addView(about);
            return;
        }
        Switch lockSwitch = new Switch(this);
        lockSwitch.setText(R.string.child_lock);
        lockSwitch.setTextSize(20);
        lockSwitch.setMinHeight(Ui.dp(this, 68));
        lockSwitch.setChecked(Lockdown.isOn(this));
        lockSwitch.setOnCheckedChangeListener((button, on) -> {
            if (!on) {
                // Ending the lock can blink the screen; this page has to survive that.
                stayUntil = SystemClock.elapsedRealtime() + 3_000;
                Lockdown.stepOut(this);
            }
            Lockdown.set(this, on);
        });
        list.addView(lockSwitch);
        list.addView(about);
        addDailyTime(list);
    }

    private void addDailyTime(LinearLayout list) {
        int minutes = TimeLimit.minutes(this);
        list.addView(action(getString(R.string.time_daily, timeName(minutes)), this::chooseTime));
        list.addView(line());
        if (minutes == 0) return;
        TextView used = Ui.text(this, getString(R.string.time_used,
                (int) (TimeLimit.used(this) / TimeLimit.MINUTE),
                (int) (TimeLimit.allowance(this) / TimeLimit.MINUTE)), 16, R.color.quiet);
        used.setPadding(0, Ui.dp(this, 12), 0, 0);
        list.addView(used);
        list.addView(action(R.string.time_more, () -> {
            TimeLimit.giveMore(this, 15);
            Lockdown.apply(this);
            showScreen();
        }));
        list.addView(line());
    }

    private String timeName(int minutes) {
        return minutes == 0 ? getString(R.string.time_no_limit) : getString(R.string.time_minutes, minutes);
    }

    private void chooseTime() {
        int[] choices = TimeLimit.CHOICES;
        String[] names = new String[choices.length];
        int current = 0;
        for (int i = 0; i < choices.length; i++) {
            names[i] = timeName(choices[i]);
            if (choices[i] == TimeLimit.minutes(this)) current = i;
        }
        new AlertDialog.Builder(this)
                .setSingleChoiceItems(names, current, (dialog, which) -> {
                    TimeLimit.setMinutes(this, choices[which]);
                    Lockdown.apply(this);
                    TimeKeeper.sync(this);
                    dialog.dismiss();
                    showScreen();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmRemovePin() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.remove_pin_confirm)
                .setPositiveButton(R.string.remove_pin, (dialog, which) -> {
                    lock.remove();
                    showScreen();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmGiveUp() {
        new AlertDialog.Builder(this)
                .setMessage(R.string.give_up_control_confirm)
                .setPositiveButton(R.string.give_up_control, (dialog, which) -> {
                    Lockdown.giveUp(this);
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private View line() {
        View line = new View(this);
        line.setBackgroundColor(getColor(R.color.line));
        line.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 1))));
        return line;
    }

    private TextView action(int label, Runnable run) {
        return action(getString(label), run);
    }

    private TextView action(String label, Runnable run) {
        TextView row = Ui.text(this, label, 18, R.color.blue);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinHeight(Ui.dp(this, 64));
        row.setBackgroundResource(R.drawable.tile);
        row.setOnClickListener(v -> run.run());
        return row;
    }
}
