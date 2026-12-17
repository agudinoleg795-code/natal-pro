package ru.agudin.natalpro;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Base64;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Toast;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.getcapacitor.BridgeActivity;
import com.yandex.mobile.ads.common.*;
import com.yandex.mobile.ads.interstitial.*;
import java.io.*;

public class MainActivity extends BridgeActivity {
    private static final String AD_ID = "R-M-20670603-1";
    private InterstitialAd mAd;
    private InterstitialAdLoader mLoader;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        hideSystemBars();

        YandexAds.initialize(this, () -> {});
        mLoader = new InterstitialAdLoader(this);
        loadAd();

        WebView wv = getBridge().getWebView();
        wv.addJavascriptInterface(new JSBridge(), "Android");
        wv.setDownloadListener((url, ua, cd, mime, len) -> {
            if (url != null && url.startsWith("data:image/")) {
                savePngData(url);
            }
        });
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    private void hideSystemBars() {
        Window window = getWindow();
        WindowCompat.setDecorFitsSystemWindows(window, false);
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false);
        }

        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(window, window.getDecorView());
        if (controller != null) {
            controller.hide(WindowInsetsCompat.Type.systemBars());
            controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    private void loadAd() {
        mLoader.loadAd(new AdRequest.Builder(AD_ID).build(), new InterstitialAdLoadListener() {
            @Override public void onAdLoaded(InterstitialAd ad) {
                mAd = ad;
                mAd.setAdEventListener(new InterstitialAdEventListener() {
                    @Override public void onAdShown() {}
                    @Override public void onAdFailedToShow(AdError e) { mAd = null; loadAd(); }
                    @Override public void onAdDismissed() { mAd = null; loadAd(); }
                    @Override public void onAdClicked() {}
                    @Override public void onAdImpression(ImpressionData d) {}
                });
            }
            @Override public void onAdFailedToLoad(AdRequestError e) { mAd = null; }
        });
    }

    private void savePngData(String dataUrl) {
        try {
            byte[] data = Base64.decode(dataUrl.substring(dataUrl.indexOf(",") + 1), Base64.DEFAULT);
            String name = "natal_chart_" + System.currentTimeMillis() + ".png";
            File f = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), name);
            try (FileOutputStream fos = new FileOutputStream(f)) { fos.write(data); }
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Сохранено в Загрузки: " + name, Toast.LENGTH_LONG).show());
        } catch (Exception e) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, "Ошибка сохранения", Toast.LENGTH_SHORT).show());
        }
    }

    public class JSBridge {
        @JavascriptInterface public void showInterstitial() {
            runOnUiThread(() -> { if (mAd != null) mAd.show(MainActivity.this); else loadAd(); });
        }
    }
}
