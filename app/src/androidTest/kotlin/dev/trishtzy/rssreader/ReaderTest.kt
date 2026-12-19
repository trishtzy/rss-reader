package dev.trishtzy.rssreader

import android.content.Context
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import dev.trishtzy.rssreader.data.Article
import dev.trishtzy.rssreader.data.Repository
import dev.trishtzy.rssreader.data.Selection
import dev.trishtzy.rssreader.data.Store
import dev.trishtzy.rssreader.data.UrlConnectionHttp
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import java.net.HttpURLConnection
import java.net.URL

/**
 * Runs the real activity, HTTP client and database against the fixture server.
 * Each test starts with no feeds. Call [importFixtures] for the design's seven, then [launch].
 */
abstract class ReaderTest {
    @get:Rule val compose = createEmptyComposeRule()
    protected val app: ReaderApp = ApplicationProvider.getApplicationContext()
    protected lateinit var repository: Repository
    protected var scenario: ActivityScenario<MainActivity>? = null

    @Before fun reset() {
        fixture("normal")
        app.getSharedPreferences("reader", Context.MODE_PRIVATE).edit().clear().commit()
        // A null name keeps the database in memory, so the app's own data is untouched.
        repository = Repository(Store(app, null), UrlConnectionHttp())
        app.repository = repository
    }

    @After fun finish() {
        scenario?.close()
        app.repository = null
        fixture("normal")
    }

    protected fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForTag("tab_today")
    }

    /** Subscribes to the design's seven feeds and fetches them. */
    protected fun importFixtures(): Int = runBlocking {
        repository.importOpml(URL("$BASE/feeds.opml").readBytes()).also { repository.refresh() }
    }

    /** The articles of subscribed feeds, newest first, unless another [selection] is asked for. */
    protected fun articles(selection: Selection = Selection.All): List<Article> = runBlocking { repository.articles(selection) }

    protected fun fixture(name: String) {
        val connection = URL("$BASE/__scenario?name=$name").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 3000
            check(connection.responseCode == 200) { "Fixture server refused scenario $name" }
        } finally {
            connection.disconnect()
        }
    }

    protected fun waitForText(text: String) = compose.waitUntil(10_000) {
        compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    protected fun waitForTag(tag: String) = compose.waitUntil(10_000) {
        compose.onAllNodes(androidx.compose.ui.test.hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
    }

    protected fun openTab(tag: String) = compose.onNodeWithTag("tab_$tag").performClick()

    protected companion object {
        const val BASE = "http://127.0.0.1:3210"
    }
}
