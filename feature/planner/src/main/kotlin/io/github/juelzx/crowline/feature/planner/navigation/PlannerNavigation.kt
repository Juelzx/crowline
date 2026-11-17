package io.github.juelzx.crowline.feature.planner.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.juelzx.crowline.feature.planner.PlannerRoute
import kotlinx.serialization.Serializable

@Serializable
data object PlannerNavKey : NavKey

fun EntryProviderScope<NavKey>.plannerEntry(
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onMissionCreated: (missionId: Long) -> Unit,
) {
    entry<PlannerNavKey> {
        PlannerRoute(
            onOpenHistory = onOpenHistory,
            onOpenSettings = onOpenSettings,
            onMissionCreated = onMissionCreated,
        )
    }
}
