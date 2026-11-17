package io.github.juelzx.crowline.feature.mission

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.juelzx.crowline.core.designsystem.component.ActionBanner
import io.github.juelzx.crowline.core.designsystem.component.SystemSettings

/**
 * Problems only the user can fix in the system settings, each with a direct link there:
 * location switched off, or location permission denied (also "don't ask again").
 */
@Composable
internal fun SetupBanners(locationEnabled: Boolean, permissionDenied: Boolean) {
    val context = LocalContext.current
    if (!locationEnabled) {
        ActionBanner(
            text = stringResource(R.string.feature_mission_location_off),
            actionLabel = stringResource(R.string.feature_mission_turn_on),
            onAction = { SystemSettings.openLocation(context) },
        )
    }
    if (permissionDenied) {
        // Opening the app settings also works when Android no longer shows the permission dialog.
        ActionBanner(
            text = stringResource(R.string.feature_mission_permission_needed),
            actionLabel = stringResource(R.string.feature_mission_open_settings),
            onAction = { SystemSettings.openAppDetails(context) },
        )
    }
}
