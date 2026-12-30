package codes.sifat.cognova;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Good places to learn, for children: one app that works without internet, and free sites. */
public final class LearnActivity extends Activity {
    private static final String GAMES = "net.gcompris.full";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean wide = Look.wide(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackground(new Backdrop(this, false));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        TextView title = Look.text(this, getString(R.string.learn), 38, R.color.paper, true);
        title.setPadding(0, Look.dp(this, 26), 0, Look.dp(this, 16));
        page.addView(title);

        GridLayout places = new GridLayout(this);
        places.setColumnCount(wide ? 3 : 2);
        if (Sites.installed(this, GAMES)) {
            add(places, R.string.games, R.string.games_about,
                    v -> startActivity(getPackageManager().getLaunchIntentForPackage(GAMES)));
        }
        site(places, R.string.khan, R.string.khan_about, "https://www.khanacademy.org/");
        site(places, R.string.khan_bangla, R.string.khan_bangla_about, "https://bn.khanacademy.org/");
        site(places, R.string.phet, R.string.phet_about, "https://phet.colorado.edu/en/simulations/browse");
        site(places, R.string.scratch, R.string.scratch_about, "https://scratch.mit.edu/");
        site(places, R.string.pbs, R.string.pbs_about, "https://pbskids.org/");
        site(places, R.string.nasa, R.string.nasa_about, "https://spaceplace.nasa.gov/");
        site(places, R.string.youtube_kids, R.string.youtube_kids_about, "https://www.youtubekids.com/");
        page.addView(places, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(page);
        root.addView(scroll);
        Look.edgeToEdge(root, page, wide ? 44 : 32);
        setContentView(root);
    }

    private void site(GridLayout places, int name, int about, String address) {
        add(places, name, about, v -> Sites.open(this, address));
    }

    private void add(GridLayout places, int name, int about, View.OnClickListener open) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int inset = Look.dp(this, 18);
        card.setPadding(inset, inset, inset, inset);
        card.setMinimumHeight(Look.dp(this, 116));
        card.setBackground(Look.touchable(this, R.color.tile, 20));
        card.setOnClickListener(open);
        card.addView(Look.text(this, getString(name), 19, R.color.paper, true));
        TextView words = Look.text(this, getString(about), 15, R.color.quiet, false);
        words.setPadding(0, Look.dp(this, 5), 0, 0);
        card.addView(words);
        GridLayout.LayoutParams cell = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, GridLayout.FILL), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        cell.width = 0;
        int gap = Look.dp(this, 6);
        cell.setMargins(gap, gap, gap, gap);
        places.addView(card, cell);
    }
}
