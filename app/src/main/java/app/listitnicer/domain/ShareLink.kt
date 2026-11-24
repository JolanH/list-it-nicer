package app.listitnicer.domain

import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.DataFormatException
import java.util.zip.Deflater
import java.util.zip.Inflater

/** Why a Share Link could not be read (FR-18). */
enum class ShareLinkError { NotAShareLink, UnsupportedVersion, Corrupt }

sealed interface DecodeResult {
    data class Success(val items: List<SharedItem>) : DecodeResult

    data class Failure(val error: ShareLinkError) : DecodeResult
}

/**
 * `listitnicer://import?v=1&d=<payload>`: payload is compact JSON `[{"t":"text","c":"comment"}]`,
 * deflated, then base64url without padding. Carries Items in order and nothing else (FR-14).
 */
object ShareLink {
    const val MAX_LENGTH = 3_500
    private const val PREFIX = "listitnicer://import"
    private const val VERSION = "1"
    private const val MAX_JSON_BYTES = 256 * 1024
    private val linkInText = Regex("listitnicer://\\S+", RegexOption.IGNORE_CASE)

    fun encode(items: List<SharedItem>): String {
        val json = Json.write(items).toByteArray(Charsets.UTF_8)
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(json)
        deflater.finish()
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(1024)
        while (!deflater.finished()) out.write(buffer, 0, deflater.deflate(buffer))
        deflater.end()
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray())
        return "$PREFIX?v=$VERSION&d=$payload"
    }

    fun isTooLong(link: String): Boolean = link.length > MAX_LENGTH

    /** First Share Link inside arbitrary [text] (a clipboard), ignoring the rest; null when there is none. */
    fun extract(text: String): String? =
        linkInText.find(text)?.value?.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}', '>', '"', '\'')

    fun decode(link: String): DecodeResult =
        try {
            DecodeResult.Success(parse(link))
        } catch (e: ShareLinkException) {
            DecodeResult.Failure(e.error)
        }

    private fun parse(link: String): List<SharedItem> {
        val trimmed = link.trim()
        if (!trimmed.startsWith(PREFIX, ignoreCase = true)) fail(ShareLinkError.NotAShareLink)
        val rest = trimmed.substring(PREFIX.length)
        if (rest.isNotEmpty() && rest[0] != '?') fail(ShareLinkError.NotAShareLink)
        val params =
            rest.removePrefix("?").split('&').filter { it.isNotEmpty() }
                .associate { it.substringBefore('=') to it.substringAfter('=', "") }
        val version = params["v"] ?: fail(ShareLinkError.Corrupt)
        if (version != VERSION) fail(ShareLinkError.UnsupportedVersion)
        val payload = params["d"]?.takeIf { it.isNotEmpty() } ?: fail(ShareLinkError.Corrupt)
        val compressed =
            try {
                Base64.getUrlDecoder().decode(payload)
            } catch (e: IllegalArgumentException) {
                fail(ShareLinkError.Corrupt)
            }
        return Json.read(inflate(compressed))
    }

    private fun inflate(compressed: ByteArray): String {
        val inflater = Inflater()
        try {
            inflater.setInput(compressed)
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            while (!inflater.finished()) {
                val n = inflater.inflate(buffer)
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) fail(ShareLinkError.Corrupt)
                out.write(buffer, 0, n)
                if (out.size() > MAX_JSON_BYTES) fail(ShareLinkError.Corrupt)
            }
            return out.toString(Charsets.UTF_8.name())
        } catch (e: DataFormatException) {
            fail(ShareLinkError.Corrupt)
        } finally {
            inflater.end()
        }
    }

    private class ShareLinkException(val error: ShareLinkError) : Exception()

    private fun fail(error: ShareLinkError): Nothing = throw ShareLinkException(error)

    /** Just enough JSON for `[{"t":string,"c":string|null}]`, with no dependency. */
    private object Json {
        fun write(items: List<SharedItem>): String =
            items.joinToString(separator = ",", prefix = "[", postfix = "]") { item ->
                val comment = item.comment?.let { ""","c":${quote(it)}""" }.orEmpty()
                """{"t":${quote(item.text)}$comment}"""
            }

        private fun quote(value: String): String {
            val sb = StringBuilder("\"")
            for (c in value) {
                when {
                    c == '"' -> sb.append("\\\"")
                    c == '\\' -> sb.append("\\\\")
                    c == '\n' -> sb.append("\\n")
                    c == '\r' -> sb.append("\\r")
                    c == '\t' -> sb.append("\\t")
                    c < ' ' -> sb.append("\\u%04x".format(c.code))
                    else -> sb.append(c)
                }
            }
            return sb.append('"').toString()
        }

        fun read(json: String): List<SharedItem> {
            val reader = Reader(json)
            val items = reader.readItems()
            reader.skipWhitespace()
            if (!reader.atEnd()) fail(ShareLinkError.Corrupt)
            return items
        }
    }

    private class Reader(private val s: String) {
        private var i = 0

        fun atEnd() = i >= s.length

        fun skipWhitespace() {
            while (i < s.length && s[i] in " \t\r\n") i++
        }

        private fun peek(): Char {
            skipWhitespace()
            if (atEnd()) fail(ShareLinkError.Corrupt)
            return s[i]
        }

        private fun expect(c: Char) {
            if (peek() != c) fail(ShareLinkError.Corrupt)
            i++
        }

        fun readItems(): List<SharedItem> {
            expect('[')
            val items = mutableListOf<SharedItem>()
            if (peek() == ']') {
                i++
                return items
            }
            while (true) {
                items += readItem()
                when (peek()) {
                    ',' -> i++
                    ']' -> {
                        i++
                        return items
                    }
                    else -> fail(ShareLinkError.Corrupt)
                }
            }
        }

        private fun readItem(): SharedItem {
            expect('{')
            var text: String? = null
            var comment: String? = null
            if (peek() == '}') fail(ShareLinkError.Corrupt)
            while (true) {
                val key = readString()
                expect(':')
                val value = if (peek() == 'n') readNull() else readString()
                when (key) {
                    "t" -> text = value ?: fail(ShareLinkError.Corrupt)
                    "c" -> comment = value
                }
                when (peek()) {
                    ',' -> i++
                    '}' -> {
                        i++
                        return SharedItem(text ?: fail(ShareLinkError.Corrupt), comment)
                    }
                    else -> fail(ShareLinkError.Corrupt)
                }
            }
        }

        private fun readNull(): String? {
            if (!s.startsWith("null", i)) fail(ShareLinkError.Corrupt)
            i += 4
            return null
        }

        private fun readString(): String {
            expect('"')
            val sb = StringBuilder()
            while (true) {
                if (atEnd()) fail(ShareLinkError.Corrupt)
                val c = s[i++]
                when {
                    c == '"' -> return sb.toString()
                    c < ' ' -> fail(ShareLinkError.Corrupt)
                    c == '\\' -> sb.append(readEscape())
                    else -> sb.append(c)
                }
            }
        }

        private fun readEscape(): Char {
            if (atEnd()) fail(ShareLinkError.Corrupt)
            return when (s[i++]) {
                '"' -> '"'
                '\\' -> '\\'
                '/' -> '/'
                'b' -> '\b'
                'f' -> '\u000c'
                'n' -> '\n'
                'r' -> '\r'
                't' -> '\t'
                'u' -> {
                    if (i + 4 > s.length) fail(ShareLinkError.Corrupt)
                    val code = s.substring(i, i + 4).toIntOrNull(16) ?: fail(ShareLinkError.Corrupt)
                    i += 4
                    code.toChar()
                }
                else -> fail(ShareLinkError.Corrupt)
            }
        }
    }
}
