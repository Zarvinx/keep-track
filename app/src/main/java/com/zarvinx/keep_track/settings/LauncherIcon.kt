package com.zarvinx.keep_track.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
import android.content.pm.PackageManager.DONT_KILL_APP
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.zarvinx.keep_track.R

// Alias names are persisted by Android. Keep them stable across app updates and R8 builds.
internal enum class LauncherIcon(
    private val alias: String,
    @StringRes val label: Int,
    @DrawableRes val preview: Int
) {
    SolarFlare("SolarFlare", R.string.icon_solar_flare, R.mipmap.icon_solar_flare),
    ArcticBlue("ArcticBlue", R.string.icon_arctic_blue, R.mipmap.icon_arctic_blue),
    AcidGreen("AcidGreen", R.string.icon_acid_green, R.mipmap.icon_acid_green),
    VintageCream("VintageCream", R.string.icon_vintage_cream, R.mipmap.icon_vintage_cream),
    Synthwave("Synthwave", R.string.icon_synthwave, R.mipmap.icon_synthwave),
    RetroWhite("RetroWhite", R.string.icon_retro_white, R.mipmap.icon_retro_white),
    RainbowPride("RainbowPride", R.string.icon_rainbow_pride, R.mipmap.icon_rainbow_pride),
    BiPride("BiPride", R.string.icon_bi_pride, R.mipmap.icon_bi_pride),
    TransPride("TransPride", R.string.icon_trans_pride, R.mipmap.icon_trans_pride);

    private fun component(context: Context) =
        ComponentName(context.packageName, "${context.packageName}.launcher.$alias")

    companion object {
        // The package manager also remembers the selection across process restarts.
        fun current(context: Context): LauncherIcon = entries.firstOrNull {
            context.packageManager.getComponentEnabledSetting(it.component(context)) == COMPONENT_ENABLED_STATE_ENABLED
        } ?: SolarFlare

        fun select(context: Context, icon: LauncherIcon) {
            val pm = context.packageManager
            val previous = current(context)
            if (previous == icon) return

            val target = icon.component(context)
            val old = previous.component(context)
            val enable = if (icon == SolarFlare) COMPONENT_ENABLED_STATE_DEFAULT else COMPONENT_ENABLED_STATE_ENABLED
            val disable = if (previous == SolarFlare) COMPONENT_ENABLED_STATE_DISABLED else COMPONENT_ENABLED_STATE_DEFAULT

            if (Build.VERSION.SDK_INT >= 33) {
                pm.setComponentEnabledSettings(listOf(
                    PackageManager.ComponentEnabledSetting(target, enable, DONT_KILL_APP),
                    PackageManager.ComponentEnabledSetting(old, disable, DONT_KILL_APP)
                ))
            } else {
                // Older Android versions cannot switch atomically. Always keep a launchable entry.
                val original = pm.getComponentEnabledSetting(target)
                pm.setComponentEnabledSetting(target, enable, DONT_KILL_APP)
                try {
                    pm.setComponentEnabledSetting(old, disable, DONT_KILL_APP)
                } catch (failure: RuntimeException) {
                    pm.setComponentEnabledSetting(target, original, DONT_KILL_APP)
                    throw failure
                }
            }
        }
    }
}
