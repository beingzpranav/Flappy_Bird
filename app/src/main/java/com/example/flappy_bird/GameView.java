package com.example.flappy_bird;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.*;

public class GameView extends SurfaceView implements Runnable {

    private Thread gameThread;
    private boolean isPlaying = false;
    private SurfaceHolder holder;
    private Context context;

    private Bird bird;
    private SoundManager soundManager;         // ← Sound system
    private List<Pipe>  pipes   = new ArrayList<>();
    private List<Cloud> clouds  = new ArrayList<>();
    private Random random = new Random();

    private int score = 0, bestScore = 0;
    private static final float GROUND_H = 100f;
    private static final float PIPE_WIDTH = 110f;
    private static final float MIN_CLEAR_HORIZONTAL_DISTANCE = 380f;

    private enum State { IDLE, PLAYING, DEAD }
    private State state = State.IDLE;
    private enum Difficulty { EASY, NORMAL, HARD }
    private static final Difficulty GAME_DIFFICULTY = Difficulty.EASY;

    // Paints
    private Paint groundTop, groundBody, groundLine;
    private Paint scorePaint, scoreShadow, labelPaint;
    private Paint overlayPaint, cardPaint, btnTextPaint, titlePaint, subPaint;
    private Paint starPaint;
    private Paint skyPaint, particlePaint, cardShadowPaint, buttonShadowPaint;
    private Paint overlayHeaderPaint, buttonGradientPaint, scoreBoxLabelPaint;
    private Paint scoreBoxValuePaint;
    private Paint hudCardPaint, hudStrokePaint, hudSubTextPaint, hudValueTextPaint;
    private Paint dividerPaint, badgePaint, badgeTextPaint;
    private Paint scoreBoxBgPaint;
    private final Path starPath = new Path();
    private Shader skyShader;
    private int cachedSkyHeight = -1;
    private final int[] particleColors = {
            Color.parseColor("#FFD740"),
            Color.parseColor("#FF6F00"),
            Color.parseColor("#FFFFFF"),
            Color.parseColor("#00E5FF")
    };

    private float groundOffset = 0f;
    private float scoreScale   = 1f;
    private volatile boolean restartRequested = false;
    private boolean hasPlayed15PointSound = false;
    private float nextPipeDistance = 0f;
    private long lastFrameNanos = 0L;

    private List<float[]> particles = new ArrayList<>();
    // Shake effect on hit
    private float shakeX = 0f, shakeY = 0f;
    private int   shakeFrames = 0;

    private static final class DifficultyTuning {
        final float basePipeSpeed;
        final float maxSpeedBoost;
        final float minGap;
        final float maxGap;
        final float gapTighteningRate;
        final float gapTighteningCap;
        final float minSpacing;
        final float maxSpacing;
        final float spacingTighteningRate;
        final float spacingTighteningCap;
        final float spacingSafetyBoost;

        DifficultyTuning(
                float basePipeSpeed,
                float maxSpeedBoost,
                float minGap,
                float maxGap,
                float gapTighteningRate,
                float gapTighteningCap,
                float minSpacing,
                float maxSpacing,
                float spacingTighteningRate,
                float spacingTighteningCap,
                float spacingSafetyBoost
        ) {
            this.basePipeSpeed = basePipeSpeed;
            this.maxSpeedBoost = maxSpeedBoost;
            this.minGap = minGap;
            this.maxGap = maxGap;
            this.gapTighteningRate = gapTighteningRate;
            this.gapTighteningCap = gapTighteningCap;
            this.minSpacing = minSpacing;
            this.maxSpacing = maxSpacing;
            this.spacingTighteningRate = spacingTighteningRate;
            this.spacingTighteningCap = spacingTighteningCap;
            this.spacingSafetyBoost = spacingSafetyBoost;
        }
    }

    private final DifficultyTuning difficulty = getDifficultyTuning(GAME_DIFFICULTY);

    public GameView(Context context) {
        super(context);
        this.context = context;
        holder = getHolder();
        soundManager = new SoundManager(context);
        initPaints();
    }

