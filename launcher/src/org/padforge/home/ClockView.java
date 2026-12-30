package org.padforge.home;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.text.format.DateFormat;
import android.view.View;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** A plain clock face a child can learn from: marigold for hours, blue for minutes. */
final class ClockView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final BroadcastReceiver tick = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refresh();
        }
    };

    ClockView(Context context) {
        super(context);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        IntentFilter filter = new IntentFilter(Intent.ACTION_TIME_TICK);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        getContext().registerReceiver(tick, filter);
        refresh();
    }

    @Override
    protected void onDetachedFromWindow() {
        getContext().unregisterReceiver(tick);
        super.onDetachedFromWindow();
    }

    void refresh() {
        setContentDescription(DateFormat.getTimeFormat(getContext()).format(new Date()));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(cx, cy) - Ui.dp(getContext(), 2);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color(R.color.surface));
        canvas.drawCircle(cx, cy, radius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Ui.dp(getContext(), 2));
        paint.setColor(color(R.color.line));
        canvas.drawCircle(cx, cy, radius, paint);

        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(radius * 0.14f);
        float middle = (paint.ascent() + paint.descent()) / 2f;
        for (int hour = 1; hour <= 12; hour++) {
            double angle = Math.toRadians(hour * 30);
            paint.setColor(color(hour % 3 == 0 ? R.color.ink : R.color.quiet));
            canvas.drawText(String.format(Locale.getDefault(), "%d", hour),
                    cx + (float) Math.sin(angle) * radius * 0.80f,
                    cy - (float) Math.cos(angle) * radius * 0.80f - middle, paint);
        }

        Calendar now = Calendar.getInstance();
        int minute = now.get(Calendar.MINUTE);
        float hourAngle = (now.get(Calendar.HOUR) + minute / 60f) * 30f;
        hand(canvas, cx, cy, hourAngle, radius * 0.44f, radius * 0.085f, R.color.marigold);
        hand(canvas, cx, cy, minute * 6f, radius * 0.66f, radius * 0.05f, R.color.blue);

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color(R.color.ink));
        canvas.drawCircle(cx, cy, radius * 0.055f, paint);
    }

    private void hand(Canvas canvas, float cx, float cy, float degrees,
                      float length, float width, int colorId) {
        double angle = Math.toRadians(degrees);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(width);
        paint.setColor(color(colorId));
        canvas.drawLine(cx, cy,
                cx + (float) Math.sin(angle) * length,
                cy - (float) Math.cos(angle) * length, paint);
    }

    private int color(int id) {
        return getContext().getColor(id);
    }
}
