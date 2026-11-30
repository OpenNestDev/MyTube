package io.github.aedev.flow.ui.theme

import io.github.aedev.flow.R
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import java.io.File

/** The font the app draws its text in. Stored by [storageId], so entries can be renamed freely. */
enum class AppFont(
    val storageId: String,
    /** For a Google Font, its family name on fonts.google.com; downloaded once by Play services. */
    val googleName: String? = null,
) {
    SYSTEM("system"),
    CONDENSED("condensed"),
    SERIF("serif"),
    CUSTOM("custom"),
    LIGHT("light"),
    MEDIUM("medium"),
    BLACK("black"),
    MONOSPACE("monospace"),
    CASUAL("casual"),
    CURSIVE("cursive"),
    INTER("inter", googleName = "Inter"),
    POPPINS("poppins", googleName = "Poppins"),
    MONTSERRAT("montserrat", googleName = "Montserrat"),
    NUNITO("nunito", googleName = "Nunito"),
    LEXEND("lexend", googleName = "Lexend"),
    OUTFIT("outfit", googleName = "Outfit"),
    MANROPE("manrope", googleName = "Manrope"),
    SPACE_GROTESK("space_grotesk", googleName = "Space Grotesk"),
    RUBIK("rubik", googleName = "Rubik"),
    ROBOTO_SLAB("roboto_slab", googleName = "Roboto Slab"),

    ;

    companion object {
        fun fromStorage(id: String?): AppFont = entries.firstOrNull { it.storageId == id } ?: SYSTEM
    }
}

private val CondensedWeights =
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)

/**
 * The family for [font]. A custom font comes from [customFile] through [loadCustom], which must only
 * return a family for a file it could actually read; anything missing or unreadable is the system font.
 */
fun appFontFamily(
    font: AppFont,
    customFile: File?,
    loadCustom: (File) -> FontFamily?,
): FontFamily =
    when (font) {
        AppFont.SYSTEM -> FlowFontFamily
        AppFont.CONDENSED -> FontFamily(CondensedWeights.map { Font(DeviceFontFamilyName("sans-serif-condensed"), it) })
        AppFont.SERIF -> FontFamily.Serif
        AppFont.CUSTOM -> customFile?.takeIf { it.isFile }?.let(loadCustom) ?: FlowFontFamily
        AppFont.LIGHT -> deviceFamily("sans-serif-light")
        AppFont.MEDIUM -> deviceFamily("sans-serif-medium")
        AppFont.BLACK -> deviceFamily("sans-serif-black")
        AppFont.MONOSPACE -> deviceFamily("monospace")
        AppFont.CASUAL -> deviceFamily("casual")
        AppFont.CURSIVE -> deviceFamily("cursive")
        else -> font.googleName?.let(::googleFamily) ?: FlowFontFamily
    }

/** A family the phone ships (Roboto's weights, monospace, casual, cursive); missing ones fall back to the system font. */
private fun deviceFamily(name: String) = FontFamily(Font(DeviceFontFamilyName(name)))

private val GoogleFontsProvider =
    GoogleFont.Provider(
        providerAuthority = "com.google.android.gms.fonts",
        providerPackage = "com.google.android.gms",
        certificates = R.array.com_google_android_gms_fonts_certs,
    )

private val GoogleWeights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

/** A Google Font, fetched once through Play services; until it arrives, or without them, text draws in the system font. */
private fun googleFamily(name: String) = FontFamily(GoogleWeights.map { Font(GoogleFont(name), GoogleFontsProvider, it) })
