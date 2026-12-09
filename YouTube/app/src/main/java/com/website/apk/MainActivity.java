package com.website.apk;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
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
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_FILE_CHOOSER = 1001;
    private static final int REQ_GEO_PERMISSION = 1002;
    private static final int REQ_MEDIA_PERMISSION = 1003;
    private static final int REQ_NOTIFICATION_PERMISSION = 1004;

    private enum PlayerState {
        CLOSED,
        EXPANDED,
        MINIMIZED
    }

    private FrameLayout rootLayout;
    private BackgroundWebView feedWebView;
    private MaterialCardView playerContainer;
    private FrameLayout videoSlot;
    private BackgroundWebView playerWebView;
    private LinearLayout miniBarOverlay;
    private TextView miniTitleView;
    private TextView miniArtistView;
    private ImageButton miniPlayPauseBtn;
    private ProgressBar progressBar;
    private LinearLayout errorLayout;
    private LinearLayout shortsNavBar;

    private View customView;
    private WebChromeClient.CustomViewCallback customViewCallback;

    private ValueCallback<Uri[]> filePathCallback;
    private String pendingGeoOrigin;
    private GeolocationPermissions.Callback pendingGeoCallback;
    private PermissionRequest pendingMediaRequest;
    private boolean hasMainFrameError = false;

    private PlayerState playerState = PlayerState.CLOSED;
    private volatile boolean isVideoPlaying = false;
    private volatile boolean userRequestedPause = false;
    private volatile boolean isOnShorts = false;
    private volatile boolean isFullscreenMode = false;

    private final BroadcastReceiver playbackReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null || intent.getAction() == null) {
                return;
            }
            BackgroundWebView target = playerState != PlayerState.CLOSED ? playerWebView : feedWebView;
            if (target == null) {
                return;
            }
            String action = intent.getAction();
            if (BackgroundPlaybackService.ACTION_PREVIOUS.equals(action)) {
                target.evaluateJavascript(
                        "(function(){var b=document.querySelector('.ytp-prev-button,button[aria-label*=\"Previous\"]');if(b){b.click();}else{history.back();}})();",
                        null
                );
            } else if (BackgroundPlaybackService.ACTION_TOGGLE_PLAYBACK.equals(action)) {
                togglePlaybackInWebView(target);
            } else if (BackgroundPlaybackService.ACTION_PLAY.equals(action)) {
                userRequestedPause = false;
                target.evaluateJavascript(
                        "(function(){var v=document.querySelector('video');if(v&&v.paused)v.play();})();",
                        null
                );
            } else if (BackgroundPlaybackService.ACTION_PAUSE.equals(action)) {
                userRequestedPause = true;
                target.evaluateJavascript(
                        "(function(){window.__allowUserPause=true;try{var v=document.querySelector('video');if(v&&!v.paused)v.pause();}finally{window.__allowUserPause=false;}})();",
                        null
                );
            } else if (BackgroundPlaybackService.ACTION_NEXT.equals(action)) {
                target.evaluateJavascript(
                        "(function(){var b=document.querySelector('.ytp-next-button,button[aria-label*=\"Next\"]');if(b)b.click();})();",
                        null
                );
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.parseColor("#0F0F0F"));
        getWindow().setNavigationBarColor(Color.parseColor("#0F0F0F"));
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(false);
        insetsController.setAppearanceLightNavigationBars(false);

        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.parseColor("#0F0F0F"));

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

        feedWebView = new BackgroundWebView(this);
        feedWebView.setBackgroundColor(Color.parseColor("#0F0F0F"));
        feedWebView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        rootLayout.addView(feedWebView);

        setupPlayerOverlay();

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

        setupShortsControls();

        setContentView(rootLayout);

        configureFeedWebView();
        configurePlayerWebView();
        setupPlayerGestures();
        startBackgroundServiceIfEnabled();
        registerPlaybackReceiver();

        if (savedInstanceState == null) {
            feedWebView.loadUrl(getString(R.string.website_url));
        } else {
            feedWebView.restoreState(savedInstanceState);
        }
    }

    private void setupShortsControls() {
        shortsNavBar = new LinearLayout(this);
        shortsNavBar.setOrientation(LinearLayout.VERTICAL);
        shortsNavBar.setGravity(Gravity.CENTER);
        shortsNavBar.setVisibility(View.GONE);

        Button upBtn = createShortsNavButton("▲", "Previous Short", () -> navigateShort(-1));
        Button downBtn = createShortsNavButton("▼", "Next Short", () -> navigateShort(1));

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(dpToPx(42), dpToPx(42));
        btnParams.bottomMargin = dpToPx(10);
        shortsNavBar.addView(upBtn, btnParams);
        shortsNavBar.addView(downBtn, new LinearLayout.LayoutParams(dpToPx(42), dpToPx(42)));

        FrameLayout.LayoutParams navParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        navParams.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        navParams.rightMargin = dpToPx(10);
        rootLayout.addView(shortsNavBar, navParams);
    }

    private Button createShortsNavButton(String label, String desc, Runnable action) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setTextSize(14f);
        btn.setTextColor(Color.WHITE);
        btn.setPadding(0, 0, 0, 0);
        btn.setContentDescription(desc);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        bg.setColor(Color.parseColor("#99181818"));
        bg.setStroke(dpToPx(1), Color.parseColor("#44FFFFFF"));
        btn.setBackground(bg);
        btn.setOnClickListener(v -> action.run());
        return btn;
    }

    private void navigateShort(int direction) {
        String selector = direction < 0
                ? "#navigation-button-up button, button[aria-label*='Previous']"
                : "#navigation-button-down button, button[aria-label*='Next']";
        String key = direction < 0 ? "ArrowUp" : "ArrowDown";
        int keyCode = direction < 0 ? 38 : 40;
        int androidKey = direction < 0 ? KeyEvent.KEYCODE_DPAD_UP : KeyEvent.KEYCODE_DPAD_DOWN;
        int wheelDelta = direction * 240;
        String js = "(function(){" +
                "var b=document.querySelector(\"" + selector + "\");" +
                "if(b){b.click();}" +
                "else{" +
                "var host=document.querySelector('#shorts-container,ytm-shorts-page,ytm-reel-video-renderer[is-active]')||document.body;" +
                "try{host.dispatchEvent(new WheelEvent('wheel',{deltaY:" + wheelDelta + ",deltaMode:0,bubbles:true,cancelable:true}));}catch(e){}" +
                "document.dispatchEvent(new KeyboardEvent('keydown',{key:'" + key + "',code:'" + key + "',keyCode:" + keyCode + ",which:" + keyCode + ",bubbles:true}));" +
                "var reels=document.querySelectorAll('ytm-reel-video-renderer,reel-video-renderer');" +
                "for(var j=0;j<reels.length;j++){" +
                "if(reels[j].hasAttribute('is-active')){" +
                "var target=reels[j+(" + direction + ")];" +
                "if(target){target.scrollIntoView({behavior:'smooth',block:'start'});break;}" +
                "}" +
                "}" +
                "}" +
                "setTimeout(function(){" +
                "var act=document.querySelector('ytm-reel-video-renderer[is-active] video,reel-video-renderer[is-active] video');" +
                "if(act){" +
                "act.style.opacity='1';act.style.visibility='visible';act.style.transform='translateZ(0)';" +
                "if(act.paused){try{act.play();}catch(e){}}" +
                "var r=act.closest('ytm-reel-video-renderer,reel-video-renderer');" +
                "if(r){var ov=r.querySelectorAll('.ytp-cued-thumbnail-overlay,.player-thumbnail-overlay');for(var k=0;k<ov.length;k++){ov[k].style.display='none';}}" +
                "}" +
                "},220);" +
                "})();";
        feedWebView.evaluateJavascript(js, null);
        feedWebView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, androidKey));
        feedWebView.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, androidKey));
        feedWebView.postDelayed(() -> feedWebView.postInvalidate(), 150);
        feedWebView.postDelayed(() -> feedWebView.postInvalidate(), 380);
    }

    private void updateShortsBarVisibility() {
        if (shortsNavBar == null) {
            return;
        }
        boolean show = isOnShorts && playerState != PlayerState.EXPANDED && !isFullscreenMode;
        shortsNavBar.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void setupPlayerOverlay() {
        playerContainer = new MaterialCardView(this);
        playerContainer.setCardBackgroundColor(Color.parseColor("#0F0F0F"));
        playerContainer.setRadius(0f);
        playerContainer.setCardElevation(0f);
        playerContainer.setStrokeWidth(0);
        playerContainer.setVisibility(View.GONE);
        rootLayout.addView(playerContainer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        FrameLayout innerHost = new FrameLayout(this);
        playerContainer.addView(innerHost, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        videoSlot = new FrameLayout(this);
        videoSlot.setBackgroundColor(Color.BLACK);
        innerHost.addView(videoSlot, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        playerWebView = new BackgroundWebView(this);
        playerWebView.setBackgroundColor(Color.parseColor("#0F0F0F"));
        videoSlot.addView(playerWebView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        miniBarOverlay = new LinearLayout(this);
        miniBarOverlay.setOrientation(LinearLayout.HORIZONTAL);
        miniBarOverlay.setGravity(Gravity.CENTER_VERTICAL);
        miniBarOverlay.setBackgroundColor(Color.parseColor("#212121"));
        miniBarOverlay.setVisibility(View.GONE);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setPadding(dpToPx(12), dpToPx(6), dpToPx(4), dpToPx(6));
        LinearLayout.LayoutParams textColParams = new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.MATCH_PARENT,
                1f
        );
        textCol.setGravity(Gravity.CENTER_VERTICAL);

        miniTitleView = new TextView(this);
        miniTitleView.setText("Playing video");
        miniTitleView.setTextColor(Color.WHITE);
        miniTitleView.setTextSize(13f);
        miniTitleView.setSingleLine(true);
        miniTitleView.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(miniTitleView);

        miniArtistView = new TextView(this);
        miniArtistView.setText(getString(R.string.app_name));
        miniArtistView.setTextColor(Color.parseColor("#AAAAAA"));
        miniArtistView.setTextSize(11f);
        miniArtistView.setSingleLine(true);
        miniArtistView.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(miniArtistView);

        miniBarOverlay.addView(textCol, textColParams);

        miniPlayPauseBtn = new ImageButton(this);
        miniPlayPauseBtn.setBackgroundColor(Color.TRANSPARENT);
        miniPlayPauseBtn.setImageResource(android.R.drawable.ic_media_pause);
        miniPlayPauseBtn.setColorFilter(Color.WHITE);
        miniPlayPauseBtn.setContentDescription("Play or Pause");
        miniPlayPauseBtn.setOnClickListener(v -> togglePlaybackInWebView(playerWebView));
        miniBarOverlay.addView(miniPlayPauseBtn, new LinearLayout.LayoutParams(dpToPx(44), dpToPx(44)));

        ImageButton closeBtn = new ImageButton(this);
        closeBtn.setBackgroundColor(Color.TRANSPARENT);
        closeBtn.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
        closeBtn.setColorFilter(Color.WHITE);
        closeBtn.setContentDescription("Close miniplayer");
        closeBtn.setOnClickListener(v -> closePlayer());
        miniBarOverlay.addView(closeBtn, new LinearLayout.LayoutParams(dpToPx(44), dpToPx(44)));

        FrameLayout.LayoutParams miniOverlayParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        );
        miniOverlayParams.leftMargin = dpToPx(114);
        innerHost.addView(miniBarOverlay, miniOverlayParams);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupPlayerGestures() {
        final float touchSlop = ViewConfiguration.get(this).getScaledTouchSlop() * 0.75f;

        feedWebView.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private boolean swipingShorts = false;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (!isOnShorts || playerState == PlayerState.EXPANDED || customView != null) {
                    return false;
                }
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        swipingShorts = false;
                        return false;
                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downX;
                        float dy = event.getRawY() - downY;
                        if (!swipingShorts && Math.abs(dy) > touchSlop && Math.abs(dy) > Math.abs(dx) * 1.2f) {
                            swipingShorts = true;
                            MotionEvent cancel = MotionEvent.obtain(event);
                            cancel.setAction(MotionEvent.ACTION_CANCEL);
                            v.onTouchEvent(cancel);
                            cancel.recycle();
                        }
                        return swipingShorts;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (swipingShorts) {
                            float dyUp = event.getRawY() - downY;
                            swipingShorts = false;
                            if (dyUp < -dpToPx(40)) {
                                navigateShort(1);
                            } else if (dyUp > dpToPx(40)) {
                                navigateShort(-1);
                            }
                            return true;
                        }
                        return false;
                }
                return false;
            }
        });

        playerWebView.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private boolean tracking = false;
            private boolean dragging = false;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (playerState != PlayerState.EXPANDED || customView != null) {
                    return false;
                }
                int playerZoneHeight = (getResources().getDisplayMetrics().widthPixels * 9 / 16) + dpToPx(24);
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        if (event.getY() <= playerZoneHeight) {
                            downX = event.getRawX();
                            downY = event.getRawY();
                            tracking = true;
                            dragging = false;
                        } else {
                            tracking = false;
                            dragging = false;
                        }
                        return false;

                    case MotionEvent.ACTION_MOVE:
                        if (!tracking) {
                            return false;
                        }
                        float dx = event.getRawX() - downX;
                        float dy = event.getRawY() - downY;
                        if (!dragging && dy > touchSlop && dy > Math.abs(dx) * 1.15f) {
                            dragging = true;
                            MotionEvent cancel = MotionEvent.obtain(event);
                            cancel.setAction(MotionEvent.ACTION_CANCEL);
                            v.onTouchEvent(cancel);
                            cancel.recycle();
                        }
                        if (dragging) {
                            float ty = Math.max(0f, dy * 0.85f);
                            float scale = Math.max(0.86f, 1f - (ty / 2200f));
                            playerContainer.setTranslationY(ty);
                            playerContainer.setScaleX(scale);
                            playerContainer.setScaleY(scale);
                            return true;
                        }
                        return false;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (dragging) {
                            float dyUp = event.getRawY() - downY;
                            tracking = false;
                            dragging = false;
                            if (dyUp > dpToPx(55)) {
                                playerContainer.setTranslationY(0f);
                                playerContainer.setScaleX(1f);
                                playerContainer.setScaleY(1f);
                                minimizePlayer();
                            } else {
                                playerContainer.animate()
                                        .translationY(0f)
                                        .scaleX(1f)
                                        .scaleY(1f)
                                        .setDuration(160)
                                        .start();
                            }
                            return true;
                        }
                        tracking = false;
                        return false;
                }
                return false;
            }
        });

        miniBarOverlay.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private boolean swiping = false;

            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (playerState != PlayerState.MINIMIZED) {
                    return false;
                }
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = event.getRawX();
                        downY = event.getRawY();
                        swiping = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float dx = event.getRawX() - downX;
                        float dy = event.getRawY() - downY;
                        if (!swiping && (Math.abs(dx) > touchSlop || Math.abs(dy) > touchSlop)) {
                            swiping = true;
                        }
                        if (swiping && Math.abs(dx) > Math.abs(dy)) {
                            playerContainer.setTranslationX(dx);
                            playerContainer.setAlpha(Math.max(0.25f, 1f - Math.abs(dx) / dpToPx(240)));
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        float dxUp = event.getRawX() - downX;
                        float dyUp = event.getRawY() - downY;
                        if (!swiping || (Math.abs(dxUp) < touchSlop && Math.abs(dyUp) < touchSlop)) {
                            expandPlayer();
                        } else if (dyUp < -dpToPx(35) && Math.abs(dyUp) > Math.abs(dxUp)) {
                            playerContainer.setTranslationX(0f);
                            playerContainer.setAlpha(1f);
                            expandPlayer();
                        } else if (Math.abs(dxUp) > dpToPx(90)) {
                            playerContainer.setTranslationX(0f);
                            playerContainer.setAlpha(1f);
                            closePlayer();
                        } else {
                            playerContainer.animate().translationX(0f).alpha(1f).setDuration(150).start();
                        }
                        return true;
                }
                return false;
            }
        });
    }

    private void togglePlaybackInWebView(BackgroundWebView target) {
        if (target == null) {
            return;
        }
        target.evaluateJavascript(
                "(function(){var v=document.querySelector('video');if(v){if(v.paused){v.play();return 'play';}else{window.__allowUserPause=true;try{v.pause();}finally{window.__allowUserPause=false;}return 'pause';}}return '';})();",
                value -> userRequestedPause = "\"pause\"".equals(value)
        );
    }

    private void resumeVideoIfNeeded() {
        if (userRequestedPause || !isVideoPlaying || playerWebView == null) {
            return;
        }
        Runnable resume = () -> playerWebView.evaluateJavascript(
                "(function(){var v=document.querySelector('video');if(v&&v.paused&&!v.ended){v.play().catch(function(){});}})();",
                null
        );
        playerWebView.postDelayed(resume, 100);
        playerWebView.postDelayed(resume, 320);
    }

    private void openVideoInPlayer(String url) {
        runOnUiThread(() -> {
            userRequestedPause = false;
            feedWebView.evaluateJavascript(
                    "(function(){var vs=document.querySelectorAll('video');for(var i=0;i<vs.length;i++){vs[i].pause();}})();",
                    null
            );
            expandPlayer();
            playerWebView.loadUrl(url);
        });
    }

    private void expandPlayer() {
        runOnUiThread(() -> {
            playerState = PlayerState.EXPANDED;
            updateShortsBarVisibility();
            playerContainer.setVisibility(View.VISIBLE);
            playerContainer.setTranslationX(0f);
            playerContainer.setTranslationY(0f);
            playerContainer.setScaleX(1f);
            playerContainer.setScaleY(1f);
            playerContainer.setAlpha(1f);
            playerContainer.setCardBackgroundColor(Color.parseColor("#0F0F0F"));
            playerContainer.setRadius(0f);
            playerContainer.setCardElevation(0f);
            playerContainer.setStrokeWidth(0);

            playerContainer.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));

            videoSlot.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));

            playerWebView.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));

            miniBarOverlay.setVisibility(View.GONE);
            playerWebView.evaluateJavascript(
                    "(function(){window.__preventAutoPause=false;var s=document.getElementById('__miniPlayerStyle');if(s)s.remove();})();",
                    null
            );

            if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE) {
                applyLandscapeVideoFullscreen(true);
            }
        });
    }

    private void minimizePlayer() {
        runOnUiThread(() -> {
            if (playerState == PlayerState.CLOSED) {
                return;
            }
            applyLandscapeVideoFullscreen(false);
            boolean wasPlaying = isVideoPlaying && !userRequestedPause;
            playerWebView.evaluateJavascript(
                    "(function(){window.__preventAutoPause=true;window.__allowUserPause=false;})();",
                    null
            );

            playerState = PlayerState.MINIMIZED;
            updateShortsBarVisibility();
            playerContainer.setVisibility(View.VISIBLE);
            playerContainer.setTranslationX(0f);
            playerContainer.setTranslationY(0f);
            playerContainer.setScaleX(1f);
            playerContainer.setScaleY(1f);
            playerContainer.setAlpha(1f);
            playerContainer.setCardBackgroundColor(Color.parseColor("#212121"));
            playerContainer.setRadius(dpToPx(12));
            playerContainer.setCardElevation(dpToPx(8));
            playerContainer.setStrokeColor(Color.parseColor("#26FFFFFF"));
            playerContainer.setStrokeWidth(dpToPx(1));

            int slotW = dpToPx(114);
            int slotH = dpToPx(64);

            FrameLayout.LayoutParams containerParams = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    slotH
            );
            containerParams.gravity = Gravity.BOTTOM;
            containerParams.leftMargin = dpToPx(8);
            containerParams.rightMargin = dpToPx(8);
            containerParams.bottomMargin = dpToPx(52);
            playerContainer.setLayoutParams(containerParams);

            FrameLayout.LayoutParams slotParams = new FrameLayout.LayoutParams(slotW, slotH);
            slotParams.gravity = Gravity.START | Gravity.CENTER_VERTICAL;
            videoSlot.setLayoutParams(slotParams);

            playerWebView.setLayoutParams(new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));

            miniBarOverlay.setVisibility(View.VISIBLE);
            playerWebView.evaluateJavascript(
                    "(function(){var s=document.getElementById('__miniPlayerStyle');if(!s){s=document.createElement('style');s.id='__miniPlayerStyle';s.textContent='#player-container-id,.player-container,#movie_player{position:fixed!important;inset:0!important;width:100vw!important;height:100vh!important;z-index:99999!important;background:#000!important;}video{width:100%!important;height:100%!important;object-fit:cover!important;}.ytp-chrome-top,.ytp-chrome-bottom{display:none!important;}';document.head.appendChild(s);}})();",
                    null
            );
            if (wasPlaying) {
                resumeVideoIfNeeded();
            }
        });
    }

    private void closePlayer() {
        runOnUiThread(() -> {
            applyLandscapeVideoFullscreen(false);
            playerState = PlayerState.CLOSED;
            updateShortsBarVisibility();
            isVideoPlaying = false;
            userRequestedPause = true;
            playerWebView.evaluateJavascript(
                    "(function(){window.__preventAutoPause=false;window.__allowUserPause=true;var v=document.querySelector('video');if(v)v.pause();})();",
                    null
            );
            playerContainer.setVisibility(View.GONE);
            miniBarOverlay.setVisibility(View.GONE);
            playerWebView.loadUrl("about:blank");
            notifyServicePlaybackState(getString(R.string.app_name), "Background playback ready", false);
        });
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
        Intent intent = new Intent(this, BackgroundPlaybackService.class);
        intent.setAction(BackgroundPlaybackService.ACTION_UPDATE_METADATA);
        intent.putExtra(BackgroundPlaybackService.EXTRA_TITLE, title);
        intent.putExtra(BackgroundPlaybackService.EXTRA_ARTIST, artist);
        intent.putExtra(BackgroundPlaybackService.EXTRA_IS_PLAYING, playing);
        startService(intent);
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
        layout.setBackgroundColor(Color.parseColor("#0F0F0F"));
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
            feedWebView.setVisibility(View.VISIBLE);
            if (feedWebView.getUrl() != null) {
                feedWebView.reload();
            } else {
                feedWebView.loadUrl(getString(R.string.website_url));
            }
        });
        layout.addView(retryBtn);

        return layout;
    }

    private void applyCommonSettings(BackgroundWebView wv) {
        WebSettings settings = wv.getSettings();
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

        wv.setVerticalScrollBarEnabled(false);
        wv.setHorizontalScrollBarEnabled(false);
        wv.setOverScrollMode(View.OVER_SCROLL_NEVER);

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(wv, true);
    }

    private void configureFeedWebView() {
        applyCommonSettings(feedWebView);

        feedWebView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void openVideo(String url) {
                if (url != null && !url.isEmpty()) {
                    openVideoInPlayer(url);
                }
            }

            @JavascriptInterface
            public void minimizePlayer() {
                MainActivity.this.minimizePlayer();
            }

            @JavascriptInterface
            public void onOpenShorts() {
                if (playerState != PlayerState.CLOSED) {
                    closePlayer();
                }
            }

            @JavascriptInterface
            public void onPathChanged(boolean shorts) {
            }
        }, "AndroidNavBridge");

        feedWebView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void updatePlaybackState(String title, String artist, boolean isPlaying, boolean watching) {
                if (playerState == PlayerState.CLOSED) {
                    isVideoPlaying = isPlaying;
                    notifyServicePlaybackState(title, artist, isPlaying);
                }
            }
        }, "AndroidMediaBridge");

        feedWebView.setWebViewClient(new WebViewClient() {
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
                    String path = uri.getPath();
                    if (path != null && path.startsWith("/watch")) {
                        openVideoInPlayer(uri.toString());
                        return true;
                    }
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
                AdBlocker.injectFeedUx(view);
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
                AdBlocker.injectFeedUx(view);
                if (!hasMainFrameError) {
                    errorLayout.setVisibility(View.GONE);
                    feedWebView.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request.isForMainFrame()) {
                    hasMainFrameError = true;
                    feedWebView.setVisibility(View.GONE);
                    errorLayout.setVisibility(View.VISIBLE);
                }
            }
        });

        feedWebView.setWebChromeClient(createSharedChromeClient(false));
    }

    private void configurePlayerWebView() {
        applyCommonSettings(playerWebView);

        playerWebView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void openVideo(String url) {
                if (url != null && !url.isEmpty()) {
                    openVideoInPlayer(url);
                }
            }

            @JavascriptInterface
            public void minimizePlayer() {
                MainActivity.this.minimizePlayer();
            }

            @JavascriptInterface
            public void onOpenShorts() {
            }

            @JavascriptInterface
            public void onPathChanged(boolean shorts) {
            }
        }, "AndroidNavBridge");

        playerWebView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void updatePlaybackState(String title, String artist, boolean isPlaying, boolean watching) {
                isVideoPlaying = isPlaying;
                runOnUiThread(() -> {
                    if (title != null && !title.isEmpty()) {
                        miniTitleView.setText(title);
                    }
                    if (artist != null && !artist.isEmpty()) {
                        miniArtistView.setText(artist);
                    }
                    miniPlayPauseBtn.setImageResource(isPlaying
                            ? android.R.drawable.ic_media_pause
                            : android.R.drawable.ic_media_play);
                });
                notifyServicePlaybackState(title, artist, isPlaying);
            }
        }, "AndroidMediaBridge");

        playerWebView.setWebViewClient(new WebViewClient() {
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
                if ("about:blank".equals(url)) {
                    return;
                }
                if (BuildConfig.BACKGROUND_PLAYBACK) {
                    AdBlocker.injectBackgroundPlayback(view);
                }
                if (BuildConfig.AD_BLOCKER) {
                    AdBlocker.injectAdBlocker(view);
                }
                AdBlocker.injectPlayerUx(view);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if ("about:blank".equals(url)) {
                    return;
                }
                CookieManager.getInstance().flush();
                if (BuildConfig.BACKGROUND_PLAYBACK) {
                    AdBlocker.injectBackgroundPlayback(view);
                }
                if (BuildConfig.AD_BLOCKER) {
                    AdBlocker.injectAdBlocker(view);
                }
                AdBlocker.injectPlayerUx(view);
            }
        });

        playerWebView.setWebChromeClient(createSharedChromeClient(true));
    }

    private WebChromeClient createSharedChromeClient(boolean isPlayer) {
        return new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (isPlayer && playerState != PlayerState.EXPANDED) {
                    return;
                }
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
                feedWebView.setVisibility(View.GONE);
                playerContainer.setVisibility(View.GONE);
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
                feedWebView.setVisibility(View.VISIBLE);
                if (playerState != PlayerState.CLOSED) {
                    playerContainer.setVisibility(View.VISIBLE);
                }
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
        };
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

    private void applyLandscapeVideoFullscreen(boolean enable) {
        if (playerWebView == null) {
            return;
        }
        setFullscreenImmersive(enable);
        if (enable) {
            playerWebView.evaluateJavascript(
                    "(function(){var s=document.getElementById('__landscapeFullStyle');if(!s){s=document.createElement('style');s.id='__landscapeFullStyle';s.textContent='#player-container-id,.player-container,#movie_player,.html5-video-player{position:fixed!important;inset:0!important;width:100vw!important;height:100vh!important;z-index:99999!important;background:#000!important;}video{width:100vw!important;height:100vh!important;object-fit:cover!important;}';document.head.appendChild(s);}})();",
                    null
            );
        } else {
            playerWebView.evaluateJavascript(
                    "(function(){var s=document.getElementById('__landscapeFullStyle');if(s)s.remove();var v=document.querySelector('video');if(v)v.style.objectFit='';})();",
                    null
            );
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (customView != null) {
            setFullscreenImmersive(true);
            return;
        }
        if (playerState == PlayerState.EXPANDED) {
            applyLandscapeVideoFullscreen(newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE);
        }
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
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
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
        feedWebView.saveState(outState);
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onBackPressed() {
        if (customView != null) {
            playerWebView.getWebChromeClient().onHideCustomView();
        } else if (playerState == PlayerState.EXPANDED) {
            minimizePlayer();
        } else if (feedWebView.canGoBack()) {
            feedWebView.goBack();
        } else {
            String currentUrl = feedWebView.getUrl();
            String homeUrl = getString(R.string.website_url);
            if (currentUrl != null && !isHomeUrl(currentUrl, homeUrl)) {
                feedWebView.loadUrl(homeUrl);
            } else {
                super.onBackPressed();
            }
        }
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
