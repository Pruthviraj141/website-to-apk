package com.website.apk;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_FILE_CHOOSER = 1001;
    private static final int REQ_GEO_PERMISSION = 1002;
    private static final int REQ_MEDIA_PERMISSION = 1003;
    private static final int REQ_NOTIFICATION_PERMISSION = 1004;

    private FrameLayout rootLayout;
    private BackgroundWebView webView;
    private ProgressBar progressBar;
    private LinearLayout errorLayout;

    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;

    private ValueCallback<Uri[]> filePathCallback;
    private String pendingGeoOrigin;
    private GeolocationPermissions.Callback pendingGeoCallback;
    private PermissionRequest pendingMediaRequest;
    private boolean hasMainFrameError = false;
    private volatile boolean isFullscreenMode = false;

    private final BroadcastReceiver playbackReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (webView == null || intent == null || intent.getAction() == null) {
                return;
            }
            String action = intent.getAction();
            if (BackgroundPlaybackService.ACTION_PREVIOUS.equals(action)) {
                webView.evaluateJavascript(
                        "(function(){var b=document.querySelector('.previous-button,tp-yt-paper-icon-button.previous-button,button[aria-label*=\"Previous\"]');if(b)b.click();})();",
                        null
                );
            } else if (BackgroundPlaybackService.ACTION_TOGGLE_PLAYBACK.equals(action)) {
                webView.evaluateJavascript(
                        "(function(){window.__allowUserPause=true;try{var b=document.querySelector('#play-pause-button');if(b){b.click();return;}var m=document.querySelector('video,audio');if(m){if(m.paused){m.play();}else{m.pause();}}}finally{window.__allowUserPause=false;}})();",
                        null
                );
            } else if (BackgroundPlaybackService.ACTION_PLAY.equals(action)) {
                webView.evaluateJavascript(
                        "(function(){var b=document.querySelector('#play-pause-button');if(b&&(b.getAttribute('aria-label')||'').toLowerCase().indexOf('play')!==-1){b.click();return;}var m=document.querySelector('video,audio');if(m&&m.paused)m.play();})();",
                        null
                );
            } else if (BackgroundPlaybackService.ACTION_PAUSE.equals(action)) {
                webView.evaluateJavascript(
                        "(function(){window.__allowUserPause=true;try{var b=document.querySelector('#play-pause-button');if(b&&(b.getAttribute('aria-label')||'').toLowerCase().indexOf('pause')!==-1){b.click();return;}var m=document.querySelector('video,audio');if(m&&!m.paused)m.pause();}finally{window.__allowUserPause=false;}})();",
                        null
                );
            } else if (BackgroundPlaybackService.ACTION_NEXT.equals(action)) {
                webView.evaluateJavascript(
                        "(function(){var b=document.querySelector('.next-button,tp-yt-paper-icon-button.next-button,button[aria-label*=\"Next\"]');if(b)b.click();})();",
                        null
                );
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.parseColor("#030303"));
        getWindow().setNavigationBarColor(Color.parseColor("#030303"));
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(false);
        insetsController.setAppearanceLightNavigationBars(false);

        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.parseColor("#030303"));

        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, windowInsets) -> {
            if (isFullscreenMode) {
                v.setPadding(0, 0, 0, 0);
                return WindowInsetsCompat.CONSUMED;
            }
            Insets sys = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(sys.left, sys.top, sys.right, Math.max(sys.bottom, ime.bottom));
            return WindowInsetsCompat.CONSUMED;
        });

        webView = new BackgroundWebView(this);
        webView.setBackgroundColor(Color.parseColor("#030303"));
        webView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        rootLayout.addView(webView);

        progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(3)
        );
        progressParams.gravity = Gravity.TOP;
        progressBar.setLayoutParams(progressParams);
        progressBar.setProgressTintList(ColorStateList.valueOf(Color.parseColor("#FF0033")));
        progressBar.setMax(100);
        progressBar.setVisibility(View.GONE);
        rootLayout.addView(progressBar);

        errorLayout = createErrorLayout();
        errorLayout.setVisibility(View.GONE);
        rootLayout.addView(errorLayout);

        setContentView(rootLayout);

        configureWebView();
        startBackgroundServiceIfEnabled();
        requestBatteryOptimizationIfNeeded();
        registerPlaybackReceiver();

        webView.loadUrl(getString(R.string.website_url));
    }

    private void requestBatteryOptimizationIfNeeded() {
        if (!BuildConfig.BACKGROUND_PLAYBACK || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return;
        }
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (pm != null && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
            android.content.SharedPreferences prefs = getSharedPreferences("ytmusic_prefs", MODE_PRIVATE);
            if (!prefs.getBoolean("asked_battery_opt", false)) {
                prefs.edit().putBoolean("asked_battery_opt", true).apply();
                try {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    intent.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } catch (ActivityNotFoundException ignored) {
                }
            }
        }
    }

    private void startBackgroundServiceIfEnabled() {
        if (!BuildConfig.BACKGROUND_PLAYBACK) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !hasPermission(Manifest.permission.POST_NOTIFICATIONS)) {
            requestPermissions(
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQ_NOTIFICATION_PERMISSION
            );
        }
        Intent serviceIntent = new Intent(this, BackgroundPlaybackService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
    }

    private void notifyServicePlaybackState(String title, String artist, boolean playing) {
        if (!BuildConfig.BACKGROUND_PLAYBACK) {
            return;
        }
        Intent intent = new Intent(BackgroundPlaybackService.ACTION_UPDATE_METADATA);
        intent.setPackage(getPackageName());
        intent.putExtra(BackgroundPlaybackService.EXTRA_TITLE, title);
        intent.putExtra(BackgroundPlaybackService.EXTRA_ARTIST, artist);
        intent.putExtra(BackgroundPlaybackService.EXTRA_IS_PLAYING, playing);
        sendBroadcast(intent);
    }

    private void registerPlaybackReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(BackgroundPlaybackService.ACTION_PREVIOUS);
        filter.addAction(BackgroundPlaybackService.ACTION_TOGGLE_PLAYBACK);
        filter.addAction(BackgroundPlaybackService.ACTION_PLAY);
        filter.addAction(BackgroundPlaybackService.ACTION_PAUSE);
        filter.addAction(BackgroundPlaybackService.ACTION_NEXT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(playbackReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(playbackReceiver, filter);
        }
    }

    private LinearLayout createErrorLayout() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(Color.parseColor("#030303"));
        int pad = dpToPx(24);
        layout.setPadding(pad, pad, pad, pad);
        layout.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        TextView title = new TextView(this);
        title.setText("No Internet Connection");
        title.setTextSize(20f);
        title.setTextColor(Color.WHITE);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Unable to load the page. Check your connection and try again.");
        subtitle.setTextSize(14f);
        subtitle.setTextColor(Color.parseColor("#AAAAAA"));
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        subParams.topMargin = dpToPx(8);
        subParams.bottomMargin = dpToPx(20);
        subtitle.setLayoutParams(subParams);
        layout.addView(subtitle);

        Button retryBtn = new Button(this);
        retryBtn.setText("Retry");
        retryBtn.setBackgroundColor(Color.parseColor("#FF0033"));
        retryBtn.setTextColor(Color.WHITE);
        retryBtn.setOnClickListener(v -> {
            hasMainFrameError = false;
            errorLayout.setVisibility(View.GONE);
            webView.setVisibility(View.VISIBLE);
            if (webView.getUrl() != null) {
                webView.reload();
            } else {
                webView.loadUrl(getString(R.string.website_url));
            }
        });
        layout.addView(retryBtn);

        return layout;
    }

    private void configureWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setGeolocationEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(false);
        settings.setLayoutAlgorithm(WebSettings.LayoutAlgorithm.NORMAL);
        settings.setTextZoom(100);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setSupportMultipleWindows(false);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(true);

        String ua = settings.getUserAgentString();
        if (ua != null) {
            settings.setUserAgentString(ua.replace("; wv)", ")").replace("Version/4.0 ", ""));
        }

        webView.setVerticalScrollBarEnabled(false);
        webView.setHorizontalScrollBarEnabled(false);
        webView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && BuildConfig.BACKGROUND_PLAYBACK) {
            webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false);
        }

        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void updatePlaybackState(String title, String artist, boolean isPlaying) {
                notifyServicePlaybackState(title, artist, isPlaying);
            }
        }, "AndroidMediaBridge");

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if (BuildConfig.AD_BLOCKER && request != null && AdBlocker.isAdRequest(request.getUrl())) {
                    return AdBlocker.emptyResponse();
                }
                return super.shouldInterceptRequest(view, request);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) {
                    return false;
                }
                if ("tel".equalsIgnoreCase(scheme) || "mailto".equalsIgnoreCase(scheme)) {
                    openExternalUri(uri);
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                if (BuildConfig.BACKGROUND_PLAYBACK) {
                    AdBlocker.injectBackgroundPlayback(view);
                }
                if (BuildConfig.AD_BLOCKER) {
                    AdBlocker.injectAdBlocker(view);
                }
                AdBlocker.injectYtMusicUx(view);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                CookieManager.getInstance().flush();
                if (BuildConfig.BACKGROUND_PLAYBACK) {
                    AdBlocker.injectBackgroundPlayback(view);
                }
                if (BuildConfig.AD_BLOCKER) {
                    AdBlocker.injectAdBlocker(view);
                }
                AdBlocker.injectYtMusicUx(view);
                if (!hasMainFrameError) {
                    errorLayout.setVisibility(View.GONE);
                    webView.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request.isForMainFrame()) {
                    hasMainFrameError = true;
                    webView.setVisibility(View.GONE);
                    errorLayout.setVisibility(View.VISIBLE);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress < 100 && !isFullscreenMode) {
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(newProgress);
                } else {
                    progressBar.setVisibility(View.GONE);
                }
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (customView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                customView = view;
                customViewCallback = callback;
                webView.setVisibility(View.GONE);
                rootLayout.addView(customView, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                setFullscreenImmersive(true);
            }

            @Override
            public void onHideCustomView() {
                if (customView == null) {
                    return;
                }
                rootLayout.removeView(customView);
                customView = null;
                webView.setVisibility(View.VISIBLE);
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                setFullscreenImmersive(false);
                if (customViewCallback != null) {
                    customViewCallback.onCustomViewHidden();
                    customViewCallback = null;
                }
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                        || hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)) {
                    callback.invoke(origin, true, false);
                } else {
                    pendingGeoOrigin = origin;
                    pendingGeoCallback = callback;
                    requestPermissions(
                            new String[]{
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                            },
                            REQ_GEO_PERMISSION
                    );
                }
            }

            @Override
            public void onPermissionRequest(PermissionRequest request) {
                List<String> needed = new ArrayList<>();
                for (String res : request.getResources()) {
                    if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(res)
                            && !hasPermission(Manifest.permission.CAMERA)) {
                        needed.add(Manifest.permission.CAMERA);
                    }
                    if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(res)
                            && !hasPermission(Manifest.permission.RECORD_AUDIO)) {
                        needed.add(Manifest.permission.RECORD_AUDIO);
                    }
                }
                if (needed.isEmpty()) {
                    request.grant(request.getResources());
                } else {
                    pendingMediaRequest = request;
                    requestPermissions(needed.toArray(new String[0]), REQ_MEDIA_PERMISSION);
                }
            }

            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }
                filePathCallback = callback;
                Intent intent = params.createIntent();
                try {
                    startActivityForResult(intent, REQ_FILE_CHOOSER);
                } catch (ActivityNotFoundException e) {
                    filePathCallback = null;
                    return false;
                }
                return true;
            }
        });
    }

    private void setFullscreenImmersive(boolean immersive) {
        isFullscreenMode = immersive;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = immersive
                    ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
            getWindow().setAttributes(lp);
        }
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (immersive) {
            progressBar.setVisibility(View.GONE);
            controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            controller.hide(WindowInsetsCompat.Type.systemBars());
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars());
        }
        ViewCompat.requestApplyInsets(rootLayout);
    }

    private void openExternalUri(Uri uri) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, uri);
            startActivity(intent);
        } catch (ActivityNotFoundException ignored) {
        }
    }

    private boolean hasPermission(String permission) {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_GEO_PERMISSION && pendingGeoCallback != null) {
            boolean granted = false;
            for (int r : grantResults) {
                if (r == PackageManager.PERMISSION_GRANTED) {
                    granted = true;
                    break;
                }
            }
            pendingGeoCallback.invoke(pendingGeoOrigin, granted, false);
            pendingGeoOrigin = null;
            pendingGeoCallback = null;
        } else if (requestCode == REQ_MEDIA_PERMISSION && pendingMediaRequest != null) {
            boolean allGranted = grantResults.length > 0;
            for (int r : grantResults) {
                if (r != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
            if (allGranted) {
                pendingMediaRequest.grant(pendingMediaRequest.getResources());
            } else {
                pendingMediaRequest.deny();
            }
            pendingMediaRequest = null;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE_CHOOSER && filePathCallback != null) {
            Uri[] results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
            filePathCallback.onReceiveValue(results);
            filePathCallback = null;
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (!hasFocus && webView != null && BuildConfig.BACKGROUND_PLAYBACK) {
            webView.evaluateJavascript("window.__preventAutoPause=true;", null);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
        if (webView != null) {
            webView.evaluateJavascript("window.__preventAutoPause=true;", null);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.evaluateJavascript("window.__preventAutoPause=true;", null);
        }
    }

    @Override
    protected void onDestroy() {
        try {
            unregisterReceiver(playbackReceiver);
        } catch (IllegalArgumentException ignored) {
        }
        if (BuildConfig.BACKGROUND_PLAYBACK) {
            stopService(new Intent(this, BackgroundPlaybackService.class));
        }
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        // Do not serialize WEBVIEW_CHROMIUM_STATE into Binder Bundle (prevents TransactionTooLargeException on Android 15).
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onBackPressed() {
        if (customView != null) {
            webView.getWebChromeClient().onHideCustomView();
            return;
        }
        webView.evaluateJavascript(
                "(function(){var p=document.querySelector('ytmusic-player-page[player-page-open]');if(p){var b=document.querySelector('.toggle-player-page-button,ytmusic-player-bar');if(b){b.click();return '1';}}return '0';})();",
                result -> {
                    if ("\"1\"".equals(result)) {
                        return;
                    }
                    if (webView.canGoBack()) {
                        webView.goBack();
                    } else {
                        String currentUrl = webView.getUrl();
                        String homeUrl = getString(R.string.website_url);
                        if (currentUrl != null && !isHomeUrl(currentUrl, homeUrl)) {
                            webView.loadUrl(homeUrl);
                        } else if (BuildConfig.BACKGROUND_PLAYBACK) {
                            moveTaskToBack(true);
                        } else {
                            super.onBackPressed();
                        }
                    }
                }
        );
    }

    private boolean isHomeUrl(String currentUrl, String homeUrl) {
        Uri cur = Uri.parse(currentUrl);
        Uri home = Uri.parse(homeUrl);
        String curPath = cur.getPath() == null ? "/" : cur.getPath();
        String homePath = home.getPath() == null ? "/" : home.getPath();
        if (curPath.isEmpty()) curPath = "/";
        if (homePath.isEmpty()) homePath = "/";
        return curPath.equals(homePath) && cur.getQuery() == null;
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }
}
