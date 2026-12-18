package dev.trishtzy.rssreader.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class FeedState(val id: Long, val url: String, val etag: String?, val lastModified: String?)

/** Everything the app keeps, in one SQLite file. Every call blocks, so use it off the main thread. */
class Store(context: Context, name: String? = "reader.db") : SQLiteOpenHelper(context, name, null, 1) {
    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE folders (name TEXT PRIMARY KEY, position INTEGER NOT NULL)")
        db.execSQL(
            """CREATE TABLE feeds (
                id INTEGER PRIMARY KEY, url TEXT NOT NULL UNIQUE, site_url TEXT NOT NULL, title TEXT NOT NULL,
                folder TEXT NOT NULL REFERENCES folders(name), tint INTEGER NOT NULL,
                etag TEXT, last_modified TEXT, failed INTEGER NOT NULL DEFAULT 0)""",
        )
        db.execSQL(
            """CREATE TABLE articles (
                id INTEGER PRIMARY KEY, feed_id INTEGER NOT NULL REFERENCES feeds(id) ON DELETE CASCADE,
                guid TEXT NOT NULL, title TEXT NOT NULL, link TEXT NOT NULL, author TEXT NOT NULL,
                excerpt TEXT NOT NULL, html TEXT NOT NULL, published_at INTEGER NOT NULL,
                read INTEGER NOT NULL DEFAULT 0, saved INTEGER NOT NULL DEFAULT 0,
                UNIQUE (feed_id, guid))""",
        )
        db.execSQL("CREATE INDEX articles_by_date ON articles (published_at DESC)")
        listOf("Tech", "Design", "Culture").forEach { addFolder(db, it) }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun folders(): List<String> =
        readableDatabase.rawQuery("SELECT name FROM folders ORDER BY position", null).all { getString(0) }

    fun feeds(): List<Feed> = readableDatabase.rawQuery(
        "SELECT id, url, site_url, title, folder, tint, failed FROM feeds ORDER BY id", null,
    ).all {
        Feed(getLong(0), getString(1), getString(2), getString(3), getString(4), getInt(5), getInt(6) == 1)
    }

    fun feedStates(): List<FeedState> = readableDatabase.rawQuery("SELECT id, url, etag, last_modified FROM feeds", null)
        .all { FeedState(getLong(0), getString(1), getString(2), getString(3)) }

    fun articles(): List<Article> = readableDatabase.rawQuery(
        """SELECT id, feed_id, title, link, author, excerpt, published_at, read, saved
           FROM articles ORDER BY published_at DESC, id""", null,
    ).all {
        Article(
            getLong(0), getLong(1), getString(2), getString(3), getString(4), getString(5), getLong(6),
            getInt(7) == 1, getInt(8) == 1,
        )
    }

    fun html(articleId: Long): String =
        readableDatabase.rawQuery("SELECT html FROM articles WHERE id = ?", arrayOf("$articleId"))
            .all { getString(0) }.firstOrNull().orEmpty()

    fun addFolder(name: String) = addFolder(writableDatabase, name)

    private fun addFolder(db: SQLiteDatabase, name: String) = db.execSQL(
        "INSERT OR IGNORE INTO folders (name, position) SELECT ?, COALESCE(MAX(position), 0) + 1 FROM folders",
        arrayOf(name),
    )

    /** Returns the new feed's id, or null when already subscribed. */
    fun addFeed(url: String, siteUrl: String, title: String, folder: String): Long? = transaction {
        addFolder(this, folder)
        val count = rawQuery("SELECT COALESCE(MAX(id), 0) FROM feeds", null).all { getInt(0) }.first()
        insertWithOnConflict("feeds", null, ContentValues().apply {
            put("url", url); put("site_url", siteUrl); put("title", title); put("folder", folder); put("tint", count)
        }, SQLiteDatabase.CONFLICT_IGNORE).takeIf { it != -1L }
    }

    fun moveFeed(id: Long, folder: String) = transaction {
        addFolder(this, folder)
        execSQL("UPDATE feeds SET folder = ? WHERE id = ?", arrayOf<Any>(folder, id))
    }

    /** Returns false when another feed already has this address. */
    fun setUrl(id: Long, url: String): Boolean = writableDatabase.updateWithOnConflict(
        "feeds", ContentValues().apply { put("url", url) }, "id = ?", arrayOf("$id"), SQLiteDatabase.CONFLICT_IGNORE,
    ) == 1

    fun removeFeed(id: Long) {
        writableDatabase.delete("feeds", "id = ?", arrayOf("$id"))
    }

    /** Adds new articles and updates the text of known ones, leaving read and saved state alone. */
    fun saveArticles(feedId: Long, feed: ParsedFeed, etag: String?, lastModified: String?, now: Long) = transaction {
        feed.items.forEachIndexed { index, item ->
            val values = ContentValues().apply {
                put("title", item.title); put("link", item.link); put("author", item.author)
                put("excerpt", item.excerpt); put("html", item.html)
            }
            val known = update("articles", values, "feed_id = ? AND guid = ?", arrayOf("$feedId", item.guid))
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
    }

    fun setFailed(feedId: Long, failed: Boolean) =
        writableDatabase.execSQL("UPDATE feeds SET failed = ? WHERE id = ?", arrayOf<Any>(if (failed) 1 else 0, feedId))

    fun setRead(ids: Collection<Long>, read: Boolean) = transaction {
        ids.forEach { execSQL("UPDATE articles SET read = ? WHERE id = ?", arrayOf<Any>(if (read) 1 else 0, it)) }
    }

    fun setSaved(id: Long, saved: Boolean) =
        writableDatabase.execSQL("UPDATE articles SET saved = ? WHERE id = ?", arrayOf<Any>(if (saved) 1 else 0, id))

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
    }
}
