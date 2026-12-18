package dev.trishtzy.rssreader

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import dev.trishtzy.rssreader.data.Repository
import dev.trishtzy.rssreader.data.SavedImages
import dev.trishtzy.rssreader.data.Store
import dev.trishtzy.rssreader.data.UrlConnectionHttp
import okhttp3.OkHttpClient
import java.io.File

class ReaderApp : Application(), SingletonImageLoader.Factory {
    /** Images are only fetched securely, so a redirect to plain HTTP is not followed. */
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { OkHttpClient.Builder().followSslRedirects(false).build() })) }
        .build()

    /** Instrumented tests replace this before launching the activity. */
    @Volatile
    var repository: Repository? = null
        get() = field ?: synchronized(this) { field ?: Repository(Store(this), UrlConnectionHttp(), SavedImages(File(filesDir, "saved-images"))).also { field = it } }
}
