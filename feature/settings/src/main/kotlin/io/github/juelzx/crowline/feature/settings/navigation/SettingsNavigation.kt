package io.github.juelzx.crowline.feature.settings.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.juelzx.crowline.feature.settings.SettingsRoute
import kotlinx.serialization.Serializable

@Serializable
data object SettingsNavKey : NavKey

fun EntryProviderScope<NavKey>.settingsEntry(
    onBack: () -> Unit,
    onOpenSafetyNotice: () -> Unit,
) {
    entry<SettingsNavKey> {
        SettingsRoute(onBack = onBack, onOpenSafetyNotice = onOpenSafetyNotice)
    }
}
