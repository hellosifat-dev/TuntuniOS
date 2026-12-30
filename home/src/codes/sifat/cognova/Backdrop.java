package codes.sifat.cognova;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.util.Log;

import java.io.IOException;

/** The ground of CogNova: one calm colour with a faint warm glow. */
final class Backdrop extends Drawable {
    private static final int VERSION = 3;
    private final Context context;
    private final boolean lock;
    private Bitmap picture;

    /** lock puts the glow low in the middle, for the lock screen. */
    Backdrop(Context context, boolean lock) {
        this.context = context;
        this.lock = lock;
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        picture = null;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        // drawn once and kept: this is behind everything and the tablet is slow
        if (picture == null) {
            picture = Bitmap.createBitmap(b.width(), b.height(), Bitmap.Config.ARGB_8888);
            paint(new Canvas(picture), b.width(), b.height());
        }
        canvas.drawBitmap(picture, b.left, b.top, null);
    }

    private void paint(Canvas canvas, int w, int h) {
        canvas.drawColor(context.getColor(R.color.ink));
        int rust = context.getColor(R.color.rust);
        float reach = Math.max(w, h) * 0.55f;
        float gx = lock ? w / 2f : w * 0.06f, gy = lock ? h * 0.72f : h * 0.18f;
        Paint glow = new Paint(Paint.DITHER_FLAG);
        glow.setShader(new RadialGradient(gx, gy, reach,
                new int[] {fade(rust, 26), fade(rust, 10), fade(rust, 0)}, new float[] {0, 0.42f, 1},
                Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, glow);

    }

    private static int fade(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    /** Gives the lock screen and the list of recent apps the same ground, once for each look. */
    static void useAsWallpaper(Context context) {
        android.content.SharedPreferences kept = context.getSharedPreferences("backdrop", Context.MODE_PRIVATE);
        int wanted = VERSION * 10 + (Look.dark(context) ? 1 : 0);
        if (kept.getInt("version", 0) == wanted) return;
        Context app = context.getApplicationContext().createConfigurationContext(context.getResources().getConfiguration());
        new Thread(() -> {
            int side = Math.max(app.getResources().getDisplayMetrics().widthPixels,
                    app.getResources().getDisplayMetrics().heightPixels);
            side = Math.max(side, 1280);
            Bitmap square = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888);
            Backdrop ground = new Backdrop(app, true);
            ground.paint(new Canvas(square), side, side);
            try {
                WallpaperManager.getInstance(app).setBitmap(square);
                kept.edit().putInt("version", wanted).apply();
            } catch (IOException e) {
                Log.w("CogNova", "the wallpaper was not set", e);
            }
        }).start();
    }

    @Override public void setAlpha(int alpha) {}
    @Override public void setColorFilter(ColorFilter filter) {}
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
