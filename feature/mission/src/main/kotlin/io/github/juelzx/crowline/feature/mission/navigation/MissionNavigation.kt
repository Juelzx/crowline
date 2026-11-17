package io.github.juelzx.crowline.feature.mission.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.juelzx.crowline.feature.mission.MissionRoute
import kotlinx.serialization.Serializable

@Serializable
data class MissionNavKey(val missionId: Long) : NavKey

fun EntryProviderScope<NavKey>.missionEntry(
    onBack: () -> Unit,
    onShowResult: (missionId: Long) -> Unit,
) {
    entry<MissionNavKey> { key ->
        MissionRoute(
            missionId = key.missionId,
            onBack = onBack,
            onShowResult = { onShowResult(key.missionId) },
        )
    }
}
