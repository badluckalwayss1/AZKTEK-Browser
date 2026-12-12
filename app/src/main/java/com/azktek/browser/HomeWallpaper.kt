package com.azktek.browser

import android.graphics.Color
import android.graphics.drawable.GradientDrawable

internal object HomeWallpaper {
    fun drawable(id: String): GradientDrawable {
        val colors = when (id) {
            "yandex_canyon" -> intArrayOf(
                Color.rgb(61, 26, 42), Color.rgb(157, 66, 45),
                Color.rgb(26, 83, 99), Color.rgb(49, 24, 48)
            )
            "miui_blush" -> intArrayOf(Color.rgb(255, 196, 207), Color.rgb(242, 133, 159), Color.rgb(112, 74, 132))
            "soft_cream" -> intArrayOf(Color.rgb(255, 248, 230), Color.rgb(239, 220, 184), Color.rgb(215, 190, 157))
            "pure_white" -> intArrayOf(Color.WHITE, Color.rgb(238, 243, 250), Color.rgb(220, 229, 240))
            "ocean" -> intArrayOf(Color.rgb(5, 65, 103), Color.rgb(18, 137, 166), Color.rgb(105, 204, 211))
            "aurora" -> intArrayOf(Color.rgb(9, 35, 67), Color.rgb(31, 116, 121), Color.rgb(116, 66, 151))
            "full_glow" -> intArrayOf(Color.rgb(8, 6, 20), Color.rgb(83, 25, 133), Color.rgb(25, 24, 94), Color.rgb(8, 6, 20))
            "midnight" -> intArrayOf(Color.rgb(3, 5, 12), Color.rgb(27, 32, 48), Color.rgb(8, 10, 18))
            else -> intArrayOf(Color.rgb(12, 12, 13), Color.rgb(25, 18, 32))
        }
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
            gradientType = GradientDrawable.LINEAR_GRADIENT
        }
    }

    fun barColor(id: String): Int = when (id) {
        "yandex_canyon" -> Color.rgb(55, 25, 39)
        "miui_blush" -> Color.rgb(112, 48, 73)
        "soft_cream" -> Color.rgb(249, 241, 225)
        "pure_white" -> Color.rgb(238, 243, 250)
        "ocean" -> Color.rgb(5, 65, 103)
        "aurora" -> Color.rgb(9, 35, 67)
        "full_glow" -> Color.rgb(12, 7, 28)
        "midnight" -> Color.rgb(3, 5, 12)
        else -> Color.rgb(12, 12, 13)
    }
}
