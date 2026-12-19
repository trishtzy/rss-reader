package dev.trishtzy.rssreader.data

/**
 * Decides which feed a refresh fetches next. The feeds on screen go first and feeds that failed last time
 * go last, because those are the likeliest to be slow. No site is asked for more than [perHost] feeds at once.
 * Safe to call from several threads, so the order can change while a refresh runs.
 */
class RefreshPlan(feeds: List<FeedState>, first: Set<Long>, private val perHost: Int) {
    private val known = HashSet<Long>()
    private val waiting = ArrayList<FeedState>()
    private val running = HashMap<Long, FeedState>()
    private val busy = HashMap<String, Int>()
    private var first: Set<Long> = emptySet()
    private var owed = true

    /** How many feeds this refresh covers, and how many of them are finished. */
    @get:Synchronized var total = 0
        private set
    @get:Synchronized var finished = 0
        private set

    init {
        add(feeds)
        prefer(first)
    }

    /** Adds the feeds not yet part of this refresh, such as ones subscribed since it started. */
    @Synchronized fun add(feeds: List<FeedState>) {
        val new = feeds.filter { known.add(it.id) }
        total += new.size
        waiting += new
        sort()
    }

    /** Moves these feeds to the front. An empty set means every feed matters equally. */
    @Synchronized fun prefer(first: Set<Long>) {
        this.first = first
        owed = true
        sort()
    }

    private fun sort() = waiting.sortWith(compareBy({ it.id !in first }, { it.failed }))

    /** The next feed to fetch, or null when none can start right now. Call [done] once it is fetched. */
    @Synchronized fun take(): FeedState? {
        val at = waiting.indexOfFirst { (busy[hostOf(it.url)] ?: 0) < perHost }
        if (at < 0) return null
        return waiting.removeAt(at).also {
            running[it.id] = it
            busy.merge(hostOf(it.url), 1, Int::plus)
        }
    }

    @Synchronized fun done(feed: FeedState) {
        if (running.remove(feed.id) == null) return
        busy.merge(hostOf(feed.url), -1, Int::plus)
        finished++
    }

    @get:Synchronized val isEmpty get() = waiting.isEmpty() && running.isEmpty()

    /** Whether no feed is preferred over another. */
    @get:Synchronized val everything get() = first.isEmpty()

    /**
     * True once each time the preferred feeds have all been fetched: the moment to show what they brought
     * and stop making the person wait. With no preferred feeds, that is when every feed is done.
     */
    @Synchronized fun preferredDone(): Boolean {
        val left = if (first.isEmpty()) !isEmpty else waiting.any { it.id in first } || running.keys.any { it in first }
        if (!owed || left) return false
        owed = false
        return true
    }
}
