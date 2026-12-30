package org.padforge.home;

import android.content.Context;
import android.widget.TextView;

/** Small helpers for building the two screens in code. */
final class Ui {
    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context context, CharSequence value, int sizeSp, int color) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(context.getColor(color));
        return view;
    }

    private Ui() {}
}