    private void initPaints() {
        groundTop  = makeFill(Color.parseColor("#8BC34A"));
        groundBody = makeFill(Color.parseColor("#795548"));
        groundLine = makeFill(Color.parseColor("#6D4C41"));

        scorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        scorePaint.setColor(Color.WHITE);
        scorePaint.setTextAlign(Paint.Align.CENTER);
        scorePaint.setFakeBoldText(true);

        scoreShadow = new Paint(scorePaint);
        scoreShadow.setColor(Color.parseColor("#60000000"));

        labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setColor(Color.parseColor("#CCFFFFFF"));
        labelPaint.setTextAlign(Paint.Align.CENTER);

        overlayPaint = makeFill(Color.parseColor("#A60C1024"));
        cardPaint    = makeFill(Color.WHITE);

        btnTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        btnTextPaint.setColor(Color.WHITE);
        btnTextPaint.setTextAlign(Paint.Align.CENTER);
        btnTextPaint.setFakeBoldText(true);

        titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.parseColor("#1A237E"));
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setFakeBoldText(true);

        subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subPaint.setColor(Color.parseColor("#555555"));
        subPaint.setTextAlign(Paint.Align.CENTER);

        starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        starPaint.setColor(Color.parseColor("#FFD740"));

        skyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        cardShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        cardShadowPaint.setColor(Color.parseColor("#44000000"));
        cardShadowPaint.setMaskFilter(new BlurMaskFilter(20, BlurMaskFilter.Blur.NORMAL));

        buttonShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        buttonShadowPaint.setColor(Color.parseColor("#44000000"));
        buttonShadowPaint.setMaskFilter(new BlurMaskFilter(12, BlurMaskFilter.Blur.NORMAL));

        overlayHeaderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        buttonGradientPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        scoreBoxLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        scoreBoxLabelPaint.setColor(Color.parseColor("#888888"));
        scoreBoxLabelPaint.setTextAlign(Paint.Align.CENTER);
        scoreBoxLabelPaint.setTextSize(22f);

        scoreBoxValuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        scoreBoxValuePaint.setTextAlign(Paint.Align.CENTER);
        scoreBoxValuePaint.setTextSize(48f);
        scoreBoxValuePaint.setFakeBoldText(true);

        hudCardPaint = makeFill(Color.parseColor("#CC111833"));
        hudStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        hudStrokePaint.setStyle(Paint.Style.STROKE);
        hudStrokePaint.setColor(Color.parseColor("#66FFFFFF"));
        hudStrokePaint.setStrokeWidth(2f);

        hudSubTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        hudSubTextPaint.setColor(Color.parseColor("#CCFFFFFF"));
        hudSubTextPaint.setTextAlign(Paint.Align.CENTER);
        hudSubTextPaint.setTextSize(22f);

        hudValueTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        hudValueTextPaint.setColor(Color.WHITE);
        hudValueTextPaint.setFakeBoldText(true);
        hudValueTextPaint.setTextAlign(Paint.Align.CENTER);
        hudValueTextPaint.setTextSize(46f);

        dividerPaint = makeFill(Color.parseColor("#1A000000"));
        badgePaint = makeFill(Color.parseColor("#FFF3E0"));
        badgeTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        badgeTextPaint.setColor(Color.parseColor("#E65100"));
        badgeTextPaint.setTextAlign(Paint.Align.CENTER);
        badgeTextPaint.setFakeBoldText(true);
        badgeTextPaint.setTextSize(24f);

        scoreBoxBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        scoreBoxBgPaint.setStyle(Paint.Style.FILL);
    }

    private Paint makeFill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        return p;
    }

    private void initGame() {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (bird != null) bird.recycle();
        bird = new Bird(context, w / 4f, h / 2f);
        pipes.clear(); particles.clear();
        score = 0; scoreScale = 1f;
        hasPlayed15PointSound = false;
        shakeX = 0; shakeY = 0; shakeFrames = 0;
        restartRequested = false;
        nextPipeDistance = randomPipeSpacing(difficulty.basePipeSpeed);
        lastFrameNanos = 0L;
        state = State.IDLE;

        clouds.clear();
        for (int i = 0; i < 5; i++) {
            clouds.add(new Cloud(
                    random.nextFloat() * w,
                    60 + random.nextFloat() * (h * 0.3f),
                    180 + random.nextFloat() * 140,
                    55 + random.nextFloat() * 40,
                    0.4f + random.nextFloat() * 0.6f
            ));
        }
    }

    @Override
    public void run() {
        while (isPlaying) {
            long start = System.nanoTime();
            float frameScale = 1f;
            if (lastFrameNanos > 0L) {
                float deltaSeconds = (start - lastFrameNanos) / 1_000_000_000f;
                frameScale = deltaSeconds * 60f;
                frameScale = Math.max(0.65f, Math.min(frameScale, 2.2f));
            }
            lastFrameNanos = start;
            if (restartRequested) {
                initGame();
                state = State.PLAYING;
                soundManager.playSwoosh();
            }
            if (state == State.PLAYING) update(frameScale);
            draw();
            long elapsedMs = (System.nanoTime() - start) / 1_000_000L;
            long sleep = 16 - elapsedMs;
            if (sleep > 0) try { Thread.sleep(sleep); } catch (Exception ignored) {}
        }
    }

    private void update(float frameScale) {
        if (bird == null) return;
        bird.update(frameScale);

        float speedBoost = Math.min(score * 0.06f, difficulty.maxSpeedBoost);
        float pipeSpeed = (difficulty.basePipeSpeed + speedBoost) * frameScale;

        groundOffset = (groundOffset + pipeSpeed) % 80f;
        for (Cloud cl : clouds) cl.update(getWidth());
        nextPipeDistance -= pipeSpeed;
        if (nextPipeDistance <= 0f) {
            spawnPipe();
            nextPipeDistance = randomPipeSpacing(pipeSpeed);
        }

        Iterator<Pipe> it = pipes.iterator();
        while (it.hasNext()) {
            Pipe p = it.next();
            p.update(pipeSpeed);
            if (p.isOffScreen()) { it.remove(); continue; }
            if (!p.passed && p.x + p.width < bird.x) {
                p.passed = true;
                score++;
                scoreScale = 1.6f;
                soundManager.playScore();       // ← Score sound
                if (!hasPlayed15PointSound && score >= 15) {
                    hasPlayed15PointSound = true;
                    soundManager.playHacker();
                }
                spawnScoreParticles();
            }
            if (p.collidesWith(bird.getBounds())) die();
        }

        if (scoreScale > 1f) scoreScale -= 0.04f * frameScale;

        if (bird.y + bird.radius > getHeight() - GROUND_H || bird.y - bird.radius < 0) die();

        // Shake decay
        if (shakeFrames > 0) {
            shakeX = (random.nextFloat() - 0.5f) * 18f;
            shakeY = (random.nextFloat() - 0.5f) * 18f;
            shakeFrames--;
        } else { shakeX = 0; shakeY = 0; }

        // Particles
        Iterator<float[]> pi = particles.iterator();
        while (pi.hasNext()) {
            float[] pt = pi.next();
            pt[0] += pt[2] * frameScale;
            pt[1] += pt[3] * frameScale;
            pt[3] += 0.3f * frameScale;
            pt[4] -= frameScale;
            if (pt[4] <= 0) pi.remove();
        }
    }

    private void spawnPipe() {
        float gap = randomGapSize();
        float minTop = 150f;
        float maxTop = getHeight() - gap - 180f - GROUND_H;
        float topHeight;
        if (maxTop <= minTop) {
            topHeight = (getHeight() - GROUND_H - gap) / 2f;
        } else {
            topHeight = minTop + random.nextFloat() * (maxTop - minTop);
        }
        pipes.add(new Pipe(getWidth() + 20, topHeight, gap));
    }

    private float randomGapSize() {
        float scoreTightening = Math.min(
                score * difficulty.gapTighteningRate,
                difficulty.gapTighteningCap
        );
        float minGap = difficulty.minGap - scoreTightening;
        float maxGap = difficulty.maxGap - scoreTightening;
        if (maxGap <= minGap) maxGap = minGap + 1f;
        return minGap + random.nextFloat() * (maxGap - minGap);
    }

    private float randomPipeSpacing(float currentPipeSpeed) {
        float scoreTightening = Math.min(
                score * difficulty.spacingTighteningRate,
                difficulty.spacingTighteningCap
        );
        float minSpacing = difficulty.minSpacing - scoreTightening * 0.35f;
        float maxSpacing = difficulty.maxSpacing - scoreTightening;
        float fairnessFloor = 320f + difficulty.spacingSafetyBoost + (currentPipeSpeed * 10f);
        float passableFloor = PIPE_WIDTH + MIN_CLEAR_HORIZONTAL_DISTANCE;
        minSpacing = Math.max(minSpacing, Math.max(fairnessFloor, passableFloor));
        maxSpacing = Math.max(maxSpacing, minSpacing + 90f);

        if (maxSpacing <= minSpacing) maxSpacing = minSpacing + 1f;
        return minSpacing + random.nextFloat() * (maxSpacing - minSpacing);
    }

    private void spawnScoreParticles() {
        int w = getWidth();
        for (int i = 0; i < 18; i++) {
            particles.add(new float[]{
                    w / 2f + (random.nextFloat() - 0.5f) * 60,
                    180f,
                    (random.nextFloat() - 0.5f) * 12,
                    -random.nextFloat() * 10 - 2,
                    40 + random.nextInt(20), 60f
            });
        }
    }

    private void die() {
        if (state == State.DEAD) return;
        state = State.DEAD;
        if (score > bestScore) bestScore = score;
        soundManager.playHit();   // ← YOUR EDITABLE HIT SOUND fires here
        shakeFrames = 14;         // Screen shake on death
    }

    private void draw() {
        if (!holder.getSurface().isValid()) return;
        Canvas c = null;
        try {
            c = holder.lockCanvas();
            if (c == null) return;
            int w = getWidth(), h = getHeight();

            // Apply screen shake
            c.save();
            c.translate(shakeX, shakeY);

            drawSky(c, w, h);
            for (Cloud cl : clouds) cl.draw(c);
            for (Pipe p : pipes) p.draw(c, h - (int) GROUND_H);
            drawGround(c, w, h);
            if (bird != null) bird.draw(c);
            drawParticles(c);
            drawScore(c, w);

            c.restore();

            if (state == State.IDLE) drawIdleOverlay(c, w, h);
            if (state == State.DEAD) drawDeadOverlay(c, w, h);
        } finally {
            if (c != null) {
                holder.unlockCanvasAndPost(c);
            }
        }
    }

    private void drawSky(Canvas c, int w, int h) {
        int skyHeight = (int) (h - GROUND_H);
        if (skyShader == null || cachedSkyHeight != skyHeight) {
            skyShader = new LinearGradient(
                    0,
                    0,
                    0,
                    skyHeight,
                    Color.parseColor("#1A237E"),
                    Color.parseColor("#42A5F5"),
                    Shader.TileMode.CLAMP
            );
            cachedSkyHeight = skyHeight;
        }
        skyPaint.setShader(skyShader);
        c.drawRect(0, 0, w, h - GROUND_H, skyPaint);
        if (state != State.PLAYING) {
            starPaint.setAlpha(120);
            for (int i = 0; i < 20; i++) {
                c.drawCircle((i * 173) % w, (i * 97) % (h * 0.4f), 2.5f, starPaint);
            }
        }
    }

    private void drawGround(Canvas c, int w, int h) {
        c.drawRect(0, h - GROUND_H, w, h - GROUND_H + 22, groundTop);
        c.drawRect(0, h - GROUND_H + 22, w, h, groundBody);
        groundLine.setAlpha(60);
        for (float lx = -groundOffset; lx < w; lx += 80) {
            c.drawRect(lx, h - GROUND_H + 28, lx + 50, h - GROUND_H + 36, groundLine);
        }
    }

    private void drawScore(Canvas c, int w) {
        if (state == State.IDLE) return;
        float cardW = 220f;
        float cardH = 96f;
        float top = 42f;
        float left = 22f;
        float right = w - cardW - 22f;

        drawHudCard(c, left, top, cardW, cardH, "SCORE", String.valueOf(score));
        drawHudCard(c, right, top, cardW, cardH, "BEST", String.valueOf(bestScore));

        if (scoreScale > 1f) {
            float centerX = left + cardW / 2f;
            float centerY = top + 66f;
            float popSize = 56f * scoreScale;
            scoreShadow.setTextSize(popSize);
            c.drawText(String.valueOf(score), centerX + 2, centerY + 2, scoreShadow);
            scorePaint.setTextSize(popSize);
            c.drawText(String.valueOf(score), centerX, centerY, scorePaint);
        }
    }

    private void drawHudCard(Canvas c, float x, float y, float w, float h, String label, String value) {
        c.drawRoundRect(x, y, x + w, y + h, 20, 20, hudCardPaint);
        c.drawRoundRect(x, y, x + w, y + h, 20, 20, hudStrokePaint);
        c.drawRect(x, y + 34, x + w, y + 36, dividerPaint);
        c.drawText(label, x + w / 2f, y + 26, hudSubTextPaint);
        c.drawText(value, x + w / 2f, y + 76, hudValueTextPaint);
    }

    private void drawParticles(Canvas c) {
        for (float[] pt : particles) {
            particlePaint.setColor(particleColors[(int) pt[4] % particleColors.length]);
            particlePaint.setAlpha((int) (255 * pt[4] / pt[5]));
            c.drawCircle(pt[0], pt[1], 6 * (pt[4] / pt[5]), particlePaint);
        }
    }

    private void drawIdleOverlay(Canvas c, int w, int h) {
        float cW = w * 0.86f, cH = 300f, cX = (w - cW) / 2f, cY = h * 0.24f;
        drawCardShadow(c, cX, cY, cW, cH, 36);
        c.drawRoundRect(cX, cY, cX + cW, cY + cH, 36, 36, cardPaint);
        drawGradientHeader(c, cX, cY, cW, 88,
                Color.parseColor("#0D47A1"),
                Color.parseColor("#1976D2"),
                36);

        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(52f);
        c.drawText("FLAPPY BIRD", w / 2f, cY + 58, titlePaint);

        c.drawRoundRect(cX + cW / 2f - 92, cY + 104, cX + cW / 2f + 92, cY + 148, 22, 22, badgePaint);
        c.drawText(getDifficultyLabel(), w / 2f, cY + 134, badgeTextPaint);

        subPaint.setTextSize(33f);
        subPaint.setColor(Color.parseColor("#263238"));
        c.drawText("Tap to fly through pipes", w / 2f, cY + 198, subPaint);

        subPaint.setTextSize(24f);
        subPaint.setColor(Color.parseColor("#78909C"));
        c.drawText("Smooth controls • Fast restart", w / 2f, cY + 234, subPaint);

        drawButton(c, w, cY + cH + 34, "TAP TO PLAY",
                Color.parseColor("#FF6F00"), Color.parseColor("#E65100"));
    }

    private void drawDeadOverlay(Canvas c, int w, int h) {
        c.drawRect(0, 0, w, h, overlayPaint);
        float cW = w * 0.86f, cH = 390f, cX = (w - cW) / 2f, cY = h * 0.16f;
        drawCardShadow(c, cX, cY, cW, cH, 36);
        c.drawRoundRect(cX, cY, cX + cW, cY + cH, 36, 36, cardPaint);
        drawGradientHeader(c, cX, cY, cW, 82, Color.parseColor("#C62828"), Color.parseColor("#EF5350"), 36);
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(46f);
        c.drawText("GAME OVER", w / 2f, cY + 56, titlePaint);

        float rowY = cY + 116;
        drawScoreBox(c, cX + 24, rowY, (cW - 58) / 2f,
                "SCORE", String.valueOf(score),
                Color.parseColor("#E3F2FD"), Color.parseColor("#1565C0"));
        drawScoreBox(c, cX + cW / 2f + 5, rowY, (cW - 58) / 2f,
                "BEST", String.valueOf(bestScore),
                Color.parseColor("#FFF8E1"), Color.parseColor("#E65100"));

        int stars = score >= 20 ? 3 : score >= 10 ? 2 : score >= 3 ? 1 : 0;
        for (int i = 0; i < 3; i++) {
            starPaint.setColor(i < stars ? Color.parseColor("#FFD740") : Color.parseColor("#DDDDDD"));
            drawStar(c, w / 2f + (i - 1) * 72, cY + 258, 27f);
        }
        subPaint.setTextSize(28f);
        subPaint.setColor(Color.parseColor("#455A64"));
        c.drawText(stars == 3 ? "Amazing!" : stars == 2 ? "Great job!" :
                stars == 1 ? "Keep going!" : "Try harder!", w / 2f, cY + 312, subPaint);

        subPaint.setTextSize(19f);
        subPaint.setColor(Color.parseColor("#90A4AE"));
        c.drawText("Tap anywhere to restart", w / 2f, cY + cH - 46, subPaint);
        c.drawText("Customize hit sound in res/raw/hit.wav", w / 2f, cY + cH - 18, subPaint);

        drawButton(c, w, cY + cH + 26, "PLAY AGAIN",
                Color.parseColor("#1A237E"), Color.parseColor("#283593"));
    }

    private void drawCardShadow(Canvas c, float x, float y, float w, float h, float r) {
        c.drawRoundRect(x + 6, y + 8, x + w + 6, y + h + 8, r, r, cardShadowPaint);
    }

    private void drawGradientHeader(Canvas c, float x, float y, float w, float hh,
                                    int c1, int c2, float radius) {
        overlayHeaderPaint.setShader(new LinearGradient(x, y, x + w, y, c1, c2, Shader.TileMode.CLAMP));
        c.save();
        c.clipRect(x, y, x + w, y + hh);
        c.drawRoundRect(x, y, x + w, y + hh * 2, radius, radius, overlayHeaderPaint);
        c.restore();
    }

    private void drawScoreBox(Canvas c, float x, float y, float bw,
                              String label, String value, int bg, int textC) {
        float bh = 100f;
        scoreBoxBgPaint.setColor(bg);
        c.drawRoundRect(x, y, x + bw, y + bh, 18, 18, scoreBoxBgPaint);
        c.drawText(label, x + bw / 2, y + 32, scoreBoxLabelPaint);
        scoreBoxValuePaint.setColor(textC);
        c.drawText(value, x + bw / 2, y + 82, scoreBoxValuePaint);
    }

    private void drawButton(Canvas c, int w, float y, String text, int c1, int c2) {
        float bW = w * 0.65f, bH = 72f, bX = (w - bW) / 2f;
        c.drawRoundRect(bX + 4, y + 6, bX + bW + 4, y + bH + 6, 36, 36, buttonShadowPaint);
        buttonGradientPaint.setShader(new LinearGradient(bX, y, bX + bW, y, c1, c2, Shader.TileMode.CLAMP));
        c.drawRoundRect(bX, y, bX + bW, y + bH, 36, 36, buttonGradientPaint);
        btnTextPaint.setTextSize(30f);
        c.drawText(text, w / 2f, y + bH / 2 + 11, btnTextPaint);
    }

    private void drawStar(Canvas c, float cx, float cy, float r) {
        starPath.reset();
        for (int i = 0; i < 10; i++) {
            float angle = (float)(Math.PI / 5 * i - Math.PI / 2);
            float rad = i % 2 == 0 ? r : r * 0.45f;
            float px = cx + (float) Math.cos(angle) * rad;
            float py = cy + (float) Math.sin(angle) * rad;
            if (i == 0) {
                starPath.moveTo(px, py);
            } else {
                starPath.lineTo(px, py);
            }
        }
        starPath.close();
        c.drawPath(starPath, starPaint);
    }

    private DifficultyTuning getDifficultyTuning(Difficulty difficulty) {
        switch (difficulty) {
            case EASY:
                return new DifficultyTuning(
                        5.6f,
                        0.9f,
                        380f,
                        470f,
                        1.2f,
                        20f,
                        500f,
                        700f,
                        1.4f,
                        40f,
                        120f
                );
            case HARD:
                return new DifficultyTuning(
                        7.2f,
                        2.7f,
                        265f,
                        355f,
                        2.8f,
                        68f,
                        225f,
                        385f,
                        3.4f,
                        115f,
                        0f
                );
            case NORMAL:
            default:
                return new DifficultyTuning(
                        6.5f,
                        2.1f,
                        340f,
                        430f,
                        1.8f,
                        35f,
                        390f,
                        560f,
                        2.2f,
                        70f,
                        70f
                );
        }
    }

    private String getDifficultyLabel() {
        switch (GAME_DIFFICULTY) {
            case EASY:
                return "EASY MODE";
            case HARD:
                return "HARD MODE";
            case NORMAL:
            default:
                return "NORMAL MODE";
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            if (state == State.IDLE) {
                state = State.PLAYING;
                soundManager.playSwoosh();   // ← Game start sound
                if (bird != null) bird.flap();
            } else if (state == State.PLAYING) {
                if (bird != null) bird.flap();
                soundManager.playFlap();     // ← Flap sound
            } else if (state == State.DEAD) {
                restartRequested = true;
            }
        }
        return true;
    }

    public void pause() {
        isPlaying = false;
        try { if (gameThread != null) gameThread.join(); } catch (Exception ignored) {}
    }

    public void resume() {
        if (isPlaying) return;
        isPlaying = true;
        lastFrameNanos = 0L;
        if (getWidth() > 0) initGame();
        gameThread = new Thread(this);
        gameThread.start();
    }

    public void destroy() {
        soundManager.release();
        if (bird != null) bird.recycle();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        skyShader = null;
        cachedSkyHeight = -1;
        initGame();
    }
}