package dev.trishtzy.rssreader

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedTest : ReaderTest() {
    @Test fun withNothingSavedExplainsHowToSave() {
        importFixtures()
        launch()
        openTab("saved")
        waitForText("Nothing saved yet")
        compose.onNodeWithText("No saved articles").assertIsDisplayed()
        compose.onNodeWithText("Open an article and tap Save for later to keep it here.").assertIsDisplayed()
    }

    @Test fun listsSavedArticlesAndOpensThemInOrder() {
        importFixtures()
        val saved = listOf("Designing for the second read", "RSS never left")
            .map { title -> repository.library.value.articles.first { it.title == title }.id }
        runBlocking {
            saved.forEach { repository.setSaved(it, true) }
            repository.setRead(saved.take(1), true)
        }
        launch()
        openTab("saved")
        waitForText("2 articles")
        compose.onNodeWithText("Designing for the second read").assertIsDisplayed()
        compose.onNodeWithText("Why plain text keeps outliving every app").assertDoesNotExist()

        compose.onNodeWithText("RSS never left").performClick()
        lateinit var vm: AppViewModel
        scenario!!.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
        compose.waitUntil(5000) { vm.ui.value.overlay != null }
        assertEquals(Overlay.Reader(saved[1]), vm.ui.value.overlay)
        assertEquals(saved, vm.ui.value.queue)
    }

    @Test fun removingTheLastSavedArticleUpdatesTheCount() {
        importFixtures()
        val id = repository.library.value.articles.first().id
        runBlocking { repository.setSaved(id, true) }
        launch()
        openTab("saved")
        waitForText("1 article")
        runBlocking { repository.setSaved(id, false) }
        waitForText("No saved articles")
    }
}
