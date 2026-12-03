package com.samgtu.widget.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.annotation.ColorInt
import androidx.compose.runtime.Immutable
import com.samgtu.widget.domain.model.LessonType
import com.samgtu.widget.domain.model.WidgetAccentPreset
import com.samgtu.widget.domain.model.WidgetAppearanceConfig
import com.samgtu.widget.domain.model.WidgetThemePreset
import kotlin.math.roundToInt

@Immutable
data class ResolvedWidgetPalette(
    @ColorInt val containerBg: Int,
    @ColorInt val cardBg: Int,
    @ColorInt val currentCardBg: Int,
    @ColorInt val primaryText: Int,
    @ColorInt val secondaryText: Int,
    @ColorInt val accent: Int,
    @ColorInt val pillBg: Int,
    @ColorInt val pillText: Int,
    val isDarkSurface: Boolean,
) {
    @ColorInt
    fun lessonTypeColor(type: LessonType): Int = when (type) {
        LessonType.LECTURE -> if (isDarkSurface) 0xFF60A5FA.toInt() else 0xFF2563EB.toInt()
        LessonType.PRACTICE -> if (isDarkSurface) 0xFF34D399.toInt() else 0xFF059669.toInt()
        LessonType.LAB -> if (isDarkSurface) 0xFFA78BFA.toInt() else 0xFF7C3AED.toInt()
        LessonType.EXAM -> if (isDarkSurface) 0xFFFB7185.toInt() else 0xFFE11D48.toInt()
        LessonType.OTHER -> if (isDarkSurface) 0xFF94A3B8.toInt() else 0xFF64748B.toInt()
    }
}

object WidgetPaletteResolver {

    fun resolve(
        context: Context,
        config: WidgetAppearanceConfig,
        overrideDark: Boolean? = null,
    ): ResolvedWidgetPalette {
        val systemDark = overrideDark ?: ((context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES)

        val isDark = when (config.themePreset) {
            WidgetThemePreset.AUTO_MATERIAL_YOU -> systemDark
            WidgetThemePreset.DARK_GLASS -> true
            WidgetThemePreset.LIGHT_GLASS -> false
            WidgetThemePreset.AMOLED -> true
            WidgetThemePreset.CARDS_ONLY -> systemDark
        }

        val accentColor = resolveAccent(context, config.accentPreset, isDark)

        val baseContainer = when (config.themePreset) {
            WidgetThemePreset.AUTO_MATERIAL_YOU -> systemColorOrFallback(
                context = context,
                resId = if (isDark) android.R.color.system_neutral1_900 else android.R.color.system_neutral1_50,
                fallback = if (isDark) 0xFF171C24.toInt() else 0xFFF7F9FC.toInt(),
            )
            WidgetThemePreset.DARK_GLASS -> 0xFF12161F.toInt()
            WidgetThemePreset.LIGHT_GLASS -> 0xFFF8FAFC.toInt()
            WidgetThemePreset.AMOLED -> 0xFF000000.toInt()
            WidgetThemePreset.CARDS_ONLY -> AndroidColor.TRANSPARENT
        }

        val containerBg = if (config.themePreset == WidgetThemePreset.CARDS_ONLY) {
            AndroidColor.TRANSPARENT
        } else {
            withAlpha(baseContainer, config.backgroundOpacity)
        }

        val baseCard = when (config.themePreset) {
            WidgetThemePreset.AUTO_MATERIAL_YOU -> systemColorOrFallback(
                context = context,
                resId = if (isDark) android.R.color.system_neutral1_800 else android.R.color.system_neutral1_100,
                fallback = if (isDark) 0xFF212834.toInt() else 0xFFEAF0F8.toInt(),
            )
            WidgetThemePreset.DARK_GLASS -> 0xFF1F2633.toInt()
            WidgetThemePreset.LIGHT_GLASS -> 0xFFFFFFFF.toInt()
            WidgetThemePreset.AMOLED -> 0xFF12141A.toInt()
            WidgetThemePreset.CARDS_ONLY -> if (isDark) 0xFF161B24.toInt() else 0xFFF8FAFC.toInt()
        }

        val effectiveCardAlpha = if (config.themePreset == WidgetThemePreset.CARDS_ONLY) {
            config.cardOpacity.coerceAtLeast(0.45f)
        } else {
            config.cardOpacity
        }
        val cardBg = withAlpha(baseCard, effectiveCardAlpha)

        val currentCardBg = blendColors(
            base = baseCard,
            overlay = accentColor,
            ratio = if (isDark) 0.24f else 0.18f,
        ).let { withAlpha(it, effectiveCardAlpha.coerceAtLeast(0.65f)) }

        val primaryText = if (isDark) 0xFFF1F5F9.toInt() else 0xFF0F172A.toInt()
        val secondaryText = if (isDark) 0xFFB0BCCF.toInt() else 0xFF475569.toInt()

        val pillBg = blendColors(
            base = if (isDark) 0xFF1A2230.toInt() else 0xFFFFFFFF.toInt(),
            overlay = accentColor,
            ratio = if (isDark) 0.34f else 0.22f,
        ).let { withAlpha(it, 0.92f) }

        val pillText = if (isDark) 0xFFE2EEFF.toInt() else darken(accentColor, 0.45f)

        return ResolvedWidgetPalette(
            containerBg = containerBg,
            cardBg = cardBg,
            currentCardBg = currentCardBg,
            primaryText = primaryText,
            secondaryText = secondaryText,
            accent = accentColor,
            pillBg = pillBg,
            pillText = pillText,
            isDarkSurface = isDark,
        )
    }

    @ColorInt
    private fun resolveAccent(
        context: Context,
        preset: WidgetAccentPreset,
        isDark: Boolean,
    ): Int {
        if (preset == WidgetAccentPreset.WALLPAPER) {
            return systemColorOrFallback(
                context = context,
                resId = if (isDark) android.R.color.system_accent1_200 else android.R.color.system_accent1_600,
                fallback = if (isDark) 0xFF7CB3FF.toInt() else 0xFF2563EB.toInt(),
            )
        }
        val base = preset.colorArgb.toInt()
        return if (isDark) lighten(base, 0.25f) else base
    }

    @ColorInt
    private fun systemColorOrFallback(context: Context, resId: Int, @ColorInt fallback: Int): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return fallback
        return runCatching { context.getColor(resId) }.getOrDefault(fallback)
    }

    @ColorInt
    fun withAlpha(@ColorInt color: Int, alphaFraction: Float): Int {
        val alpha = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt()
        return AndroidColor.argb(
            alpha,
            AndroidColor.red(color),
            AndroidColor.green(color),
            AndroidColor.blue(color),
        )
    }

    @ColorInt
    private fun blendColors(@ColorInt base: Int, @ColorInt overlay: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (AndroidColor.red(base) * inv + AndroidColor.red(overlay) * ratio).roundToInt()
        val g = (AndroidColor.green(base) * inv + AndroidColor.green(overlay) * ratio).roundToInt()
        val b = (AndroidColor.blue(base) * inv + AndroidColor.blue(overlay) * ratio).roundToInt()
        return AndroidColor.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
    }

    @ColorInt
    private fun lighten(@ColorInt color: Int, amount: Float): Int =
        blendColors(color, AndroidColor.WHITE, amount)

    @ColorInt
    private fun darken(@ColorInt color: Int, amount: Float): Int =
        blendColors(color, AndroidColor.BLACK, amount)
}
