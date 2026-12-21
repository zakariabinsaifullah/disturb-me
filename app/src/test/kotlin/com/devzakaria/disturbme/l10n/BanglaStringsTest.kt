package com.devzakaria.disturbme.l10n

import com.google.common.truth.Truth.assertWithMessage
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Test
import org.w3c.dom.Element

/**
 * P10.1 / P10.5: checks every module's Bangla strings against the English ones and the glossary in the feature
 * plan. Lint already fails on a missing translation; this catches what lint can't.
 */
class BanglaStringsTest {
    private data class Entry(val module: String, val name: String, val text: String)

    private val root = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }

    private fun load(folder: String): Map<String, Entry> = root.walkTopDown()
        .onEnter { it.name != "build" && !it.name.startsWith(".") }
        .filter { it.name == "strings.xml" && it.parentFile.name == folder && it.path.contains("/src/main/res/") }
        .flatMap { file ->
            val module = file.path.substringAfter(root.path + "/").substringBefore("/src/")
            val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
            val strings = doc.getElementsByTagName("string").elements()
                .filter { it.getAttribute("translatable") != "false" }
                .map { Entry(module, it.getAttribute("name"), it.textContent) }
            val plurals = doc.getElementsByTagName("plurals").elements().flatMap { p ->
                p.getElementsByTagName("item").elements()
                    .map { Entry(module, "${p.getAttribute("name")}#${it.getAttribute("quantity")}", it.textContent) }
            }
            strings + plurals
        }
        .associateBy { "${it.module}:${it.name}" }

    private val english by lazy { load("values") }
    private val bangla by lazy { load("values-bn") }

    @Test
    fun placeholdersMatchEnglish() {
        val wrong = bangla.filter { (key, bn) ->
            val en = english[key.replace("#one", "#other")] ?: english[key] ?: return@filter false
            placeholders(bn.text) != placeholders(en.text)
        }.keys
        assertWithMessage("Bangla strings whose %%placeholders differ from English (crash risk)").that(wrong).isEmpty()
    }

    @Test
    fun everyPluralHasOneAndOther() {
        listOf(english, bangla).forEach { set ->
            val plurals = set.keys.filter { '#' in it }.groupBy({ it.substringBefore('#') }, { it.substringAfter('#') })
            val incomplete = plurals.filterValues { !it.containsAll(listOf("one", "other")) }.keys
            assertWithMessage("plurals without both one and other").that(incomplete).isEmpty()
        }
    }

    @Test
    fun appNameStaysEnglish() {
        // Glossary: "Disturb Me (app name stays English)".
        val transliterated = bangla.filterValues { "ডিস্টার্ব মি" in it.text }.keys
        assertWithMessage("write the app name as “Disturb Me” in Bangla text").that(transliterated).isEmpty()
    }

    @Test
    fun glossaryWordsAreUsed() {
        val avoid = mapOf(
            "জরুরি" to "ইমার্জেন্সি (Emergency)",
            "নিয়ম" to "রুল (Rule)",
            "বিজ্ঞপ্তি" to "নোটিফিকেশন (Notification)",
            "সালাত" to "নামাজ (Salah)",
            "জোহর" to "যোহর (Dhuhr)",
            "যুহর" to "যোহর (Dhuhr)",
            "ইশা" to "এশা (Isha)",
            "জুম্মা" to "জুমা (Jumu'ah)",
            "সীমা" to "লিমিট (Limit)",
        )
        val misuses = bangla.values.flatMap { e ->
            avoid.filterKeys {
                it in e.text
            }.map { (word, use) -> "${e.module}:${e.name} uses “$word”, glossary says $use" }
        }
        assertWithMessage("glossary").that(misuses).isEmpty()
    }

    @Test
    fun nothingLeftInEnglish() {
        val untranslated = bangla.filter { (key, bn) ->
            val en = english[key] ?: return@filter false
            bn.text == en.text && LATIN_WORD.containsMatchIn(bn.text) && bn.text !in SAME_IN_BOTH
        }.keys
        assertWithMessage("Bangla strings that are still the English text").that(untranslated).isEmpty()
    }

    private fun placeholders(text: String): List<String> = PLACEHOLDER.findAll(text).map { it.value }.sorted().toList()

    private fun org.w3c.dom.NodeList.elements(): List<Element> = (0 until length).map { item(it) as Element }

    private companion object {
        val PLACEHOLDER = Regex("%(\\d+\\$)?[sdf%]")
        val LATIN_WORD = Regex("[A-Za-z]{3,}")

        /** Names and technical words that read the same in both languages. */
        val SAME_IN_BOTH = setOf("Disturb Me", "YouTube", "English")
    }
}
