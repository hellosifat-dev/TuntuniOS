package org.padforge.home;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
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

/** Behind the PIN: which apps are allowed, and the way out to Android. */
public class ParentActivity extends Activity {
    private ParentLock lock;
    private PinPad pad;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        lock = new ParentLock(this);
        pad = new PinPad(this, this::finish);
        setContentView(pad);
        if (lock.isSet()) askPin(); else makePin(this::showScreen);
    }

    /** Lock again as soon as the parent leaves. */
    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()) finish();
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

    private void makePin(Runnable then) {
        pad.ask(R.string.pin_new, first -> pad.ask(R.string.pin_again, second -> {
            if (first.equals(second)) {
                lock.set(first);
                then.run();
            } else {
                makePin(then);
                pad.say(getString(R.string.pin_mismatch));
            }
        }));
    }

    private void showScreen() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int side = Ui.dp(this, 24);
        list.setPadding(side, side, side, side);

        list.addView(Ui.text(this, getString(R.string.parents), 30, R.color.ink));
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

        list.addView(action(R.string.android_settings, () ->
                startActivity(new Intent(Settings.ACTION_SETTINGS))));
        list.addView(line());
        list.addView(action(R.string.home_settings, () ->
                startActivity(new Intent(Settings.ACTION_HOME_SETTINGS))));
        list.addView(line());
        list.addView(action(R.string.change_pin, () -> {
            setContentView(pad);
            makePin(this::showScreen);
        }));
        list.addView(line());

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

    private View line() {
        View line = new View(this);
        line.setBackgroundColor(getColor(R.color.line));
        line.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, Ui.dp(this, 1))));
        return line;
    }

    private TextView action(int label, Runnable run) {
        TextView row = Ui.text(this, getString(label), 18, R.color.blue);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinHeight(Ui.dp(this, 64));
        row.setBackgroundResource(R.drawable.tile);
        row.setOnClickListener(v -> run.run());
        return row;
    }
}
