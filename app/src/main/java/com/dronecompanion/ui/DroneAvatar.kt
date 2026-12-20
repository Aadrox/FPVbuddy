package com.dronecompanion.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.dronecompanion.data.ImageUtil
import com.dronecompanion.model.Drone
import java.io.File

/** Imagen del dron: su foto si la tiene; si no, la imagen de su modelo (ver DroneImages). */
@Composable
fun DroneAvatar(drone: Drone, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(12.dp)
    val photo = remember(drone.photoPath) {
        drone.photoPath?.let { p -> ImageUtil.decodeSampled({ File(p).takeIf { it.exists() }?.inputStream() }, 256) }
    }
    Box(modifier.relief(shape, 4.dp)) {
        Box(Modifier.fillMaxSize().clip(shape).background(Color.White), contentAlignment = Alignment.Center) {
            if (photo != null) {
                Image(
                    photo.asImageBitmap(),
                    contentDescription = drone.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Image(
                    painterResource(DroneImages.defaultRes(context, drone.type)),
                    contentDescription = drone.type.label,
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}
