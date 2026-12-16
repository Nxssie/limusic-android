package com.simohypers.limusic.kotlinytmusicscraper.utils

import com.simohypers.limusic.kotlinytmusicscraper.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_ALBUM
import com.simohypers.limusic.kotlinytmusicscraper.models.BrowseEndpoint.BrowseEndpointContextSupportedConfigs.BrowseEndpointContextMusicConfig.Companion.MUSIC_PAGE_TYPE_AUDIOBOOK
import com.simohypers.limusic.kotlinytmusicscraper.models.MusicResponsiveListItemRenderer
import com.simohypers.limusic.kotlinytmusicscraper.models.Run
import java.security.MessageDigest
import java.time.Instant
import kotlin.io.encoding.Base64

/**
 * `3:45`, `3.45` or `1:23:45` / `1.23.45`. Seconds always have two digits, so a decimal like
 * `1.2` or a view count like `1.2M` is not a duration.
 */
private val DURATION_REGEX = Regex("^(\\d+[:.])*\\d+[:.]\\d{2}$")

/** True when [this] run links to an album rather than an artist or any other page. */
fun Run.isAlbumRun(): Boolean {
    val browseEndpoint = navigationEndpoint?.browseEndpoint ?: return false
    val pageType =
        browseEndpoint.browseEndpointContextSupportedConfigs
            ?.browseEndpointContextMusicConfig
            ?.pageType
    return browseEndpoint.browseId.startsWith("MPRE") ||
        browseEndpoint.browseId.contains("release_detail") ||
        pageType == MUSIC_PAGE_TYPE_ALBUM ||
        pageType == MUSIC_PAGE_TYPE_AUDIOBOOK
}

/** True when this unlinked run is a colon- or dot-separated `mm:ss` or `h:mm:ss` duration. */
fun Run.isDurationRun(): Boolean = navigationEndpoint == null && DURATION_REGEX.matches(text)

fun List<Run>.firstAlbumRun(): Run? = firstOrNull { it.isAlbumRun() }

fun List<Run>.firstDurationRun(): Run? = firstOrNull { it.isDurationRun() }

fun MusicResponsiveListItemRenderer.firstAlbumRun(): Run? =
    (flexRuns() + fixedRuns()).firstOrNull { it.isAlbumRun() }

/** Fixed columns hold the duration on most rows; collaborative rows put it in a flex column. */
fun MusicResponsiveListItemRenderer.firstDurationRun(): Run? =
    (fixedRuns() + flexRuns()).firstOrNull { it.isDurationRun() }

private fun MusicResponsiveListItemRenderer.fixedRuns(): Sequence<Run> =
    fixedColumns.orEmpty().asSequence().flatMap { it.runs() }

private fun MusicResponsiveListItemRenderer.flexRuns(): Sequence<Run> =
    flexColumns.asSequence().flatMap { it.runs() }

private fun MusicResponsiveListItemRenderer.FlexColumn.runs(): Sequence<Run> =
    musicResponsiveListItemFlexColumnRenderer.text?.runs.orEmpty().asSequence()

fun ByteArray.toHex(): String = joinToString(separator = "") { eachByte -> "%02x".format(eachByte) }

fun sha1(str: String): String = MessageDigest.getInstance("SHA-1").digest(str.toByteArray()).toHex()

fun parseCookieString(cookie: String): Map<String, String> =
    cookie
        .split("; ")
        .filter { it.isNotEmpty() }
        .associate {
            val (key, value) = it.split("=")
            key to value
        }

fun String.parseTime(): Int? {
    try {
        val parts =
            if (this.contains(":")) split(":").map { it.toInt() } else split(".").map { it.toInt() }
        if (parts.size == 2) {
            return parts[0] * 60 + parts[1]
        }
        if (parts.size == 3) {
            return parts[0] * 3600 + parts[1] * 60 + parts[2]
        }
    } catch (e: Exception) {
        return null
    }
    return null
}

fun generateNetscapeCookies(
    cookies: Map<String, String>,
    domain: String = ".example.com",
    path: String = "/",
    secure: Boolean = false,
    httpOnly: Boolean = false,
    expirationTimeSeconds: Long = Instant.now().epochSecond + 86400 * 365,
): String {
    val header =
        "# Netscape HTTP Cookie File\n" +
            "# This is a generated file! Do not edit.\n\n"

    val cookieLines =
        cookies
            .map { (name, value) ->
                // Netscape format: domain, domainFlag, path, secure, expiration, name, value
                buildString {
                    append(domain)
                    append("\t")
                    append("TRUE") // domain flag - TRUE means domain includes subdomains
                    append("\t")
                    append(path)
                    append("\t")
                    append(if (secure) "TRUE" else "FALSE")
                    append("\t")
                    append(expirationTimeSeconds)
                    append("\t")
                    append(name)
                    append("\t")
                    append(value)
                }
            }.joinToString("\n")

    return header + cookieLines
}

fun String.decodeBase64(): String {
    val decodedBytes = Base64.decode(this)
    return decodedBytes.decodeToString()
}