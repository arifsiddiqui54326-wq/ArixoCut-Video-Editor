package com.example.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.R

data class SubtitleFontOption(
    val id: String,
    val displayName: String,
    val tag: String,
    val sampleText: String,
    val fontFamily: FontFamily
)

object SubtitleFonts {
    val MontserratFamily = FontFamily(Font(R.font.montserrat, FontWeight.Bold))
    val BebasNeueFamily = FontFamily(Font(R.font.bebas_neue, FontWeight.Normal))
    val PlayfairFamily = FontFamily(Font(R.font.playfair_display, FontWeight.Bold))
    val BangersFamily = FontFamily(Font(R.font.bangers, FontWeight.Normal))
    val OswaldFamily = FontFamily(Font(R.font.oswald, FontWeight.Bold))
    val PacificoFamily = FontFamily(Font(R.font.pacifico, FontWeight.Normal))
    val SpaceGroteskFamily = FontFamily(Font(R.font.space_grotesk, FontWeight.Bold))
    val JetBrainsMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Bold))

    val options: List<SubtitleFontOption> = listOf(
        SubtitleFontOption("MONTSERRAT", "Montserrat", "Reels", "BOLD REELS", MontserratFamily),
        SubtitleFontOption("BEBAS_NEUE", "Bebas Neue", "Cinema", "CINEMA CUT", BebasNeueFamily),
        SubtitleFontOption("BANGERS", "Bangers", "Comic", "POW! VIRAL", BangersFamily),
        SubtitleFontOption("PLAYFAIR", "Playfair", "Editorial", "Luxury Film", PlayfairFamily),
        SubtitleFontOption("OSWALD", "Oswald", "Impact", "HEADLINE", OswaldFamily),
        SubtitleFontOption("PACIFICO", "Pacifico", "Script", "Vibe Script", PacificoFamily),
        SubtitleFontOption("SPACE_GROTESK", "Space Grotesk", "Sci-Fi", "NEXT GEN", SpaceGroteskFamily),
        SubtitleFontOption("JETBRAINS_MONO", "JetBrains", "Cyber", "SYS_01.MP4", JetBrainsMonoFamily),
        SubtitleFontOption("SYSTEM", "Classic Sans", "Clean", "Clean Sub", FontFamily.SansSerif)
    )

    fun fontFamilyFor(id: String?): FontFamily =
        options.firstOrNull { it.id.equals(id, ignoreCase = true) }?.fontFamily
            ?: FontFamily.SansSerif

    fun displayNameFor(id: String?): String =
        options.firstOrNull { it.id.equals(id, ignoreCase = true) }?.displayName
            ?: "Classic Sans"
}
