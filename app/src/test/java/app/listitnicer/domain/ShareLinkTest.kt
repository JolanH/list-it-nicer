package app.listitnicer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64
import java.util.zip.Deflater

class ShareLinkTest {
    private fun shared(
        text: String,
        comment: String? = null,
    ) = SharedItem(text, comment)

    private fun items(link: String): List<SharedItem> = (ShareLink.decode(link) as DecodeResult.Success).items

    private fun error(link: String): ShareLinkError = (ShareLink.decode(link) as DecodeResult.Failure).error

    private fun linkWithPayload(
        json: String,
        version: String = "1",
    ): String {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(json.toByteArray(Charsets.UTF_8))
        deflater.finish()
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(1024)
        while (!deflater.finished()) out.write(buffer, 0, deflater.deflate(buffer))
        val payload = Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray())
        return "listitnicer://import?v=$version&d=$payload"
    }

    // --- round trip ---

    @Test
    fun `encode produces a versioned import link`() {
        assertTrue(ShareLink.encode(listOf(shared("Milk"))).startsWith("listitnicer://import?v=1&d="))
    }

    @Test
    fun `items round trip in order with text and comment`() {
        val original = listOf(shared("Milk", "2 L"), shared("Eggs"), shared("Crème fraîche", "bio / épaisse"))

        assertEquals(original, items(ShareLink.encode(original)))
    }

    @Test
    fun `an empty list round trips`() {
        assertEquals(emptyList<SharedItem>(), items(ShareLink.encode(emptyList())))
    }

    @Test
    fun `quotes backslashes control characters and emoji survive the round trip`() {
        val original = listOf(shared("He said \"hi\" \\ ok", "line1\nline2\ttab"), shared("🥛 lait", "\u0001"))

        assertEquals(original, items(ShareLink.encode(original)))
    }

    @Test
    fun `the link carries no list name and no checked state`() {
        val json = rawJson(ShareLink.encode(listOf(shared("Milk", "2 L"))))

        assertEquals("""[{"t":"Milk","c":"2 L"}]""", json)
    }

    @Test
    fun `the link uses only url safe characters`() {
        val link = ShareLink.encode(List(50) { shared("Crème fraîche $it", "é à ü") })

        assertTrue(link.matches(Regex("listitnicer://import\\?v=1&d=[A-Za-z0-9_-]+")))
    }

    @Test
    fun `a missing comment decodes as no comment`() {
        val link = linkWithPayload("""[{"t":"Milk"},{"t":"Eggs","c":null}]""")

        assertEquals(listOf(shared("Milk"), shared("Eggs")), items(link))
    }

    // --- size ---

    @Test
    fun `a 100 item french list stays under the 3500 character warning`() {
        val link = ShareLink.encode(frenchFixture())

        assertTrue("link is ${link.length} characters", link.length <= ShareLink.MAX_LENGTH)
        assertFalse(ShareLink.isTooLong(link))
    }

    @Test
    fun `isTooLong is true only above 3500 characters`() {
        assertFalse(ShareLink.isTooLong("a".repeat(3500)))
        assertTrue(ShareLink.isTooLong("a".repeat(3501)))
    }

    @Test
    fun `a list of long random looking items is flagged too long`() {
        val random = kotlin.random.Random(1)
        val big = List(100) { shared(randomText(random, 40), randomText(random, 40)) }

        assertTrue(ShareLink.isTooLong(ShareLink.encode(big)))
    }

    // --- extraction ---

    @Test
    fun `extract finds the link inside arbitrary text`() {
        val link = ShareLink.encode(listOf(shared("Milk")))

        assertEquals(link, ShareLink.extract("Voici ma liste !\n$link\nA+"))
    }

    @Test
    fun `extract returns the first occurrence and ignores the rest`() {
        val first = ShareLink.encode(listOf(shared("Milk")))
        val second = ShareLink.encode(listOf(shared("Eggs")))

        assertEquals(first, ShareLink.extract("$first and $second"))
    }

    @Test
    fun `extract ignores punctuation glued to the end of the link`() {
        val link = ShareLink.encode(listOf(shared("Milk")))

        assertEquals(link, ShareLink.extract("(voir $link)."))
    }

    @Test
    fun `extract returns null when there is no link`() {
        assertNull(ShareLink.extract("nothing here, http://example.com"))
        assertNull(ShareLink.extract(""))
    }

    @Test
    fun `extract matches the scheme in any case`() {
        assertEquals("LISTITNICER://import?v=1&d=abc", ShareLink.extract("x LISTITNICER://import?v=1&d=abc y"))
    }

    // --- errors (FR-18) ---

    @Test
    fun `a wrong scheme or host is not a share link`() {
        assertEquals(ShareLinkError.NotAShareLink, error("https://import?v=1&d=abc"))
        assertEquals(ShareLinkError.NotAShareLink, error("listitnicer://other?v=1&d=abc"))
        assertEquals(ShareLinkError.NotAShareLink, error(""))
    }

    @Test
    fun `an unknown version is rejected`() {
        assertEquals(ShareLinkError.UnsupportedVersion, error(linkWithPayload("[]", version = "2")))
        assertEquals(ShareLinkError.UnsupportedVersion, error(linkWithPayload("[]", version = "x")))
    }

    @Test
    fun `a missing version or payload is corrupt`() {
        assertEquals(ShareLinkError.Corrupt, error("listitnicer://import?d=abc"))
        assertEquals(ShareLinkError.Corrupt, error("listitnicer://import?v=1"))
        assertEquals(ShareLinkError.Corrupt, error("listitnicer://import?v=1&d="))
        assertEquals(ShareLinkError.Corrupt, error("listitnicer://import"))
    }

    @Test
    fun `a payload that is not base64 is corrupt`() {
        assertEquals(ShareLinkError.Corrupt, error("listitnicer://import?v=1&d=!!!!"))
    }

    @Test
    fun `a payload that is not deflated data is corrupt`() {
        val notDeflated = Base64.getUrlEncoder().withoutPadding().encodeToString("hello world".toByteArray())

        assertEquals(ShareLinkError.Corrupt, error("listitnicer://import?v=1&d=$notDeflated"))
    }

    @Test
    fun `a truncated link is corrupt at every cut point`() {
        val link = ShareLink.encode(List(30) { shared("Item number $it", "comment $it") })
        val prefixLength = "listitnicer://import?v=1&d=".length

        for (cut in prefixLength until link.length) {
            val result = ShareLink.decode(link.substring(0, cut))
            assertTrue("cut at $cut was accepted", result is DecodeResult.Failure)
        }
    }

    @Test
    fun `valid json of the wrong shape is corrupt`() {
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("""{"t":"Milk"}""")))
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("""["Milk"]""")))
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("""[{"c":"no text"}]""")))
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("""[{"t":5}]""")))
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("""[{"t":"Milk","c":5}]""")))
    }

    @Test
    fun `malformed json is corrupt`() {
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("""[{"t":"Milk"}""")))
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("""[{"t":"Milk"},]""")))
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("""[{"t":"Mi""")))
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("""[{"t":"Milk"}] junk""")))
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("""[{"t":"bad \q escape"}]""")))
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("""[{"t":"bad \u12"}]""")))
        assertEquals(ShareLinkError.Corrupt, error(linkWithPayload("")))
    }

    @Test
    fun `a decompression bomb is corrupt instead of exhausting memory`() {
        val bomb = linkWithPayload("[" + "{\"t\":\"a\"},".repeat(300_000) + "{\"t\":\"a\"}]")

        assertEquals(ShareLinkError.Corrupt, error(bomb))
    }

    @Test
    fun `json escapes and whitespace are accepted when decoding`() {
        val link = linkWithPayload(""" [ { "t" : "Aé\/\b\f\r" , "c" : "x" } ] """)

        assertEquals(listOf(shared("Aé/\b\u000c\r", "x")), items(link))
    }

    @Test
    fun `an item converts to a shared item without id or checked state`() {
        assertEquals(shared("Milk", "2 L"), Item(7, "Milk", "2 L", checked = true).toSharedItem())
    }

    private fun rawJson(link: String): String {
        val payload = link.substringAfter("&d=")
        val compressed = Base64.getUrlDecoder().decode(payload)
        val inflater = java.util.zip.Inflater()
        inflater.setInput(compressed)
        val out = ByteArray(10_000)
        val length = inflater.inflate(out)
        return String(out, 0, length, Charsets.UTF_8)
    }

    private fun randomText(
        random: kotlin.random.Random,
        length: Int,
    ) = String(CharArray(length) { ('a'.code + random.nextInt(26)).toChar() })

    private fun frenchFixture(): List<SharedItem> {
        val names =
            listOf(
                "Crème fraîche", "Pommes de terre", "Baguette tradition", "Lait demi-écrémé", "Œufs bio",
                "Beurre doux", "Fromage râpé", "Jambon blanc", "Yaourts nature", "Farine de blé",
                "Sucre en poudre", "Huile d'olive", "Vinaigre balsamique", "Pâtes penne", "Riz basmati",
                "Tomates cerises", "Carottes", "Courgettes", "Poireaux", "Champignons de Paris",
            )
        val comments = listOf(null, "x2", "pas trop mûr", "marque habituelle", "en promo si possible")
        return List(100) { i -> shared("${names[i % names.size]} ${i / names.size + 1}", comments[i % comments.size]) }
    }
}
