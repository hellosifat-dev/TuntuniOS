package org.padforge.home;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Set;
import java.util.function.Consumer;

/** Behind the PIN: which apps are allowed, and the way out to Android. */
public class ParentActivity extends Activity {
    private ParentLock lock;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        lock = new ParentLock(this);
        if (lock.isSet()) askPin(); else makePin(this::showScreen);
    }

    /** Lock again as soon as the parent leaves. */
    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()) finish();
    }

    private void askPin() {
        int wait = lock.waitSeconds();
        if (wait > 0) {
            toast(getString(R.string.pin_wait, wait));
            finish();
            return;
        }
        prompt(R.string.pin_enter, pin -> {
            if (lock.check(pin)) {
                showScreen();
            } else {
                toast(getString(R.string.pin_wrong));
                askPin();
            }
        });
    }

    private void makePin(Runnable then) {
        prompt(R.string.pin_new, first -> {
            if (first.length() < 4) {
                toast(getString(R.string.pin_short));
                makePin(then);
                return;
            }
            prompt(R.string.pin_again, second -> {
                if (!first.equals(second)) {
                    toast(getString(R.string.pin_mismatch));
                    makePin(then);
                    return;
                }
                lock.set(first);
                then.run();
            });
        });
    }

    private void prompt(int title, Consumer<String> done) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setGravity(Gravity.CENTER);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(input)
                .setPositiveButton(R.string.ok, (d, which) -> done.accept(input.getText().toString()))
                .setNegativeButton(R.string.cancel, (d, which) -> finish())
                .setOnCancelListener(d -> finish())
                .create();
        dialog.show();
        input.requestFocus();
    }

    private void showScreen() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int side = Ui.dp(this, 32);
        list.setPadding(side, side, side, side);

        list.addView(Ui.text(this, getString(R.string.allowed_apps), 22, R.color.ink));
        Set<String> allowed = Apps.allowed(this);
        int icon = Ui.dp(this, 40);
        for (Apps.Entry entry : Apps.launchable(this)) {
            Switch row = new Switch(this);
            row.setText(entry.label);
            row.setTextSize(18);
            entry.icon.setBounds(0, 0, icon, icon);
            row.setCompoundDrawables(entry.icon, null, null, null);
            row.setCompoundDrawablePadding(Ui.dp(this, 16));
            row.setMinHeight(Ui.dp(this, 64));
            row.setChecked(allowed.contains(entry.packageName));
            row.setOnCheckedChangeListener((button, on) -> Apps.setAllowed(this, entry.packageName, on));
            list.addView(row);
        }

        list.addView(button(R.string.android_settings, () ->
                startActivity(new Intent(Settings.ACTION_SETTINGS))));
        list.addView(button(R.string.home_settings, () ->
                startActivity(new Intent(Settings.ACTION_HOME_SETTINGS))));
        list.addView(button(R.string.change_pin, () ->
                makePin(() -> {})));

        TextView heading = Ui.text(this, getString(R.string.about_device), 22, R.color.ink);
        heading.setPadding(0, side, 0, Ui.dp(this, 8));
        list.addView(heading);
        list.addView(Ui.text(this, DeviceFacts.describe(this), 16, R.color.quiet));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(list);
        setContentView(scroll);
    }

    private Button button(int label, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(v -> action.run());
        button.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 56)));
        return button;
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
