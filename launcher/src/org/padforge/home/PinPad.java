package org.padforge.home;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;
import java.util.function.Consumer;

/** A full-screen number pad, so the PIN never goes through a keyboard app. */
final class PinPad extends LinearLayout {
    private static final int MIN_DIGITS = 4;
    private static final int MAX_DIGITS = 8;

    private final StringBuilder digits = new StringBuilder();
    private final TextView title;
    private final TextView dots;
    private final TextView message;
    private final TextView done;
    private final TextView noPin;
    private Consumer<String> next;

    PinPad(Context context, Runnable cancel) {
        super(context);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);

        title = Ui.text(context, "", 24, R.color.ink);
        title.setGravity(Gravity.CENTER);
        addView(title);
        dots = Ui.text(context, "", 24, R.color.blue);
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(0, Ui.dp(context, 24), 0, Ui.dp(context, 8));
        addView(dots);
        message = Ui.text(context, "", 16, R.color.quiet);
        message.setGravity(Gravity.CENTER);
        message.setMinLines(2);
        addView(message);

        done = key("\u2713", 28, v -> {
            if (digits.length() >= MIN_DIGITS) next.accept(digits.toString());
        });
        done.setContentDescription(context.getString(R.string.ok));
        for (int row = 0; row < 3; row++) {
            addView(row(digit(row * 3 + 1), digit(row * 3 + 2), digit(row * 3 + 3)));
        }
        TextView erase = key("\u232B", 24, v -> {
            if (digits.length() > 0) digits.deleteCharAt(digits.length() - 1);
            render();
        });
        erase.setContentDescription(context.getString(R.string.erase));
        addView(row(erase, digit(0), done));

        // Side by side, so they cost no extra height in landscape.
        LinearLayout links = new LinearLayout(context);
        links.addView(link(R.string.cancel, v -> cancel.run()));
        noPin = link(R.string.no_pin, null);
        noPin.setVisibility(GONE);
        links.addView(noPin);
        addView(links, new LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /** Offers to carry on without a PIN, until the next question. */
    void offerNoPin(Runnable run) {
        noPin.setOnClickListener(v -> run.run());
        noPin.setVisibility(VISIBLE);
    }

    private TextView link(int label, OnClickListener action) {
        Context context = getContext();
        TextView link = Ui.text(context, context.getString(label), 18, R.color.quiet);
        link.setPadding(Ui.dp(context, 24), Ui.dp(context, 20), Ui.dp(context, 24), Ui.dp(context, 20));
        link.setBackgroundResource(R.drawable.tile);
        link.setOnClickListener(action);
        return link;
    }

    void ask(int titleId, Consumer<String> then) {
        noPin.setVisibility(GONE);
        title.setText(titleId);
        message.setText("");
        digits.setLength(0);
        next = then;
        render();
    }

    void say(String text) {
        message.setText(text);
    }

    private void render() {
        StringBuilder shown = new StringBuilder();
        for (int i = 0; i < Math.max(MIN_DIGITS, digits.length()); i++) {
            if (i > 0) shown.append("  ");
            shown.append(i < digits.length() ? '\u25CF' : '\u25CB');
        }
        dots.setText(shown);
        done.setAlpha(digits.length() >= MIN_DIGITS ? 1f : 0.35f);
    }

    private TextView digit(int value) {
        return key(String.format(Locale.getDefault(), "%d", value), 28, v -> {
            if (digits.length() < MAX_DIGITS) digits.append(value);
            render();
        });
    }

    private TextView key(String label, int sizeSp, OnClickListener action) {
        TextView key = Ui.text(getContext(), label, sizeSp, R.color.ink);
        key.setGravity(Gravity.CENTER);
        key.setBackgroundResource(R.drawable.key);
        key.setOnClickListener(action);
        return key;
    }

    private View row(View... keys) {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER);
        // Smaller keys on a short (landscape) screen, so all four rows and Cancel fit.
        int height = getResources().getConfiguration().screenHeightDp;
        int side = Ui.dp(getContext(), Math.max(56, Math.min(80, (height - 240) / 4 - 8)));
        for (View key : keys) {
            LayoutParams size = new LayoutParams(side, side);
            int gap = Ui.dp(getContext(), 10);
            size.setMargins(gap, gap / 2, gap, gap / 2);
            row.addView(key, size);
        }
        row.setLayoutParams(new LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }
}
