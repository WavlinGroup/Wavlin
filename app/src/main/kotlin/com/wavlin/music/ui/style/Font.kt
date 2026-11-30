package com.wavlin.music.ui.style

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.wavlin.music.R

val bbhBartle = FontFamily(
    Font(R.font.bbh_bartle_regular, FontWeight.Normal)
)

/**
 * Outfit (SIL OFL 1.1, see docs/licenses/Outfit-OFL.txt): a geometric face for page titles and section headings.
 * The three weights are static cuts of the Outfit variable font.
 */
val outfit = FontFamily(
    Font(R.font.outfit_medium, FontWeight.Medium),
    Font(R.font.outfit_semibold, FontWeight.SemiBold),
    Font(R.font.outfit_bold, FontWeight.Bold),
)

/** Playball (SIL OFL) — thin, elegant script used for headings in the Secret Pink theme. */
val playball = FontFamily(
    Font(R.font.playball_regular, FontWeight.Normal)
)

/** Deep rose used for script headings and icons in the Secret Pink theme. */
val PinkInk = androidx.compose.ui.graphics.Color(0xFF7A2447)

/** Softer rose used for the title swoosh and small decorations. */
val PinkSwoosh = androidx.compose.ui.graphics.Color(0xFFD9779B)
