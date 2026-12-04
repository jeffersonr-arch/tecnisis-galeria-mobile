package com.tecnisis.galeria.domain.model

import java.text.Collator
import java.util.Locale

/** HU13: orden alfabético en español (Perú), con tildes y ñ en su lugar. Lo usan HU11 y HU12. */
internal val ordenEspanol: Collator = Collator.getInstance(Locale.forLanguageTag("es-PE"))

/**
 * HU13: "nombre · número" del socio (o "número · nombre" con [numeroPrimero]).
 * Sin número, solo el nombre; sin nombre, null (quien lo usa decide el texto).
 */
fun textoSocio(nombreSocio: String?, numeroSocio: String?, numeroPrimero: Boolean = false): String? {
    val nombre = nombreSocio?.trim().orEmpty()
    if (nombre.isEmpty()) return null
    val numero = numeroSocio?.trim().orEmpty()
    return when {
        numero.isEmpty() -> nombre
        numeroPrimero -> "$numero · $nombre"
        else -> "$nombre · $numero"
    }
}