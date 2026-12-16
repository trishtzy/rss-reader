package dev.trishtzy.rssreader

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Body text size in the reader, in sp. */
enum class TextSize(val label: String, val body: Int) { Small("Small", 17), Default("Default", 19), Large("Large", 22) }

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

    private companion object {
        const val TEXT_SIZE = "text_size"
    }
}
