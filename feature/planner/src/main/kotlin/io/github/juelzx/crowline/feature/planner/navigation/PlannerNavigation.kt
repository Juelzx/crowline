package io.github.juelzx.crowline.feature.planner.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.juelzx.crowline.feature.planner.PlannerRoute
import kotlinx.serialization.Serializable

/**
 * @property routeId a saved route to show instead of the user's position.
 * @property request tells keys for the same route apart, so opening it again starts a fresh planner
 *   instead of returning to one where the user has changed the line since.
 */
@Serializable
data class PlannerNavKey(val routeId: Long? = null, val request: Long = 0) : NavKey

fun EntryProviderScope<NavKey>.plannerEntry(
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onMissionCreated: (missionId: Long) -> Unit,
) {
    entry<PlannerNavKey> { key ->
        PlannerRoute(
            routeId = key.routeId,
            onOpenHistory = onOpenHistory,
            onOpenSettings = onOpenSettings,
            onMissionCreated = onMissionCreated,
        )
    }
}
