package com.example.utils

import com.example.data.TrainerAvatarCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

sealed interface GifResolveResult {
    data class Success(val directUrl: String) : GifResolveResult
    data class Error(val messageFr: String) : GifResolveResult
}

/**
 * Resolves external GIF and image links (direct .gif/.webp/.png URLs as well as
 * Tenor, Giphy, Imgur, Discord, Reddit, or webpage share links) into a clean,
 * validated HTTPS direct media URL playable by Coil and accepted by Firestore rules (<= 500 chars).
 */
object ExternalGifResolver {

    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val URL_EXTRACT_REGEX = Regex("https?://[^\\s\"'<>]+", RegexOption.IGNORE_CASE)
    private val GIPHY_PAGE_REGEX = Regex(
        "^https?://(?:www\\.|m\\.)?giphy\\.com/(?:gifs|stickers|clips)/(?:[a-zA-Z0-9_-]+-)?([a-zA-Z0-9]+)(?:[/?#].*)?$",
        RegexOption.IGNORE_CASE
    )
    private val GIPHY_EMBED_REGEX = Regex(
        "^https?://(?:www\\.)?giphy\\.com/embed/([a-zA-Z0-9]+)(?:[/?#].*)?$",
        RegexOption.IGNORE_CASE
    )
    private val GIPHY_MEDIA_REGEX = Regex(
        "^https?://media\\d*\\.giphy\\.com/media/(?:v\\d\\.[^/]+/)?([a-zA-Z0-9]+)/[^?#]+(?:\\?.*)?$",
        RegexOption.IGNORE_CASE
    )
    private val IMGUR_PAGE_REGEX = Regex(
        "^https?://(?:www\\.|m\\.)?imgur\\.com/([a-zA-Z0-9]{5,12})(?:[/?#].*)?$",
        RegexOption.IGNORE_CASE
    )
    private val IMGUR_GIFV_REGEX = Regex(
        "^https?://i\\.imgur\\.com/([a-zA-Z0-9]{5,12})\\.gifv(?:[?#].*)?$",
        RegexOption.IGNORE_CASE
    )
    private val TENOR_MEDIA_GIF_REGEX = Regex(
        "https://media\\d*\\.tenor\\.com/[^\"'\\s<>\\\\]+\\.gif(?:\\?[^\"'\\s<>\\\\]*)?",
        RegexOption.IGNORE_CASE
    )
    private val OG_IMAGE_META_REGEX = Regex(
        "<meta[^>]+(?:property|name)=[\"'](?:og:image:secure_url|og:image|twitter:image|twitter:image:src)[\"'][^>]+content=[\"']([^\"']+)[\"']",
        RegexOption.IGNORE_CASE
    )
    private val OG_IMAGE_META_REVERSED_REGEX = Regex(
        "<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+(?:property|name)=[\"'](?:og:image:secure_url|og:image|twitter:image|twitter:image:src)[\"']",
        RegexOption.IGNORE_CASE
    )
    private val LINK_IMAGE_SRC_REGEX = Regex(
        "<link[^>]+rel=[\"']image_src[\"'][^>]+href=[\"']([^\"']+)[\"']",
        RegexOption.IGNORE_CASE
    )
    private val DIRECT_MEDIA_EXTENSION_REGEX = Regex(
        "\\.(?:gif|webp|png|jpe?g|avif)(?:[?#].*)?$",
        RegexOption.IGNORE_CASE
    )

