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
            "adevent.spotify.com",
            "ads.spotify.com",
            "log2.spotify.com",
            "gabo-receiver-service.spotify.com",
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
            "springserve.com",
            "teads.tv",
            "smartadserver.com",
            "media.net",
            "branch.io",
            "adjust.com",
            "appsflyer.com",
            "hotjar.com",
            "clarity.ms",
            "sentry.io",
            "omtrdc.net",
            "demdex.net",
            "quantserve.com"
    ));

    private static final String[] AD_URL_PATTERNS = {
            "/ad-logic/",
            "/ads/v1/",
            "/ads/v2/",
            "/ad-break",
            "adevent",
            "ima3.js",
            "imasdk",
            "/gampad/",
            "/pagead/",
            "vast.xml",
            "vmap.xml",
            "adformat=",
            "&ad_type="
    };

    private static final String AD_BLOCK_JS =
            "(function(){" +
            "if(window.__adBlockerActive)return;" +
            "window.__adBlockerActive=true;" +
            "function isSpotifyAdUrl(u){return u&&(u.indexOf('/ad-logic/')!==-1||u.indexOf('/ads/')!==-1||u.indexOf('adevent')!==-1);}" +
            "try{" +
            "var origFetch=window.fetch;" +
            "if(origFetch){" +
            "window.fetch=function(input,init){" +
            "var url=(typeof input==='string')?input:(input&&input.url?input.url:'');" +
            "if(isSpotifyAdUrl(url)){" +
            "return Promise.resolve(new Response('{}',{status:200,headers:{'Content-Type':'application/json'}}));" +
            "}" +
            "return origFetch.apply(this,arguments);" +
            "};" +
            "}" +
            "}catch(e){}" +
            "try{" +
            "var origOpen=XMLHttpRequest.prototype.open;" +
            "var origSend=XMLHttpRequest.prototype.send;" +
            "XMLHttpRequest.prototype.open=function(m,url){" +
            "this.__reqUrl=url?String(url):'';" +
            "return origOpen.apply(this,arguments);" +
            "};" +
            "XMLHttpRequest.prototype.send=function(){" +
            "if(isSpotifyAdUrl(this.__reqUrl)){" +
            "Object.defineProperty(this,'readyState',{get:function(){return 4;}});" +
            "Object.defineProperty(this,'status',{get:function(){return 200;}});" +
            "Object.defineProperty(this,'responseText',{get:function(){return '{}';}});" +
            "if(this.onload)try{this.onload();}catch(e){}" +
            "return;" +
            "}" +
            "return origSend.apply(this,arguments);" +
            "};" +
            "}catch(e){}" +
            "var s=document.createElement('style');" +
            "s.textContent='" +
            "[data-testid=\"ad-slot\"],[data-testid=\"ads-container\"],[data-testid=\"upgrade-account-button\"]," +
            "a[href*=\"/premium\"],button[aria-label*=\"Upgrade\"],.ads-container,[class*=\"AdSlot\"]," +
            "ins.adsbygoogle,iframe[src*=\"doubleclick\"],iframe[src*=\"googlesyndication\"]" +
            "{display:none!important;visibility:hidden!important;height:0!important;pointer-events:none!important;}';" +
            "(document.head||document.documentElement).appendChild(s);" +
            "function skipSpotifyAd(){" +
            "var adInfo=document.querySelector('[data-testid=\"ad-info\"],[data-testid=\"context-item-info-ad\"]');" +
            "if(adInfo){" +
            "var media=document.querySelector('audio,video');" +
            "if(media){media.muted=true;if(isFinite(media.duration)&&media.duration>0){media.currentTime=media.duration;}else{media.playbackRate=16;}}" +
            "}" +
            "}" +
            "function cleanAds(){" +
            "var rm=document.querySelectorAll('[data-testid=\"ad-slot\"],[data-testid=\"ads-container\"],ins.adsbygoogle');" +
            "for(var i=0;i<rm.length;i++){rm[i].remove();}" +
            "skipSpotifyAd();" +
            "}" +
            "cleanAds();" +
            "var adTimer=null;" +
            "var obs=new MutationObserver(function(){" +
            "skipSpotifyAd();" +
            "if(adTimer)return;" +
            "adTimer=setTimeout(function(){adTimer=null;cleanAds();},250);" +
            "});" +
            "if(document.body||document.documentElement){obs.observe(document.body||document.documentElement,{childList:true,subtree:true});}" +
            "})();";

    private static final String YOUTUBE_UX_JS =
            "(function(){" +
            "if(window.__ytUxActive)return;" +
            "window.__ytUxActive=true;" +
            "var uxStyle=document.createElement('style');" +
            "uxStyle.textContent='::-webkit-scrollbar{display:none;}body{-webkit-tap-highlight-color:transparent;-webkit-touch-callout:none;-webkit-user-select:none;user-select:none;}input,textarea,[contenteditable]{-webkit-user-select:text;user-select:text;}';" +
            "(document.head||document.documentElement).appendChild(uxStyle);" +
            "})();";

    private static final String BACKGROUND_PLAYBACK_JS =
            "(function(){" +
            "if(window.__bgPlaybackActive)return;" +
            "window.__bgPlaybackActive=true;" +
            "try{" +
            "Object.defineProperty(document,'hidden',{get:function(){return false;},configurable:true});" +
            "Object.defineProperty(document,'visibilityState',{get:function(){return 'visible';},configurable:true});" +
            "document.hasFocus=function(){return true;};" +
            "}catch(e){}" +
            "try{" +
            "var origPause=HTMLMediaElement.prototype.pause;" +
            "HTMLMediaElement.prototype.pause=function(){" +
            "if(window.__preventAutoPause&&!window.__allowUserPause){return;}" +
            "return origPause.apply(this,arguments);" +
            "};" +
            "}catch(e){}" +
            "var origAdd=document.addEventListener.bind(document);" +
            "document.addEventListener=function(type,fn,opts){" +
            "if(type==='visibilitychange'||type==='webkitvisibilitychange')return;" +
            "return origAdd(type,fn,opts);" +
            "};" +
            "window.addEventListener('visibilitychange',function(e){e.stopImmediatePropagation();},true);" +
            "var lastMeta='';" +
            "function syncState(){" +
            "if(!window.AndroidMediaBridge)return;" +
            "var title='',artist='',playing=false;" +
            "try{" +
            "if(navigator.mediaSession&&navigator.mediaSession.metadata){" +
            "title=navigator.mediaSession.metadata.title||'';" +
            "artist=navigator.mediaSession.metadata.artist||'';" +
            "}" +
            "if(!title){" +
            "var tEl=document.querySelector('[data-testid=\"context-item-info-title\"]');" +
            "var aEl=document.querySelector('[data-testid=\"context-item-info-subtitles\"]');" +
            "if(tEl)title=tEl.textContent.trim();" +
            "if(aEl)artist=aEl.textContent.trim();" +
            "}" +
            "var pb=document.querySelector('[data-testid=\"control-button-playpause\"]');" +
            "if(pb){" +
            "var lbl=(pb.getAttribute('aria-label')||'').toLowerCase();" +
            "playing=lbl.indexOf('pause')!==-1;" +
            "}else{" +
            "var m=document.querySelector('audio,video');" +
            "if(m)playing=!m.paused&&!m.ended;" +
            "}" +
            "}catch(e){}" +
            "var sig=title+'|'+artist+'|'+playing;" +
            "if(sig!==lastMeta&&(title||playing)){" +
            "lastMeta=sig;" +
            "window.AndroidMediaBridge.updateMetadata(title,artist,playing);" +
            "}" +
            "}" +
            "document.addEventListener('play',syncState,true);" +
            "document.addEventListener('playing',syncState,true);" +
            "document.addEventListener('pause',syncState,true);" +
            "document.addEventListener('ended',syncState,true);" +
            "setInterval(syncState,1200);" +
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
            if (lowerHost.endsWith(".scdn.co")) {
                return false;
            }
            String check = lowerHost;
            while (true) {
                if (AD_HOSTS.contains(check)) {
                    return true;
                }
                int dot = check.indexOf('.');
                if (dot == -1) {
                    break;
                }
                check = check.substring(dot + 1);
            }
        }
        String path = uri.getPath();
        String query = uri.getQuery();
        String target = ((path != null ? path : "") + (query != null ? "?" + query : "")).toLowerCase();
        for (String pattern : AD_URL_PATTERNS) {
            if (target.contains(pattern)) {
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

    public static void injectYouTubeUx(WebView webView) {
        if (webView != null) {
            webView.evaluateJavascript(YOUTUBE_UX_JS, null);
        }
    }

    public static void injectBackgroundPlayback(WebView webView) {
        if (webView != null) {
            webView.evaluateJavascript(BACKGROUND_PLAYBACK_JS, null);
        }
    }
}
