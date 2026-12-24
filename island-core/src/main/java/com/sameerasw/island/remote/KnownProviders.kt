package com.sameerasw.island.remote

import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.sameerasw.island.IslandHost
import com.sameerasw.island.R

data class KnownProvider(
    val packageName: String,
    @StringRes val nameRes: Int,
    @DrawableRes val iconRes: Int,
    val installUrl: String,
) {
    fun isInstalled(context: Context): Boolean =
        try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

    fun open(context: Context) {
        InlineInstall.openOrInstall(context, packageName, installUrl)
    }
}

object KnownProviders {
    val all: List<KnownProvider> get() = onPlay + IslandHost.current.extras.knownProviders

    // Google Play apps only, others show up once they are installed
    internal val onPlay: List<KnownProvider> =
        listOf(
            KnownProvider(
                packageName = OvercastLink.PACKAGE,
                nameRes = R.string.app_overcast,
                iconRes = R.drawable.rounded_partly_cloudy_day_24,
                installUrl = "https://play.google.com/store/apps/details?id=${OvercastLink.PACKAGE}",
            ),
            KnownProvider(
                packageName = AirSyncLink.PACKAGE,
                nameRes = R.string.app_airsync,
                iconRes = R.drawable.rounded_laptop_mac_24,
                installUrl = "https://play.google.com/store/apps/details?id=${AirSyncLink.PACKAGE}",
            ),
            KnownProvider(
                packageName = "com.serranoie.app.minus",
                nameRes = R.string.app_minus,
                iconRes = R.drawable.ic_minus,
                installUrl = "https://play.google.com/store/apps/details?id=com.serranoie.app.minus",
            ),
        )
}