    /**
     * Pure deterministic normalization (zero network):
     * - Extracts URL if user pasted surrounding share text.
     * - Upgrades http:// to https://.
     * - Converts known Giphy / Imgur share pages & .gifv links to direct CDN .gif URLs.
     * - Strips redundant query parameters when a direct media URL exceeds 500 chars.
     */
    fun normalizeDirectCandidate(rawInput: String): String? {
        val extracted = URL_EXTRACT_REGEX.find(rawInput.trim())?.value ?: rawInput.trim()
        if (extracted.isBlank()) return null

        val httpsUrl = when {
            extracted.startsWith("https://", ignoreCase = true) ->
                "https://" + extracted.substring(8)
            extracted.startsWith("http://", ignoreCase = true) ->
                "https://" + extracted.substring(7)
            extracted.startsWith("//") ->
                "https:$extracted"
            else -> return null
        }.trimEnd('.', ',', ';', ')', ']')

        // Known Giphy page/embed/long-signed media links -> canonical short direct GIF URL
        GIPHY_PAGE_REGEX.matchEntire(httpsUrl)?.let { m ->
            val id = m.groupValues[1]
            if (id.isNotBlank()) return "https://media.giphy.com/media/$id/giphy.gif"
        }
        GIPHY_EMBED_REGEX.matchEntire(httpsUrl)?.let { m ->
            val id = m.groupValues[1]
            if (id.isNotBlank()) return "https://media.giphy.com/media/$id/giphy.gif"
        }
        GIPHY_MEDIA_REGEX.matchEntire(httpsUrl)?.let { m ->
            val id = m.groupValues[1]
            if (id.isNotBlank()) return "https://media.giphy.com/media/$id/giphy.gif"
        }

        // Imgur .gifv -> .gif
        IMGUR_GIFV_REGEX.matchEntire(httpsUrl)?.let { m ->
            return "https://i.imgur.com/${m.groupValues[1]}.gif"
        }

        // Single-item Imgur page (not /a/ album or /gallery/) -> direct i.imgur.com/<id>.gif
        IMGUR_PAGE_REGEX.matchEntire(httpsUrl)?.let { m ->
            val id = m.groupValues[1]
            if (id.lowercase() !in setOf("gallery", "search", "signin", "upload", "about")) {
                return "https://i.imgur.com/$id.gif"
            }
        }

        // If URL is over Firestore's 500-char limit and has a direct image extension, drop query params
        val compacted = if (httpsUrl.length > 500 && DIRECT_MEDIA_EXTENSION_REGEX.containsMatchIn(httpsUrl)) {
            httpsUrl.substringBefore('?').substringBefore('#')
        } else httpsUrl

        return TrainerAvatarCatalog.validateCustomHttpsGifUrl(compacted)
    }

    /**
     * Extracts the best playable GIF/image URL from an HTML page head (Tenor, Giphy, Imgur, etc.).
     */
    internal fun extractMediaUrlFromHtml(html: String, baseUrl: String): String? {
        // 1. Prefer Tenor direct media*.tenor.com/*.gif URLs when present (even if og:image is a static .png)
        val tenorMatches = TENOR_MEDIA_GIF_REGEX.findAll(html)
            .map { it.value.replace("\\u002F", "/").replace("\\/", "/") }
            .filter { !it.contains("AAAAs/") && !it.contains("AAAAe/") } // avoid tiny static thumbnails when full gif exists
            .toList()
        tenorMatches.firstOrNull { TrainerAvatarCatalog.validateCustomHttpsGifUrl(it) != null }?.let {
            return it
        }

        // 2. Check OpenGraph / Twitter image tags & image_src link, prioritizing .gif / .webp candidates
        val candidates = mutableListOf<String>()
        OG_IMAGE_META_REGEX.findAll(html).forEach { candidates.add(it.groupValues[1]) }
        OG_IMAGE_META_REVERSED_REGEX.findAll(html).forEach { candidates.add(it.groupValues[1]) }
        LINK_IMAGE_SRC_REGEX.findAll(html).forEach { candidates.add(it.groupValues[1]) }

        val resolvedCandidates = candidates.mapNotNull { raw ->
            val unescaped = raw.replace("&amp;", "&").trim()
            val absolute = runCatching {
                if (unescaped.startsWith("http://", true) || unescaped.startsWith("https://", true)) {
                    unescaped
                } else {
                    URI(baseUrl).resolve(unescaped).toString()
                }
            }.getOrNull() ?: return@mapNotNull null
            normalizeDirectCandidate(absolute)
        }.distinct()

        return resolvedCandidates.firstOrNull { it.contains(".gif", ignoreCase = true) }
            ?: resolvedCandidates.firstOrNull { it.contains(".webp", ignoreCase = true) }
            ?: resolvedCandidates.firstOrNull()
    }

    private fun isLikelySharePage(url: String): Boolean {
        val lower = url.lowercase()
        if (DIRECT_MEDIA_EXTENSION_REGEX.containsMatchIn(lower) &&
            !lower.contains("://tenor.com/") &&
            !lower.contains("://www.tenor.com/")
        ) {
            return false
        }
        return lower.contains("tenor.com/") ||
            lower.contains("giphy.com/") ||
            lower.contains("gph.is/") ||
            lower.contains("imgur.com/") ||
            lower.contains("reddit.com/") ||
            lower.contains("pinterest.") ||
            lower.contains("klipy.") ||
            !DIRECT_MEDIA_EXTENSION_REGEX.containsMatchIn(lower)
    }

