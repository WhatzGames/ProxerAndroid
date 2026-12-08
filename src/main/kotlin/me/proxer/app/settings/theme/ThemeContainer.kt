package me.proxer.app.settings.theme

import androidx.annotation.StyleRes

/**
 * @author Ruben Gees
 */
data class ThemeContainer(val theme: Theme, val variant: ThemeVariant) {

    val main: Int
        @StyleRes get() = if (variant == ThemeVariant.LEGACY) theme.mainLegacy else theme.main

    val noBackground: Int
        @StyleRes get() = if (variant == ThemeVariant.LEGACY) theme.noBackgroundLegacy else theme.noBackground

    companion object {
        private const val DELIMITER = "_"

        fun fromPreferenceString(value: String): ThemeContainer {
            val split = value.split(DELIMITER)

            val theme = Theme.values().find { it.preferenceId == split.getOrNull(0) } ?: Theme.CLASSIC
            val variant = ThemeVariant.values().find { it.preferenceId == split.getOrNull(1) } ?: ThemeVariant.SYSTEM

            return ThemeContainer(theme, variant)
        }
    }

    fun toPreferenceString() = "${theme.preferenceId}$DELIMITER${variant.preferenceId}"
}
