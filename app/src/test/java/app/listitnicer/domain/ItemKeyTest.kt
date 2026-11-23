package app.listitnicer.domain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import java.util.Locale

class ItemKeyTest {
    private val originalLocale = Locale.getDefault()

    @Before
    fun useTurkishLocale() = Locale.setDefault(Locale.forLanguageTag("tr-TR"))

    @After
    fun restoreLocale() = Locale.setDefault(originalLocale)

    @Test
    fun `accents case and spacing are ignored`() {
        assertEquals(ItemKey.of("creme fraiche"), ItemKey.of("Crème  Fraîche "))
        assertEquals("creme fraiche", ItemKey.of("Crème  Fraîche "))
    }

    @Test
    fun `leading and trailing whitespace is trimmed`() {
        assertEquals("tomatoes", ItemKey.of("\t Tomatoes \n"))
    }

    @Test
    fun `internal whitespace runs collapse to one space`() {
        assertEquals("a b c", ItemKey.of("a   b\t\tc"))
    }

    @Test
    fun `lowercasing does not depend on the device locale`() {
        assertEquals("iris", ItemKey.of("IRIS"))
    }

    @Test
    fun `different words have different keys`() {
        assertNotEquals(ItemKey.of("pain"), ItemKey.of("pains"))
    }

    @Test
    fun `blank text gives an empty key`() {
        assertEquals("", ItemKey.of("  \t "))
    }
}
