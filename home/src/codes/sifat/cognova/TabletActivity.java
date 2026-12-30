package codes.sifat.cognova;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Who made the system, and what the tablet really has. */
public final class TabletActivity extends Activity {
    private LinearLayout facts;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout root = new FrameLayout(this);
        root.setBackground(new Backdrop(this, false));
        boolean wide = Look.wide(this);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_VERTICAL);
        facts = column();
        if (wide) {
            page.addView(maker(), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            page.addView(facts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f));
        } else {
            page.addView(maker());
            LinearLayout.LayoutParams below = new LinearLayout.LayoutParams(-1, -2);
            below.topMargin = Look.dp(this, 22);
            page.addView(facts, below);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(page);
        root.addView(scroll);
        Look.edgeToEdge(root, page, wide ? 56 : 40);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        fill();
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private View maker() {
        LinearLayout column = column();
        ImageView cog = new ImageView(this);
        cog.setImageResource(R.drawable.cog);
        cog.setContentDescription(getString(R.string.os_name));
        // it turns by one tooth when touched, and comes to rest
        cog.setOnClickListener(v -> v.animate().rotationBy(36).setDuration(420).start());
        column.addView(cog, new LinearLayout.LayoutParams(Look.dp(this, 76), Look.dp(this, 76)));

        SpannableStringBuilder name = new SpannableStringBuilder("CogNova.");
        name.setSpan(new ForegroundColorSpan(getColor(R.color.rust)), 7, 8, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView title = Look.text(this, name, 50, R.color.paper, true);
        title.setPadding(0, Look.dp(this, 8), 0, 0);
        column.addView(title);
        TextView by = Look.text(this, getString(R.string.by), 18, R.color.rust, true);
        column.addView(by);

        SpannableStringBuilder words = new SpannableStringBuilder()
                .append(getString(R.string.line_one)).append('\n').append(getString(R.string.line_two)).append('\n');
        int from = words.length();
        words.append(getText(R.string.line_three));
        for (StyleSpan accent : words.getSpans(from, words.length(), StyleSpan.class)) {
            words.setSpan(new ForegroundColorSpan(getColor(R.color.rust)),
                    words.getSpanStart(accent), words.getSpanEnd(accent), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        TextView headline = Look.text(this, words, 26, R.color.paper, true);
        headline.setPadding(0, Look.dp(this, 18), 0, 0);
        column.addView(headline);
        return column;
    }

    private void fill() {
        facts.removeAllViews();
        TextView title = Look.text(this, getString(R.string.this_tablet), 24, R.color.paper, true);
        title.setPadding(0, 0, 0, Look.dp(this, 10));
        facts.addView(title);
        DisplayMetrics screen = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getRealMetrics(screen);
        row(R.string.os_name, getString(R.string.version), null, null);
        Facts.Room storage = Facts.storage();
        row(R.string.storage, getString(R.string.in_total, Facts.storageSize(storage.total)), storage,
                getString(R.string.storage_parts, storage.system / Facts.GB, storage.used / Facts.GB, storage.free / Facts.GB));
        Facts.Room memory = Facts.memory(this);
        row(R.string.memory, getString(R.string.in_total, Facts.memorySize(memory.total)), memory,
                getString(R.string.memory_parts, memory.system / Facts.GIB, memory.used / Facts.GIB, memory.free / Facts.GIB));
        row(R.string.battery, Facts.battery(this), null, null);
        row(R.string.encryption, getString(Facts.encryption(this)), null, null);
        row(R.string.processor, getString(R.string.processor_value, Facts.processor(),
                Runtime.getRuntime().availableProcessors()), null, null);
        row(R.string.screen, screen.widthPixels + " \u00d7 " + screen.heightPixels, null, null);
        row(R.string.based_on, getString(R.string.android_version, Build.VERSION.RELEASE), null, null);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setPadding(0, Look.dp(this, 12), 0, Look.dp(this, 8));
        buttons.addView(button(R.string.manage_storage, Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
        buttons.addView(button(R.string.android_details, Settings.ACTION_DEVICE_INFO_SETTINGS));
        boolean dark = Look.dark(this);
        View look = button(dark ? R.string.look_light : R.string.look_dark, null);
        look.setOnClickListener(v -> {
            if (!Look.choose(this, !dark)) startActivity(Look.display());
        });
        buttons.addView(look);
        facts.addView(buttons);
    }

    /** A fact on a line; for a chip also a bar of what fills it, and the same in words. */
    private void row(int name, String value, Facts.Room room, String parts) {
        LinearLayout line = new LinearLayout(this);
        line.setPadding(0, Look.dp(this, 7), 0, Look.dp(this, 7));
        line.addView(Look.text(this, getString(name), 16, R.color.quiet, false),
                new LinearLayout.LayoutParams(Look.dp(this, 104), -2));
        LinearLayout right = column();
        right.addView(Look.text(this, value, 16, R.color.paper, false));
        if (room != null) {
            LinearLayout bar = new LinearLayout(this);
            bar.setBackground(Look.rounded(this, R.color.rule, 3));
            bar.setClipToOutline(true);
            part(bar, R.color.quiet, room.system / room.total);
            part(bar, R.color.rust, room.used / room.total);
            part(bar, 0, room.free / room.total);
            LinearLayout.LayoutParams under = new LinearLayout.LayoutParams(-1, Look.dp(this, 6));
            under.topMargin = Look.dp(this, 5);
            under.bottomMargin = Look.dp(this, 4);
            right.addView(bar, under);
            right.addView(Look.text(this, parts, 13, R.color.quiet, false));
        }
        line.addView(right, new LinearLayout.LayoutParams(0, -2, 1));
        facts.addView(line);
        View rule = new View(this);
        rule.setBackgroundColor(getColor(R.color.rule));
        facts.addView(rule, new LinearLayout.LayoutParams(-1, 1));
    }

    private void part(LinearLayout bar, int color, double share) {
        View part = new View(this);
        if (color != 0) part.setBackgroundColor(getColor(color));
        bar.addView(part, new LinearLayout.LayoutParams(0, -1, (float) Math.max(0.004, share)));
    }

    private View button(int label, String action) {
        TextView button = Look.text(this, getString(label), 15, R.color.paper, true);
        button.setGravity(Gravity.CENTER);
        button.setSingleLine(true);
        button.setPadding(Look.dp(this, 16), 0, Look.dp(this, 16), 0);
        button.setBackground(Look.touchable(this, R.color.tile, 14));
        button.setOnClickListener(v -> startActivity(new Intent(action)));
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-2, Look.dp(this, 48));
        place.rightMargin = Look.dp(this, 10);
        button.setLayoutParams(place);
        return button;
    }
}
