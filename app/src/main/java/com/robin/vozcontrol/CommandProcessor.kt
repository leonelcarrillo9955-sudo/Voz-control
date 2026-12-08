package com.robin.vozcontrol

import android.content.Context

/** Pipeline único: texto → SafetyGuard → CommandParser → ActionExecutor. */
class CommandProcessor(context: Context) {
    private val executor = ActionExecutor(context)

    fun procesar(texto: String): String {
        // CAPA 1 DE SEGURIDAD: se revisa ANTES de interpretar el comando.
        if (!SafetyGuard.comandoPermitido(texto)) {
            return "⛔ Bloqueado por seguridad: no manejo dinero, pagos ni bancos"
        }
        return executor.ejecutar(CommandParser.parse(texto))
    }
}
