package com.example.kana;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Vibrator;
import android.speech.tts.TextToSpeech;
import android.webkit.JavascriptInterface;
import java.util.Locale;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;

public class MainActivity extends Activity implements View.OnApplyWindowInsetsListener {
    private WebView webView;
    private TextToSpeech tts;
    private int lastInsetTopDp = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        webView.setBackgroundColor(Color.parseColor("#0f172a"));
        webView.setWebViewClient(new PageClient());
        webView.getSettings().setMediaPlaybackRequiresUserGesture(false);

        // Hide the native WebView scrollbars (touch scrolling still works)
        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);
        webView.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);

        // Keep screen awake so the screen stays on during practice
        webView.setKeepScreenOn(true);

        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");

        webView.setOnApplyWindowInsetsListener(this);
        webView.addJavascriptInterface(new NativeBridge(), "Native");

        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override public void onInit(int status) {
                if (status == TextToSpeech.SUCCESS) {
                    int r = tts.setLanguage(Locale.JAPANESE);
                    if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts.setLanguage(Locale.JAPAN);
                    }
                    tts.setSpeechRate(0.85f);
                    tts.setPitch(1.0f);
                }
            }
        });

        hideSystemBars();
    }

    // Exposed to the web app as window.Native.speak(...) / window.Native.vibrate(...)
    private class NativeBridge {
        @JavascriptInterface
        public void speak(String text) {
            if (tts != null && text != null) {
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kana");
            }
        }
        @JavascriptInterface
        public void vibrate(String msStr) {
            int ms = 30;
            try { ms = (int) Double.parseDouble(msStr); } catch (Exception e) {}
            if (ms < 1) ms = 1;
            try {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v == null || !v.hasVibrator()) return;
                if (Build.VERSION.SDK_INT >= 26) {
                    Vib26.oneShot(v, ms);
                } else {
                    v.vibrate(ms);
                }
            } catch (Exception e) {}
        }
    }

    // Push the display-cutout top inset to the page (CSS --sat) so the header
    // clears the camera while the gradient still fills behind it.
    @Override
    public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= 28) {
            float density = getResources().getDisplayMetrics().density;
            int top = Api28.cutoutTop(insets);
            lastInsetTopDp = Math.round(top / density);
            pushTopInset(lastInsetTopDp);
        }
        return insets;
    }

    private void pushTopInset(int dp) {
        if (webView == null) return;
        webView.evaluateJavascript(
            "document.documentElement.style.setProperty('--sat','" + dp + "px')", null);
    }

    private class PageClient extends WebViewClient {
        @Override
        public void onPageFinished(WebView view, String url) {
            pushTopInset(lastInsetTopDp);   // re-apply once the page is ready
        }
    }

    // Draw into the camera cutout and go edge-to-edge/immersive (hides the top notch bar)
    private void hideSystemBars() {
        Window window = getWindow();
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            window.setAttributes(lp);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            Api30.hideImmersive(this);
        } else {
            window.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            );
        }
    }

    // Kept in a separate class so API 26 types are only loaded on API 26+ devices
    private static class Vib26 {
        static void oneShot(Vibrator v, int ms) {
            v.vibrate(android.os.VibrationEffect.createOneShot(
                ms, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
        }
    }

    // Kept in a separate class so API 28 types are only loaded on API 28+ devices
    private static class Api28 {
        static int cutoutTop(WindowInsets insets) {
            android.view.DisplayCutout dc = insets.getDisplayCutout();
            return dc != null ? dc.getSafeInsetTop() : 0;
        }
    }

    // Kept in a separate class so API 30 types are only loaded on API 30+ devices
    private static class Api30 {
        static void hideImmersive(Activity a) {
            Window w = a.getWindow();
            w.setDecorFitsSystemWindows(false);
            android.view.WindowInsetsController c = w.getInsetsController();
            if (c != null) {
                c.hide(android.view.WindowInsets.Type.statusBars()
                     | android.view.WindowInsets.Type.navigationBars());
                c.setSystemBarsBehavior(
                    android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        }
    }

    // Handle hardware back button like the browser
    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView != null && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webView != null) webView.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); tts = null; }
        if (webView != null) webView.destroy();
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }
}