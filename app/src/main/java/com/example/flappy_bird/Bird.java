package com.example.flappy_bird;

import android.content.Context;
import android.graphics.*;

public class Bird {
    public float x, y, vy = 0;
    public final float radius = 36f;

    private static final float GRAVITY = 0.55f;
    private static final float FLAP    = -12.8f;
    private static final float MAX_FALL_SPEED = 16f;

    private Bitmap birdBitmap;
    private Paint bitmapPaint, glowPaint;
    private Paint bodyPaint, bellyPaint, eyePaint, pupilPaint, beakPaint, wingPaint, shinePaint;
    private RectF wingRect;
    private final Path beakPath = new Path();
    private final RectF boundsRect = new RectF();
    private boolean hasImage = false;

    private float wingAngle = 0f, wingDir = 1f;

    public Bird(Context context, float x, float y) {
        this.x = x;
        this.y = y;

        bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bitmapPaint.setFilterBitmap(true);
        bitmapPaint.setDither(true);

        glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setColor(Color.parseColor("#80FFD740"));
        glowPaint.setMaskFilter(new BlurMaskFilter(28f, BlurMaskFilter.Blur.NORMAL));

        bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bodyPaint.setColor(Color.parseColor("#FFD740"));
        bellyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bellyPaint.setColor(Color.parseColor("#FFE97A"));
        eyePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        eyePaint.setColor(Color.WHITE);
        pupilPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        pupilPaint.setColor(Color.parseColor("#1A1A2E"));
        beakPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        beakPaint.setColor(Color.parseColor("#FF6F00"));
        wingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        wingPaint.setColor(Color.parseColor("#FFC107"));
        shinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        shinePaint.setColor(Color.WHITE);
        wingRect = new RectF(-radius - 10, -10, -radius + 14, 10);

        // Load bird image from drawable
        try {
            int resId = context.getResources().getIdentifier("bird", "drawable", context.getPackageName());
            if (resId != 0) {
                Bitmap raw = BitmapFactory.decodeResource(context.getResources(), resId);
                if (raw != null) {
                    int size = (int)(radius * 2.4f);
                    birdBitmap = Bitmap.createScaledBitmap(raw, size, size, true);
                    hasImage = true;
                }
            }
        } catch (Exception e) {
            hasImage = false;
        }
    }

    public void update(float frameScale) {
        vy += GRAVITY * frameScale;
        if (vy > MAX_FALL_SPEED) {
            vy = MAX_FALL_SPEED;
        }
        y += vy * frameScale;
        wingAngle += wingDir * 5f;
        if (wingAngle > 25 || wingAngle < -25) wingDir = -wingDir;
    }

    public void flap() { vy = FLAP; }

    public void draw(Canvas c) {
        float rot = Math.min(Math.max(vy * 2.8f, -25f), 80f);
        c.save();
        c.translate(x, y);
        c.rotate(rot);

        // Glow behind bird
        c.drawCircle(0, 0, radius + 8, glowPaint);

        if (hasImage && birdBitmap != null) {
            // Draw image centered
            int hw = birdBitmap.getWidth() / 2;
            int hh = birdBitmap.getHeight() / 2;
            c.drawBitmap(birdBitmap, -hw, -hh, bitmapPaint);
        } else {
            // Fallback drawn bird (same as before)
            drawFallbackBird(c);
        }

        c.restore();
    }

    private void drawFallbackBird(Canvas c) {
        c.save();
        c.rotate(-wingAngle, -8, 0);
        c.drawOval(wingRect, wingPaint);
        c.restore();

        c.drawCircle(0, 0, radius, bodyPaint);
        c.drawCircle(4, 6, radius * 0.55f, bellyPaint);
        c.drawCircle(12, -10, 11f, eyePaint);
        c.drawCircle(14, -10, 6f, pupilPaint);
        c.drawCircle(16, -13, 2.5f, shinePaint);

        beakPath.reset();
        beakPath.moveTo(radius - 2, -4);
        beakPath.lineTo(radius + 20, 0);
        beakPath.lineTo(radius - 2, 8);
        beakPath.close();
        c.drawPath(beakPath, beakPaint);
    }

    public RectF getBounds() {
        boundsRect.set(
                x - radius + 8,
                y - radius + 8,
                x + radius - 8,
                y + radius - 8
        );
        return boundsRect;
    }

    public void recycle() {
        if (birdBitmap != null && !birdBitmap.isRecycled()) {
            birdBitmap.recycle();
        }
    }
}