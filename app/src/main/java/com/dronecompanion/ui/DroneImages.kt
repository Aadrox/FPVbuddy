package com.dronecompanion.ui

import android.annotation.SuppressLint
import android.content.Context
import com.dronecompanion.R
import com.dronecompanion.model.DroneType

/**
 * Imagen por defecto de cada tipo de dron (la foto propia del usuario tiene prioridad).
 *
 * Para poner una imagen a un modelo: copia un PNG/JPG a `app/src/main/res/drawable/` con el nombre
 * `drone_` + nombre del tipo en minúsculas. Ejemplos: `drone_dji_mini.png`, `drone_dji_air.jpg`,
 * `drone_inch_5.png`, `drone_whoop.png`. Si no existe, se usa un icono genérico.
 */
object DroneImages {

    @SuppressLint("DiscouragedApi")
    fun defaultRes(context: Context, type: DroneType): Int {
        val id = context.resources.getIdentifier("drone_${type.name.lowercase()}", "drawable", context.packageName)
        if (id != 0) return id
        return if (type.name.startsWith("DJI")) R.drawable.ic_drone_camera else R.drawable.ic_drone_quad
    }
}
