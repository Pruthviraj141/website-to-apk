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
            "if(url.indexOf('/api/stats/ads')!==-1||url.indexOf('/ptracking')!==-1||url.indexOf('/youtubei/v1/log_event')!==-1){" +
            "return Promise.resolve(new Response('',{status:204}));" +
            "}" +
            "if(url.indexOf('/youtubei/v1/player')!==-1){" +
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
            "function skipVideoAd(){" +
            "var player=document.querySelector('#movie_player,.html5-video-player');" +
            "if(player&&(player.classList.contains('ad-showing')||player.classList.contains('ad-interrupting'))){" +
            "var sk=document.querySelector('.ytp-ad-skip-button,.ytp-ad-skip-button-modern,.ytp-skip-ad-button,.skip-ad,[class*=\"skipAd\"]');" +
            "if(sk){sk.click();}" +
            "var v=player.querySelector('video');" +
            "if(v){v.muted=true;if(isFinite(v.duration)&&v.duration>0){v.currentTime=v.duration;}else{v.playbackRate=16;}}" +
            "}" +
            "}" +
            "function cleanAds(){" +
            "var rm=document.querySelectorAll('ytm-promoted-sparkles-web-renderer,ytm-promoted-video-renderer,ytm-companion-slot-renderer,ytm-ad-slot-renderer,ytm-banner-promo-renderer,ytm-statement-banner-renderer,ytm-mealbar-promo-renderer,.video-ads,.vast-container,.ad-overlay,ins.adsbygoogle');" +
            "for(var i=0;i<rm.length;i++){rm[i].remove();}" +
            "skipVideoAd();" +
            "}" +
            "cleanAds();" +
            "var adTimer=null;" +
            "var obs=new MutationObserver(function(){" +
            "skipVideoAd();" +
            "if(adTimer)return;" +
            "adTimer=setTimeout(function(){adTimer=null;cleanAds();},250);" +
            "});" +
            "if(document.body||document.documentElement){obs.observe(document.body||document.documentElement,{childList:true,subtree:true});}" +
            "})();";

    private static final String FEED_INTERCEPT_JS =
            "(function(){" +
            "if(window.__ytFeedInterceptActive)return;" +
            "window.__ytFeedInterceptActive=true;" +
            "var fs=document.createElement('style');" +
            "fs.textContent='body,ytm-app{-webkit-tap-highlight-color:transparent;-webkit-touch-callout:none;-webkit-user-select:none;user-select:none;}input,textarea,[contenteditable]{-webkit-user-select:text;user-select:text;}';" +
            "(document.head||document.documentElement).appendChild(fs);" +
            "function handleWatchUrl(url){" +
            "if(!url||!window.AndroidNavBridge)return false;" +
            "try{" +
            "var u=new URL(url,location.origin);" +
            "if(u.pathname.indexOf('/watch')===0){" +
            "window.AndroidNavBridge.openVideo(u.href);" +
            "return true;" +
            "}" +
            "}catch(e){}" +
            "return false;" +
            "}" +
            "document.addEventListener('click',function(e){" +
            "var a=e.target&&e.target.closest?e.target.closest('a[href]'):null;" +
            "if(a&&handleWatchUrl(a.href)){" +
            "e.preventDefault();e.stopPropagation();e.stopImmediatePropagation();" +
            "}" +
            "},true);" +
            "try{" +
            "var origPush=history.pushState.bind(history);" +
            "history.pushState=function(state,title,url){" +
            "if(url&&handleWatchUrl(String(url)))return;" +
            "return origPush(state,title,url);" +
            "};" +
            "}catch(e){}" +
            "})();";

    private static final String PLAYER_UX_JS =
            "(function(){" +
            "if(window.__ytPlayerUxActive)return;" +
            "window.__ytPlayerUxActive=true;" +
            "var uxStyle=document.createElement('style');" +
            "uxStyle.textContent='body,ytm-app{-webkit-tap-highlight-color:transparent;-webkit-touch-callout:none;-webkit-user-select:none;user-select:none;}input,textarea,[contenteditable]{-webkit-user-select:text;user-select:text;}ytm-mobile-topbar-renderer{display:none!important;}';" +
            "(document.head||document.documentElement).appendChild(uxStyle);" +
            "var startX=0,startY=0,tracking=false,dragging=false,dragEl=null;" +
            "document.addEventListener('touchstart',function(e){" +
            "if(e.touches.length!==1||document.fullscreenElement){tracking=false;return;}" +
            "var p=e.target&&e.target.closest?e.target.closest('#player-container-id,.player-container,#movie_player,video'):null;" +
            "if(p){startX=e.touches[0].clientX;startY=e.touches[0].clientY;tracking=true;dragging=false;dragEl=document.querySelector('#player-container-id,.player-container,#movie_player')||p;}else{tracking=false;dragEl=null;}" +
            "},{passive:true});" +
            "document.addEventListener('touchmove',function(e){" +
            "if(!tracking||!dragEl||e.touches.length!==1)return;" +
            "var dx=e.touches[0].clientX-startX;" +
            "var dy=e.touches[0].clientY-startY;" +
            "if(!dragging&&dy>14&&dy>Math.abs(dx)*1.15){dragging=true;}" +
            "if(dragging&&dy>0){" +
            "var offset=Math.min(dy*0.65,180);" +
            "dragEl.style.transition='none';" +
            "dragEl.style.transform='translateY('+offset+'px) scale('+(1-offset*0.001)+')';" +
            "}" +
            "},{passive:true});" +
            "document.addEventListener('touchend',function(e){" +
            "if(!tracking)return;" +
            "var dy=e.changedTouches.length?(e.changedTouches[0].clientY-startY):0;" +
            "tracking=false;" +
            "if(dragEl){" +
            "dragEl.style.transition='transform 0.16s ease-out';" +
            "dragEl.style.transform='';" +
            "}" +
            "if(dragging&&dy>65){" +
            "dragging=false;" +
            "if(window.AndroidNavBridge){window.AndroidNavBridge.minimizePlayer();}" +
            "}" +
            "dragging=false;dragEl=null;" +
            "},{passive:true});" +
            "var lastTap=0;" +
            "document.addEventListener('touchend',function(e){" +
            "if(dragging||!e.changedTouches.length)return;" +
            "var p=e.target&&e.target.closest?e.target.closest('#movie_player,.html5-video-player'):null;" +
            "if(!p)return;" +
            "var now=Date.now();" +
            "if(now-lastTap<280){" +
            "var v=p.querySelector('video');" +
            "if(v&&isFinite(v.duration)){" +
            "var rect=p.getBoundingClientRect();" +
            "var x=e.changedTouches[0].clientX-rect.left;" +
            "if(x<rect.width*0.35){v.currentTime=Math.max(0,v.currentTime-10);}" +
            "else if(x>rect.width*0.65){v.currentTime=Math.min(v.duration,v.currentTime+10);}" +
            "}" +
            "lastTap=0;" +
            "}else{lastTap=now;}" +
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
            "var lastSig='';" +
            "function syncState(){" +
            "if(!window.AndroidMediaBridge)return;" +
            "var title='',artist='',playing=false,watching=location.pathname.indexOf('/watch')===0;" +
            "try{" +
            "if(navigator.mediaSession&&navigator.mediaSession.metadata){" +
            "title=navigator.mediaSession.metadata.title||'';" +
            "artist=navigator.mediaSession.metadata.artist||'';" +
            "}" +
            "if(!title){" +
            "var tEl=document.querySelector('h2.slim-video-information-title,ytm-slim-video-information-renderer .slim-video-information-title');" +
            "var aEl=document.querySelector('.slim-owner-icon-and-title .ytm-badge-and-byline-item-byline,ytm-slim-owner-renderer h3');" +
            "if(tEl)title=tEl.textContent.trim();" +
            "if(aEl)artist=aEl.textContent.trim();" +
            "}" +
            "var v=document.querySelector('video');" +
            "if(v){playing=!v.paused&&!v.ended;}" +
            "}catch(e){}" +
            "var sig=title+'|'+artist+'|'+playing+'|'+watching;" +
            "if(sig!==lastSig){" +
            "lastSig=sig;" +
            "window.AndroidMediaBridge.updatePlaybackState(title,artist,playing,watching);" +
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
            if (lowerHost.endsWith(".googlevideo.com") || lowerHost.equals("googlevideo.com")) {
                String q = uri.getQuery();
                return q != null && (q.contains("oad=") || q.contains("ad_type="));
            }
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

    public static void injectFeedUx(WebView webView) {
        if (webView != null) {
            webView.evaluateJavascript(FEED_INTERCEPT_JS, null);
        }
    }

    public static void injectPlayerUx(WebView webView) {
        if (webView != null) {
            webView.evaluateJavascript(PLAYER_UX_JS, null);
        }
    }

    public static void injectBackgroundPlayback(WebView webView) {
        if (webView != null) {
            webView.evaluateJavascript(BACKGROUND_PLAYBACK_JS, null);
        }
    }
}
