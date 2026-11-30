package io.github.aedev.flow.ui.startup

import androidx.annotation.StyleRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.aedev.flow.R

private const val DARK_LUMINANCE = 0.5f

/** The background family of the app theme, which the next launch's splash should open on. */
enum class SplashTone { LIGHT, DARK, BLACK }

fun splashTone(background: Color): SplashTone =
    when {
        background == Color.Black -> SplashTone.BLACK
        background.luminance() < DARK_LUMINANCE -> SplashTone.DARK
        else -> SplashTone.LIGHT
    }

private class ExpressiveSplash(
    @StyleRes val light: Int,
    @StyleRes val dark: Int,
    @StyleRes val black: Int,
)

private val ExpressiveSplashes =
    mapOf(
        ".IconExpressiveScallop" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_Expressive_Scallop,
                R.style.Theme_Flow_Starting_Dark_Expressive_Scallop,
                R.style.Theme_Flow_Starting_Black_Expressive_Scallop,
            ),
        ".IconExpressiveSegmented" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_Expressive_Segmented,
                R.style.Theme_Flow_Starting_Dark_Expressive_Segmented,
                R.style.Theme_Flow_Starting_Black_Expressive_Segmented,
            ),
        ".IconExpressivePlay" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_Expressive_Play,
                R.style.Theme_Flow_Starting_Dark_Expressive_Play,
                R.style.Theme_Flow_Starting_Black_Expressive_Play,
            ),
        ".IconExpressiveSky" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_Expressive_Sky,
                R.style.Theme_Flow_Starting_Dark_Expressive_Sky,
                R.style.Theme_Flow_Starting_Black_Expressive_Sky,
            ),
        ".IconExpressiveMint" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_Expressive_Mint,
                R.style.Theme_Flow_Starting_Dark_Expressive_Mint,
                R.style.Theme_Flow_Starting_Black_Expressive_Mint,
            ),
        ".IconExpressiveCookie" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_Expressive_Cookie,
                R.style.Theme_Flow_Starting_Dark_Expressive_Cookie,
                R.style.Theme_Flow_Starting_Black_Expressive_Cookie,
            ),
        ".IconExpressiveOval" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_Expressive_Oval,
                R.style.Theme_Flow_Starting_Dark_Expressive_Oval,
                R.style.Theme_Flow_Starting_Black_Expressive_Oval,
            ),
        ".IconExpressivePill" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_Expressive_Pill,
                R.style.Theme_Flow_Starting_Dark_Expressive_Pill,
                R.style.Theme_Flow_Starting_Black_Expressive_Pill,
            ),
        ".IconMaterialSky" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_Material_Sky,
                R.style.Theme_Flow_Starting_Dark_Material_Sky,
                R.style.Theme_Flow_Starting_Black_Material_Sky,
            ),
        ".IconMaterialMint" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_Material_Mint,
                R.style.Theme_Flow_Starting_Dark_Material_Mint,
                R.style.Theme_Flow_Starting_Black_Material_Mint,
            ),
        ".IconPaletteOrange" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PaletteOrange,
                R.style.Theme_Flow_Starting_Dark_PaletteOrange,
                R.style.Theme_Flow_Starting_Black_PaletteOrange,
            ),
        ".IconPaletteAmber" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PaletteAmber,
                R.style.Theme_Flow_Starting_Dark_PaletteAmber,
                R.style.Theme_Flow_Starting_Black_PaletteAmber,
            ),
        ".IconPaletteYellow" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PaletteYellow,
                R.style.Theme_Flow_Starting_Dark_PaletteYellow,
                R.style.Theme_Flow_Starting_Black_PaletteYellow,
            ),
        ".IconPaletteLime" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PaletteLime,
                R.style.Theme_Flow_Starting_Dark_PaletteLime,
                R.style.Theme_Flow_Starting_Black_PaletteLime,
            ),
        ".IconPaletteGreen" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PaletteGreen,
                R.style.Theme_Flow_Starting_Dark_PaletteGreen,
                R.style.Theme_Flow_Starting_Black_PaletteGreen,
            ),
        ".IconPaletteTeal" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PaletteTeal,
                R.style.Theme_Flow_Starting_Dark_PaletteTeal,
                R.style.Theme_Flow_Starting_Black_PaletteTeal,
            ),
        ".IconPaletteCyan" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PaletteCyan,
                R.style.Theme_Flow_Starting_Dark_PaletteCyan,
                R.style.Theme_Flow_Starting_Black_PaletteCyan,
            ),
        ".IconPaletteBlue" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PaletteBlue,
                R.style.Theme_Flow_Starting_Dark_PaletteBlue,
                R.style.Theme_Flow_Starting_Black_PaletteBlue,
            ),
        ".IconPaletteIndigo" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PaletteIndigo,
                R.style.Theme_Flow_Starting_Dark_PaletteIndigo,
                R.style.Theme_Flow_Starting_Black_PaletteIndigo,
            ),
        ".IconPalettePurple" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PalettePurple,
                R.style.Theme_Flow_Starting_Dark_PalettePurple,
                R.style.Theme_Flow_Starting_Black_PalettePurple,
            ),
        ".IconPalettePink" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PalettePink,
                R.style.Theme_Flow_Starting_Dark_PalettePink,
                R.style.Theme_Flow_Starting_Black_PalettePink,
            ),
        ".IconPaletteGray" to
            ExpressiveSplash(
                R.style.Theme_Flow_Starting_Light_PaletteGray,
                R.style.Theme_Flow_Starting_Dark_PaletteGray,
                R.style.Theme_Flow_Starting_Black_PaletteGray,
            ),
    )

