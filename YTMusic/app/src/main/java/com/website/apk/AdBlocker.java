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
            "if(url.indexOf('/youtubei/v1/player')!==-1||url.indexOf('/youtubei/v1/get_watch')!==-1||url.indexOf('/youtubei/v1/next')!==-1){" +
            "return origFetch.apply(this,arguments).then(function(resp){" +
            "var clone=resp.clone();" +
            "return clone.text().then(function(txt){" +
            "try{var d=JSON.parse(txt);stripAdsObj(d);return new Response(JSON.stringify(d),{status:resp.status,statusText:resp.statusText,headers:resp.headers});}" +
            "catch(err){return resp;}" +
            "});" +
            "});" +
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
            "var u=this.__reqUrl||'';" +
            "if(u.indexOf('/youtubei/v1/player/ad_break')!==-1||u.indexOf('/api/stats/ads')!==-1||u.indexOf('/ptracking')!==-1){" +
            "Object.defineProperty(this,'readyState',{get:function(){return 4;}});" +
            "Object.defineProperty(this,'status',{get:function(){return 200;}});" +
            "Object.defineProperty(this,'responseText',{get:function(){return '{\"adPlacements\":[]}';}});" +
            "if(this.onload)try{this.onload();}catch(e){}" +
            "return;" +
            "}" +
            "if(u.indexOf('/youtubei/v1/player')!==-1||u.indexOf('/youtubei/v1/get_watch')!==-1||u.indexOf('/youtubei/v1/next')!==-1){" +
            "var xhr=this;" +
            "xhr.addEventListener('readystatechange',function(){" +
            "if(xhr.readyState===4&&xhr.status===200&&xhr.responseText){" +
            "try{" +
            "var parsed=JSON.parse(xhr.responseText);" +
            "stripAdsObj(parsed);" +
            "var clean=JSON.stringify(parsed);" +
            "Object.defineProperty(xhr,'responseText',{get:function(){return clean;}});" +
            "Object.defineProperty(xhr,'response',{get:function(){return clean;}});" +
            "}catch(e){}" +
            "}" +
            "});" +
            "}" +
            "return origSend.apply(this,arguments);" +
            "};" +
            "}catch(e){}" +
            "var s=document.createElement('style');" +
            "s.textContent='" +
            ".video-ads,.vast-container,.ad-overlay,.ytp-ad-module,.ytp-ad-overlay-container," +
            "ytmusic-mealbar-promo-renderer,ytmusic-statement-banner-renderer,ytmusic-banner-promo-renderer," +
            "ytm-promoted-sparkles-web-renderer,ytm-ad-slot-renderer,ytm-mealbar-promo-renderer," +
            "ytm-app-promo-banner-renderer,.open-app-button,#player-ads," +
            "ins.adsbygoogle,[id^=\"google_ads_\"],a[href*=\"/aclk\"]," +
            "iframe[src*=\"doubleclick\"],iframe[src*=\"googlesyndication\"]" +
            "{display:none!important;visibility:hidden!important;height:0!important;pointer-events:none!important;}';" +
            "(document.head||document.documentElement).appendChild(s);" +
            "function skipMediaAd(){" +
            "var player=document.querySelector('#movie_player,.html5-video-player');" +
            "if(player&&(player.classList.contains('ad-showing')||player.classList.contains('ad-interrupting'))){" +
            "var sk=document.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-skip-ad-button,.skip-ad,[class*=\"skipAd\"]');" +
            "if(sk){sk.click();}" +
            "var m=player.querySelector('video,audio');" +
            "if(m){m.muted=true;if(isFinite(m.duration)&&m.duration>0){m.currentTime=m.duration;}else{m.playbackRate=16;}}" +
            "}" +
            "}" +
            "function cleanAds(){" +
            "var rm=document.querySelectorAll('ytmusic-mealbar-promo-renderer,ytmusic-statement-banner-renderer,ytmusic-banner-promo-renderer,ytm-mealbar-promo-renderer,.video-ads,.vast-container,.ad-overlay,ins.adsbygoogle');" +
            "for(var i=0;i<rm.length;i++){rm[i].remove();}" +
            "skipMediaAd();" +
            "}" +
            "cleanAds();" +
            "var adTimer=null;" +
            "var obs=new MutationObserver(function(){" +
            "if(adTimer)return;" +
            "adTimer=setTimeout(function(){adTimer=null;cleanAds();},600);" +
            "});" +
            "document.addEventListener('play',skipMediaAd,true);" +
            "document.addEventListener('playing',skipMediaAd,true);" +
            "document.addEventListener('durationchange',skipMediaAd,true);" +
            "if(document.body||document.documentElement){obs.observe(document.body||document.documentElement,{childList:true,subtree:true});}" +
            "})();";

    private static final String YTMUSIC_UX_JS =
            "(function(){" +
            "if(window.__ytMusicUxActive)return;" +
            "window.__ytMusicUxActive=true;" +
            "var s=document.createElement('style');" +
            "s.textContent='" +
            "::-webkit-scrollbar{display:none;}" +
            "html,body,ytmusic-app{touch-action:manipulation;overscroll-behavior-y:contain;-webkit-overflow-scrolling:touch;-webkit-tap-highlight-color:transparent;-webkit-touch-callout:none;-webkit-user-select:none;user-select:none;}" +
            "ytmusic-player-bar button,ytmusic-pivot-bar-item-renderer{min-height:44px;min-width:44px;}" +
            "input,textarea,[contenteditable]{-webkit-user-select:text;user-select:text;}';" +
            "(document.head||document.documentElement).appendChild(s);" +
            "})();";

    private static final String BACKGROUND_PLAYBACK_JS =
            "(function(){" +
            "if(window.__bgPlaybackActive)return;" +
            "window.__bgPlaybackActive=true;" +
            "window.__preventAutoPause=true;" +
            "var allowTimer=null;" +
            "function markUserPause(){" +
            "window.__allowUserPause=true;" +
            "if(allowTimer)clearTimeout(allowTimer);" +
            "allowTimer=setTimeout(function(){window.__allowUserPause=false;},700);" +
            "}" +
            "document.addEventListener('pointerdown',function(e){" +
            "if(e.target&&e.target.closest&&e.target.closest('#play-pause-button,ytmusic-player-bar')){markUserPause();}" +
            "},true);" +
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
            "if(type==='visibilitychange'||type==='webkitvisibilitychange'||type==='freeze')return;" +
            "return origAdd(type,fn,opts);" +
            "};" +
            "var origWinAdd=window.addEventListener.bind(window);" +
            "window.addEventListener=function(type,fn,opts){" +
            "if(type==='visibilitychange'||type==='webkitvisibilitychange'||type==='blur'||type==='pagehide'||type==='freeze')return;" +
            "return origWinAdd(type,fn,opts);" +
            "};" +
            "['visibilitychange','webkitvisibilitychange','blur','pagehide','freeze'].forEach(function(ev){" +
            "origWinAdd(ev,function(e){e.stopImmediatePropagation();},true);" +
            "origAdd(ev,function(e){e.stopImmediatePropagation();},true);" +
            "});" +
            "window.__wasPlayingBeforeBg=false;" +
            "origAdd('playing',function(){window.__wasPlayingBeforeBg=true;},true);" +
            "origAdd('pause',function(){" +
            "if(window.__allowUserPause){window.__wasPlayingBeforeBg=false;return;}" +
            "if(window.__preventAutoPause&&window.__wasPlayingBeforeBg){" +
            "setTimeout(function(){" +
            "if(window.__preventAutoPause&&!window.__allowUserPause){" +
            "var m=document.querySelector('video,audio');if(m&&m.paused&&!m.ended){try{m.play();}catch(e){}}" +
            "}" +
            "},120);" +
            "}" +
            "},true);" +
            "var lastSig='';" +
            "function syncState(){" +
            "if(!window.AndroidMediaBridge)return;" +
            "var title='',artist='',playing=false;" +
            "try{" +
            "if(navigator.mediaSession&&navigator.mediaSession.metadata){" +
            "title=navigator.mediaSession.metadata.title||'';" +
            "artist=navigator.mediaSession.metadata.artist||'';" +
            "}" +
            "if(!title){" +
            "var tEl=document.querySelector('ytmusic-player-bar .title,ytmusic-player-bar yt-formatted-string.title');" +
            "var aEl=document.querySelector('ytmusic-player-bar .byline,ytmusic-player-bar .subtitle');" +
            "if(tEl)title=tEl.textContent.trim();" +
            "if(aEl)artist=aEl.textContent.trim();" +
            "}" +
            "var pb=document.querySelector('#play-pause-button');" +
            "if(pb){" +
            "var lbl=(pb.getAttribute('aria-label')||pb.getAttribute('title')||'').toLowerCase();" +
            "playing=lbl.indexOf('pause')!==-1;" +
            "}else{" +
            "var m=document.querySelector('video,audio');" +
            "if(m)playing=!m.paused&&!m.ended;" +
            "}" +
            "}catch(e){}" +
            "var sig=title+'|'+artist+'|'+playing;" +
            "if(sig!==lastSig){" +
            "lastSig=sig;" +
            "window.AndroidMediaBridge.updatePlaybackState(title,artist,playing);" +
            "}" +
            "}" +
            "document.addEventListener('play',syncState,true);" +
            "document.addEventListener('playing',syncState,true);" +
            "document.addEventListener('pause',syncState,true);" +
            "document.addEventListener('ended',syncState,true);" +
            "document.addEventListener('loadedmetadata',syncState,true);" +
            "setInterval(syncState,3000);" +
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
            if (lowerHost.endsWith(".ytimg.com") || lowerHost.endsWith(".ggpht.com") || lowerHost.endsWith(".gstatic.com")) {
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

    public static void injectYtMusicUx(WebView webView) {
        if (webView != null) {
            webView.evaluateJavascript(YTMUSIC_UX_JS, null);
        }
    }

    public static void injectBackgroundPlayback(WebView webView) {
        if (webView != null) {
            webView.evaluateJavascript(BACKGROUND_PLAYBACK_JS, null);
        }
    }
}
