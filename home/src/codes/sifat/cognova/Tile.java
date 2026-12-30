package codes.sifat.cognova;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;

/** One shape for every app: the system's own apps get a drawn sign, others keep their icon inside it. */
final class Tile extends Drawable {
    private final Drawable icon;
    private final boolean sign;
    private final Paint ground = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();

    Tile(Context context, Drawable icon, boolean sign) {
        this.icon = icon;
        this.sign = sign;
        ground.setColor(context.getColor(R.color.tile));
    }

    private Tile(Tile other) {
        // its own state too, or a vector drawn small is stretched where it is shown larger
        Drawable.ConstantState state = other.icon.getConstantState();
        icon = state == null ? other.icon : state.newDrawable().mutate();
        sign = other.sign;
        ground.set(other.ground);
    }

    /** For a second place on the screen: a drawable has only one size at a time. */
    Tile copy() {
        return new Tile(this);
    }

    @Override
    protected void onBoundsChange(Rect b) {
        shape.reset();
        float r = b.width() * 0.28f;
        shape.addRoundRect(b.left, b.top, b.right, b.bottom, r, r, Path.Direction.CW);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        canvas.drawPath(shape, ground);
        if (!sign && icon instanceof AdaptiveIconDrawable) {
            AdaptiveIconDrawable adaptive = (AdaptiveIconDrawable) icon;
            canvas.save();
            canvas.clipPath(shape);
            // the layers reach a quarter past the visible part on each side
            int extra = b.width() / 4;
            for (Drawable layer : new Drawable[] {adaptive.getBackground(), adaptive.getForeground()}) {
                if (layer == null) continue;
                layer.setBounds(b.left - extra, b.top - extra, b.right + extra, b.bottom + extra);
                layer.draw(canvas);
            }
            canvas.restore();
            return;
        }
        int inset = Math.round(b.width() * (sign ? 0.24f : 0.16f));
        icon.setBounds(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset);
        icon.draw(canvas);
    }

    @Override public void setAlpha(int alpha) {}
    @Override public void setColorFilter(ColorFilter filter) {}
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
