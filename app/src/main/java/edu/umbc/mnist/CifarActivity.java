package edu.umbc.mnist;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.widget.TextView;

public class CifarActivity extends Activity {
    private final String[] classes = {"airplane", "automobile", "bird", "cat", "deer", "dog", "frog", "horse", "ship", "truck"};
    private int index = 0;
    private WebView image;
    private TextView label;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_cifar);
        android.view.View root = findViewById(android.R.id.content);
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        image = findViewById(R.id.cifar_image);
        label = findViewById(R.id.cifar_label);
        findViewById(R.id.next).setOnClickListener(v -> {
            index = (index + 1) % classes.length;
            showImage();
        });
        findViewById(R.id.previous).setOnClickListener(v -> {
            index = (index + classes.length - 1) % classes.length;
            showImage();
        });
        findViewById(R.id.back).setOnClickListener(v -> finish());
        showImage();
    }

    private void showImage() {
        String category = classes[index];
        label.setText(category + "  |  " + (index + 1) + " / " + classes.length);
        // Official dataset sample, displayed at larger size for visibility.
        String url = "https://cave.cs.toronto.edu/kriz/cifar-10-sample/" + category + "1.png";
        String html = "<html><body style='background:#101827;color:white;text-align:center;margin:0'>"
            + "<img src='" + url + "' alt='Dataset image unavailable. Check internet connection.' style='width:90%;max-width:240px;image-rendering:pixelated'>"
            + "</body></html>";
        image.loadDataWithBaseURL("https://cave.cs.toronto.edu/", html, "text/html", "UTF-8", null);
    }
}
