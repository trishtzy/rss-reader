package dev.trishtzy.rssreader

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.trishtzy.rssreader.data.ParsedFeed
import dev.trishtzy.rssreader.data.ParsedItem
import dev.trishtzy.rssreader.data.Repository
import dev.trishtzy.rssreader.data.Selection
import dev.trishtzy.rssreader.data.Store
import dev.trishtzy.rssreader.data.UrlConnectionHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Measures a large library. Skipped unless asked for, because seeding takes minutes:
 * `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.scaleFeeds=1000`
 * The numbers go to logcat under the tag Scale.
 */
@RunWith(AndroidJUnit4::class)
class ScaleTest : ReaderTest() {
    private val feeds = InstrumentationRegistry.getArguments().getString("scaleFeeds")?.toInt() ?: 0
    /** With `scaleKeep=true` the feeds go into the app's own database and stay, to try the app by hand with them. */
    private val keep = InstrumentationRegistry.getArguments().getString("scaleKeep") == "true"
    private val name = if (keep) "reader.db" else "scale.db"
    private val store by lazy { Store(app, name) }

    @After fun delete() {
        if (feeds > 0) store.close()
        if (!keep) app.deleteDatabase(name)
    }

    private fun say(what: String) = Log.i("Scale", what)
    private fun <T> timed(what: String, block: () -> T): T {
        val start = System.nanoTime()
        return block().also { say("$what: ${(System.nanoTime() - start) / 1_000_000} ms") }
    }

    private fun heap(): Long {
        repeat(3) { Runtime.getRuntime().gc(); Thread.sleep(200) }
        return (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024)
    }

    @Test fun measuresALargeLibrary() = runBlocking {
        assumeTrue(feeds > 0)
        val now = System.currentTimeMillis()
        timed("seed $feeds feeds x $PER_FEED articles") {
            for (number in 1..feeds) {
                val id = store.addFeed("$BASE/bulk/$number.xml", "https://bulk$number.example", "Bulk $number", "Folder ${number % 10}")!!
                val items = List(PER_FEED) {
                    ParsedItem(
                        "old-$number-$it", "Earlier post $it of feed $number", "https://bulk$number.example/old/$it", "An Author",
                        "<p>Body $it</p>", "A summary of a sentence or two, so that the row weighs what a real one weighs in a list.",
                        now - 86_400_000L - (it * 1000L + number) * 60_000,
                    )
                }
                store.saveArticles(id, ParsedFeed("Bulk $number", "https://bulk$number.example", items), null, null, now)
            }
        }
        if (keep) return@runBlocking
        // Every bulk feed is on this one address. Real feeds are spread over many sites, so the limit per site is lifted.
        val repository = Repository(store, UrlConnectionHttp(), perHost = 12)
        val before = heap()
        timed("load") { runBlocking { repository.load() } }
        say("heap held by the library: ${heap() - before} MB")
        val one = timed("first page of All") { runBlocking { repository.articles(Selection.All, 200) } }.first().id
        timed("first page of one folder") { runBlocking { repository.articles(Selection.Folder("Folder 3"), 200) } }
        timed("first page of Saved") { runBlocking { repository.articles(Selection.Saved, 200) } }
        timed("mark one article read") { runBlocking { repository.setRead(listOf(one), true) } }
        timed("search, few matches") { runBlocking { repository.search("post 7 feed 123", 300) } }
        timed("search, many matches") { runBlocking { repository.search("earlier", 300) } }

        val start = System.nanoTime()
        fun since() = (System.nanoTime() - start) / 1_000_000
        val folder = repository.library.value.feedsOf(Selection.Folder("Folder 3")).mapTo(HashSet()) { it.id }
        val watching = launch(Dispatchers.Default) {
            repository.library.first { library -> library.unread.keys.any { it in folder } && runBlocking { repository.articles(Selection.Folder("Folder 3"), 1) }.first().title.startsWith("Bulk") }
            say("first new article listed after ${since()} ms")
        }
        val failed = repository.refresh(folder) { say("the open folder's ${folder.size} feeds done after ${since()} ms") }
        say("refresh: ${since()} ms, feeds that failed: $failed")
        watching.join()
        val marked = timed("mark all as read") { runBlocking { repository.markAllRead(Selection.All) } }
        timed("undo that for ${marked.size} articles") { runBlocking { repository.setRead(marked, false) } }
    }

    private companion object {
        const val PER_FEED = 200
    }
}
