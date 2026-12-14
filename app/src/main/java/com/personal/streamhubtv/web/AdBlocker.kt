package com.personal.streamhubtv.web

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

object AdBlocker {
    private val blockedDomains: Set<String> = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "google-analytics.com",
        "googletagmanager.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "propellerclick.com",
        "onclickalgo.com",
        "onclickmax.com",
        "onclickperformance.com",
        "onclkds.com",
        "exoclick.com",
        "exosrv.com",
        "realsrv.com",
        "exdynsrv.com",
        "adsterra.com",
        "highperformanceformat.com",
        "topcreativeformat.com",
        "profitablegatecpm.com",
        "effectivegatecpm.com",
        "highcpmgate.com",
        "highrevenuegate.com",
        "hillplay.com",
        "hilltopads.net",
        "hilltopads.com",
        "mgid.com",
        "taboola.com",
        "outbrain.com",
        "mc.yandex.ru",
        "admaven.com",
        "ad-maven.com",
        "clickadu.com",
        "monetag.com",
        "galaksion.com",
        "alwingulla.com",
        "dolohen.com",
        "thaudray.com",
        "juicyads.com",
        "trafficjunky.net",
        "trafficstars.com",
        "revcontent.com",
        "bidvertiser.com",
        "acscdn.com",
        "amung.us",
        "histats.com",
        "scorecardresearch.com",
        "quantserve.com",
        "criteo.com",
        "criteo.net",
        "adnxs.com",
        "rubiconproject.com",
        "pubmatic.com",
        "openx.net",
        "amazon-adsystem.com",
        "pushame.com",
        "pushwhy.com",
        "notix.io",
        "hotjar.com",
        "clarity.ms"
    )

    fun isBlocked(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val host = runCatching { Uri.parse(url).host?.lowercase() }.getOrNull() ?: return false
        return blockedDomains.any { domain ->
            host == domain || host.endsWith(".$domain")
        }
    }

    fun isAllowedNavigationScheme(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val scheme = runCatching { Uri.parse(url).scheme?.lowercase() }.getOrNull()
        return scheme == "http" || scheme == "https"
    }

    fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }
}
