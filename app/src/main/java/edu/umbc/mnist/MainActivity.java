package edu.umbc.mnist;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.widget.RadioGroup;
import java.util.Random;
import android.content.res.AssetFileDescriptor;
import android.widget.TextView;
import android.view.View;
import org.tensorflow.lite.Interpreter;
import java.io.FileInputStream;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Locale;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;


public class MainActivity extends Activity {
    // Create FingerPaint View and paint
    private com.nex3z.fingerpaintview.FingerPaintView paint;
    private Paint pen = new Paint();

    // Create TextViews
    private TextView prompt;
    private TextView result;

    // Create Interpreter
    private Interpreter interpreter;

    // Create miscellaneous values for minigames
    private int mode, target, keys, score;
    private boolean won;
    private final Random random = new Random();


    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        View root = findViewById(android.R.id.content);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });

        // Set paint customizations
        paint = findViewById(R.id.paint);
        result = findViewById(R.id.result);
        prompt = findViewById(R.id.prompt);
        mode = getIntent().getIntExtra("mode", 0);
        pen.setColor(Color.BLACK);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
        pen.setAntiAlias(true);
        pen.setStrokeWidth(36);
        paint.setPen(pen);
        RadioGroup widths = findViewById(R.id.widths);
        widths.setOnCheckedChangeListener((group, id) -> {
            pen.setStrokeWidth(id == R.id.thin ? 28 : id == R.id.thick ? 48 : 36);
            paint.setPen(pen);
        });

        // If user clicks "Main Menu", activity finishes
        findViewById(R.id.back).setOnClickListener(v -> finish());

        // If user selects "Restart Game", reset values and prompt user again
        findViewById(R.id.restart).setOnClickListener(v -> {
            keys = 0;
            score = 0;
            won = false;
            paint.clear();
            target = random.nextInt(10); // Generates new integer to be drawn
            updatePrompt();
            result.setText("Draw the requested digit.");
        });

        findViewById(R.id.restart).setVisibility(mode == 0 ? View.GONE : View.VISIBLE);
        target = random.nextInt(10);
        updatePrompt();
        try {
            // Load the supplied model directly from the assets folder.
            try (AssetFileDescriptor fd = getAssets().openFd("digit.tflite");
                 FileInputStream stream = new FileInputStream(fd.getFileDescriptor())) {
                MappedByteBuffer model = stream.getChannel().map(FileChannel.MapMode.READ_ONLY,
                    fd.getStartOffset(), fd.getDeclaredLength());
                interpreter = new Interpreter(model);
            }
        } catch (Exception e) {
            result.setText("Model could not load: " + e.getMessage());
        }
        findViewById(R.id.detect).setOnClickListener(v -> detect());
        findViewById(R.id.clear).setOnClickListener(v -> {
            paint.clear();
            result.setText("Prediction: —\nProbability: —\nTimeCost: —");
        });
    }

    // Perform machine learning algorithm and start/switch between minigames
    private void detect() {
        if (won || interpreter == null || paint.getWidth() == 0 || paint.getHeight() == 0) return;
        // Export the drawing and convert its pixels into the model input.
        Bitmap drawing = paint.exportToBitmap(280, 280);
        int[] original = new int[280 * 280];
        drawing.getPixels(original, 0, 280, 0, 0, 280, 280);
        int left = 280, top = 280, right = -1, bottom = -1;
        for (int y = 0; y < 280; y++) {
            for (int x = 0; x < 280; x++) {
                if (ink(original[y * 280 + x]) > 0.15f) {
                    left = Math.min(left, x); right = Math.max(right, x);
                    top = Math.min(top, y); bottom = Math.max(bottom, y);
                }
            }
        }
        if (right < left) {
            result.setText("Draw a digit first.");
            return;
        }

        // Find size of the drawing input and resize for bitmap
        int w = right - left + 1, h = bottom - top + 1;
        float scale = 20f / Math.max(w, h);
        int sw = Math.max(1, Math.round(w * scale));
        int sh = Math.max(1, Math.round(h * scale));
        Bitmap small = Bitmap.createBitmap(28, 28, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(small);
        canvas.drawColor(Color.WHITE);
        int dx = (28 - sw) / 2, dy = (28 - sh) / 2;
        canvas.drawBitmap(drawing, new Rect(left, top, right + 1, bottom + 1),
            new Rect(dx, dy, dx + sw, dy + sh), new Paint(Paint.FILTER_BITMAP_FLAG));
        int[] pixels = new int[28 * 28];
        small.getPixels(pixels, 0, 28, 0, 0, 28, 28);
        ByteBuffer input = ByteBuffer.allocateDirect(28 * 28 * 4);
        input.order(ByteOrder.nativeOrder());
        boolean hasInk = false;
        for (int pixel : pixels) {
            // Composite transparent pixels onto white, then invert grayscale.
            float value = (Color.alpha(pixel) / 255f) *
                (1f - (Color.red(pixel) + Color.green(pixel) + Color.blue(pixel)) / 765f);
            input.putFloat(value);
            if (value > 0.2f) hasInk = true;
        }
        input.rewind();

        // If user doesn't draw anything, prompt them to do so
        if (!hasInk) {
            result.setText("Draw a digit first."); return;
        }
        float[][] output = new float[1][10];
        try {
            long start = System.nanoTime();
            interpreter.run(input, output);
            long elapsed = (System.nanoTime() - start) / 1000000;
            int prediction = 0;
            for (int i = 1; i < 10; i++) {
                if (output[0][i] > output[0][prediction]) prediction = i;
            }
            // Find the next two highest probabilities without changing the model.
            int second = -1, third = -1;
            for (int i = 0; i < 10; i++) {
                if (i == prediction) continue;
                if (second == -1 || output[0][i] > output[0][second]) {
                    third = second;
                    second = i;
                } else if (third == -1 || output[0][i] > output[0][third]) third = i;
            }
            // Display algorithm calculations: prediction, probability, time cost
            result.setText(String.format(Locale.US,
                "Prediction: %d\nProbability: %.1f%%\nTime: %d ms\nAlternatives: %d (%.1f%%), %d (%.1f%%)\n%s",
                prediction, output[0][prediction]*100, elapsed,
                second, output[0][second]*100, third, output[0][third]*100,
                output[0][prediction] < 0.7f ? "Low confidence: try redrawing." : "Prediction complete."));
            // Change result based on minigame mode, and whether drawing matches target
                // Only used for minigames 2 & 3
            if (mode != 0) {
                if (prediction == target && output[0][prediction] >= 0.7f) {
                    score++;
                    if (mode == 1) keys++;
                    result.append("\nCorrect! You drew " + target + ".");
                    paint.clear();
                    if (mode == 1 && keys == 3) {
                        won = true;
                        result.append("\nAll three doors unlocked. You win!");
                    } else {
                        target = (target + 1 + random.nextInt(9)) % 10;
                    }
                    updatePrompt();
                } else {
                    result.append("\nTry again. Draw " + target + " clearly.");
                }
            }
        } catch (Exception e) { result.setText("Prediction failed: " + e.getMessage()); }
    }

    // Normalizes pixel color into single digits 0-1
        // Used to determine if ink was drawn on fpv, and where
    private float ink(int pixel) {
        return (Color.alpha(pixel) / 255f) *
            (1f - (Color.red(pixel) + Color.green(pixel) + Color.blue(pixel)) / 765f);
    }

    // Update the prompts based on game mode
        // 0 = Digit Recognition
        // 1 = Guess the Code
        // else = Draw My Number
    private void updatePrompt() {
        if (mode == 0) prompt.setText("Draw one digit from 0 to 9");
        else if (mode == 1) {
            String doors = "";
            for (int i = 0; i < 3; i++) doors += "Door " + (i + 1) + ": " + (i < keys ? "OPEN 🔓" : "LOCKED 🔒") + "\n";
            prompt.setText(doors + "Keys: " + keys + "/3 🔑\n" + (won ? "You win!" : "Draw the number " + target));
        } else prompt.setText("Draw the number " + target + "\nScore: " + score);
    }

    @Override protected void onDestroy() {
        if (interpreter != null) interpreter.close();
        super.onDestroy();
    }
}
