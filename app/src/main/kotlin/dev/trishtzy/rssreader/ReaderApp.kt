package dev.trishtzy.rssreader

import android.app.Application
import dev.trishtzy.rssreader.data.Repository
import dev.trishtzy.rssreader.data.Store
import dev.trishtzy.rssreader.data.UrlConnectionHttp

class ReaderApp : Application() {
    /** Instrumented tests replace this before launching the activity. */
    @Volatile
    var repository: Repository? = null
        get() = field ?: synchronized(this) { field ?: Repository(Store(this), UrlConnectionHttp()).also { field = it } }
}
