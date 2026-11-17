package io.github.juelzx.crowline.feature.onboarding.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import io.github.juelzx.crowline.feature.onboarding.OnboardingRoute
import io.github.juelzx.crowline.feature.onboarding.SafetyNoticeReviewRoute
import kotlinx.serialization.Serializable

/** First start: the safety notice must be accepted. */
@Serializable
data object OnboardingNavKey : NavKey

/** Read-only safety notice from the settings. */
@Serializable
data object SafetyNoticeNavKey : NavKey

fun EntryProviderScope<NavKey>.onboardingEntries(
    onAccepted: () -> Unit,
    onCloseSafetyNotice: () -> Unit,
) {
    entry<OnboardingNavKey> { OnboardingRoute(onAccepted = onAccepted) }
    entry<SafetyNoticeNavKey> { SafetyNoticeReviewRoute(onClose = onCloseSafetyNotice) }
}
