package com.robin.vozcontrol

/** Acciones que la app sabe hacer. Todo lo demás es Desconocido. */
sealed interface Command {
    data class AbrirApp(val nombre: String) : Command
    data class Linterna(val encender: Boolean) : Command
    data object VolumenSubir : Command
    data object VolumenBajar : Command
    data object Silenciar : Command
    data object QuitarSilencio : Command
    data class Alarma(val hora: Int, val minutos: Int) : Command
    data object Desconocido : Command
}

/** Convierte el texto hablado en un Command (reglas simples, sin IA). */
object CommandParser {

    fun parse(textoOriginal: String): Command {
        val t = Texto.normalizar(textoOriginal)

        // 1) Alarma: "pon una alarma a las 7 y 30 de la manana"
        if (t.contains("alarma")) {
            parseAlarma(t)?.let { return it }
            return Command.Desconocido
        }

        // 2) Linterna
        if (t.contains("linterna") || t.contains("flash")) {
            val apagar = listOf("apaga", "apagar", "desactiva", "desactivar", "quita")
            val encender = listOf("enciende", "encender", "prende", "prender", "activa", "activar", "pon")
            return when {
                apagar.any { t.contains(it) } -> Command.Linterna(false)
                encender.any { t.contains(it) } -> Command.Linterna(true)
                else -> Command.Desconocido
            }
        }

        // 3) Silencio / sonido
        if (Regex("\\b(silencio|silencia|silenciar|mudo|mutea|mutear)\\b").containsMatchIn(t)) {
            val quitar = listOf("quita", "quitar", "desactiva", "desactivar", "sin")
            return if (quitar.any { t.contains(it) }) Command.QuitarSilencio else Command.Silenciar
        }
        if (t.contains("sonido") && (t.contains("activa") || t.contains("activar"))) {
            return Command.QuitarSilencio
        }

        // 4) Volumen
        if (t.contains("volumen") || t.contains("sonido")) {
            val subir = listOf("sube", "subir", "aumenta", "aumentar", "mas")
            val bajar = listOf("baja", "bajar", "disminuye", "reduce", "menos")
            return when {
                subir.any { Regex("\\b$it\\b").containsMatchIn(t) } -> Command.VolumenSubir
                bajar.any { Regex("\\b$it\\b").containsMatchIn(t) } -> Command.VolumenBajar
                else -> Command.Desconocido
            }
        }

        // 5) Abrir app: "abre whatsapp", "abrir la aplicacion de youtube"
        val abrir = Regex(
            "\\b(?:abre|abrir|abra|inicia|iniciar|lanza|lanzar|ejecuta|ejecutar)\\s+" +
                "(?:(?:la|el|los|las|aplicacion|app|de)\\s+)*(.+)$"
        ).find(t)
        if (abrir != null) {
            return Command.AbrirApp(abrir.groupValues[1].trim())
        }

        return Command.Desconocido
    }

    /** Entiende: "a las 7", "a las 7:30", "a las 7 y 30", "a las 7 y media",
     *  "a las 6 de la manana", "a las 8 de la noche". */
    private fun parseAlarma(t: String): Command.Alarma? {
        val m = Regex(
            "a las?\\s+(\\d{1,2})(?::(\\d{2}))?(?:\\s+(?:y|con)\\s+(\\d{1,2}|media|cuarto))?"
        ).find(t) ?: return null

        var hora = m.groupValues[1].toInt()
        var minutos = m.groupValues[2].takeIf { it.isNotEmpty() }?.toInt() ?: 0
        when (val extra = m.groupValues[3]) {
            "media" -> minutos = 30
            "cuarto" -> minutos = 15
            "" -> {}
            else -> minutos = extra.toInt()
        }

        val tarde = t.contains("de la tarde") || t.contains("de la noche")
        val manana = t.contains("de la manana") || t.contains("de la madrugada")
        if (tarde && hora < 12) hora += 12
        if (manana && hora == 12) hora = 0

        if (hora !in 0..23 || minutos !in 0..59) return null
        return Command.Alarma(hora, minutos)
    }
}
