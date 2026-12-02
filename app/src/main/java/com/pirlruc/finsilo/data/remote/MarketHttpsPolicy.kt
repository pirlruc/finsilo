package com.pirlruc.finsilo.data.remote

import java.io.IOException
import java.net.URI
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** HTTPS host allowlist and path-token checks for quote-feed URLs. */
object MarketHttpsPolicy {
    val allowedHosts: Set<String> =
        setOf(
            "api.frankfurter.app",
            "api.frankfurter.dev",
            "www.alphavantage.co",
            "api.coingecko.com",
            "stooq.com",
            "stooq.pl",
        )

    @Volatile
    private var openBbHost: String? = null

    /** Replace the one allowed OpenBB host. A blank host clears it. */
    fun allowHost(host: String) {
        val normalized = host.trim().lowercase()
        openBbHost = if (normalized.isNotEmpty() && !normalized.contains('/') && !normalized.contains('@')) normalized else null
    }

    fun clearOpenBbHost() {
        openBbHost = null
    }

    private val safeToken = Regex("^[A-Za-z0-9._-]+$")

    fun requireHttpsUrl(url: String): URI = requireHttps(url.toHttpUrlOrNull() ?: reject("Invalid URL")).toUri()

    fun requireHttps(url: HttpUrl): HttpUrl {
        if (url.scheme != "https") {
            reject("FinSilo allows HTTPS only")
        }
        val host = url.host
        if (host !in allowedHosts && host.lowercase() != openBbHost) {
            reject("Host not allowed: $host")
        }
        if (url.port != 443) {
            reject("HTTPS port not allowed")
        }
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) {
            reject("URL userinfo is not allowed")
        }
        return url
    }

    fun requireSafeToken(value: String, label: String): String {
        if (value.contains("..") || !safeToken.matches(value)) {
            reject("Invalid $label")
        }
        return value
    }

    private fun reject(message: String): Nothing = throw IOException(message)
}
