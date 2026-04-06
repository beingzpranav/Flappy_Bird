package com.example.flappy_bird;

import android.graphics.*;

public class Cloud {
    public float x, y, speed;
    private float w, h;
    private Paint paint;

    public Cloud(float x, float y, float w, float h, float speed) {
        this.x = x; this.y = y; this.w = w; this.h = h; this.speed = speed;
        paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.parseColor("#DDFFFFFF"));
    }

    public void update(int screenW) {
        x -= speed;
        if (x + w < 0) x = screenW + w;
    }

    public void draw(Canvas c) {
        c.drawOval(new RectF(x, y, x + w, y + h), paint);
        c.drawOval(new RectF(x + w * 0.2f, y - h * 0.4f, x + w * 0.7f, y + h * 0.6f), paint);
        c.drawOval(new RectF(x + w * 0.5f, y - h * 0.2f, x + w, y + h * 0.8f), paint);
    }
}