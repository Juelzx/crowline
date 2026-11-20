package io.github.juelzx.crowline.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.juelzx.crowline.feature.history.navigation.HistoryNavKey
import io.github.juelzx.crowline.feature.history.navigation.MissionResultNavKey
import io.github.juelzx.crowline.feature.history.navigation.historyEntry
import io.github.juelzx.crowline.feature.history.navigation.missionResultEntry
import io.github.juelzx.crowline.feature.mission.navigation.MissionNavKey
import io.github.juelzx.crowline.feature.mission.navigation.missionEntry
import io.github.juelzx.crowline.feature.onboarding.navigation.OnboardingNavKey
import io.github.juelzx.crowline.feature.onboarding.navigation.SafetyNoticeNavKey
import io.github.juelzx.crowline.feature.onboarding.navigation.onboardingEntries
import io.github.juelzx.crowline.feature.planner.navigation.PlannerNavKey
import io.github.juelzx.crowline.feature.planner.navigation.plannerEntry
import io.github.juelzx.crowline.feature.settings.navigation.SettingsNavKey
import io.github.juelzx.crowline.feature.settings.navigation.settingsEntry

/**
 * Root composable: owns the Navigation 3 back stack and wires feature entries together.
 * With a [runningMissionId] (tracking survived the closed app) it opens on that mission, with
 * the planner below it so back still works as usual.
 */
@Composable
fun CrowlineApp(startWithOnboarding: Boolean, modifier: Modifier = Modifier, runningMissionId: Long? = null) {
    // The branch is fixed for the lifetime of the activity; a restored stack ignores these keys.
    val backStack = when {
        startWithOnboarding -> rememberNavBackStack(OnboardingNavKey)
        runningMissionId != null -> rememberNavBackStack(PlannerNavKey(), MissionNavKey(runningMissionId))
        else -> rememberNavBackStack(PlannerNavKey())
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            // Consumed so inner inset modifiers (imePadding) do not add the system bars a second time.
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            transitionSpec = { forwardTransition() },
            popTransitionSpec = { backTransition() },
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
                missionEntry(
                    onBack = { backStack.removeLastOrNull() },
                    // The finished mission screen has nothing left to do: the result takes its place.
                    onShowResult = { missionId -> backStack.replaceTop(MissionResultNavKey(missionId)) },
                )
                historyEntry(
                    onBack = { backStack.removeLastOrNull() },
                    onOpenMission = { missionId -> backStack.add(MissionNavKey(missionId)) },
                    onOpenResult = { missionId -> backStack.add(MissionResultNavKey(missionId)) },
                    onNewLine = { backStack.popToRoot() },
                    // A new planner instance shows the route; the line drawn before is replaced anyway.
                    onOpenRoute = { routeId ->
                        backStack.resetTo(PlannerNavKey(routeId, request = System.nanoTime()))
                    },
                )
                missionResultEntry(
                    onBack = { backStack.removeLastOrNull() },
                    onOpenHistory = { backStack.popToOrAdd(HistoryNavKey) },
                    onNewLine = { backStack.popToRoot() },
                    onWalkAgain = { missionId -> backStack.replaceTop(MissionNavKey(missionId)) },
                )
                settingsEntry(
                    onBack = { backStack.removeLastOrNull() },
                    onOpenSafetyNotice = { backStack.add(SafetyNoticeNavKey) },
                )
                onboardingEntries(
                    // Accepted: the map replaces the notice, so back does not return to it.
                    onAccepted = { backStack.replaceTop(PlannerNavKey()) },
                    onCloseSafetyNotice = { backStack.removeLastOrNull() },
                )
            },
        )
    }
}

// One consistent motion: new screens slide in from the right, the old one drifts back a little.
private const val TransitionMillis = 300
private const val ParallaxDivisor = 4

private fun forwardTransition(): ContentTransform =
    (slideInHorizontally(tween(TransitionMillis)) { width -> width } + fadeIn(tween(TransitionMillis)))
        .togetherWith(
            slideOutHorizontally(tween(TransitionMillis)) { width -> -width / ParallaxDivisor } +
                fadeOut(tween(TransitionMillis)),
        )

private fun backTransition(): ContentTransform =
    (
        slideInHorizontally(tween(TransitionMillis)) { width -> -width / ParallaxDivisor } +
            fadeIn(tween(TransitionMillis))
        )
        .togetherWith(
            slideOutHorizontally(tween(TransitionMillis)) { width -> width } + fadeOut(tween(TransitionMillis)),
        )

private fun NavBackStack<NavKey>.replaceTop(key: NavKey) {
    removeLastOrNull()
    add(key)
}

/** Back to the planner, which is always the first entry. */
private fun NavBackStack<NavKey>.popToRoot() {
    while (size > 1) removeLastOrNull()
}

/** Leaves only [key] on the stack. */
private fun NavBackStack<NavKey>.resetTo(key: NavKey) {
    clear()
    add(key)
}

/** Returns to [key] if it is already on the stack, otherwise opens it. */
private fun NavBackStack<NavKey>.popToOrAdd(key: NavKey) {
    if (key in this) {
        while (lastOrNull() != key) removeLastOrNull()
    } else {
        add(key)
    }
}
