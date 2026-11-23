package app.listitnicer.domain

import java.text.Normalizer
import java.util.Locale

/** Normalized form of an Item's text; two Items with the same key are the same Item (PRD glossary). */
object ItemKey {
    private val combiningMarks = Regex("\\p{Mn}+")
    private val whitespace = Regex("\\s+")

    fun of(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(combiningMarks, "")
            .lowercase(Locale.ROOT)
            .trim()
            .replace(whitespace, " ")
}
