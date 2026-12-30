package codes.sifat.cognova;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Date;
import java.util.List;
import java.util.Locale;

/** The home screen: the time, and one row of apps that ends in the way to all the others. */
public final class HomeActivity extends Activity {
    private TextView time, date;
    private GridLayout favourites, everything;
    private View drawer;
    private float touchedAt;
    private EditText search;
    private TextView nothing;
    private List<Apps.Entry> all, home;

    private final BroadcastReceiver clock = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { tick(); }
    };
    private final BroadcastReceiver changes = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) { load(); }
    };

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        boolean wide = Look.wide(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackground(new Backdrop(this, false));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        View now = now();
        LinearLayout.LayoutParams middle = new LinearLayout.LayoutParams(-1, 0, 1);
        page.addView(now, middle);
        favourites = new GridLayout(this);
        favourites.setColumnCount(Apps.ON_HOME + 1);
        LinearLayout.LayoutParams foot = new LinearLayout.LayoutParams(-1, -2);
        foot.bottomMargin = Look.dp(this, wide ? 12 : 28);
        page.addView(favourites, foot);
        root.addView(page);

        LinearLayout sheet = drawer();
        drawer = sheet;
        root.addView(drawer);
        FrameLayout both = root;
        both.setSystemUiVisibility(Look.bars(this));
        int side = Look.dp(this, side());
        both.setOnApplyWindowInsetsListener((view, insets) -> {
            for (View content : new View[] {page, sheet}) {
                content.setPadding(side + insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        side + insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets.consumeSystemWindowInsets();
        });
        setContentView(root);

        IntentFilter packages = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
        packages.addAction(Intent.ACTION_PACKAGE_REMOVED);
        packages.addAction(Intent.ACTION_PACKAGE_CHANGED);
        packages.addDataScheme("package");
        registerReceiver(changes, packages);
        load();
        Backdrop.useAsWallpaper(this);
    }

    @Override
    protected void onDestroy() {
        unregisterReceiver(changes);
        super.onDestroy();
    }

    @Override
    protected void onStart() {
        super.onStart();
        IntentFilter filter = new IntentFilter(Intent.ACTION_TIME_TICK);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(clock, filter);
        tick();
    }

    @Override
    protected void onStop() {
        unregisterReceiver(clock);
        close(false);
        super.onStop();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        close(true);     // the home button, pressed at home
    }

    @Override
    public void onBackPressed() {
        close(true);     // there is nothing behind the home screen
    }

    /** A finger that goes up anywhere on the home screen brings all the apps. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent touch) {
        if (touch.getActionMasked() == MotionEvent.ACTION_DOWN) touchedAt = touch.getRawY();
        if (touch.getActionMasked() == MotionEvent.ACTION_UP && drawer.getVisibility() != View.VISIBLE
                && touchedAt - touch.getRawY() > Look.dp(this, 72)) {
            touch.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(touch);
            open();
            return true;
        }
        return super.dispatchTouchEvent(touch);
    }

    private int side() {
        return Look.wide(this) ? 44 : 32;
    }

    // the time

    private View now() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);
        time = Look.text(this, "", 104, R.color.paper, true);
        time.setLetterSpacing(-0.05f);
        time.setIncludeFontPadding(false);
        column.addView(time, new LinearLayout.LayoutParams(-2, -2));
        date = Look.text(this, "", 20, R.color.quiet, false);
        date.setPadding(0, Look.dp(this, 10), 0, 0);
        column.addView(date, new LinearLayout.LayoutParams(-2, -2));
        return column;
    }

    private void tick() {
        Date now = new Date();
        String pattern = DateFormat.is24HourFormat(this) ? "HH:mm" : "h:mm";
        SpannableString shown = new SpannableString(DateFormat.format(pattern, now));
        int colon = TextUtils.indexOf(shown, ':');
        if (colon >= 0) shown.setSpan(new ForegroundColorSpan(getColor(R.color.rust)), colon, colon + 1,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        time.setText(shown);
        date.setText(DateFormat.format(DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM"), now));
    }

    // all apps

    private LinearLayout drawer() {
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackgroundColor(getColor(R.color.ink));
        sheet.setVisibility(View.GONE);
        sheet.setClickable(true);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackground(Look.rounded(this, R.color.surface, 20));
        search = new EditText(this);
        search.setHint(R.string.search_apps);
        search.setHintTextColor(getColor(R.color.quiet));
        search.setTextColor(getColor(R.color.paper));
        search.setTextSize(18);
        search.setBackground(null);
        search.setSingleLine(true);
        search.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setPadding(Look.dp(this, 22), 0, 0, 0);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable words) { show(words.toString()); }
        });
        search.setOnEditorActionListener((view, action, event) -> {
            if (everything.getChildCount() == 0) return true;
            everything.getChildAt(0).performClick();
            return true;
        });
        top.addView(search, new LinearLayout.LayoutParams(0, -1, 1));
        ImageView shut = new ImageView(this);
        shut.setImageResource(R.drawable.ic_close);
        shut.setContentDescription(getString(R.string.close));
        int inset = Look.dp(this, 16);
        shut.setPadding(inset, inset, inset, inset);
        shut.setBackground(Look.touchable(this, 0, 20));
        shut.setOnClickListener(v -> close(true));
        top.addView(shut, new LinearLayout.LayoutParams(Look.dp(this, 60), -1));
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-1, Look.dp(this, 56));
        place.topMargin = Look.dp(this, 14);
        sheet.addView(top, place);

        nothing = Look.text(this, getString(R.string.no_match), 18, R.color.quiet, false);
        nothing.setPadding(Look.dp(this, 22), Look.dp(this, 32), 0, 0);
        nothing.setVisibility(View.GONE);
        sheet.addView(nothing);

        everything = new GridLayout(this);
        everything.setColumnCount(Look.wide(this) ? 6 : 4);
        everything.setPadding(0, Look.dp(this, 20), 0, Look.dp(this, 20));
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(everything);
        sheet.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        return sheet;
    }

    private void open() {
        drawer.setVisibility(View.VISIBLE);
        drawer.setAlpha(0);
        drawer.setTranslationY(Look.dp(this, 40));
        drawer.animate().alpha(1).translationY(0).setDuration(200)
                .setInterpolator(new DecelerateInterpolator(1.6f)).withEndAction(null).start();
    }

    private void close(boolean gently) {
        if (drawer.getVisibility() != View.VISIBLE) return;
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(search.getWindowToken(), 0);
        Runnable gone = () -> {
            drawer.setVisibility(View.GONE);
            search.setText("");
            search.clearFocus();
        };
        if (gently) drawer.animate().alpha(0).translationY(Look.dp(this, 24)).setDuration(140).withEndAction(gone).start();
        else gone.run();
    }

    // apps

    private void load() {
        all = Apps.all(this);
        home = Apps.onHome(this, all);
        favourites.removeAllViews();
        for (Apps.Entry entry : home) favourites.addView(app(entry, favourites), cell());
        View more = app(getString(R.string.all_apps), new Tile(this, getDrawable(R.drawable.ic_apps), true), favourites);
        more.setOnClickListener(v -> open());
        favourites.addView(more, cell());
        show(search.getText().toString());
    }

    private void show(String words) {
        everything.removeAllViews();
        String wanted = words.trim().toLowerCase(Locale.getDefault());
        for (Apps.Entry entry : all) {
            if (entry.label.toLowerCase(Locale.getDefault()).contains(wanted)) everything.addView(app(entry, everything), cell());
        }
        // empty cells keep a short last row from spreading over the whole width
        for (int k = everything.getChildCount(); k > 0 && k < everything.getColumnCount(); k++) {
            everything.addView(new View(this), cell());
        }
        nothing.setVisibility(everything.getChildCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private static GridLayout.LayoutParams cell() {
        GridLayout.LayoutParams cell = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        cell.width = 0;
        return cell;
    }

    private View app(Apps.Entry entry, GridLayout row) {
        View view = app(entry.label, entry.icon.copy(), row);
        view.setOnClickListener(v -> start(entry.intent()));
        view.setOnLongClickListener(v -> { choices(v, entry); return true; });
        return view;
    }

    private View app(String name, Tile sign, GridLayout row) {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        view.setGravity(Gravity.CENTER_HORIZONTAL);
        view.setPadding(0, Look.dp(this, 12), 0, Look.dp(this, 12));
        view.setBackground(Look.touchable(this, 0, 20));
        ImageView icon = new ImageView(this);
        icon.setImageDrawable(sign);
        icon.setScaleType(ImageView.ScaleType.FIT_XY);
        view.addView(icon, new LinearLayout.LayoutParams(Look.dp(this, 60), Look.dp(this, 60)));
        TextView label = Look.text(this, name, 15, R.color.paper, false);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setPadding(Look.dp(this, 2), Look.dp(this, 9), Look.dp(this, 2), 0);
        // with large text set in Android a name can be wider than its place: smaller letters before a cut
        float room = Look.dp(this, (getResources().getConfiguration().screenWidthDp - 2f * side()) / row.getColumnCount() - 4);
        float wanted = label.getPaint().measureText(name);
        if (wanted > room) label.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                Math.max(Look.dp(this, 12), label.getTextSize() * room / wanted * 0.98f));
        view.addView(label, new LinearLayout.LayoutParams(-1, -2));
        view.setContentDescription(name);
        return view;
    }

    private void start(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_SHORT).show();
        }
    }

    private void choices(View anchor, Apps.Entry entry) {
        int at = -1;
        for (int i = 0; i < home.size(); i++) if (home.get(i).name.equals(entry.name)) at = i;
        int place = at;
        PopupMenu menu = new PopupMenu(this, anchor, Gravity.CENTER_HORIZONTAL);
        menu.getMenu().add(place >= 0 ? R.string.take_off_home : R.string.put_on_home).setOnMenuItemClickListener(item -> {
            if (place >= 0) home.remove(place);
            else if (home.size() < Apps.ON_HOME) home.add(entry);
            else {
                Toast.makeText(this, R.string.home_full, Toast.LENGTH_LONG).show();
                return true;
            }
            Apps.keepOnHome(this, home);
            load();
            return true;
        });
        Uri app = Uri.fromParts("package", entry.name.getPackageName(), null);
        menu.getMenu().add(R.string.app_info).setOnMenuItemClickListener(item -> {
            start(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app));
            return true;
        });
        if (entry.removable) menu.getMenu().add(R.string.remove).setOnMenuItemClickListener(item -> {
            start(new Intent(Intent.ACTION_DELETE, app));
            return true;
        });
        menu.show();
    }
}
