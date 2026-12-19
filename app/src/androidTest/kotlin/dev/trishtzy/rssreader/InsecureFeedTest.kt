package dev.trishtzy.rssreader

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.trishtzy.rssreader.data.Connection
import dev.trishtzy.rssreader.data.FeedCandidate
import dev.trishtzy.rssreader.data.Http
import dev.trishtzy.rssreader.data.HttpResult
import dev.trishtzy.rssreader.data.ParsedFeed
import dev.trishtzy.rssreader.data.Repository
import dev.trishtzy.rssreader.data.Store
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Collections
import javax.net.ssl.SSLHandshakeException

/** A site that only answers without encryption. The network is faked, because the fixture server is on loopback, which is exempt. */
@RunWith(AndroidJUnit4::class)
class InsecureFeedTest : ReaderTest() {
    private val asked: MutableList<String> = Collections.synchronizedList(mutableListOf())
    /** What the site does with a secure request. Null goes on to the insecure answer. */
    private var secureAnswer: () -> HttpResult? = { throw SSLHandshakeException("handshake failed") }
    private val library get() = repository.library.value

    @Before fun oldSite() {
        val rss = "<rss><channel><title>Old Blog</title><item><title>A post from 2012</title><guid>1</guid></item></channel></rss>"
        repository = Repository(Store(app, null), Http { url, _, _ ->
            asked += url
            if (url.startsWith("https://")) secureAnswer()?.let { return@Http it }
            HttpResult(url, 200, rss.toByteArray())
        })
        app.repository = repository
    }

    @Test fun addingAsksBeforeConnectingWithoutEncryption() {
        launch()
        openTab("sources")
        compose.onNodeWithContentDescription("Add a feed").performClick()
        waitForText("Website or feed URL")
        compose.onNodeWithContentDescription("Website or feed URL").performTextInput("http://old.example/feed")
        waitForText("Couldn't connect securely to that site.")

        compose.onNodeWithText("Connect without encryption").performClick()
        compose.onNodeWithText("Connect without encryption?").assertIsDisplayed()
        compose.onNodeWithText("old.example doesn't offer a secure connection", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Connect without encryption?").assertDoesNotExist()
        assertEquals("Nothing is fetched without encryption before the person agrees", listOf("https://old.example/feed"), asked.toList())

        compose.onNodeWithText("Connect without encryption").performClick()
        compose.onNodeWithText("Connect anyway").performClick()
        waitForText("Found 1 feed")
        compose.onNodeWithText("Not secure").assertIsDisplayed()
        compose.onNodeWithText("Subscribe to Tech").performClick()

        waitForText("Subscribed to Old Blog")
        waitForText("Not secure · old.example")
        assertEquals("http://old.example/feed", library.feeds.single().url)
        assertEquals(1, articles().size)
    }

    @Test fun aFailedFeedCanBeSwitchedAfterAsking() {
        runBlocking {
            repository.subscribe(FeedCandidate("https://old.example/feed", ParsedFeed("Old Blog", "", emptyList())), "Tech")
            assertEquals(1, repository.refresh()?.failed)
        }
        launch()
        openTab("sources")
        waitForText("Couldn't refresh")
        asked.clear()

        compose.onNodeWithText("Old Blog").performTouchInput { longClick() }
        compose.onNodeWithText("Connect without encryption").performClick()
        compose.onNodeWithText("Connect without encryption?").assertIsDisplayed()
        compose.onNodeWithText("old.example may not offer a secure connection", substring = true).assertIsDisplayed()
        assertEquals(emptyList<String>(), asked.toList())
        compose.onNodeWithText("Connect anyway").performClick()

        waitForText("Connected to Old Blog")
        waitForText("Not secure · old.example")
        assertEquals("http://old.example/feed", library.feeds.single().url)
        assertEquals("A post from 2012", articles().single().title)
        assertEquals("The secure address is tried first", listOf("https://old.example/feed", "http://old.example/feed"), asked.toList())

        // Once switched, there is nothing more to offer.
        compose.onNodeWithText("Old Blog").performTouchInput { longClick() }
        compose.onNodeWithText("Move to folder").assertIsDisplayed()
        compose.onNodeWithText("Connect without encryption").assertDoesNotExist()
    }

    private fun failedFeed(): Long = runBlocking {
        repository.subscribe(FeedCandidate("https://old.example/feed", ParsedFeed("Old Blog", "", emptyList())), "Tech")
        assertEquals(1, repository.refresh()?.failed)
        asked.clear()
        library.feeds.single().id
    }

    @Test fun aFeedThatAnswersSecurelyAfterAllStaysSecure() {
        val id = failedFeed()
        secureAnswer = { null }
        assertEquals(Connection.Secure, runBlocking { repository.connectInsecurely(id) })
        assertEquals("https://old.example/feed", library.feeds.single().url)
        assertEquals(false, library.feeds.single().failed)
        assertEquals(listOf("https://old.example/feed"), asked.toList())
    }

    @Test fun aFeedThatFailsForAnotherReasonIsNeverFetchedInsecurely() {
        val id = failedFeed()
        listOf<() -> HttpResult?>(
            { HttpResult("https://old.example/feed", 503, ByteArray(0)) },
            { throw UnknownHostException("Unable to resolve host") },
            { throw SocketTimeoutException("timeout") },
            { HttpResult("https://old.example/feed", 200, "not a feed".toByteArray()) },
        ).forEach {
            secureAnswer = it
            assertEquals(Connection.Failed, runBlocking { repository.connectInsecurely(id) })
        }
        assertEquals("https://old.example/feed", library.feeds.single().url)
        assertEquals(emptyList<String>(), asked.filter { it.startsWith("http://") })
    }

    @Test fun anInsecureAddressThatRedirectsToASecureOneIsKeptSecure() {
        val rss = "<rss><channel><title>Old Blog</title><item><title>Moved</title><guid>2</guid></item></channel></rss>"
        repository = Repository(Store(app, null), Http { url, _, _ ->
            if (url.startsWith("https://")) throw SSLHandshakeException("handshake failed")
            HttpResult("https://new.example/feed", 200, rss.toByteArray())
        })
        val moved = runBlocking {
            repository.subscribe(FeedCandidate("https://old.example/feed", ParsedFeed("Old Blog", "", emptyList())), "Tech")
            repository.connectInsecurely(repository.library.value.feeds.single().id)
        }
        assertEquals(Connection.Secure, moved)
        assertEquals("https://new.example/feed", repository.library.value.feeds.single().url)
    }
}
