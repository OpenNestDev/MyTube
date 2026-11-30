package io.github.aedev.flow.util

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.aedev.flow.R

/** A launcher alias: its manifest suffix, the name the picker shows and the adaptive icon it installs. */
data class LauncherIcon(
    val suffix: String,
    @StringRes val nameRes: Int,
    @DrawableRes val iconRes: Int,
)

object AppIcons {
    /** Component name prefix shared by every alias (the application id namespace). */
    const val NAMESPACE = "io.github.aedev.flow"

    /** The alias enabled by default in the manifest. Used as a safe fallback. */
    const val DEFAULT_SUFFIX = ".IconFlowRed"

    /**
     * Every launcher alias, in manifest declaration order. A shipped alias is never removed or renamed:
     * a user who picked it would be left with no launcher entry after the update. Retire an icon by
     * pointing its alias at new art instead.
     */
    val ALL: List<LauncherIcon> =
        listOf(
            LauncherIcon(".IconFlowRed", R.string.icon_name_flow_red, R.mipmap.ic_launcher),
            LauncherIcon(".IconFlowLight", R.string.icon_name_flow_light, R.mipmap.ic_launcher_flow_light),
            LauncherIcon(".IconFlowPlay", R.string.icon_name_flow_play, R.mipmap.ic_launcher_flow_play),
            LauncherIcon(".IconAmoled", R.string.icon_name_amoled, R.mipmap.ic_launcher_amoled),
            LauncherIcon(".IconMonochrome", R.string.icon_name_monochrome, R.mipmap.ic_launcher_monochrome),
            LauncherIcon(".IconGhost", R.string.icon_name_ghost, R.mipmap.ic_launcher_ghost),
            LauncherIcon(".IconDynamic", R.string.icon_name_dynamic, R.mipmap.ic_launcher_dynamic),
            LauncherIcon(".IconMaterialSky", R.string.icon_name_material_sky, R.mipmap.ic_launcher_material_sky),
            LauncherIcon(".IconMaterialMint", R.string.icon_name_material_mint, R.mipmap.ic_launcher_material_mint),
            LauncherIcon(".IconExpressiveScallop", R.string.icon_name_expressive_scallop, R.mipmap.ic_launcher_expressive_scallop),
            LauncherIcon(".IconExpressiveSegmented", R.string.icon_name_expressive_segmented, R.mipmap.ic_launcher_expressive_segmented),
            LauncherIcon(".IconExpressivePlay", R.string.icon_name_expressive_play, R.mipmap.ic_launcher_expressive_play),
            LauncherIcon(".IconExpressiveSky", R.string.icon_name_expressive_sky, R.mipmap.ic_launcher_expressive_sky),
            LauncherIcon(".IconExpressiveMint", R.string.icon_name_expressive_mint, R.mipmap.ic_launcher_expressive_mint),
            LauncherIcon(".IconExpressiveCookie", R.string.icon_name_expressive_cookie, R.mipmap.ic_launcher_expressive_cookie),
            LauncherIcon(".IconExpressiveOval", R.string.icon_name_expressive_oval, R.mipmap.ic_launcher_expressive_oval),
            LauncherIcon(".IconExpressivePill", R.string.icon_name_expressive_pill, R.mipmap.ic_launcher_expressive_pill),
            LauncherIcon(".IconPaletteOrange", R.string.icon_name_palette_orange, R.mipmap.ic_launcher_palette_orange),
            LauncherIcon(".IconPaletteAmber", R.string.icon_name_palette_amber, R.mipmap.ic_launcher_palette_amber),
            LauncherIcon(".IconPaletteYellow", R.string.icon_name_palette_yellow, R.mipmap.ic_launcher_palette_yellow),
            LauncherIcon(".IconPaletteLime", R.string.icon_name_palette_lime, R.mipmap.ic_launcher_palette_lime),
            LauncherIcon(".IconPaletteGreen", R.string.icon_name_palette_green, R.mipmap.ic_launcher_palette_green),
            LauncherIcon(".IconPaletteTeal", R.string.icon_name_palette_teal, R.mipmap.ic_launcher_palette_teal),
            LauncherIcon(".IconPaletteCyan", R.string.icon_name_palette_cyan, R.mipmap.ic_launcher_palette_cyan),
            LauncherIcon(".IconPaletteBlue", R.string.icon_name_palette_blue, R.mipmap.ic_launcher_palette_blue),
            LauncherIcon(".IconPaletteIndigo", R.string.icon_name_palette_indigo, R.mipmap.ic_launcher_palette_indigo),
            LauncherIcon(".IconPalettePurple", R.string.icon_name_palette_purple, R.mipmap.ic_launcher_palette_purple),
            LauncherIcon(".IconPalettePink", R.string.icon_name_palette_pink, R.mipmap.ic_launcher_palette_pink),
            LauncherIcon(".IconPaletteGray", R.string.icon_name_palette_gray, R.mipmap.ic_launcher_palette_gray),
        )

    val ALL_SUFFIXES: List<String> = ALL.map { it.suffix }

    fun icon(suffix: String): LauncherIcon = ALL.firstOrNull { it.suffix == suffix } ?: ALL.first { it.suffix == DEFAULT_SUFFIX }

    /**
     * MyTube: the launcher badge in each theme colour and the colour it wears. The app's icon follows
     * its palette by wearing the nearest; red is the default icon.
     */
    private val PALETTE: List<Pair<String, Int>> =
        listOf(
            DEFAULT_SUFFIX to 0xFFE5484D.toInt(),
            ".IconPaletteOrange" to 0xFFF76B15.toInt(),
            ".IconPaletteAmber" to 0xFFFFB224.toInt(),
            ".IconPaletteYellow" to 0xFFE2B203.toInt(),
            ".IconPaletteLime" to 0xFF7CB518.toInt(),
            ".IconPaletteGreen" to 0xFF30A46C.toInt(),
            ".IconPaletteTeal" to 0xFF12A594.toInt(),
            ".IconPaletteCyan" to 0xFF05A2C2.toInt(),
            ".IconPaletteBlue" to 0xFF0090FF.toInt(),
            ".IconPaletteIndigo" to 0xFF3E63DD.toInt(),
            ".IconPalettePurple" to 0xFF8E4EC6.toInt(),
            ".IconPalettePink" to 0xFFD6409F.toInt(),
        )
    private const val GRAY_SUFFIX = ".IconPaletteGray"

    /** Whether [suffix] is one of the theme-coloured icons, which follow the palette. */
    fun followsPalette(suffix: String?): Boolean = suffix == null || suffix == GRAY_SUFFIX || PALETTE.any { it.first == suffix }

    /** The theme-coloured icon nearest [argb] in hue; a colour with little colour in it gets the grey one. */
    fun paletteIconFor(argb: Int): String {
        val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(argb, it) }
        if (hsv[1] < GRAY_SATURATION || hsv[2] < GRAY_VALUE) return GRAY_SUFFIX
        return PALETTE.minBy { (_, colour) ->
            val other = FloatArray(3).also { android.graphics.Color.colorToHSV(colour, it) }
            val d = kotlin.math.abs(hsv[0] - other[0])
            minOf(d, 360f - d)
        }.first
    }

    private const val GRAY_SATURATION = 0.18f
    private const val GRAY_VALUE = 0.2f
}
