package dev.trishtzy.rssreader.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LicencesTest {
    // Unit tests run from app/, and the build bundles this folder as the app's assets.
    private val folder = File("../licenses")
    private val files = folder.listFiles { file -> file.extension == "txt" }!!
    private fun text(name: String) = File(folder, licences.first { it.name == name }.file).readText()

    @Test fun everyLicenceTextIsInTheRepoAndEveryTextIsUsed() {
        assertEquals(files.map { it.name }.toSet(), licences.map { it.file }.toSet())
    }

    @Test fun eachEntryPointsAtItsOwnLicence() {
        assertTrue("The Inter Project Authors" in text("Inter"))
        assertTrue("The Newsreader Project Authors" in text("Newsreader"))
        assertTrue("Jonathan Hedley" in text("jsoup"))
        listOf("Inter", "Newsreader").forEach { assertTrue("SIL OPEN FONT LICENSE Version 1.1" in text(it)) }
        val apache = licences.filter { it.licence == "Apache License 2.0" }
        assertTrue(apache.map { it.name }.containsAll(listOf("AndroidX", "Coil", "OkHttp", "Kotlin coroutines")))
        apache.forEach { assertTrue("Apache License\n" in text(it.name) && "Version 2.0, January 2004" in text(it.name)) }
        assertEquals(licences.size, licences.map { it.name }.toSet().size)
    }

    @Test fun reflowJoinsWrappedLinesAndKeepsParagraphsHeadingsAndRules() {
        assertEquals("One two three.\n\nFour five.", reflow("\n  One two\n  three.\n\n\nFour\nfive.\n"))
        assertEquals("PREAMBLE\nThe goals of it.\n\nPROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND", reflow("PREAMBLE\nThe goals\nof it.\n\nPROVIDED \"AS IS\", WITHOUT WARRANTY\nOF ANY KIND"))
        assertEquals("Before\n-----\nTITLE - 2007\n-----\n\nAfter", reflow("Before\n-----\nTITLE - 2007\n-----\n\nAfter"))
    }

    @Test fun reflowChangesNothingButWhiteSpace() {
        fun words(text: String) = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        files.forEach { assertEquals(it.name, words(it.readText()), words(reflow(it.readText()))) }
    }
}
