package io.github.juelzx.crowline.feature.mission.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.juelzx.crowline.feature.mission.MissionScreen
import kotlinx.serialization.Serializable

@Serializable
data class MissionNavKey(val missionId: Long) : NavKey

fun EntryProviderScope<NavKey>.missionEntry() {
    entry<MissionNavKey> { key ->
        MissionScreen(missionId = key.missionId)
    }
}
