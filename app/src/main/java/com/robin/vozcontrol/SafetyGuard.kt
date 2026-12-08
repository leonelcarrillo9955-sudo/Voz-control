package com.robin.vozcontrol

/**
 * Bloqueo de seguridad: nada de dinero, bancos ni billeteras.
 * Es deliberadamente conservador: ante la duda, BLOQUEA.
 *
 * Capa 1: comandoPermitido() revisa lo que dijiste.
 * Capa 2: appPermitida() revisa la app que se intenta abrir
 *         (por nombre visible y por nombre de paquete).
 */
object SafetyGuard {

    // Palabras/raíces del COMANDO que se rechazan (se buscan como palabra completa
    // al inicio: "transfer\w*" cubre transferir, transferencia, transfiere...).
    private val patronesComando = listOf(
        "transfer\\w*", "pag(ar|o|os|a|ue|uen|ues|ame|amos)", "deposit\\w*",
        "cobr\\w*", "dinero", "plata", "efectivo", "dolar(es)?", "usd",
        "banc\\w*", "bank\\w*", "giro", "girar", "retirar", "retiro",
        "billetera", "tarjeta", "credito", "debito",
        "pichincha", "produbanco", "bolivariano", "pacifico", "ruminahui",
        "deuna", "de una", "paypal", "binance", "payphone"
    )
    private val regexComando =
        Regex("\\b(" + patronesComando.joinToString("|") + ")\\b")

    // Fragmentos que, si aparecen en el NOMBRE de la app o en su PAQUETE,
    // la marcan como financiera y se bloquea.
    private val fragmentosApp = listOf(
        "banco", "banca", "bank", "pichincha", "produbanco", "guayaquil",
        "bolivariano", "pacifico", "ruminahui", "deuna", "wallet", "billetera",
        "paypal", "binance", "payphone", "mercadopago", "paisa", "pay"
    )

    /** true = el comando se puede procesar. */
    fun comandoPermitido(texto: String): Boolean =
        !regexComando.containsMatchIn(Texto.normalizar(texto))

    /** true = la app se puede abrir. */
    fun appPermitida(paquete: String, etiqueta: String): Boolean {
        val p = paquete.lowercase()
        val e = Texto.normalizar(etiqueta)
        return fragmentosApp.none { p.contains(it) || e.contains(it) }
    }
}
