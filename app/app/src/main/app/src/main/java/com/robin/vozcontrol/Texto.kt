package com.robin.vozcontrol

import java.text.Normalizer
import java.util.Locale

/** Utilidad para comparar textos: minúsculas, sin tildes, sin signos. */
object Texto {
    fun normalizar(t: String): String =
        Normalizer.normalize(t.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")      // quita tildes
            .replace(Regex("[^a-z0-9: ]"), " ")  // deja letras, números, ":" y espacios
            .replace(Regex("\\s+"), " ")
            .trim()
}
