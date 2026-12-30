package codes.sifat.cognova;

import android.app.UiModeManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

/** Small helpers for building the screens in code. */
final class Look {
    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static boolean wide(Context context) {
        return context.getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    static TextView text(Context context, CharSequence value, float sizeSp, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(context.getColor(color));
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        if (bold && sizeSp >= 24) view.setLetterSpacing(-0.03f);
        return view;
    }

    static Drawable rounded(Context context, int color, float radiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(context.getColor(color));
        shape.setCornerRadius(dp(context, radiusDp));
        return shape;
    }

    /** A surface that answers a touch. A color of 0 leaves it clear until it is touched. */
    static Drawable touchable(Context context, int color, float radiusDp) {
        return new RippleDrawable(ColorStateList.valueOf(context.getColor(R.color.pressed)),
                color == 0 ? null : rounded(context, color, radiusDp),
                rounded(context, R.color.paper, radiusDp));
    }

    static boolean dark(Context context) {
        return (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    /**
     * For the whole tablet; the system keeps it and redraws every open app. Newer systems ignore this, without a
     * word, unless the app came with the system. Then the answer is false and the owner needs {@link #display()}.
     */
    static boolean choose(Context context, boolean dark) {
        int wanted = dark ? UiModeManager.MODE_NIGHT_YES : UiModeManager.MODE_NIGHT_NO;
        UiModeManager modes = context.getSystemService(UiModeManager.class);
        modes.setNightMode(wanted);
        return modes.getNightMode() == wanted;
    }

    /** Where Android has its own switch for the dark look. */
    static Intent display() {
        return new Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }

    /** Draw behind the bars of the system, with signs in them that can be seen on the ground. */
    static int bars(Context context) {
        int bars = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        return dark(context) ? bars
                : bars | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
    }

    /** Draw behind the bars of the system, and give their size as padding to the content. */
    static void edgeToEdge(View root, View content, int sideDp) {
        root.setSystemUiVisibility(bars(root.getContext()));
        int side = dp(root.getContext(), sideDp);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            content.setPadding(side + insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    side + insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
    }

    private Look() {}
}
