package com.aero.so2aim

import android.content.Context

data class HsvConfig(
    var hMin: Int = 0, var hMax: Int = 12,
    var sMin: Int = 120, var sMax: Int = 255,
    var vMin: Int = 120, var vMax: Int = 255,
    var minArea: Int = 800,
    var aimEnabled: Boolean = false,
    var smooth: Float = 0.35f,
    var fovFraction: Float = 0.35f
) {
    fun save(ctx: Context) {
        ctx.getSharedPreferences("hsv", Context.MODE_PRIVATE).edit()
            .putInt("hMin", hMin).putInt("hMax", hMax)
            .putInt("sMin", sMin).putInt("sMax", sMax)
            .putInt("vMin", vMin).putInt("vMax", vMax)
            .putInt("minArea", minArea)
            .putBoolean("aimEnabled", aimEnabled)
            .putFloat("smooth", smooth).putFloat("fovFraction", fovFraction)
            .apply()
    }
    companion object {
        fun load(ctx: Context): HsvConfig {
            val sp = ctx.getSharedPreferences("hsv", Context.MODE_PRIVATE)
            val d = HsvConfig()
            return HsvConfig(
                sp.getInt("hMin", d.hMin), sp.getInt("hMax", d.hMax),
                sp.getInt("sMin", d.sMin), sp.getInt("sMax", d.sMax),
                sp.getInt("vMin", d.vMin), sp.getInt("vMax", d.vMax),
                sp.getInt("minArea", d.minArea),
                sp.getBoolean("aimEnabled", false),
                sp.getFloat("smooth", d.smooth), sp.getFloat("fovFraction", d.fovFraction)
            )
        }
    }
}
