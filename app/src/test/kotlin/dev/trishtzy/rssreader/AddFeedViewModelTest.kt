package dev.trishtzy.rssreader

import dev.trishtzy.rssreader.data.FeedCandidate
import dev.trishtzy.rssreader.data.ParsedFeed
import dev.trishtzy.rssreader.data.HttpStatusException
import dev.trishtzy.rssreader.data.Refreshed
import dev.trishtzy.rssreader.data.isUnreachable
import dev.trishtzy.rssreader.ui.renameProblem
import dev.trishtzy.rssreader.ui.sourcesSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

@OptIn(ExperimentalCoroutinesApi::class)
class AddFeedViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val asked = mutableListOf<String>()
    private var answer: suspend (String) -> List<FeedCandidate> = { listOf(candidate(it)) }
    private var subscribed = true
    private val model by lazy { AddFeedViewModel({ asked += it; answer(it) }, { _, _ -> subscribed }) }

    private fun candidate(url: String) = FeedCandidate(url, ParsedFeed("Feed at $url", "", emptyList()))

    private fun pass(millis: Long) {
        dispatcher.scheduler.advanceTimeBy(millis)
        dispatcher.scheduler.runCurrent()
    }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun looksOnlyOnceTypingStops() {
        model.setText("a.example")
        pass(599)
        model.setText("ab.example")
        pass(599)
        assertEquals(emptyList<String>(), asked)
        assertEquals(Lookup.Idle, model.state.lookup)
        pass(1)
        assertEquals(listOf("https://ab.example"), asked)
        assertEquals("https://ab.example", model.state.candidate?.url)
    }

    @Test fun waitsForSomethingThatCouldBeAnAddress() {
        model.setText("exam")
        pass(5_000)
        assertEquals(emptyList<String>(), asked)
        assertEquals(Lookup.Idle, model.state.lookup)
    }

    @Test fun showsSearchingWhileTheLookupRuns() {
        answer = { delay(1_000); listOf(candidate(it)) }
        model.setText("a.example")
        pass(600)
        assertEquals(Lookup.Searching, model.state.lookup)
        pass(1_000)
        assertEquals(1, (model.state.lookup as Lookup.Found).feeds.size)
    }

    @Test fun neverShowsResultsForTextThatHasChanged() {
        // A lookup that ignores cancellation, as a blocking network call does.
        answer = { url -> withContext(NonCancellable) { delay(1_000) }; listOf(candidate(url)) }
        model.setText("old.example")
        pass(700)
        model.setText("new.example")
        assertEquals(Lookup.Idle, model.state.lookup)
        pass(500)
        assertEquals("The old answer arrives now and is dropped", Lookup.Idle, model.state.lookup)
        pass(5_000)
        assertEquals("https://new.example", model.state.candidate?.url)
        assertEquals(1, (model.state.lookup as Lookup.Found).feeds.size)
    }

    @Test fun clearingTheTextCancelsTheLookup() {
        answer = { delay(1_000); listOf(candidate(it)) }
        model.setText("a.example")
        pass(700)
        model.setText("")
        pass(5_000)
        assertEquals(Lookup.Idle, model.state.lookup)
    }

    @Test fun reportsAFailureAndRetriesWithoutWaiting() {
        answer = { throw IOException("The site answered with an error (503)") }
        model.setText("a.example")
        pass(600)
        assertEquals(Lookup.Failed("The site answered with an error (503)"), model.state.lookup)
        assertNull(model.state.candidate)

        answer = { listOf(candidate(it), candidate("$it/links")) }
        model.retry()
        pass(0)
        assertEquals(2, (model.state.lookup as Lookup.Found).feeds.size)
        assertEquals("The first result is selected", "https://a.example", model.state.candidate?.url)
    }

    @Test fun anAddressWithoutFeedsHasNothingToSubscribeTo() {
        answer = { emptyList() }
        model.setText("a.example")
        pass(600)
        assertEquals(Lookup.Found(emptyList()), model.state.lookup)
        assertNull(model.state.candidate)
    }

    @Test fun namesFolders() {
        val library = listOf("Tech", "Design")
        assertFalse(model.addFolder("   ", library))
        assertNull(model.state.folder)

        assertTrue(model.addFolder(" design ", library))
        assertEquals("Design", model.state.folder)
        assertEquals(emptyList<String>(), model.state.newFolders)

        assertTrue(model.addFolder("  Science ", library))
        assertTrue(model.addFolder("SCIENCE", library))
        assertEquals("Science", model.state.folder)
        assertEquals(listOf("Science"), model.state.newFolders)
    }

    @Test fun subscribesToTheSelectedFeed() {
        val done = mutableListOf<String>()
        model.subscribe("Tech", done::add)
        assertEquals("Nothing is selected yet", emptyList<String>(), done)

        answer = { listOf(candidate(it), candidate("$it/links")) }
        model.setText("a.example")
        pass(600)
        model.select(1)
        subscribed = false
        model.subscribe("Tech", done::add)
        pass(0)
        assertEquals("You're already subscribed to Feed at https://a.example/links", model.state.notice)
        assertEquals(emptyList<String>(), done)

        subscribed = true
        model.subscribe("Tech", done::add)
        pass(0)
        assertEquals(listOf("Feed at https://a.example/links"), done)
        assertNull(model.state.notice)
    }

    @Test fun resetForgetsEverything() {
        model.setText("a.example")
        model.addFolder("Science", emptyList())
        model.reset()
        pass(5_000)
        assertEquals(AddFeedState(), model.state)
        assertEquals(emptyList<String>(), asked)
    }

    @Test fun aFolderCanTakeAnyNameNoOtherFolderHas() {
        val folders = listOf("Tech", "Design")
        assertNull(renameProblem(" Reading ", "Tech", folders))
        // Changing only the case of its own name is allowed.
        assertNull(renameProblem("TECH", "Tech", folders))
        assertEquals("", renameProblem("  ", "Tech", folders))
        assertEquals("", renameProblem("Tech ", "Tech", folders))
        assertEquals("There's already a folder called Design.", renameProblem("design", "Tech", folders))
    }

    @Test fun aFailedRefreshBlamesTheConnectionOnlyWhenNothingAnswered() {
        assertEquals("Done", refreshMessage(Refreshed(0), 7, "Done"))
        assertNull(refreshMessage(Refreshed(0), 7, null))
        assertEquals("Couldn't refresh. Check your connection.", refreshMessage(Refreshed(7, unreachable = 7), 7, "Done"))
        // Every feed failed, but a site that refuses a secure connection or answers with an error is not the connection's fault.
        assertEquals("1 feed couldn't be refreshed", refreshMessage(Refreshed(1), 1, "Done"))
        assertEquals("7 feeds couldn't be refreshed", refreshMessage(Refreshed(7, unreachable = 6), 7, "Done"))
        assertEquals("2 feeds couldn't be refreshed", refreshMessage(Refreshed(2, unreachable = 2), 7, "Done"))

        assertTrue(isUnreachable(java.net.UnknownHostException("example.com")))
        assertTrue(isUnreachable(java.net.SocketTimeoutException()))
        assertFalse(isUnreachable(HttpStatusException(503)))
        assertFalse(isUnreachable(javax.net.ssl.SSLHandshakeException("no certificate")))
        assertFalse(isUnreachable(java.net.ConnectException("Connection refused")))
        assertFalse(isUnreachable(IllegalArgumentException("not a feed")))
    }

    @Test fun wordsItsLabels() {
        assertEquals("No feed found at this address", foundHeading(0))
        assertEquals("Found 1 feed", foundHeading(1))
        assertEquals("Found 2 feeds", foundHeading(2))

        assertEquals("No feeds yet", sourcesSummary(0, 0))
        assertEquals("1 feed in 1 folder", sourcesSummary(1, 1))
        assertEquals("2 feeds in 1 folder", sourcesSummary(2, 1))
        assertEquals("7 feeds in 3 folders", sourcesSummary(7, 3))

        assertEquals("There are no feeds in this file", importMessage(0, 0))
        assertEquals("That feed is already in your sources", importMessage(1, 0))
        assertEquals("All 7 feeds are already in your sources", importMessage(7, 0))
        assertEquals("1 feed added", importMessage(7, 1))
        assertEquals("7 feeds added", importMessage(7, 7))
    }

    @Test fun offersAnInsecureConnectionWhenTheSecureOneIsRefused() {
        answer = { if (it.startsWith("https://")) throw SSLHandshakeException("handshake failed") else listOf(candidate(it)) }
        model.setText("http://old.example/feed")
        pass(600)
        assertEquals(Lookup.Failed("Couldn't connect securely to that site.", "http://old.example/feed"), model.state.lookup)
        // Nothing is fetched without encryption until the person agrees.
        assertEquals(listOf("https://old.example/feed"), asked)

        model.connectInsecurely()
        pass(0)
        assertEquals(listOf("https://old.example/feed", "http://old.example/feed"), asked)
        assertEquals("http://old.example/feed", model.state.candidate?.url)
    }

    @Test fun doesNotOfferAnInsecureConnectionWhenOffline() {
        answer = { throw UnknownHostException("Unable to resolve host") }
        model.setText("old.example")
        pass(600)
        assertNull((model.state.lookup as Lookup.Failed).insecureUrl)
        model.connectInsecurely()
        pass(0)
        assertEquals(listOf("https://old.example"), asked)
    }

    @Test fun anInsecureFailureOffersNothingFurther() {
        answer = { throw SSLHandshakeException("handshake failed") }
        model.setText("old.example")
        pass(600)
        model.connectInsecurely()
        pass(0)
        assertNull((model.state.lookup as Lookup.Failed).insecureUrl)
    }

    @Test fun explainsConnectionErrorsInItsOwnWords() {
        val unreachable = "Couldn't reach that site. Check your connection."
        assertEquals("Couldn't find that site. Check the address and your connection.", connectionError(UnknownHostException("Unable to resolve host")))
        assertEquals("The site took too long to answer.", connectionError(SocketTimeoutException("timeout")))
        assertEquals("The site answered with an error (404)", connectionError(IOException("The site answered with an error (404)")))
        assertEquals(unreachable, connectionError(ConnectException("failed to connect to /127.0.0.1 (port 3210)")))
        assertEquals(unreachable, connectionError(IOException("unexpected end of stream")))
        assertEquals(unreachable, connectionError(IllegalStateException()))
    }
}
