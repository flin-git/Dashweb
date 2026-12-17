package com.example.browser

import android.net.Uri
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

sealed interface UrlResolution {
    data class ValidUrl(val url: String) : UrlResolution
    data object BlockedScheme : UrlResolution
    data object Empty : UrlResolution
}

object UrlValidator {

    private val BLOCKED_SCHEMES = setOf(
        "javascript",
        "file",
        "content",
        "data",
        "blob",
        "vbscript",
        "intent",
        "about",
        "tel",
        "sms",
        "mailto"
    )

    private val DOMAIN_PATTERN = Regex(
        pattern = "^[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(:\\d{1,5})?(/.*)?$"
    )

    fun resolveInput(rawInput: String, searchEngine: SearchEngine): UrlResolution {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return UrlResolution.Empty

        val lower = trimmed.lowercase()
        val colonIndex = lower.indexOf(':')
        if (colonIndex > 0) {
            val scheme = lower.substring(0, colonIndex)
            if (scheme in BLOCKED_SCHEMES) {
                return UrlResolution.BlockedScheme
            }
            if (scheme == "https") {
                return if (isSafeNavigationUrl(trimmed)) {
                    UrlResolution.ValidUrl(trimmed)
                } else {
                    UrlResolution.BlockedScheme
                }
            }
            if (scheme == "http") {
                // HTTPS-first upgrade for vehicle security (cleartext traffic disabled)
                val upgraded = "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
                return if (isSafeNavigationUrl(upgraded)) {
                    UrlResolution.ValidUrl(upgraded)
                } else {
                    UrlResolution.BlockedScheme
                }
            }
        }

        if (!trimmed.contains(' ') && DOMAIN_PATTERN.matches(trimmed)) {
            val candidate = "https://$trimmed"
            if (isSafeNavigationUrl(candidate)) {
                return UrlResolution.ValidUrl(candidate)
            }
        }

        val encodedQuery = URLEncoder.encode(trimmed, StandardCharsets.UTF_8.name())
        val searchUrl = searchEngine.searchUrlTemplate.replace("%s", encodedQuery)
        return UrlResolution.ValidUrl(searchUrl)
    }

    fun isSafeNavigationUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "https" && scheme != "http") return false
        val host = uri.host
        return !host.isNullOrBlank()
    }

    fun extractDisplayHost(url: String?): String {
        if (url.isNullOrBlank()) return ""
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return url
        val host = uri.host ?: return url
        return host.removePrefix("www.")
    }

    fun sanitizeIncomingIntentUrl(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim()
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        return when (scheme) {
            "https" -> if (isSafeNavigationUrl(trimmed)) trimmed else null
            "http" -> {
                val upgraded = "https://" + trimmed.substringAfter("://")
                if (isSafeNavigationUrl(upgraded)) upgraded else null
            }
            else -> null
        }
    }
}
