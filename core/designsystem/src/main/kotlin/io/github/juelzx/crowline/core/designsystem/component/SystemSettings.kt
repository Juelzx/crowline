package io.github.juelzx.crowline.core.designsystem.component

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.Log

/** Shortcuts into the system settings for problems only the user can fix there. */
object SystemSettings {

    /** The system location switch. */
    fun openLocation(context: Context) = open(context, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))

    /** This app's info page, where permissions denied for good can be granted again. */
    fun openAppDetails(context: Context) = open(
        context,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )

    private fun open(context: Context, intent: Intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Log.w("SystemSettings", "No settings screen for ${intent.action}", e)
        }
    }
}
