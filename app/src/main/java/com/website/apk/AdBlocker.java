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
            "ytm-app-promo-banner-renderer,.open-app-button," +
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
            "fs.textContent='::-webkit-scrollbar{display:none;}body,ytm-app{-webkit-tap-highlight-color:transparent;-webkit-touch-callout:none;-webkit-user-select:none;user-select:none;}input,textarea,[contenteditable]{-webkit-user-select:text;user-select:text;}ytm-reel-video-renderer video,reel-video-renderer video{opacity:1!important;visibility:visible!important;}';" +
            "(document.head||document.documentElement).appendChild(fs);" +
            "function notifyPath(){if(window.AndroidNavBridge&&window.AndroidNavBridge.onPathChanged){window.AndroidNavBridge.onPathChanged(location.pathname.indexOf('/shorts')===0);}}" +
            "notifyPath();" +
            "window.addEventListener('popstate',notifyPath);" +
            "document.addEventListener('yt-navigate-finish',notifyPath);" +
            "document.addEventListener('play',function(e){" +
            "if(location.pathname.indexOf('/shorts')!==0)return;" +
            "var active=e.target;" +
            "if(!active||active.tagName!=='VIDEO')return;" +
            "var all=document.querySelectorAll('video');" +
            "for(var i=0;i<all.length;i++){" +
            "if(all[i]!==active){" +
            "try{all[i].pause();all[i].removeAttribute('src');all[i].load();}catch(err){}" +
            "}" +
            "}" +
            "active.style.opacity='1';active.style.visibility='visible';" +
            "try{var prev=active.style.display;active.style.display='none';void active.offsetHeight;active.style.display=prev||'block';}catch(err){}" +
            "var r=active.closest?active.closest('ytm-reel-video-renderer,reel-video-renderer'):null;" +
            "if(r){var ov=r.querySelectorAll('.ytp-cued-thumbnail-overlay,.player-thumbnail-overlay');for(var j=0;j<ov.length;j++){ov[j].style.display='none';}}" +
            "},true);" +
            "function handleWatchUrl(url){" +
            "if(!url||!window.AndroidNavBridge)return false;" +
            "try{" +
            "var u=new URL(url,location.origin);" +
            "if(u.pathname.indexOf('/watch')===0){" +
            "window.AndroidNavBridge.openVideo(u.href);" +
            "return true;" +
            "}" +
            "if(u.pathname.indexOf('/shorts')===0&&window.AndroidNavBridge.onOpenShorts){" +
            "window.AndroidNavBridge.onOpenShorts();" +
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
            "var r=origPush(state,title,url);" +
            "notifyPath();" +
            "return r;" +
            "};" +
            "}catch(e){}" +
            "})();";

    private static final String PLAYER_UX_JS =
            "(function(){" +
            "if(window.__ytPlayerUxActive)return;" +
            "window.__ytPlayerUxActive=true;" +
            "var uxStyle=document.createElement('style');" +
            "uxStyle.textContent='::-webkit-scrollbar{display:none;}body,ytm-app{-webkit-tap-highlight-color:transparent;-webkit-touch-callout:none;-webkit-user-select:none;user-select:none;}input,textarea,[contenteditable]{-webkit-user-select:text;user-select:text;}ytm-mobile-topbar-renderer{display:none!important;}';" +
            "(document.head||document.documentElement).appendChild(uxStyle);" +
            "var pinchStart=0;" +
            "document.addEventListener('touchstart',function(e){" +
            "if(e.touches.length===2){" +
            "pinchStart=Math.hypot(e.touches[0].clientX-e.touches[1].clientX,e.touches[0].clientY-e.touches[1].clientY);" +
            "}" +
            "},{passive:true});" +
            "document.addEventListener('touchmove',function(e){" +
            "if(e.touches.length===2&&pinchStart>0){" +
            "var dist=Math.hypot(e.touches[0].clientX-e.touches[1].clientX,e.touches[0].clientY-e.touches[1].clientY);" +
            "var v=document.querySelector('#movie_player video,video');" +
            "if(v){" +
            "if(dist-pinchStart>40){v.style.objectFit='cover';pinchStart=dist;}" +
            "else if(pinchStart-dist>40){v.style.objectFit='contain';pinchStart=dist;}" +
            "}" +
            "}" +
            "},{passive:true});" +
            "var lastTap=0;" +
            "document.addEventListener('touchend',function(e){" +
            "if(!e.changedTouches.length)return;" +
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
