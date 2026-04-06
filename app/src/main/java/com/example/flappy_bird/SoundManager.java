package com.example.flappy_bird;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

public class SoundManager {

    private SoundPool soundPool;
    private int soundFlap, soundScore, soundHit, soundSwoosh, soundHacker;
    private boolean loaded = false;
    private int pendingLoads = 0;

    public SoundManager(Context context) {
        try {
            AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();

            soundPool = new SoundPool.Builder()
                    .setMaxStreams(5)
                    .setAudioAttributes(attrs)
                    .build();

            pendingLoads = 5;
            soundPool.setOnLoadCompleteListener((sp, sampleId, status) -> {
                if (status == 0 && pendingLoads > 0) {
                    pendingLoads--;
                    if (pendingLoads == 0) {
                        loaded = true;
                    }
                }
            });

            soundFlap   = soundPool.load(context, R.raw.flap,   1);
            soundScore  = soundPool.load(context, R.raw.score,  1);
            soundHit    = soundPool.load(context, R.raw.hit,    1);
            soundSwoosh = soundPool.load(context, R.raw.swoosh, 1);
            soundHacker = soundPool.load(context, R.raw.hacker, 1);
        } catch (Exception ignored) {
            loaded = false;
            pendingLoads = 0;
            release();
        }
    }

    public void playFlap()   { play(soundFlap,   1.0f); }
    public void playScore()  { play(soundScore,  1.0f); }
    public void playHit()    { play(soundHit,    1.0f); } // ← Called on pipe collision
    public void playSwoosh() { play(soundSwoosh, 0.7f); }
    public void playHacker() { play(soundHacker, 0.9f); }

    private void play(int soundId, float volume) {
        if (loaded && soundId != 0 && soundPool != null) {
            soundPool.play(soundId, volume, volume, 1, 0, 1.0f);
        }
    }

    public void release() {
        loaded = false;
        pendingLoads = 0;
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
    }
}