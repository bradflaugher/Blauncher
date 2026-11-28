package app.olauncher.data

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * A website the user added to the drawer. It is listed, searched, grouped and ordered like an
 * app, and a tap opens [url] in the browser. [label] may be blank, in which case the row shows
 * the site's address ([defaultLabel]). With no [categories] it sits under Other.
 */
data class WebLink(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val url: String,
    val categories: List<AppCategory> = emptyList(),
) {
    /** The name the drawer shows: the user's own, or else the site's address. */
    val displayLabel: String get() = label.trim().ifBlank { defaultLabel(url) }

    /** The groups the link is listed under; never empty. */
    val groups: List<AppCategory> get() = categories.distinct().ifEmpty { listOf(AppCategory.OTHER) }

    companion object {
        /**
         * The web address [input] names, as an http(s) URL, or null when it is not one. A bare
         * domain such as "news.ycombinator.com" gets https:// in front; other schemes
         * (javascript:, file:, intent:) are refused, so a link only ever opens a web page.
         */
        fun normalizeUrl(input: String): String? {
            val text = input.trim()
            if (text.isEmpty() || text.any { it.isWhitespace() }) return null
            val hasScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(text) &&
                !Regex("^[^/:]+:\\d+(/|$)").containsMatchIn(text)
            val candidate = if (hasScheme) text else "https://$text"
            val uri = Uri.parse(candidate)
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "https" && scheme != "http") return null
            val host = uri.host ?: return null
            // A host needs a dot ("example.com") unless it is a local name like "localhost".
            if (host.isBlank() || host.startsWith('.') || host.endsWith('.')) return null
            if (!host.contains('.') && host != "localhost") return null
            // Intent filters match schemes case-sensitively, and browsers register lower case.
            return scheme + candidate.substring(scheme.length)
        }

        /** The address a link reads as without a name: its host, less a leading "www.". */
        fun defaultLabel(url: String): String = host(url).ifBlank { url }

        /**
         * The whole address as Settings shows it: without "https://", "www." or a trailing
         * slash, but with its path and query, so two links on one site can be told apart.
         */
        fun shortAddress(url: String): String =
            url.replace(Regex("^https?://(www\\.)?", RegexOption.IGNORE_CASE), "").removeSuffix("/")

        /**
         * Whether two addresses name the same page: the scheme and host ignore case, as they do
         * on the web, while the path, query and fragment keep it ("/News" is not "/news").
         */
        fun sameAddress(a: String, b: String): Boolean = canonical(a) == canonical(b)

        private fun canonical(url: String): String {
            val uri = Uri.parse(url)
            val path = uri.encodedPath.orEmpty().ifEmpty { "/" }
            return uri.buildUpon()
                .scheme(uri.scheme?.lowercase())
                .encodedAuthority(uri.encodedAuthority?.lowercase())
                .encodedPath(path)
                .build()
                .toString()
        }

        /** [url]'s host in lower case, without "www.", or "" when it has none. */
        fun host(url: String): String =
            Uri.parse(url).host.orEmpty().lowercase().removePrefix("www.")

        private val SHARED_URL_PATTERN = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
        private const val MAX_LABEL_LENGTH = 30

        /**
         * Finds the first valid http(s) web address in shared [text] (a bare URL, or prose from a
         * browser or app such as "Article title https://example.com/post"), or null when there is
         * none. Non-web schemes (javascript:, file:, intent:) are refused via [normalizeUrl].
         */
        fun extractSharedUrl(text: String?): String? {
            if (text.isNullOrBlank()) return null
            normalizeUrl(text)?.let { return it }
            for (match in SHARED_URL_PATTERN.findAll(text)) {
                val cleaned = trimTrailingUrlPunctuation(match.value)
                normalizeUrl(cleaned)?.let { return it }
            }
            return null
        }

        private fun trimTrailingUrlPunctuation(raw: String): String {
            var parens = 0
            var brackets = 0
            var braces = 0
            for (ch in raw) {
                when (ch) {
                    '(' -> parens++
                    ')' -> parens--
                    '[' -> brackets++
                    ']' -> brackets--
                    '{' -> braces++
                    '}' -> braces--
                }
            }
            var end = raw.length
            while (end > 0) {
                val last = raw[end - 1]
                val drop = when (last) {
                    '.', ',', ';', ':', '!', '?', '\'', '"' -> true
                    ')' -> if (parens < 0) { parens++; true } else false
                    ']' -> if (brackets < 0) { brackets++; true } else false
                    '}' -> if (braces < 0) { braces++; true } else false
                    else -> false
                }
                if (!drop) break
                end--
            }
            return if (end == raw.length) raw else raw.substring(0, end)
        }

        /**
         * Suggests a short editable name from a share intent's subject/title, ignoring values that
         * just repeat the URL or look like a URL themselves.
         */
        fun suggestSharedLabel(subject: String?, sharedUrl: String): String {
            val cleaned = subject.orEmpty().replace(Regex("\\s+"), " ").trim()
            if (cleaned.isEmpty()) return ""
            if (normalizeUrl(cleaned) != null) return ""
            if (cleaned.equals(sharedUrl, ignoreCase = true) ||
                cleaned.equals(shortAddress(sharedUrl), ignoreCase = true)
            ) return ""
            return cleaned.take(MAX_LABEL_LENGTH).trimEnd()
        }

        fun toJson(links: List<WebLink>): String = JSONArray().apply {
            links.forEach { link ->
                put(JSONObject().apply {
                    put("id", link.id)
                    put("label", link.label)
                    put("url", link.url)
                    put("categories", JSONArray(link.categories.map { it.name }))
                })
            }
        }.toString()

        /** Reads what [toJson] wrote; anything unreadable is dropped rather than crashing Home. */
        fun fromJson(json: String?): List<WebLink> {
            if (json.isNullOrBlank()) return emptyList()
            val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
            return (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val url = item.optString("url").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val categories = item.optJSONArray("categories")?.let { names ->
                    (0 until names.length()).mapNotNull { i ->
                        runCatching { AppCategory.valueOf(names.getString(i)) }.getOrNull()
                    }
                }.orEmpty()
                WebLink(
                    id = item.optString("id").ifBlank { UUID.randomUUID().toString() },
                    label = item.optString("label"),
                    url = url,
                    categories = categories,
                )
            }
        }
    }
}
