package io.github.tuxlux40.paperview.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Opens the system screen where PaperView can be set as the default viewer.
 *
 * Android does not let an app assign itself as the default handler. The reliable path is the
 * app info screen, where "Als Standard öffnen" lists the supported links. On Android 12 and newer
 * the "Open by default" screen is tried first, but only when the system can resolve it.
 */
object DefaultAppSettings {
    enum class Result { OPENED_OPEN_BY_DEFAULT, OPENED_APP_INFO, FAILED }

    fun open(context: Context): Result {
        val packageUri = Uri.fromParts("package", context.packageName, null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val openByDefault = Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, packageUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val resolvable = runCatching {
                openByDefault.resolveActivity(context.packageManager) != null
            }.getOrDefault(false)
            if (resolvable && runCatching { context.startActivity(openByDefault) }.isSuccess) {
                return Result.OPENED_OPEN_BY_DEFAULT
            }
        }
        val appInfo = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (runCatching { context.startActivity(appInfo) }.isSuccess) {
            Result.OPENED_APP_INFO
        } else {
            Result.FAILED
        }
    }
}
