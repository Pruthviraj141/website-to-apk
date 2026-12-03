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
            "/youtubei/v1/log_event",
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
            "function stripAdsObj(obj){" +
            "if(!obj||typeof obj!=='object')return obj;" +
            "delete obj.adPlacements;delete obj.playerAds;delete obj.adSlots;delete obj.adBreakHeartbeatParams;" +
            "return obj;" +
            "}" +
            "try{" +
            "if(window.ytInitialPlayerResponse)stripAdsObj(window.ytInitialPlayerResponse);" +
            "var origParse=JSON.parse;" +
            "JSON.parse=function(text,reviver){" +
            "var res=origParse.call(this,text,reviver);" +
            "if(res&&typeof res==='object'){" +
            "stripAdsObj(res);" +
            "if(res.playerResponse)stripAdsObj(res.playerResponse);" +
            "}" +
            "return res;" +
            "};" +
            "}catch(e){}" +
            "try{" +
            "var origFetch=window.fetch;" +
            "if(origFetch){" +
            "window.fetch=function(input,init){" +
            "var url=(typeof input==='string')?input:(input&&input.url?input.url:'');" +
            "if(url.indexOf('/youtubei/v1/player/ad_break')!==-1||url.indexOf('/api/stats/ads')!==-1||url.indexOf('/ptracking')!==-1){" +
            "return Promise.resolve(new Response('{}',{status:200,headers:{'Content-Type':'application/json'}}));" +
            "}" +
            "return origFetch.apply(this,arguments).then(function(resp){" +
            "if(url.indexOf('/youtubei/v1/player')!==-1||url.indexOf('/youtubei/v1/next')!==-1||url.indexOf('/youtubei/v1/browse')!==-1){" +
            "var clone=resp.clone();" +
            "return clone.text().then(function(txt){" +
            "try{var d=JSON.parse(txt);stripAdsObj(d);return new Response(JSON.stringify(d),{status:resp.status,statusText:resp.statusText,headers:resp.headers});}" +
            "catch(err){return resp;}" +
            "});" +
            "}" +
            "return resp;" +
            "});" +
            "};" +
            "}" +
            "}catch(e){}" +
            "var s=document.createElement('style');" +
            "s.textContent='" +
            ".video-ads,.vast-container,.ad-overlay,.ytp-ad-module,.ytp-ad-overlay-container," +
            "ytm-promoted-sparkles-web-renderer,ytm-promoted-video-renderer,ytm-companion-slot-renderer," +
            "ytm-ad-slot-renderer,ytm-banner-promo-renderer,ytm-statement-banner-renderer,ytm-mealbar-promo-renderer," +
            "ytd-ad-slot-renderer,ytd-promoted-sparkles-web-renderer,#player-ads," +
            "ins.adsbygoogle,[id^=\"google_ads_\"],a[href*=\"/aclk\"]," +
            "iframe[src*=\"doubleclick\"],iframe[src*=\"googlesyndication\"]" +
            "{display:none!important;visibility:hidden!important;height:0!important;pointer-events:none!important;}';" +
            "(document.head||document.documentElement).appendChild(s);" +
            "function cleanAds(){" +
            "var rm=document.querySelectorAll('ytm-promoted-sparkles-web-renderer,ytm-promoted-video-renderer,ytm-companion-slot-renderer,ytm-ad-slot-renderer,ytm-banner-promo-renderer,ytm-statement-banner-renderer,ytm-mealbar-promo-renderer,.video-ads,.vast-container,.ad-overlay,ins.adsbygoogle');" +
            "for(var i=0;i<rm.length;i++){rm[i].remove();}" +
            "var sk=document.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-skip-ad-button,.skip-ad,[class*=\"skipAd\"]');" +
            "if(sk){sk.click();}" +
            "var player=document.querySelector('#movie_player,.html5-video-player');" +
            "if(player&&(player.classList.contains('ad-showing')||player.classList.contains('ad-interrupting'))){" +
            "var v=player.querySelector('video');" +
            "if(v){v.muted=true;if(isFinite(v.duration)&&v.duration>0){v.currentTime=v.duration;}else{v.playbackRate=16;}}" +
            "}" +
            "}" +
            "cleanAds();" +
            "var obs=new MutationObserver(cleanAds);" +
            "if(document.body||document.documentElement){obs.observe(document.body||document.documentElement,{childList:true,subtree:true});}" +
            "})();";

    private static final String YOUTUBE_UX_JS =
            "(function(){" +
            "if(window.__ytUxActive)return;" +
            "window.__ytUxActive=true;" +
            "var uxStyle=document.createElement('style');" +
            "uxStyle.textContent='body,ytm-app{-webkit-tap-highlight-color:transparent;-webkit-touch-callout:none;-webkit-user-select:none;user-select:none;}input,textarea,[contenteditable]{-webkit-user-select:text;user-select:text;}';" +
            "(document.head||document.documentElement).appendChild(uxStyle);" +
            "var lastKey=location.pathname+location.search;" +
            "var restoreTimer=null;" +
            "function saveScroll(){" +
            "if(location.pathname.indexOf('/watch')!==0){" +
            "try{sessionStorage.setItem('__ytScroll_'+lastKey,String(window.scrollY||0));}catch(e){}" +
            "}" +
            "}" +
            "function restoreScroll(){" +
            "var key=location.pathname+location.search;" +
            "lastKey=key;" +
            "if(location.pathname.indexOf('/watch')===0)return;" +
            "var saved=0;" +
            "try{saved=parseInt(sessionStorage.getItem('__ytScroll_'+key)||'0',10);}catch(e){}" +
            "if(!saved||saved<=0)return;" +
            "if(restoreTimer)clearInterval(restoreTimer);" +
            "var tries=0;" +
            "restoreTimer=setInterval(function(){" +
            "tries++;" +
            "window.scrollTo(0,saved);" +
            "if(Math.abs(window.scrollY-saved)<10||tries>=15){clearInterval(restoreTimer);restoreTimer=null;}" +
            "},100);" +
            "}" +
            "window.addEventListener('scroll',saveScroll,{passive:true});" +
            "window.addEventListener('popstate',function(){setTimeout(restoreScroll,80);});" +
            "document.addEventListener('yt-navigate-finish',function(){setTimeout(restoreScroll,80);});" +
            "var startY=0,tracking=false;" +
            "document.addEventListener('touchstart',function(e){" +
            "if(e.touches.length!==1)return;" +
            "var p=e.target&&e.target.closest?e.target.closest('#player-container-id,.player-container,#movie_player'):null;" +
            "if(p&&!document.fullscreenElement){startY=e.touches[0].clientY;tracking=true;}else{tracking=false;}" +
            "},{passive:true});" +
            "document.addEventListener('touchend',function(e){" +
            "if(!tracking||!e.changedTouches.length)return;" +
            "var dy=e.changedTouches[0].clientY-startY;" +
            "tracking=false;" +
            "if(dy>90){" +
            "var btn=document.querySelector('button[aria-label*=\"Minimize\"],button[aria-label*=\"Collapse\"],.player-minimize-button');" +
            "if(btn){btn.click();}else if(location.pathname.indexOf('/watch')===0){history.back();}" +
            "}" +
            "},{passive:true});" +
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
