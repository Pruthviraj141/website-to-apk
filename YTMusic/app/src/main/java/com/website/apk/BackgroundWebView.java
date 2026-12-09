package com.website.apk;

import android.content.Context;
import android.view.View;
import android.webkit.WebView;

public class BackgroundWebView extends WebView {

    public BackgroundWebView(Context context) {
        super(context);
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        if (BuildConfig.BACKGROUND_PLAYBACK) {
            super.onWindowVisibilityChanged(View.VISIBLE);
        } else {
            super.onWindowVisibilityChanged(visibility);
        }
    }

    @Override
    public void dispatchWindowVisibilityChanged(int visibility) {
        if (BuildConfig.BACKGROUND_PLAYBACK) {
            super.dispatchWindowVisibilityChanged(View.VISIBLE);
        } else {
            super.dispatchWindowVisibilityChanged(visibility);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        if (BuildConfig.BACKGROUND_PLAYBACK) {
            super.onWindowFocusChanged(true);
        } else {
            super.onWindowFocusChanged(hasWindowFocus);
        }
    }
}

