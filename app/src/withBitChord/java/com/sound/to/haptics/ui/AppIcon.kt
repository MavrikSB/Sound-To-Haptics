package com.sound.to.haptics.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.sound.to.haptics.R

enum class AppIcon(val alias: String, val iconRes: Int, val label: String) {
    Default("LauncherDefault", R.mipmap.ic_launcher, "Default"),
    Light("LauncherLight", R.mipmap.ic_launcher_light, "Light"),
    Midnight("LauncherMidnight", R.mipmap.ic_launcher_midnight, "Midnight"),
    Monochrome("LauncherMono", R.mipmap.ic_launcher_mono, "Monochrome"),
    Silver("LauncherSilver", R.mipmap.ic_launcher_silver, "Silver"),
    NeonCyan("LauncherCyan", R.mipmap.ic_launcher_cyan, "Neon Cyan"),
    NeonViolet("LauncherViolet", R.mipmap.ic_launcher_violet, "Neon Violet"),
    LiquidGlass("LauncherGlass", R.mipmap.ic_launcher_glass, "Liquid Glass"),
    LiquidGlassDark("LauncherGlassDark", R.mipmap.ic_launcher_glass_dark, "Glass Dark"),
    LiquidGlassClear("LauncherGlassClear", R.mipmap.ic_launcher_glass_clear, "Glass Clear"),
    LiquidGlassClearDark("LauncherGlassClearDark", R.mipmap.ic_launcher_glass_clear_dark, "Glass Clear Dark");

    private fun component(context: Context) = ComponentName(context.packageName, "com.sound.to.haptics.$alias")

    companion object {
        fun current(context: Context): AppIcon = entries.firstOrNull {
            context.packageManager.getComponentEnabledSetting(it.component(context)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } ?: Default

        fun apply(context: Context, icon: AppIcon) {
            val pm = context.packageManager
            pm.setComponentEnabledSetting(icon.component(context), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            entries.filter { it != icon }.forEach {
                pm.setComponentEnabledSetting(it.component(context), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            }
        }
    }
}
