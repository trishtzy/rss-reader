package dev.trishtzy.rssreader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RefreshPlanTest {
    private fun feed(id: Long, host: String = "site$id.example", failed: Boolean = false) =
        FeedState(id, "https://$host/feed.xml", null, null, failed)

    private fun RefreshPlan.takeAll() = generateSequence { take() }.map { it.id }.toList()

    @Test fun preferredFeedsGoFirstAndFailedOnesLast() {
        val plan = RefreshPlan(listOf(feed(1), feed(2, failed = true), feed(3), feed(4), feed(5, failed = true)), setOf(4, 5), 3)
        // 5 failed last time, but it is on screen, so it is not made to wait.
        assertEquals(listOf(4L, 5L, 1L, 3L, 2L), plan.takeAll())
        assertEquals(5, plan.total)
    }

    @Test fun oneSiteIsNotAskedForTooManyFeedsAtOnce() {
        val feeds = listOf(feed(1, "big.example"), feed(2, "www.big.example"), feed(3, "big.example"), feed(4))
        val plan = RefreshPlan(feeds, emptySet(), 2)
        // The third feed of the busy site is passed over for the next one that can start.
        assertEquals(listOf(1L, 2L, 4L), plan.takeAll())
        assertNull(plan.take())
        assertFalse(plan.isEmpty)

        plan.done(feeds[0])
        assertEquals(listOf(3L), plan.takeAll())
        listOf(feeds[1], feeds[2], feeds[3]).forEach(plan::done)
        assertTrue(plan.isEmpty)
        assertEquals(4, plan.finished)
    }

    @Test fun saysOnceWhenThePreferredFeedsAreDone() {
        val feeds = List(4) { feed(it + 1L) }
        val plan = RefreshPlan(feeds, setOf(2), 3)
        assertEquals(2L, plan.take()?.id)
        assertEquals(1L, plan.take()?.id)
        assertFalse(plan.preferredDone())
        plan.done(feeds[1])
        assertTrue(plan.preferredDone())
        assertFalse(plan.preferredDone())
    }

    @Test fun withNothingPreferredEveryFeedMustBeDone() {
        val feeds = List(2) { feed(it + 1L) }
        val plan = RefreshPlan(feeds, emptySet(), 3)
        plan.takeAll()
        plan.done(feeds[0])
        assertFalse(plan.preferredDone())
        plan.done(feeds[1])
        assertTrue(plan.preferredDone())
    }

    @Test fun thePreferenceCanChangeWhileRunning() {
        val feeds = List(5) { feed(it + 1L) }
        val plan = RefreshPlan(feeds, setOf(1), 3)
        assertEquals(1L, plan.take()?.id)
        plan.done(feeds[0])
        assertTrue(plan.preferredDone())

        // Another folder is opened: its feeds jump the queue, and their arrival is announced again.
        plan.prefer(setOf(5, 1))
        assertEquals(5L, plan.take()?.id)
        assertFalse(plan.preferredDone())
        plan.done(feeds[4])
        assertTrue(plan.preferredDone())
        assertEquals(listOf(2L, 3L, 4L), plan.takeAll())
    }

    @Test fun feedsSubscribedMeanwhileJoinOnce() {
        val feeds = List(2) { feed(it + 1L) }
        val plan = RefreshPlan(feeds, emptySet(), 3)
        assertEquals(1L, plan.take()?.id)
        plan.add(feeds + feed(3))
        assertEquals(3, plan.total)
        // Feed 1 is already being fetched and is not queued again.
        assertEquals(listOf(2L, 3L), plan.takeAll())
    }
}
