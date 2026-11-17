package io.github.juelzx.crowline.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.juelzx.crowline.feature.history.navigation.HistoryNavKey
import io.github.juelzx.crowline.feature.history.navigation.historyEntry
import io.github.juelzx.crowline.feature.mission.navigation.MissionNavKey
import io.github.juelzx.crowline.feature.mission.navigation.missionEntry
import io.github.juelzx.crowline.feature.planner.navigation.PlannerNavKey
import io.github.juelzx.crowline.feature.planner.navigation.plannerEntry
import io.github.juelzx.crowline.feature.settings.navigation.SettingsNavKey
import io.github.juelzx.crowline.feature.settings.navigation.settingsEntry

/** Root composable: owns the Navigation 3 back stack and wires feature entries together. */
@Composable
fun CrowlineApp(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(PlannerNavKey)

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            modifier = Modifier.padding(innerPadding),
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                plannerEntry(
                    onOpenHistory = { backStack.add(HistoryNavKey) },
                    onOpenSettings = { backStack.add(SettingsNavKey) },
                    onMissionCreated = { missionId -> backStack.add(MissionNavKey(missionId)) },
                )
                missionEntry(onBack = { backStack.removeLastOrNull() })
                historyEntry()
                settingsEntry(onBack = { backStack.removeLastOrNull() })
            },
        )
    }
}
