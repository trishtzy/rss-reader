package dev.trishtzy.rssreader

import android.content.Context
import dev.trishtzy.rssreader.data.ArchiveKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Body text size in the reader, in sp. */
enum class TextSize(val label: String, val body: Int) { Small("Small", 17), Default("Default", 19), Large("Large", 22) }

/** Whether saved articles are published to archive.org, and the account keys that allows it. Off unless switched on. */
data class Archiving(val publish: Boolean = false, val access: String = "", val secret: String = "") {
    /** Null unless publishing is on and both keys are filled in. */
    val keys: ArchiveKeys? get() = if (publish && access.isNotBlank() && secret.isNotBlank()) ArchiveKeys(access.trim(), secret.trim()) else null
}

/** Reading choices kept in SharedPreferences "reader". Create one per view model; it reads the saved values. */
class ReaderPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("reader", Context.MODE_PRIVATE)
    private val size = MutableStateFlow(
        TextSize.entries.firstOrNull { it.name == preferences.getString(TEXT_SIZE, null) } ?: TextSize.Default,
    )
    val textSize: StateFlow<TextSize> = size

    fun setTextSize(value: TextSize) {
        preferences.edit().putString(TEXT_SIZE, value.name).apply()
        size.value = value
    }

    private val archiving = MutableStateFlow(
        Archiving(
            preferences.getBoolean(ARCHIVE, false),
            preferences.getString(ARCHIVE_ACCESS, null).orEmpty(), preferences.getString(ARCHIVE_SECRET, null).orEmpty(),
        ),
    )
    val archive: StateFlow<Archiving> = archiving

    fun setArchive(value: Archiving) {
        preferences.edit().putBoolean(ARCHIVE, value.publish)
            .putString(ARCHIVE_ACCESS, value.access).putString(ARCHIVE_SECRET, value.secret).apply()
        archiving.value = value
    }

    /** The folder Today was last narrowed to, so it opens the same way next time. Null shows every folder. */
    var todayFolder: String?
        get() = preferences.getString(TODAY_FOLDER, null)
        set(value) = preferences.edit().putString(TODAY_FOLDER, value).apply()

    private companion object {
        const val TEXT_SIZE = "text_size"
        const val TODAY_FOLDER = "today_folder"
        const val ARCHIVE = "archive_publish"
        const val ARCHIVE_ACCESS = "archive_access"
        const val ARCHIVE_SECRET = "archive_secret"
    }
}