/**
 * The starting style for a launcher alias on a tone. The ghost icon is a white outline, so on a
 * light splash it falls back to the Flow badge rather than vanish.
 */
@StyleRes
fun splashThemeFor(
    iconSuffix: String,
    tone: SplashTone,
): Int {
    ExpressiveSplashes[iconSuffix]?.let { splash ->
        return when (tone) {
            SplashTone.LIGHT -> splash.light
            SplashTone.DARK -> splash.dark
            SplashTone.BLACK -> splash.black
        }
    }
    return when (tone) {
        SplashTone.LIGHT -> {
            when (iconSuffix) {
                ".IconFlowPlay" -> R.style.Theme_Flow_Starting_Light_Play
                ".IconAmoled" -> R.style.Theme_Flow_Starting_Light_Amoled
                ".IconMonochrome" -> R.style.Theme_Flow_Starting_Light_Monochrome
                ".IconDynamic" -> R.style.Theme_Flow_Starting_Light_Dynamic
                else -> R.style.Theme_Flow_Starting_Light
            }
        }

        SplashTone.DARK -> {
            when (iconSuffix) {
                ".IconFlowPlay" -> R.style.Theme_Flow_Starting_Dark_Play
                ".IconAmoled" -> R.style.Theme_Flow_Starting_Dark_Amoled
                ".IconMonochrome" -> R.style.Theme_Flow_Starting_Dark_Monochrome
                ".IconGhost" -> R.style.Theme_Flow_Starting_Dark_Ghost
                ".IconDynamic" -> R.style.Theme_Flow_Starting_Dark_Dynamic
                else -> R.style.Theme_Flow_Starting_Dark
            }
        }

        SplashTone.BLACK -> {
            when (iconSuffix) {
                ".IconFlowPlay" -> R.style.Theme_Flow_Starting_Black_Play
                ".IconAmoled" -> R.style.Theme_Flow_Starting_Black_Amoled
                ".IconMonochrome" -> R.style.Theme_Flow_Starting_Black_Monochrome
                ".IconGhost" -> R.style.Theme_Flow_Starting_Black_Ghost
                ".IconDynamic" -> R.style.Theme_Flow_Starting_Black_Dynamic
                else -> R.style.Theme_Flow_Starting_Black
            }
        }
    }
}
