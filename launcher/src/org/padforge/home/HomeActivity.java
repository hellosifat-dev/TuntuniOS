package org.padforge.home;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The child's screen: a clock and large tiles for the allowed apps. */
public class HomeActivity extends Activity {
    private final List<Apps.Entry> shown = new ArrayList<>();
    private final TileAdapter adapter = new TileAdapter();
    private View empty;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int side = Ui.dp(this, 32);
        root.setPadding(side, side, side, 0);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextClock clock = new TextClock(this);
        clock.setTextSize(48);
        clock.setTextColor(getColor(R.color.ink));
        titles.addView(clock);
        titles.addView(Ui.text(this, getString(R.string.greeting), 20, R.color.quiet));
        header.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Button parents = new Button(this, null, android.R.attr.borderlessButtonStyle);
        parents.setText(R.string.parents);
        parents.setOnClickListener(v -> openParents());
        header.addView(parents);
        root.addView(header);

        FrameLayout body = new FrameLayout(this);
        GridView grid = new GridView(this);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(Ui.dp(this, 148));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setHorizontalSpacing(Ui.dp(this, 16));
        grid.setVerticalSpacing(Ui.dp(this, 16));
        grid.setPadding(0, Ui.dp(this, 24), 0, Ui.dp(this, 24));
        grid.setClipToPadding(false);
        grid.setSelector(android.R.color.transparent);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, position, id) -> open(shown.get(position)));
        body.addView(grid);
        empty = emptyState();
        body.addView(empty, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        root.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Set<String> allowed = Apps.allowed(this);
        shown.clear();
        for (Apps.Entry entry : Apps.launchable(this)) {
            if (allowed.contains(entry.packageName)) shown.add(entry);
        }
        adapter.notifyDataSetChanged();
        empty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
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

    private View emptyState() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        TextView message = Ui.text(this, getString(R.string.no_apps), 18, R.color.quiet);
        message.setGravity(Gravity.CENTER);
        box.addView(message);
        Button add = new Button(this);
        add.setText(R.string.add_apps);
        add.setOnClickListener(v -> openParents());
        box.addView(add, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return box;
    }

    private final class TileAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int position) { return shown.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View recycled, ViewGroup parent) {
            LinearLayout tile = (LinearLayout) recycled;
            if (tile == null) {
                tile = new LinearLayout(HomeActivity.this);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER);
                tile.setBackgroundResource(R.drawable.tile);
                tile.setMinimumHeight(Ui.dp(HomeActivity.this, 148));
                int pad = Ui.dp(HomeActivity.this, 16);
                tile.setPadding(pad, pad, pad, pad);
                ImageView icon = new ImageView(HomeActivity.this);
                int size = Ui.dp(HomeActivity.this, 72);
                tile.addView(icon, new LinearLayout.LayoutParams(size, size));
                TextView label = Ui.text(HomeActivity.this, "", 16, R.color.ink);
                label.setGravity(Gravity.CENTER);
                label.setSingleLine(true);
                label.setPadding(0, Ui.dp(HomeActivity.this, 12), 0, 0);
                tile.addView(label);
            }
            Apps.Entry entry = shown.get(position);
            ((ImageView) tile.getChildAt(0)).setImageDrawable(entry.icon);
            ((TextView) tile.getChildAt(1)).setText(entry.label);
            return tile;
        }
    }
}
