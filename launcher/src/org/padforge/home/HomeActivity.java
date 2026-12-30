package org.padforge.home;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** The child's screen: a clock, and large icons for the allowed apps. */
public class HomeActivity extends Activity {
    private final List<Apps.Entry> shown = new ArrayList<>();
    private final IconAdapter adapter = new IconAdapter();
    private View empty;
    private View timeUp;
    private GridView grid;
    private TextView date;
    private TextView left;
    private ClockView clock;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean wide = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setGravity(Gravity.CENTER);
        clock = new ClockView(this);
        int face = Ui.dp(this, wide ? 240 : 220);
        top.addView(clock, new LinearLayout.LayoutParams(face, face));
        TextView greeting = Ui.text(this, getString(R.string.greeting), 30, R.color.ink);
        greeting.setPadding(0, Ui.dp(this, 20), 0, Ui.dp(this, 4));
        greeting.setGravity(Gravity.CENTER);
        top.addView(greeting);
        date = Ui.text(this, "", 18, R.color.quiet);
        date.setGravity(Gravity.CENTER);
        top.addView(date);
        left = Ui.text(this, "", 18, R.color.quiet);
        left.setGravity(Gravity.CENTER);
        left.setPadding(0, Ui.dp(this, 4), 0, 0);
        top.addView(left);

        FrameLayout apps = new FrameLayout(this);
        grid = new GridView(this);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(Ui.dp(this, 140));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalSpacing(Ui.dp(this, 12));
        grid.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 16));
        grid.setClipToPadding(false);
        grid.setVerticalScrollBarEnabled(false);
        grid.setSelector(android.R.color.transparent);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, position, id) -> open(shown.get(position)));
        apps.addView(grid);
        empty = emptyState();
        apps.addView(empty, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        timeUp = timeUpState();
        apps.addView(timeUp, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        int side = Ui.dp(this, 24);
        content.setPadding(side, Ui.dp(this, wide ? 16 : 56), side, 0);
        if (wide) {
            content.addView(top, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 2));
            LinearLayout.LayoutParams right =
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 3);
            right.topMargin = Ui.dp(this, 32);  // clear of the Parents button
            content.addView(apps, right);
        } else {
            content.addView(top);
            LinearLayout.LayoutParams rest = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
            rest.topMargin = Ui.dp(this, 32);
            content.addView(apps, rest);
        }

        TextView parents = Ui.text(this, getString(R.string.parents), 16, R.color.quiet);
        parents.setPadding(side, Ui.dp(this, 16), side, Ui.dp(this, 16));
        parents.setBackgroundResource(R.drawable.tile);
        parents.setOnClickListener(v -> openParents());

        FrameLayout root = new FrameLayout(this);
        root.addView(content);
        root.addView(parents, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        clock.refresh();
        Set<String> allowed = Apps.allowed(this);
        shown.clear();
        for (Apps.Entry entry : Apps.launchable(this)) {
            if (allowed.contains(entry.packageName)) shown.add(entry);
        }
        adapter.notifyDataSetChanged();
        showTime();
        Lockdown.hold(this);
        TimeKeeper.sync(this);
        TimeKeeper.changed = this::showTime;
    }

    @Override
    protected void onPause() {
        super.onPause();
        TimeKeeper.changed = null;
    }

    /** The date, and the apps or nothing left for today. A new day can begin while this shows. */
    private void showTime() {
        String pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM");
        date.setText(DateFormat.format(pattern, new Date()));
        boolean up = TimeLimit.isUp(this);
        long millis = TimeLimit.left(this);
        boolean limited = Lockdown.isOn(this) && millis != Long.MAX_VALUE && !up;
        left.setVisibility(limited ? View.VISIBLE : View.GONE);
        if (limited) {
            int minutes = (int) ((millis + TimeLimit.MINUTE - 1) / TimeLimit.MINUTE);
            left.setText(getString(R.string.time_left, minutes));
        }
        timeUp.setVisibility(up ? View.VISIBLE : View.GONE);
        grid.setVisibility(up ? View.GONE : View.VISIBLE);
        empty.setVisibility(!up && shown.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** The Home button. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Lockdown.cameHome();
    }

    /** This is the home screen, so there is nowhere to go back to. */
    @Override
    public void onBackPressed() {}

    private void openParents() {
        startActivity(new Intent(this, ParentActivity.class));
    }

    private void open(Apps.Entry entry) {
        Intent intent = getPackageManager().getLaunchIntentForPackage(entry.packageName);
        if (intent != null) startActivity(intent);
    }

    private View timeUpState() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        TextView title = Ui.text(this, getString(R.string.time_up), 30, R.color.ink);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        TextView tomorrow = Ui.text(this, getString(R.string.time_up_more), 18, R.color.quiet);
        tomorrow.setGravity(Gravity.CENTER);
        tomorrow.setPadding(0, Ui.dp(this, 12), 0, 0);
        box.addView(tomorrow);
        return box;
    }

    private View emptyState() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        TextView message = Ui.text(this, getString(R.string.no_apps), 18, R.color.quiet);
        message.setGravity(Gravity.CENTER);
        message.setPadding(0, 0, 0, Ui.dp(this, 20));
        box.addView(message);
        TextView add = Ui.text(this, getString(R.string.add_apps), 18, R.color.surface);
        add.setGravity(Gravity.CENTER);
        add.setBackgroundResource(R.drawable.primary);
        add.setPadding(Ui.dp(this, 32), 0, Ui.dp(this, 32), 0);
        add.setOnClickListener(v -> openParents());
        box.addView(add, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 56)));
        return box;
    }

    private final class IconAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int position) { return shown.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View recycled, ViewGroup parent) {
            LinearLayout tile = (LinearLayout) recycled;
            if (tile == null) {
                tile = new LinearLayout(HomeActivity.this);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER_HORIZONTAL);
                tile.setBackgroundResource(R.drawable.tile);
                int pad = Ui.dp(HomeActivity.this, 12);
                tile.setPadding(pad, pad, pad, pad);
                ImageView icon = new ImageView(HomeActivity.this);
                int size = Ui.dp(HomeActivity.this, 88);
                tile.addView(icon, new LinearLayout.LayoutParams(size, size));
                TextView label = Ui.text(HomeActivity.this, "", 18, R.color.ink);
                label.setGravity(Gravity.CENTER);
                label.setLines(2);
                label.setEllipsize(TextUtils.TruncateAt.END);
                label.setPadding(0, Ui.dp(HomeActivity.this, 8), 0, 0);
                tile.addView(label);
            }
            Apps.Entry entry = shown.get(position);
            ((ImageView) tile.getChildAt(0)).setImageDrawable(entry.icon);
            ((TextView) tile.getChildAt(1)).setText(entry.label);
            return tile;
        }
    }
}
