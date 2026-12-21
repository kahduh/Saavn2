package com.saavnstream.hd.v16;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {
    private WebView webView;
    private BroadcastReceiver mediaControlReceiver;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        1001
                );
            }
        }

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.addJavascriptInterface(new NativeBridge(), "SaavnNativeBridge");

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> request.grant(request.getResources()));
            }
        });

        mediaControlReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent == null || webView == null) return;
                String action = intent.getAction();
                final String jsAction;
                if (MediaPlaybackService.ACTION_START.equals(action)) jsAction = "play";
                else if (MediaPlaybackService.ACTION_STOP.equals(action)) jsAction = "pause";
                else if (MediaPlaybackService.ACTION_NEXT.equals(action)) jsAction = "next";
                else if (MediaPlaybackService.ACTION_PREV.equals(action)) jsAction = "prev";
                else jsAction = null;

                if (jsAction != null) {
                    webView.post(() -> webView.evaluateJavascript(
                            "if(window.WebToApkOnMediaAction){window.WebToApkOnMediaAction('" + jsAction + "');}",
                            null
                    ));
                }
            }
        };

        IntentFilter filter = new IntentFilter();
        filter.addAction(MediaPlaybackService.ACTION_START);
        filter.addAction(MediaPlaybackService.ACTION_STOP);
        filter.addAction(MediaPlaybackService.ACTION_NEXT);
        filter.addAction(MediaPlaybackService.ACTION_PREV);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(mediaControlReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(mediaControlReceiver, filter);
        }

        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onDestroy() {
        if (mediaControlReceiver != null) {
            try {
                unregisterReceiver(mediaControlReceiver);
            } catch (Exception ignored) {}
            mediaControlReceiver = null;
        }
        super.onDestroy();
    }

    public class NativeBridge {
        @JavascriptInterface
        public void onTrackChange(String jsonStr) {
            try {
                JSONObject obj = new JSONObject(jsonStr);
                String title = obj.optString("title", "SaavnStream HD v16");
                String artist = obj.optString("artist", "Background Audio Active");
                Intent svc = new Intent(MainActivity.this, MediaPlaybackService.class);
                svc.setAction(MediaPlaybackService.ACTION_START);
                svc.putExtra("title", title);
                svc.putExtra("artist", artist);
                ContextCompat.startForegroundService(MainActivity.this, svc);
            } catch (Exception ignored) {}
        }

        @JavascriptInterface
        public void onPlaybackState(boolean isPlaying, long posMs, long durMs) {
            Intent svc = new Intent(MainActivity.this, MediaPlaybackService.class);
            if (isPlaying) {
                svc.setAction(MediaPlaybackService.ACTION_START);
                ContextCompat.startForegroundService(MainActivity.this, svc);
            } else {
                svc.setAction(MediaPlaybackService.ACTION_STOP);
                startService(svc);
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
