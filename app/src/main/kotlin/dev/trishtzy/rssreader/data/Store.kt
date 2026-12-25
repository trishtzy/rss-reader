package dev.trishtzy.rssreader.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class FeedState(val id: Long, val url: String, val etag: String?, val lastModified: String?, val failed: Boolean = false)

/** Which articles a list shows. Every list is newest first. */
sealed interface Selection {
    /** Everything from subscribed feeds. */
    data object All : Selection
    data class Folder(val name: String) : Selection
    data class OneFeed(val id: Long) : Selection
    /** Saved articles, including those kept from feeds since unsubscribed. */
    data object Saved : Selection
    /** Every stored article: [All] and the kept ones. */
    data object Everything : Selection
}

/** Everything the app keeps, in one SQLite file. Every call blocks, so use it off the main thread. */
class Store(context: Context, name: String? = "reader.db") : SQLiteOpenHelper(context, name, null, 4) {
    init {
        // Lists stay readable while a refresh is writing.
        setWriteAheadLoggingEnabled(true)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE folders (name TEXT PRIMARY KEY, position INTEGER NOT NULL)")
        db.execSQL(
            """CREATE TABLE feeds (
                id INTEGER PRIMARY KEY, url TEXT NOT NULL UNIQUE, site_url TEXT NOT NULL, title TEXT NOT NULL,
                folder TEXT NOT NULL REFERENCES folders(name), tint INTEGER NOT NULL,
                etag TEXT, last_modified TEXT, failed INTEGER NOT NULL DEFAULT 0, removed INTEGER NOT NULL DEFAULT 0)""",
        )
        db.execSQL(
            """CREATE TABLE articles (
                id INTEGER PRIMARY KEY, feed_id INTEGER NOT NULL REFERENCES feeds(id) ON DELETE CASCADE,
                guid TEXT NOT NULL, title TEXT NOT NULL, link TEXT NOT NULL, author TEXT NOT NULL,
                excerpt TEXT NOT NULL, html TEXT NOT NULL, published_at INTEGER NOT NULL,
                read INTEGER NOT NULL DEFAULT 0, saved INTEGER NOT NULL DEFAULT 0,
                page_html TEXT, archive_url TEXT, link_only INTEGER NOT NULL DEFAULT 0, comments_url TEXT,
                UNIQUE (feed_id, guid))""",
        )
        db.execSQL("CREATE INDEX articles_by_date ON articles (published_at DESC)")
        addIndexes(db)
        listOf("Tech", "Design", "Culture").forEach { addFolder(db, it) }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // An unsubscribed feed stays as a hidden row while saved articles still belong to it.
        // A saved article may hold a copy of its own page and the address of a public snapshot.
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE feeds ADD COLUMN removed INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE articles ADD COLUMN page_html TEXT")
            db.execSQL("ALTER TABLE articles ADD COLUMN archive_url TEXT")
        }
        if (oldVersion < 3) addIndexes(db)
        if (oldVersion < 4) {
            // An article with a link and nothing to read is listed differently, with its discussion when the feed names one.
            db.execSQL("ALTER TABLE articles ADD COLUMN link_only INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE articles ADD COLUMN comments_url TEXT")
            // Only parsing a feed again fills these in, and a feed that answers "not modified" is not parsed.
            db.execSQL("UPDATE feeds SET etag = NULL, last_modified = NULL")
        }
    }

    // Lists and counts are read a page at a time, so each needs an index that answers it without a full scan.
    private fun addIndexes(db: SQLiteDatabase) {
        db.execSQL("CREATE INDEX articles_by_feed ON articles (feed_id, published_at DESC)")
        db.execSQL("CREATE INDEX articles_unread ON articles (feed_id) WHERE read = 0")
        db.execSQL("CREATE INDEX articles_saved ON articles (published_at DESC) WHERE saved = 1")
    }

    fun folders(): List<String> =
        readableDatabase.rawQuery("SELECT name FROM folders ORDER BY position", null).all { getString(0) }

    /** The subscribed feeds, or with [removed] the unsubscribed ones that saved articles still belong to. */
    fun feeds(removed: Boolean = false): List<Feed> = readableDatabase.rawQuery(
        "SELECT id, url, site_url, title, folder, tint, failed FROM feeds WHERE removed = ? ORDER BY id", arrayOf(flag(removed)),
    ).all {
        Feed(getLong(0), getString(1), getString(2), getString(3), getString(4), getInt(5), getInt(6) == 1)
    }

    fun feedStates(): List<FeedState> =
        readableDatabase.rawQuery("SELECT id, url, etag, last_modified, failed FROM feeds WHERE removed = 0 ORDER BY id", null)
            .all { FeedState(getLong(0), getString(1), getString(2), getString(3), getInt(4) == 1) }

    /** The newest [limit] articles of [selection], or all of them when [limit] is negative. */
    fun articles(selection: Selection = Selection.All, limit: Int = -1): List<Article> {
        val (where, arguments) = condition(selection)
        return readableDatabase.rawQuery(
            "SELECT $ARTICLE FROM articles WHERE $where ORDER BY published_at DESC, id LIMIT $limit", arguments,
        ).all { article() }
    }

    fun article(id: Long): Article? =
        readableDatabase.rawQuery("SELECT $ARTICLE FROM articles WHERE id = ?", arrayOf("$id")).all { article() }.firstOrNull()

    /**
     * Hands [each] every stored article, newest first, without holding them all. Stops early when it returns false.
     * Read in pages, because one cursor over a large table starts again from the top for each window it fills.
     */
    fun scan(each: (Article) -> Boolean) {
        var date = Long.MAX_VALUE
        var id = -1L
        while (true) {
            val page = readableDatabase.rawQuery(
                """SELECT $ARTICLE FROM articles WHERE published_at < ?1 OR (published_at = ?1 AND id > ?2)
                   ORDER BY published_at DESC, id LIMIT $SCAN_PAGE""", arrayOf("$date", "$id"),
            ).all { article() }
            if (page.any { !each(it) } || page.size < SCAN_PAGE) return
            date = page.last().publishedAt
            id = page.last().id
        }
    }

    /** The article listed straight after this one in [selection], whether or not this one is still part of it. */
    fun after(selection: Selection, id: Long): Long? {
        val current = article(id) ?: return null
        val (where, arguments) = condition(selection)
        return readableDatabase.rawQuery(
            """SELECT id FROM articles WHERE $where AND (published_at < ? OR (published_at = ? AND id > ?))
               ORDER BY published_at DESC, id LIMIT 1""",
            arguments + arrayOf("${current.publishedAt}", "${current.publishedAt}", "$id"),
        ).all { getLong(0) }.firstOrNull()
    }

    /** How many unread articles each subscribed feed has. Feeds with none are left out. */
    fun unread(): Map<Long, Int> = readableDatabase.rawQuery(
        "SELECT feed_id, COUNT(*) FROM articles WHERE read = 0 AND feed_id IN (SELECT id FROM feeds WHERE removed = 0) GROUP BY feed_id",
        null,
    ).all { getLong(0) to getInt(1) }.toMap()

    fun unreadIds(selection: Selection): List<Long> {
        val (where, arguments) = condition(selection)
        return readableDatabase.rawQuery("SELECT id FROM articles WHERE read = 0 AND $where", arguments).all { getLong(0) }
    }

    fun savedCount(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM articles WHERE saved = 1", null).all { getInt(0) }.first()

    fun hasArticles(): Boolean =
        readableDatabase.rawQuery("SELECT EXISTS (SELECT 1 FROM articles)", null).all { getInt(0) == 1 }.first()

    /** Those of [ids] that are still stored. */
    fun existing(ids: Collection<Long>): Set<Long> = ids.chunked(CHUNK).flatMapTo(HashSet()) { chunk ->
        readableDatabase.rawQuery("SELECT id FROM articles WHERE id IN (${chunk.joinToString(",")})", null).all { getLong(0) }
    }

    private fun condition(selection: Selection): Pair<String, Array<String>> = when (selection) {
        Selection.All -> "feed_id IN (SELECT id FROM feeds WHERE removed = 0)" to emptyArray()
        is Selection.Folder -> "feed_id IN (SELECT id FROM feeds WHERE removed = 0 AND folder = ?)" to arrayOf(selection.name)
        is Selection.OneFeed -> "feed_id = ?" to arrayOf("${selection.id}")
        Selection.Saved -> "saved = 1" to emptyArray()
        Selection.Everything -> "1" to emptyArray()
    }

    private fun Cursor.article() = Article(
        getLong(0), getLong(1), getString(2), getString(3), getString(4), getString(5), getLong(6),
        getInt(7) == 1, getInt(8) == 1, getInt(9) == 1, getString(10), getInt(11) == 1, getString(12),
    )

    /** What the reader shows: the copy of the article's own page when one is stored, else what the feed sent. */
    fun html(articleId: Long): String =
        readableDatabase.rawQuery("SELECT COALESCE(page_html, html) FROM articles WHERE id = ?", arrayOf("$articleId"))
            .all { getString(0) }.firstOrNull().orEmpty()

    /** What the feed sent, whether or not a copy of the page is stored. */
    fun feedHtml(articleId: Long): String =
        readableDatabase.rawQuery("SELECT html FROM articles WHERE id = ?", arrayOf("$articleId"))
            .all { getString(0) }.firstOrNull().orEmpty()

    /** Only a saved article keeps these, so one unsaved in the meantime is left alone. */
    fun setFullCopy(articleId: Long, html: String) = writableDatabase.execSQL(
        "UPDATE articles SET page_html = ? WHERE id = ? AND saved = 1", arrayOf<Any>(html, articleId),
    )

    fun setArchiveUrl(articleId: Long, url: String) = writableDatabase.execSQL(
        "UPDATE articles SET archive_url = ? WHERE id = ? AND saved = 1", arrayOf<Any>(url, articleId),
    )

    fun addFolder(name: String) = addFolder(writableDatabase, name)

    private fun addFolder(db: SQLiteDatabase, name: String) = db.execSQL(
        "INSERT OR IGNORE INTO folders (name, position) SELECT ?, COALESCE(MAX(position), 0) + 1 FROM folders",
        arrayOf(name),
    )

    /** Returns the new feed's id, or null when already subscribed. */
    fun addFeed(url: String, siteUrl: String, title: String, folder: String): Long? = transaction {
        addFolder(this, folder)
        // Subscribing again to a feed that saved articles were kept from brings it back, with those articles.
        val kept = rawQuery("SELECT id FROM feeds WHERE url = ? AND removed = 1", arrayOf(url)).all { getLong(0) }.firstOrNull()
        if (kept != null) {
            update("feeds", ContentValues().apply {
                put("removed", 0); put("site_url", siteUrl); put("title", title); put("folder", folder)
            }, "id = ?", arrayOf("$kept"))
            return@transaction kept
        }
        val count = rawQuery("SELECT COALESCE(MAX(id), 0) FROM feeds", null).all { getInt(0) }.first()
        insertWithOnConflict("feeds", null, ContentValues().apply {
            put("url", url); put("site_url", siteUrl); put("title", title); put("folder", folder); put("tint", count)
        }, SQLiteDatabase.CONFLICT_IGNORE).takeIf { it != -1L }
    }

    /** Keeps the folder's place and its feeds. Returns false, changing nothing, when the new name is taken or the folder is gone. */
    fun renameFolder(from: String, to: String): Boolean = transaction {
        val taken = rawQuery("SELECT name FROM folders WHERE name IN (?, ?)", arrayOf(from, to)).all { getString(0) }
        if (from == to || from !in taken || to in taken) return@transaction false
        // Feeds refer to their folder by name, so the new name has to exist before they move to it.
        execSQL("INSERT INTO folders (name, position) SELECT ?, position FROM folders WHERE name = ?", arrayOf(to, from))
        execSQL("UPDATE feeds SET folder = ? WHERE folder = ?", arrayOf(to, from))
        execSQL("DELETE FROM folders WHERE name = ?", arrayOf(from))
        true
    }

    fun moveFeed(id: Long, folder: String) = transaction {
        addFolder(this, folder)
        execSQL("UPDATE feeds SET folder = ? WHERE id = ?", arrayOf<Any>(folder, id))
    }

    /** Returns false when another feed already has this address. */
    fun setUrl(id: Long, url: String): Boolean = writableDatabase.updateWithOnConflict(
        "feeds", ContentValues().apply { put("url", url) }, "id = ?", arrayOf("$id"), SQLiteDatabase.CONFLICT_IGNORE,
    ) == 1

    /** Deletes the feed and its articles, except saved ones: those stay, with enough of the feed to show where they came from. */
    fun removeFeed(id: Long) = transaction {
        delete("articles", "feed_id = ? AND saved = 0", arrayOf("$id"))
        update("feeds", ContentValues().apply { put("removed", 1); put("failed", 0); putNull("etag"); putNull("last_modified") }, "id = ?", arrayOf("$id"))
        dropEmptyRemovedFeeds()
    }

    private fun SQLiteDatabase.dropEmptyRemovedFeeds() =
        execSQL("DELETE FROM feeds WHERE removed = 1 AND id NOT IN (SELECT feed_id FROM articles)")

    /**
     * Adds new articles and updates the text of known ones, leaving read and saved state alone.
     * A saved article keeps the text it had when it was saved, whatever the feed says later.
     * Returns false, and stores nothing, when the feed was unsubscribed while its answer was on the way.
     */
    fun saveArticles(feedId: Long, feed: ParsedFeed, etag: String?, lastModified: String?, now: Long): Boolean = transaction {
        if (rawQuery("SELECT 1 FROM feeds WHERE id = ? AND removed = 0", arrayOf("$feedId")).all { 1 }.isEmpty()) return@transaction false
        feed.items.forEachIndexed { index, item ->
            val values = ContentValues().apply {
                put("title", item.title); put("link", item.link); put("author", item.author)
                put("excerpt", item.excerpt); put("html", item.html)
                put("link_only", if (item.linkOnly) 1 else 0); put("comments_url", item.commentsUrl)
            }
            val known = update("articles", values, "feed_id = ? AND guid = ? AND saved = 0", arrayOf("$feedId", item.guid))
            // A saved article is not updated, and the insert below leaves it alone.
            if (known == 0) {
                values.put("feed_id", feedId)
                values.put("guid", item.guid)
                // Undated items keep the feed's order. Future dates would pin an article to the top.
                values.put("published_at", minOf(item.publishedAt ?: (now - index), now))
                insertWithOnConflict("articles", null, values, SQLiteDatabase.CONFLICT_IGNORE)
            }
        }
        update("feeds", ContentValues().apply {
            put("etag", etag); put("last_modified", lastModified); put("failed", 0)
            if (feed.siteUrl.isNotEmpty()) put("site_url", feed.siteUrl)
        }, "id = ?", arrayOf("$feedId"))
        // Keep the newest articles per feed, never dropping saved ones or any the feed still lists.
        val keep = maxOf(KEEP_PER_FEED, feed.items.size * 2)
        execSQL(
            """DELETE FROM articles WHERE feed_id = ?1 AND saved = 0 AND id NOT IN
               (SELECT id FROM articles WHERE feed_id = ?1 ORDER BY published_at DESC LIMIT ?2)""",
            arrayOf<Any>(feedId, keep),
        )
        true
    }

    fun setFailed(feedId: Long, failed: Boolean) =
        writableDatabase.execSQL("UPDATE feeds SET failed = ? WHERE id = ?", arrayOf<Any>(if (failed) 1 else 0, feedId))

    fun setRead(ids: Collection<Long>, read: Boolean) = transaction {
        ids.chunked(CHUNK).forEach { execSQL("UPDATE articles SET read = ${flag(read)} WHERE id IN (${it.joinToString(",")})") }
    }

    /** An article kept only because it was saved, from a feed since unsubscribed, is deleted when unsaved. */
    fun setSaved(id: Long, saved: Boolean) = transaction {
        execSQL("UPDATE articles SET saved = ? WHERE id = ?", arrayOf<Any>(if (saved) 1 else 0, id))
        if (!saved) {
            // The copies belong to the saved state. Without it the article is the feed's again.
            execSQL("UPDATE articles SET page_html = NULL, archive_url = NULL WHERE id = ?", arrayOf<Any>(id))
            execSQL("DELETE FROM articles WHERE id = ? AND feed_id IN (SELECT id FROM feeds WHERE removed = 1)", arrayOf<Any>(id))
            dropEmptyRemovedFeeds()
        }
    }

    private fun flag(value: Boolean) = if (value) "1" else "0"

    private fun <T> transaction(block: SQLiteDatabase.() -> T): T {
        val db = writableDatabase
        db.beginTransaction()
        try {
            return db.block().also { db.setTransactionSuccessful() }
        } finally {
            db.endTransaction()
        }
    }

    private fun <T> Cursor.all(read: Cursor.() -> T): List<T> = use {
        buildList { while (moveToNext()) add(read()) }
    }

    private companion object {
        const val KEEP_PER_FEED = 200
        const val CHUNK = 500
        const val SCAN_PAGE = 2000
        const val ARTICLE = "id, feed_id, title, link, author, excerpt, published_at, read, saved, page_html IS NOT NULL, archive_url, link_only, comments_url"
    }
}
