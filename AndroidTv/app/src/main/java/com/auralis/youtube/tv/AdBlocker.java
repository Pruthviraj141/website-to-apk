package com.auralis.youtube.tv;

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
            "if(res.adPlacements||res.playerAds||res.adSlots)stripAdsObj(res);" +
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
            "if(url.indexOf('/youtubei/v1/player/ad_break')!==-1){" +
            "return Promise.resolve(new Response('{\"adPlacements\":[]}',{status:200,headers:{'Content-Type':'application/json'}}));" +
            "}" +
            "if(url.indexOf('/api/stats/ads')!==-1||url.indexOf('/ptracking')!==-1){" +
            "return Promise.resolve(new Response('',{status:204}));" +
            "}" +
            "return origFetch.apply(this,arguments);" +
            "};" +
            "}" +
            "}catch(e){}" +
            "var s=document.createElement('style');" +
            "s.textContent='" +
            "::-webkit-scrollbar{display:none;}" +
            ".video-ads,.vast-container,.ad-overlay,.ytp-ad-module,.ytp-ad-overlay-container," +
            "ytlr-ad-slot-renderer,ytd-ad-slot-renderer,ytd-promoted-sparkles-web-renderer,#player-ads," +
            "ins.adsbygoogle,[id^=\"google_ads_\"],iframe[src*=\"doubleclick\"],iframe[src*=\"googlesyndication\"]" +
            "{display:none!important;visibility:hidden!important;height:0!important;pointer-events:none!important;}';" +
            "(document.head||document.documentElement).appendChild(s);" +
            "function skipVideoAd(){" +
            "var player=document.querySelector('#movie_player,.html5-video-player');" +
            "if(player&&(player.classList.contains('ad-showing')||player.classList.contains('ad-interrupting'))){" +
            "var sk=document.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-skip-ad-button,[class*=\"skipAd\"]');" +
            "if(sk){sk.click();}" +
            "var v=player.querySelector('video');" +
            "if(v){v.muted=true;if(isFinite(v.duration)&&v.duration>0){v.currentTime=v.duration;}else{v.playbackRate=16;}}" +
            "}" +
            "}" +
            "function cleanAds(){" +
            "var rm=document.querySelectorAll('ytlr-ad-slot-renderer,ytd-ad-slot-renderer,.video-ads,.vast-container,.ad-overlay,ins.adsbygoogle');" +
            "for(var i=0;i<rm.length;i++){rm[i].remove();}" +
            "skipVideoAd();" +
            "}" +
            "if(location.hostname.indexOf('youtube.com')!==-1){" +
            "var vp=document.querySelector('meta[name=\"viewport\"]');" +
            "if(!vp){vp=document.createElement('meta');vp.name='viewport';(document.head||document.documentElement).appendChild(vp);}" +
            "vp.content='width=1280,initial-scale=1.0,maximum-scale=1.0,user-scalable=no';" +
            "}" +
            "cleanAds();" +
            "var adTimer=null;" +
            "var obs=new MutationObserver(function(){" +
            "if(adTimer)return;" +
            "adTimer=setTimeout(function(){adTimer=null;cleanAds();},600);" +
            "});" +
            "document.addEventListener('play',skipVideoAd,true);" +
            "document.addEventListener('playing',skipVideoAd,true);" +
            "document.addEventListener('durationchange',skipVideoAd,true);" +
            "if(document.body||document.documentElement){obs.observe(document.body||document.documentElement,{childList:true,subtree:true});}" +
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
            if (lowerHost.endsWith(".googlevideo.com") || lowerHost.equals("googlevideo.com")) {
                String q = uri.getQuery();
                return q != null && (q.contains("oad=") || q.contains("ad_type="));
            }
            if (lowerHost.endsWith(".ytimg.com")
                    || lowerHost.endsWith(".ggpht.com")
                    || lowerHost.endsWith(".gstatic.com")
                    || lowerHost.equals("accounts.google.com")
                    || lowerHost.endsWith(".accounts.google.com")) {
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

    public static WebResourceResponse emptyResponse(Uri uri) {
        String path = uri != null && uri.getPath() != null ? uri.getPath() : "";
        if (path.contains("/youtubei/v1/player/ad_break")) {
            return new WebResourceResponse(
                    "application/json",
                    "utf-8",
                    new ByteArrayInputStream("{\"adPlacements\":[]}".getBytes())
            );
        }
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
}

