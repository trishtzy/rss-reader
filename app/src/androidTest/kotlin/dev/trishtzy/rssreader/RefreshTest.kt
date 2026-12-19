package dev.trishtzy.rssreader

import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.trishtzy.rssreader.data.Refreshing
import dev.trishtzy.rssreader.data.Repository
import dev.trishtzy.rssreader.data.Selection
import dev.trishtzy.rssreader.data.Store
import dev.trishtzy.rssreader.data.UrlConnectionHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Refreshing many feeds, against the fixture server's bulk feeds. Number 25 takes two seconds to answer. */
@RunWith(AndroidJUnit4::class)
class RefreshTest : ReaderTest() {
    private val store = Store(app, null)
    private val library = Repository(store, UrlConnectionHttp())

    @After fun close() = store.close()

    private fun subscribe(numbers: Iterable<Int>) =
        numbers.associateWith { store.addFeed("$BASE/bulk/$it.xml", "", "Bulk $it", "Folder ${it % 3}")!! }

    private fun stored(feed: Long) = runBlocking { library.articles(Selection.OneFeed(feed)) }.size

    @Test fun theFeedsOnScreenAreShownBeforeTheRestHaveAnswered() = runBlocking {
        val feeds = subscribe(20..30)
        library.load()
        var shown: Pair<Refreshing?, Int>? = null

        val failed = library.refresh(setOf(feeds.getValue(30))) {
            if (shown == null) shown = library.refreshing.value to this@RefreshTest.library.library.value.unread.getOrDefault(feeds.getValue(30), 0)
        }

        assertEquals(0, failed?.failed)
        // When the preferred feed's articles were listed, the slow feed was still on its way.
        assertEquals(20, shown!!.second)
        assertTrue("${shown!!.first}", shown!!.first!!.done < 11)
        assertEquals(11, shown!!.first!!.total)
        assertEquals(List(11) { 20 }, feeds.values.map(::stored))
        assertNull(library.refreshing.value)
    }

    @Test fun withNoFeedPreferredTheWaitEndsOnceSomethingNewIsListed() = runBlocking {
        val feeds = subscribe(20..30)
        val library = Repository(store, UrlConnectionHttp(), showEvery = 100)
        library.load()
        var shown: Pair<Refreshing?, Int>? = null

        val failed = library.refresh { if (shown == null) shown = library.refreshing.value to library.library.value.unread.size }

        assertEquals(0, failed?.failed)
        // The slow feed was still on its way, and some of the others were already listed.
        assertTrue("$shown", shown!!.first!!.done < 11 && shown!!.second in 1..10)
        assertEquals(11, library.library.value.unread.size)
        assertEquals(List(11) { 20 }, feeds.values.map { id -> library.articles(Selection.OneFeed(id)).size })
    }

    @Test fun askingAgainJoinsTheRunningRefreshAndBringsInNewFeeds() = runBlocking {
        subscribe(listOf(25))
        library.load()
        val running = async(Dispatchers.Default) { library.refresh() }
        withTimeout(5000) { library.refreshing.first { it != null } }

        val added = subscribe(listOf(1, 2))
        assertNull(library.refresh(added.values.toSet()))

        assertEquals(0, running.await()?.failed)
        assertEquals(listOf(20, 20), added.values.map(::stored))
    }

    @Test fun aFeedUnsubscribedWhileItAnswersIsNotAFailureAndStoresNothing() = runBlocking {
        val slow = subscribe(listOf(25)).getValue(25)
        val quick = subscribe(listOf(1)).getValue(1)
        library.load()
        val running = async(Dispatchers.Default) { library.refresh() }
        withTimeout(5000) { library.refreshing.first { it != null } }

        library.removeFeed(slow)

        assertEquals(0, running.await()?.failed)
        assertEquals(0, stored(slow))
        assertEquals(20, stored(quick))
        assertEquals(listOf("Bulk 1"), library.library.value.everyFeed.map { it.title })
    }
}
