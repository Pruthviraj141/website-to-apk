package com.auralis.youtube.tv.network

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject

/**
 * Ported and adapted from the youtube branch's AdBlocker.java.
 * Blocks ad/telemetry hosts and strips ad JSON payloads at the OkHttp layer.
 */
object AdBlockRules {

    private val AD_HOSTS = setOf(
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
    )

    private val AD_URL_PATTERNS = listOf(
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
    )

    fun isAdRequest(url: HttpUrl): Boolean {
        val lowerHost = url.host.lowercase()
        if (lowerHost.endsWith(".googlevideo.com") || lowerHost == "googlevideo.com") {
            val query = url.encodedQuery ?: return false
            return query.contains("oad=") || query.contains("ad_type=")
        }
        if (lowerHost.endsWith(".ytimg.com") ||
            lowerHost.endsWith(".ggpht.com") ||
            lowerHost.endsWith(".gstatic.com")
        ) {
            return false
        }

        var check = lowerHost
        while (true) {
            if (AD_HOSTS.contains(check)) {
                return true
            }
            val dot = check.indexOf('.')
            if (dot == -1) break
            check = check.substring(dot + 1)
        }

        val target = buildString {
            append(url.encodedPath)
            val q = url.encodedQuery
            if (!q.isNullOrEmpty()) {
                append('?')
                append(q)
            }
        }.lowercase()

        return AD_URL_PATTERNS.any { target.contains(it) }
    }

    fun stripPlayerAdsJson(rawJson: String): String {
        return try {
            val json = JSONObject(rawJson)
            json.remove("adPlacements")
            json.remove("playerAds")
            json.remove("adSlots")
            json.remove("adBreakHeartbeatParams")
            json.optJSONObject("playerResponse")?.let { pr ->
                pr.remove("adPlacements")
                pr.remove("playerAds")
                pr.remove("adSlots")
                pr.remove("adBreakHeartbeatParams")
            }
            json.toString()
        } catch (_: Exception) {
            rawJson
        }
    }
}

class AdBlockInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val url = request.url

        if (AdBlockRules.isAdRequest(url)) {
            val isAdBreak = url.encodedPath.contains("/youtubei/v1/player/ad_break")
            val bodyText = if (isAdBreak) """{"adPlacements":[]}""" else ""
            val contentType = (if (isAdBreak) "application/json" else "text/plain").toMediaType()
            return Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(if (isAdBreak) 200 else 204)
                .message("Blocked by Auralis AdBlock")
                .body(bodyText.toResponseBody(contentType))
                .build()
        }

        val response = chain.proceed(request)
        if (url.encodedPath.contains("/youtubei/v1/player") && response.isSuccessful) {
            val body = response.body
            if (body != null) {
                val contentType = body.contentType()
                if (contentType?.subtype?.contains("json") == true) {
                    val raw = body.string()
                    val cleaned = AdBlockRules.stripPlayerAdsJson(raw)
                    return response.newBuilder()
                        .body(cleaned.toResponseBody(contentType))
                        .build()
                }
            }
        }
        return response
    }
}