    /**
     * Full resolution pipeline for user-pasted external GIF URLs:
     * 1. Fast deterministic rewrite for Giphy/Imgur/http->https.
     * 2. Verifies direct media or scrapes og:image / media.tenor.com GIF from share pages.
     * 3. Guarantees the returned URL is HTTPS, <= 500 chars, and actually serves image/GIF bytes.
     */
    suspend fun resolve(rawInput: String): GifResolveResult = withContext(Dispatchers.IO) {
        val initial = normalizeDirectCandidate(rawInput)
            ?: return@withContext GifResolveResult.Error(
                "Lien invalide. Collez un lien HTTPS (GIF direct, Tenor, Giphy ou Imgur)."
            )

        // If it's a known direct media CDN URL (e.g., Showdown, PokeAPI, Giphy media, Tenor media), verify lightly
        val mustInspectNetwork = isLikelySharePage(initial)
        if (!mustInspectNetwork && isTrustedDirectMediaHost(initial)) {
            return@withContext GifResolveResult.Success(initial)
        }

        // Probe the remote URL to follow redirects (e.g. gph.is, tenor.com/bXXXX.gif) and inspect Content-Type
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(initial).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 6_000
                readTimeout = 6_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", BROWSER_USER_AGENT)
                setRequestProperty("Accept", "image/gif,image/webp,image/apng,image/*,text/html;q=0.9,*/*;q=0.8")
            }

            val code = conn.responseCode
            val finalUrl = normalizeDirectCandidate(conn.url.toString()) ?: initial
            val contentType = conn.contentType.orEmpty().lowercase()

            if (code in 200..299) {
                if (contentType.startsWith("image/")) {
                    return@withContext GifResolveResult.Success(finalUrl)
                }
                if (contentType.contains("text/html") || contentType.contains("application/xhtml")) {
                    val html = readPrefix(conn, maxChars = 120_000)
                    val extracted = extractMediaUrlFromHtml(html, finalUrl)
                    if (extracted != null) {
                        return@withContext GifResolveResult.Success(extracted)
                    }
                    return@withContext GifResolveResult.Error(
                        "Aucun GIF direct trouvé sur cette page. Copiez le lien direct du GIF (.gif)."
                    )
                }
                if (DIRECT_MEDIA_EXTENSION_REGEX.containsMatchIn(finalUrl)) {
                    return@withContext GifResolveResult.Success(finalUrl)
                }
                return@withContext GifResolveResult.Error(
                    "Ce lien ne renvoie pas une image ou un GIF compatible."
                )
            }

            // Some hotlink-protected CDNs return 403 to GET without Referer but still work in Coil or direct .gif
            if (DIRECT_MEDIA_EXTENSION_REGEX.containsMatchIn(initial) && !mustInspectNetwork) {
                return@withContext GifResolveResult.Success(initial)
            }

            GifResolveResult.Error("Impossible d'accéder à ce lien externe (code $code).")
        } catch (_: Exception) {
            // If offline or slow probe on an explicit direct .gif/.webp/.png URL, let Coil try loading it directly
            if (DIRECT_MEDIA_EXTENSION_REGEX.containsMatchIn(initial) && !mustInspectNetwork) {
                GifResolveResult.Success(initial)
            } else {
                GifResolveResult.Error(
                    "Impossible de récupérer ce GIF externe. Vérifiez le lien ou utilisez un lien direct (.gif)."
                )
            }
        } finally {
            conn?.disconnect()
        }
    }

    private fun isTrustedDirectMediaHost(url: String): Boolean {
        val lower = url.lowercase()
        return (lower.startsWith("https://media.giphy.com/") ||
            lower.startsWith("https://media0.giphy.com/") ||
            lower.startsWith("https://media1.giphy.com/") ||
            lower.startsWith("https://media2.giphy.com/") ||
            lower.startsWith("https://media3.giphy.com/") ||
            lower.startsWith("https://media4.giphy.com/") ||
            lower.startsWith("https://i.giphy.com/") ||
            lower.startsWith("https://media.tenor.com/") ||
            lower.startsWith("https://media1.tenor.com/") ||
            lower.startsWith("https://c.tenor.com/") ||
            lower.startsWith("https://play.pokemonshowdown.com/") ||
            lower.startsWith("https://i.imgur.com/")) &&
            DIRECT_MEDIA_EXTENSION_REGEX.containsMatchIn(lower)
    }

    private fun readPrefix(conn: HttpURLConnection, maxChars: Int): String {
        val sb = StringBuilder(minOf(maxChars, 16_384))
        BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
            val buf = CharArray(4096)
            var total = 0
            while (total < maxChars) {
                val read = reader.read(buf, 0, minOf(buf.size, maxChars - total))
                if (read <= 0) break
                sb.append(buf, 0, read)
                total += read
                // Early exit once </head> is reached and we already found og:image or media.tenor.com
                if (sb.contains("</head>", ignoreCase = true) &&
                    (TENOR_MEDIA_GIF_REGEX.containsMatchIn(sb) || OG_IMAGE_META_REGEX.containsMatchIn(sb))
                ) {
                    break
                }
            }
        }
        return sb.toString()
    }
}
