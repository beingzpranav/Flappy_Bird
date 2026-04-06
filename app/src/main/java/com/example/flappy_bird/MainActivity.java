package com.example.flappy_bird;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private GameView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        gameView = new GameView(this);
        setContentView(gameView);
    }

    @Override protected void onPause()   { super.onPause();   gameView.pause(); }
    @Override protected void onResume()  { super.onResume();  gameView.resume(); }
    @Override protected void onDestroy() { super.onDestroy(); gameView.destroy(); }
}