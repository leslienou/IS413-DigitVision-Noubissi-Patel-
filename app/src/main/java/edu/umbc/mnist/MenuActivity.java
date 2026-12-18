package edu.umbc.mnist;
import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;

// Launches Main Menu used to Access Minigames
public class MenuActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_menu);
        findViewById(android.R.id.content).setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        // Click "Digit Recognition" button, Plays the Digit Recognition Minigame
        findViewById(R.id.recognize).setOnClickListener(v -> openMode(0));
        // Click "Guess the Code" button, Plays the Guess the Code Minigame
        findViewById(R.id.guess).setOnClickListener(v -> openMode(1));
        // Click "Draw my Number" button, Plays the Draw my Number Minigame
        findViewById(R.id.draw).setOnClickListener(v -> openMode(2));
        findViewById(R.id.cifar_gallery).setOnClickListener(v -> startActivity(new Intent(this, CifarActivity.class)));
    }

    // Function to Play Minigames based on "Mode" integer
    private void openMode(int mode) {
        // Opens MainActivity and passes in integer based on minigame to be played
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("mode", mode);
        startActivity(intent);
    }
}
