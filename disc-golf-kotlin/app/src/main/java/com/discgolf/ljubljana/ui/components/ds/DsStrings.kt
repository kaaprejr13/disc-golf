package com.discgolf.ljubljana.ui.components.ds

import com.discgolf.ljubljana.data.Lang
import com.discgolf.ljubljana.data.S

/**
 * Labels the design-system components need. Kept apart from [S] so the structure components
 * stay self-contained while the screens are rebuilt, but they follow the same in-app language
 * switch ([S.lang]), not the phone locale.
 */
object DsStrings {
    val back get() = tr("Back", "Nazaj")

    val tabHome get() = tr("Home", "Domov")
    val tabPlay get() = tr("Play", "Igra")
    val tabStats get() = tr("Stats", "Statistika")
    val tabCrew get() = tr("Crew", "Ekipa")

    private fun tr(en: String, si: String): String = if (S.lang == Lang.SI) si else en
}
