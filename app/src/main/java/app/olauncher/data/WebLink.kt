package app.olauncher.data

import android.net.Uri
import app.olauncher.helper.AppCategorizer
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * A web or SSH link the user added to the drawer. It is listed, searched, grouped and ordered like
 * an app; a tap opens an http(s) [url] in the browser or hands an `ssh://` [url] to an installed
 * SSH client (such as ConnectBot). [label] may be blank, in which case the row shows [defaultLabel].
 * With no [categories] it is categorized automatically.
 */
data class WebLink(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val url: String,
    val categories: List<AppCategory> = emptyList(),
) {
    /** Whether this link targets an `ssh://` URI rather than an http(s) web page. */
    val isSsh: Boolean get() = isSshUrl(url)

    /** The name the drawer shows: the user's own, or else the site's address / SSH session. */
    val displayLabel: String get() = label.trim().ifBlank { defaultLabel(url) }

    /** The groups the link is listed under; never empty. */
    val groups: List<AppCategory>
        get() = categories.distinct().ifEmpty { listOf(AppCategorizer.categorizeLink(displayLabel, url)) }

    companion object {
        /** Whether [url] uses the `ssh://` scheme. */
        fun isSshUrl(url: String): Boolean = url.trim().startsWith("ssh://", ignoreCase = true)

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

        /** Validates and normalizes an SSH URI (or bare `user@host/#session`); delegates to [HomeShortcut]. */
        fun normalizeSshUrl(input: String): String? = HomeShortcut.normalizeSshUrl(input)

        /**
         * Normalizes a drawer link address: SSH-only when [preferSsh] is true (accepting bare
         * `user@host`), or web http(s) when false (while also accepting explicit `ssh://` URIs).
         */
        fun normalizeDrawerLink(input: String, preferSsh: Boolean = false): String? = when {
            preferSsh -> normalizeSshUrl(input)
            isSshUrl(input) -> normalizeSshUrl(input)
            else -> normalizeUrl(input)
        }

        /** The address a link reads as without a name: its host (less "www.") or SSH session/host. */
        fun defaultLabel(url: String): String =
            if (isSshUrl(url)) HomeShortcut.shortSshLabel(url) else host(url).ifBlank { url }

        /**
         * The whole address as Settings shows it: without "https://", "www.", "ssh://", or a
         * trailing slash, but with its path/query/fragment so two links on one host can be told apart.
         */
        fun shortAddress(url: String): String = if (isSshUrl(url)) {
            url.replace(Regex("^ssh://", RegexOption.IGNORE_CASE), "").removeSuffix("/")
        } else {
            url.replace(Regex("^https?://(www\\.)?", RegexOption.IGNORE_CASE), "").removeSuffix("/")
        }

        /** Search alias matching a link's address (host for web links; user/host/session for SSH). */
        fun searchAlias(url: String): String =
            if (isSshUrl(url)) shortAddress(url) else host(url)

        /**
         * Whether two addresses name the same target: scheme and host ignore case, while userinfo,
         * path, query and fragment keep it ("/News" is not "/news", "#Agent" is not "#agent").
         */
        fun sameAddress(a: String, b: String): Boolean = canonical(a) == canonical(b)

        private fun canonical(url: String): String {
            val uri = Uri.parse(url)
            val path = uri.encodedPath.orEmpty().ifEmpty { "/" }
            val normalizedAuthority = uri.encodedAuthority?.let { auth ->
                val at = auth.lastIndexOf('@')
                if (at >= 0) auth.substring(0, at + 1) + auth.substring(at + 1).lowercase()
                else auth.lowercase()
            }
            return uri.buildUpon()
                .scheme(uri.scheme?.lowercase())
                .encodedAuthority(normalizedAuthority)
                .encodedPath(path)
                .build()
                .toString()
        }

        /** [url]'s host in lower case, without "www.", or "" when it has none. */
        fun host(url: String): String =
            Uri.parse(url).host.orEmpty().lowercase().removePrefix("www.")

        private val SHARED_URL_PATTERN = Regex("""(?:https?|ssh)://[^\s<>"]+""", RegexOption.IGNORE_CASE)
        private const val MAX_LABEL_LENGTH = 30

        /**
         * Finds the first valid http(s) or ssh:// address in shared [text] (a bare URL, or prose
         * from a browser or app such as "Article title https://example.com/post"), or null when
         * there is none. Unsafe schemes (javascript:, file:, intent:) are refused.
         */
        fun extractSharedUrl(text: String?): String? {
            if (text.isNullOrBlank()) return null
            normalizeDrawerLink(text, preferSsh = false)?.let { return it }
            for (match in SHARED_URL_PATTERN.findAll(text)) {
                val cleaned = trimTrailingUrlPunctuation(match.value)
                normalizeDrawerLink(cleaned, preferSsh = false)?.let { return it }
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
                    '.', ',', '\'', '"' -> true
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
            if (normalizeDrawerLink(cleaned, preferSsh = false) != null) return ""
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
        fun fromJson(
            json: String?,
            resolveCategory: (String) -> AppCategory? = AppCategory::builtInOrNull,
        ): List<WebLink> {
            if (json.isNullOrBlank()) return emptyList()
            val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
            return (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val url = item.optString("url").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                if (normalizeDrawerLink(url, preferSsh = false) == null) return@mapNotNull null
                val categories = item.optJSONArray("categories")?.let { names ->
                    (0 until names.length()).mapNotNull { i ->
                        resolveCategory(names.optString(i))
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
