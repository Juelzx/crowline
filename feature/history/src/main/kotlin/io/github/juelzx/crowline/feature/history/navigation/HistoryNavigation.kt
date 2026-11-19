package io.github.juelzx.crowline.feature.history.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.juelzx.crowline.feature.history.HistoryRoute
import io.github.juelzx.crowline.feature.history.ResultRoute
import kotlinx.serialization.Serializable

@Serializable
data object HistoryNavKey : NavKey

@Serializable
data class MissionResultNavKey(val missionId: Long) : NavKey

fun EntryProviderScope<NavKey>.historyEntry(
    onBack: () -> Unit,
    onOpenMission: (missionId: Long) -> Unit,
    onOpenResult: (missionId: Long) -> Unit,
    onNewLine: () -> Unit,
    onOpenRoute: (routeId: Long) -> Unit,
) {
    entry<HistoryNavKey> {
        HistoryRoute(
            onBack = onBack,
            onOpenMission = onOpenMission,
            onOpenResult = onOpenResult,
            onNewLine = onNewLine,
            onOpenRoute = onOpenRoute,
        )
    }
}

fun EntryProviderScope<NavKey>.missionResultEntry(
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onNewLine: () -> Unit,
    onWalkAgain: (newMissionId: Long) -> Unit,
) {
    entry<MissionResultNavKey> { key ->
        ResultRoute(
            missionId = key.missionId,
            onBack = onBack,
            onOpenHistory = onOpenHistory,
            onNewLine = onNewLine,
            onWalkAgain = onWalkAgain,
        )
    }
}
