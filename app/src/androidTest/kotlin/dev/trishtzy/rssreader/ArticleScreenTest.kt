package dev.trishtzy.rssreader

import android.app.Instrumentation
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil3.SingletonImageLoader
import dev.trishtzy.rssreader.data.Article
import dev.trishtzy.rssreader.data.FeedCandidate
import dev.trishtzy.rssreader.data.Http
import dev.trishtzy.rssreader.data.HttpResult
import dev.trishtzy.rssreader.data.ParsedFeed
import dev.trishtzy.rssreader.data.ParsedItem
import dev.trishtzy.rssreader.data.Repository
import dev.trishtzy.rssreader.data.Selection
import dev.trishtzy.rssreader.data.Store
import dev.trishtzy.rssreader.data.UrlConnectionHttp
import dev.trishtzy.rssreader.data.longDate
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArticleScreenTest : ReaderTest() {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private var monitor: Instrumentation.ActivityMonitor? = null
    private val started = mutableListOf<Intent>()

    @After fun removeMonitor() {
        monitor?.let(instrumentation::removeMonitor)
    }

    private fun article(title: String): Article = articles().first { it.title == title }

    /** Opens an article as a list would, with the given titles as the queue. */
    private fun open(vararg queue: String) = scenario!!.onActivity { activity ->
        ViewModelProvider(activity)[AppViewModel::class.java].openArticle(article(queue.first()).id, queue.map { article(it).id })
    }

    private fun start(vararg queue: String) {
        importFixtures()
        launch()
        open(*queue)
        waitForText(queue.first())
    }

    private fun waitUntil(condition: () -> Boolean) = compose.waitUntil(10_000, condition)
    private fun waitForDescription(label: String) =
        waitUntil { compose.onAllNodes(hasContentDescription(label)).fetchSemanticsNodes().isNotEmpty() }
    private fun gone(text: String) = compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty()

    /** Records activities the app starts without letting them cover the app, or fails them with [failure]. */
    private fun interceptActivities(failure: RuntimeException? = null) {
        monitor = object : Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult {
                failure?.let { throw it }
                started += intent
                return Instrumentation.ActivityResult(0, null)
            }
        }.also(instrumentation::addMonitor)
    }

    private fun progress(): Float = compose.onNodeWithTag("reading_progress").fetchSemanticsNode()
        .config[SemanticsProperties.ProgressBarRangeInfo].current

    private fun scrollToEnd() {
        compose.onNodeWithTag("article_scroll").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 1_000_000f) }
        waitUntil { progress() == 1f }
    }

    private fun fontSize(text: String) = mutableListOf<TextLayoutResult>().also { results ->
        compose.onNodeWithText(text, substring = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult].action!!(results)
    }.first().layoutInput.style.fontSize

    @Test fun showsTheArticleAndMarksItRead() {
        start(PLAIN_TEXT)
        waitForText("1 min read")
        compose.onNodeWithText("Low Tech Notes").assertIsDisplayed()
        compose.onNodeWithText("Mara Ellis · ${longDate(article(PLAIN_TEXT).publishedAt)}").assertIsDisplayed()
        compose.onNodeWithText("Every few years I move my notes", substring = true).assertIsDisplayed()
        assertEquals(19.sp, fontSize("Every few years"))
        assertEquals(0f, progress())
        scrollToEnd()
        compose.onNodeWithText("Open in browser").assertIsDisplayed()
        assertEquals(1f, progress())
        waitUntil { article(PLAIN_TEXT).read }
    }

    @Test fun progressIsFullWhenTheArticleFitsOnScreen() {
        start(PAPER)
        waitForText("It never once asked me to update it.")
        waitUntil { progress() == 1f }
    }

    @Test fun drawsEveryKindOfBlockAndOpensLinksInTheBrowser() {
        start(JOB_QUEUE)
        waitForText("The table")
        for (text in listOf("one table", "CREATE TABLE jobs", "Boring technology is a feature.", "No broker to run", "Claim", "3.")) {
            compose.onNodeWithText(text, substring = true).assertExists()
        }
        assertEquals(2, compose.onAllNodes(hasText("•")).fetchSemanticsNodes().size)
        waitForDescription("Diagram of the queue")
        interceptActivities()
        compose.onNodeWithText("described in the", substring = true).performScrollTo().performFirstLinkClick()
        waitUntil { started.isNotEmpty() }
        assertEquals(Intent.ACTION_VIEW, started.single().action)
        assertEquals("https://kerneldiary.dev/manual", started.single().dataString)
    }

    @Test fun hidesAnImageThatFailsToLoad() {
        importFixtures()
        launch()
        SingletonImageLoader.get(app).run { memoryCache?.clear(); diskCache?.clear() }
        fixture("offline")
        open(JOB_QUEUE)
        waitForText("The table")
        waitUntil { compose.onAllNodes(hasContentDescription("Diagram of the queue")).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithTag("article_image").assertDoesNotExist()
    }

    @Test fun savesAndUnsaves() {
        start(PLAIN_TEXT)
        compose.onNodeWithContentDescription("Save for later").performClick()
        waitForDescription("Remove from saved")
        assertTrue(article(PLAIN_TEXT).saved)
        compose.onNodeWithContentDescription("Remove from saved").performClick()
        waitForDescription("Save for later")
        assertTrue(!article(PLAIN_TEXT).saved)
    }

    @Test fun sharesTheTitleAndLink() {
        start(PLAIN_TEXT)
        interceptActivities()
        compose.onNodeWithContentDescription("Share").performClick()
        waitUntil { started.isNotEmpty() }
        assertEquals(Intent.ACTION_CHOOSER, started.single().action)
        @Suppress("DEPRECATION") val send = started.single().getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals(PLAIN_TEXT, send.getStringExtra(Intent.EXTRA_SUBJECT))
        assertEquals("$PLAIN_TEXT\nhttps://lowtechnotes.blog/plain-text", send.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test fun textSizeAppliesAtOnceAndSurvivesARestart() {
        start(PLAIN_TEXT)
        waitForText("Every few years")
        compose.onNodeWithContentDescription("Text size").performClick()
        compose.onNodeWithText("Default").assertIsSelected()
        compose.onNodeWithText("Large").performClick()
        waitUntil { fontSize("Every few years") == 22.sp }
        waitUntil { gone("Large") }

        scenario!!.close()
        assertEquals(TextSize.Large, ReaderPreferences(app).textSize.value)
        launch()
        open(PLAIN_TEXT)
        waitForText("Every few years")
        assertEquals(22.sp, fontSize("Every few years"))
        compose.onNodeWithContentDescription("Text size").performClick()
        compose.onNodeWithText("Large").assertIsSelected()
        compose.onNodeWithText("Small").performClick()
        waitUntil { fontSize("Every few years") == 17.sp }
    }

    @Test fun linkOnlyArticleExplainsItselfAndOffersTheBrowser() {
        start(LINK_ONLY)
        waitForText("This feed only includes a link to the article.")
        // No author, so the date stands alone.
        compose.onNodeWithText(longDate(article(LINK_ONLY).publishedAt)).assertIsDisplayed()
        assertTrue("There is nothing to read, so no reading time", gone("1 min read"))
        interceptActivities()
        compose.onNodeWithText("Open in browser").assertIsDisplayed().performClick()
        waitUntil { started.isNotEmpty() }
        assertEquals("https://signalweekly.example/slow-software", started.single().dataString)
    }

    @Test fun commentsLinkOfALinkOnlyArticleOpensTheDiscussion() {
        start(LINK_ONLY)
        waitForText("Comments")
        // The feed names the discussion in its description and in <comments>, and it is offered once.
        val comments = compose.onAllNodes(hasText("Comments")).fetchSemanticsNodes().single()
        with(compose.density) { assertTrue(comments.touchBoundsInRoot.height >= 44.dp.toPx()) }
        compose.onNodeWithText("Open in browser").assertIsDisplayed()
        compose.onNodeWithText("This feed only includes a link to the article.").assertIsDisplayed()
        interceptActivities()
        compose.onNodeWithText("Comments").assertIsDisplayed().performClick()
        waitUntil { started.isNotEmpty() }
        assertEquals(Intent.ACTION_VIEW, started.single().action)
        assertEquals("https://signalweekly.example/item?id=4242", started.single().dataString)
    }

    @Test fun anExcerptStoredFromLinkTextIsCorrectedByTheNextFullRefresh() {
        var notModified = true
        val http = Http { url, etag, modified -> if (notModified) HttpResult(url, 304, ByteArray(0)) else UrlConnectionHttp().get(url, etag, modified) }
        val store = Store(app, null)
        val repository = Repository(store, http)
        // What an earlier version stored for this article.
        val old = ParsedItem("slow-software", LINK_ONLY, "https://signalweekly.example/slow-software", "", "<a href=\"https://signalweekly.example/item?id=4242\">Comments</a>", "Comments", null)
        runBlocking {
            repository.subscribe(FeedCandidate("$BASE/feeds/signal-weekly.xml", ParsedFeed("Signal Weekly", "", listOf(old))), "Culture")
            // 304 Not Modified sends no articles, so nothing is parsed again and the old excerpt stays.
            assertEquals(0, repository.refresh()?.failed)
            assertEquals("Comments", repository.articles(Selection.Everything).single().excerpt)
            notModified = false
            repository.refresh()
            assertEquals("", repository.articles(Selection.Everything).single().excerpt)
        }
        store.close()
    }

    @Test fun excerptStandsInForAMissingBody() {
        start(PAPER)
        waitForText("It never once asked me to update it.")
        assertTrue(gone("This feed only includes a link to the article."))
    }

    @Test fun survivesHavingNoBrowser() {
        start(PLAIN_TEXT)
        interceptActivities(ActivityNotFoundException())
        compose.onNodeWithText("Open in browser").performScrollTo().performClick()
        waitForText("Couldn't open this link")
        compose.onNodeWithText(PLAIN_TEXT).assertExists()
    }

    @Test fun articleWithoutALinkHasNoOpenInBrowser() {
        val item = ParsedItem("guid", "A note without a link", "", "", "<h1>A note without a link</h1><p>Only words.</p>", "Only words.", null)
        // The fixture answers this address with a page that is not a feed, so the refresh on launch changes nothing.
        runBlocking { repository.subscribe(FeedCandidate("$BASE/nofeed", ParsedFeed("Notes", "", listOf(item))), "Tech") }
        launch()
        open("A note without a link")
        waitForText("Only words.")
        assertTrue(gone("Open in browser"))
        // The body's heading repeats the title, so the title appears once.
        assertEquals(1, compose.onAllNodes(hasText("A note without a link")).fetchSemanticsNodes().size)
    }

    @Test fun markUnreadReturnsToTheList() {
        start(PLAIN_TEXT)
        waitUntil { article(PLAIN_TEXT).read }
        compose.onNodeWithText("Mark unread").performClick()
        waitForTag("tab_today")
        waitUntil { !article(PLAIN_TEXT).read }
    }

    @Test fun nextArticleFollowsTheQueueAndStartsAtTheTop() {
        start(JOB_QUEUE, PLAIN_TEXT)
        waitForText("The table")
        scrollToEnd()
        compose.onNodeWithText("Next article").performClick()
        waitForText("Every few years")
        compose.onNodeWithText(PLAIN_TEXT).assertIsDisplayed()
        assertEquals(0f, progress())
        waitUntil { article(PLAIN_TEXT).read }
        // The last article in the queue has nowhere to go.
        compose.onNodeWithText("Next article").assertDoesNotExist()
        compose.onNodeWithText("Mark unread").assertIsDisplayed()
    }

    @Test fun backReturnsToTheList() {
        start(PLAIN_TEXT)
        compose.onNodeWithContentDescription("Back").performClick()
        waitForTag("tab_today")
    }

    @Test fun closesWhenTheArticleDisappears() {
        start(PLAIN_TEXT)
        runBlocking { repository.removeFeed(article(PLAIN_TEXT).feedId) }
        waitForTag("tab_today")
    }

    private companion object {
        const val PLAIN_TEXT = "Why plain text keeps outliving every app"
        const val JOB_QUEUE = "A small job queue that never drops a message"
        const val PAPER = "A week with a paper calendar"
        const val LINK_ONLY = "Slow software, fast trains"
    }
}
