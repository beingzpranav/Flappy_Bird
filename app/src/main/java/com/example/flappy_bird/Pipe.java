package com.example.flappy_bird;

import android.graphics.*;

public class Pipe {
    public float x, topHeight, gap, width = 110f;
    public boolean passed = false;

    private Paint bodyPaint, capPaint, shinePaint, darkPaint;
    private RectF topRect, bottomRect;

    public Pipe(float x, float topH, float gap) {
        this.x = x; this.topHeight = topH; this.gap = gap;

        bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        capPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
        shinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        darkPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);

        bodyPaint.setColor(Color.parseColor("#00C853"));
        capPaint.setColor(Color.parseColor("#00A846"));
        shinePaint.setColor(Color.parseColor("#40FFFFFF"));
        darkPaint.setColor(Color.parseColor("#007A32"));
        topRect = new RectF();
        bottomRect = new RectF();
    }

    public void update(float speed) { x -= speed; }

    public void draw(Canvas c, int screenH) {
        float capW = width + 22, capH = 34f, cx = x - 11;

        // Top pipe
        c.drawRect(x, 0, x + width, topHeight, bodyPaint);
        c.drawRect(cx, topHeight - capH, cx + capW, topHeight, capPaint);
        // Dark edge
        c.drawRect(x + width - 10, 0, x + width, topHeight, darkPaint);
        // Shine
        c.drawRect(x + 6, 0, x + 18, topHeight, shinePaint);
        c.drawRect(cx + 6, topHeight - capH, cx + 22, topHeight, shinePaint);

        // Bottom pipe
        float botY = topHeight + gap;
        c.drawRect(x, botY, x + width, screenH, bodyPaint);
        c.drawRect(cx, botY, cx + capW, botY + capH, capPaint);
        c.drawRect(x + width - 10, botY, x + width, screenH, darkPaint);
        c.drawRect(x + 6, botY + capH, x + 18, screenH, shinePaint);
        c.drawRect(cx + 6, botY, cx + 22, botY + capH, shinePaint);
    }

    public boolean collidesWith(RectF b) {
        topRect.set(x, 0, x + width, topHeight);
        bottomRect.set(x, topHeight + gap, x + width, 9999);
        return RectF.intersects(b, topRect) || RectF.intersects(b, bottomRect);
    }

    public boolean isOffScreen() { return x + width < 0; }
}