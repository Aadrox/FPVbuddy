package com.dronecompanion.model

import androidx.annotation.StringRes

/**
 * Texto que la lógica devuelve a la interfaz. Así la lógica no depende del idioma:
 * la pantalla lo convierte en texto con el idioma elegido.
 */
sealed class Msg {
    /** Un texto de los archivos de idioma (res/values y res/values-es), con sus argumentos. */
    data class Res(@StringRes val id: Int, val args: List<Any> = emptyList()) : Msg()

    /** Un texto que no se traduce (cifras, nombres propios…). */
    data class Raw(val text: String) : Msg()
}

fun msg(@StringRes id: Int, vararg args: Any): Msg = Msg.Res(id, args.toList())
