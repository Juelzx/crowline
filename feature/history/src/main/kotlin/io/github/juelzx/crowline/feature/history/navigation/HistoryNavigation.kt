package io.github.juelzx.crowline.feature.history.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.juelzx.crowline.feature.history.HistoryScreen
import kotlinx.serialization.Serializable

@Serializable
data object HistoryNavKey : NavKey

fun EntryProviderScope<NavKey>.historyEntry() {
    entry<HistoryNavKey> {
        HistoryScreen()
    }
}
