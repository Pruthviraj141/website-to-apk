package com.website.apk;

import android.net.Uri;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;

import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public final class AdBlocker {

    private static final Set<String> AD_HOSTS = new HashSet<>(Arrays.asList(
            "doubleclick.net",
            "googlesyndication.com",
            "googleadservices.com",
            "adservice.google.com",
            "imasdk.googleapis.com",
            "googletagmanager.com",
            "google-analytics.com",
            "analytics.google.com",
            "adnxs.com",
            "pubmatic.com",
            "criteo.com",
            "criteo.net",
            "taboola.com",
            "outbrain.com",
            "scorecardresearch.com",
            "moatads.com",
            "amazon-adsystem.com",
            "rubiconproject.com",
            "openx.net",
            "casalemedia.com",
            "advertising.com",
            "ads-twitter.com",
            "adroll.com",
            "bidswitch.net",
            "sharethrough.com",
            "spotxchange.com",
            "spotx.tv",
            "springserve.com",
            "teads.tv",
            "smartadserver.com",
            "yldbt.com",
            "33across.com",
            "indexexchange.com",
            "media.net",
            "revcontent.com",
            "mgid.com",
            "propellerads.com",
            "popads.net",
            "popcash.net",
            "adsterra.com",
            "exoclick.com",
            "juicyads.com",
            "vungle.com",
            "applovin.com",
            "unityads.unity3d.com",
            "chartboost.com",
            "inmobi.com",
            "flurry.com",
            "adjust.com",
            "branch.io",
            "appsflyer.com",
            "hotjar.com",
            "clarity.ms",
            "omtrdc.net",
            "demdex.net",
            "krxd.net",
            "bluekai.com",
            "quantserve.com"
    ));

    private static final String[] AD_URL_PATTERNS = {
            "ima3.js",
            "imasdk",
            "/gampad/",
            "/pagead/",
            "/api/stats/ads",
            "/ptracking",
            "/get_midroll_info",
            "/youtubei/v1/player/ad_break",
            "vast.xml",
            "vmap.xml",
            "/vast/",
            "/vmap/",
            "vast_tag",
            "ad_break",
            "adformat=",
            "&ad_type=",
            "&oad="
    };

    private static final String AD_BLOCK_JS =
            "(function(){" +
            "if(window.__adBlockerActive)return;" +
            "window.__adBlockerActive=true;" +
            "var s=document.createElement('style');" +
            "s.textContent='" +
            ".video-ads,.vast-container,.ad-overlay,.ytp-ad-module,.ytp-ad-overlay-container," +
            "ytm-promoted-sparkles-web-renderer,ytm-companion-slot-renderer," +
            "ytm-ad-slot-renderer,ytm-banner-promo-renderer,ytm-statement-banner-renderer," +
            "ytd-ad-slot-renderer,ytd-promoted-sparkles-web-renderer,#player-ads," +
            "ins.adsbygoogle,[id^=\"google_ads_\"]," +
            "iframe[src*=\"doubleclick\"],iframe[src*=\"googlesyndication\"]" +
            "{display:none!important;visibility:hidden!important;pointer-events:none!important;}';" +
            "(document.head||document.documentElement).appendChild(s);" +
            "function cleanAds(){" +
            "var rm=document.querySelectorAll('ytm-promoted-sparkles-web-renderer,ytm-companion-slot-renderer,ytm-ad-slot-renderer,ytm-banner-promo-renderer,.video-ads,.vast-container,.ad-overlay,ins.adsbygoogle');" +
            "for(var i=0;i<rm.length;i++){rm[i].remove();}" +
            "var sk=document.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-skip-ad-button,.skip-ad,[class*=\"skipAd\"]');" +
            "if(sk){sk.click();}" +
            "var player=document.querySelector('#movie_player,.html5-video-player');" +
            "if(player&&(player.classList.contains('ad-showing')||player.classList.contains('ad-interrupting'))){" +
            "var v=player.querySelector('video');" +
            "if(v&&isFinite(v.duration)&&v.duration>0){v.muted=true;v.currentTime=v.duration;}" +
            "}" +
            "}" +
            "cleanAds();" +
            "var obs=new MutationObserver(cleanAds);" +
            "if(document.body){obs.observe(document.body,{childList:true,subtree:true});}" +
            "})();";

    private static final String BACKGROUND_PLAYBACK_JS =
            "(function(){" +
            "if(window.__bgPlaybackActive)return;" +
            "window.__bgPlaybackActive=true;" +
            "try{" +
            "Object.defineProperty(document,'hidden',{get:function(){return false;},configurable:true});" +
            "Object.defineProperty(document,'visibilityState',{get:function(){return 'visible';},configurable:true});" +
            "}catch(e){}" +
            "var origAdd=document.addEventListener.bind(document);" +
            "document.addEventListener=function(type,fn,opts){" +
            "if(type==='visibilitychange'||type==='webkitvisibilitychange')return;" +
            "return origAdd(type,fn,opts);" +
            "};" +
            "window.addEventListener('visibilitychange',function(e){e.stopImmediatePropagation();},true);" +
            "})();";

    private AdBlocker() {
    }

    public static boolean isAdRequest(Uri uri) {
        if (uri == null) {
            return false;
        }
        String host = uri.getHost();
        if (host != null) {
            String lowerHost = host.toLowerCase();
            for (String adHost : AD_HOSTS) {
                if (lowerHost.equals(adHost) || lowerHost.endsWith("." + adHost)) {
                    return true;
                }
            }
        }
        String fullUrl = uri.toString().toLowerCase();
        for (String pattern : AD_URL_PATTERNS) {
            if (fullUrl.contains(pattern)) {
                return true;
            }
        }
        return false;
    }

    public static WebResourceResponse emptyResponse() {
        return new WebResourceResponse(
                "text/plain",
                "utf-8",
                new ByteArrayInputStream(new byte[0])
        );
    }

    public static void injectAdBlocker(WebView webView) {
        if (webView != null) {
            webView.evaluateJavascript(AD_BLOCK_JS, null);
        }
    }

    public static void injectBackgroundPlayback(WebView webView) {
        if (webView != null) {
            webView.evaluateJavascript(BACKGROUND_PLAYBACK_JS, null);
        }
    }
}
