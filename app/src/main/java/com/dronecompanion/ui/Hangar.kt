package com.dronecompanion.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dronecompanion.AppViewModel
import com.dronecompanion.R
import com.dronecompanion.data.ImageUtil
import com.dronecompanion.model.BatteryType
import com.dronecompanion.model.Drone
import com.dronecompanion.model.DroneType
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HangarScreen(vm: AppViewModel, accent: Color, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Drone?>(null) }
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(DroneType.INCH_5) }
    var battery by remember { mutableStateOf(DroneType.INCH_5.defaultBattery) }
    var photo by remember { mutableStateOf<Uri?>(null) }
    var camera by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { photo = it }

    fun resetForm() {
        editing = null
        name = ""
        type = DroneType.INCH_5
        battery = DroneType.INCH_5.defaultBattery
        photo = null
        camera = false
        showForm = false
    }

    BackHandler(enabled = showForm) { resetForm() }

    Column(
        modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!showForm) {
            // ----- Lista de drones en cuadrados -----
            Text(stringResource(R.string.hangar_title), color = Dark, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text(stringResource(R.string.hangar_hint), color = Muted, fontSize = 13.sp)

            val tiles: List<Drone?> = listOf<Drone?>(null) + vm.dronesSorted
            tiles.chunked(3).forEach { rowTiles ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowTiles.forEach { d ->
                        if (d == null) {
                            NewTile(stringResource(R.string.new_drone_tile), Modifier.weight(1f)) {
                                resetForm()
                                showForm = true
                            }
                        } else {
                            val open = {
                                editing = d
                                camera = isCamera(d.type)
                                name = d.name
                                type = d.type
                                battery = d.battery
                                photo = null
                                showForm = true
                            }
                            DroneTile(
                                drone = d,
                                active = d.id == vm.data.activeDroneId,
                                favorite = d.id in vm.favorites,
                                modifier = Modifier.weight(1f),
                                onSelect = open,
                                onFavorite = { vm.toggleFavorite(d.id) }
                            )
                        }
                    }
                    repeat(3 - rowTiles.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        } else {
            // ----- Formulario: nuevo dron o edición -----
            Text(
                stringResource(if (editing == null) R.string.new_drone_tile else R.string.edit_drone),
                color = Dark, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold
            )
            SmallButton(stringResource(R.string.back_to_hangar), stringResource(R.string.back_to_hangar_cd), Modifier.fillMaxWidth()) { resetForm() }

            val photoCd = stringResource(R.string.photo_pick_cd)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                val shape = RoundedCornerShape(12.dp)
                Box(
                    Modifier
                        .size(84.dp)
                        .clip(shape)
                        .background(Light)
                        .border(2.dp, Color(0xFF9A9A9A), shape)
                        .clickable {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .semantics { contentDescription = photoCd },
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = remember(photo, editing) {
                        val u = photo
                        if (u != null) {
                            ImageUtil.decodeSampled({ context.contentResolver.openInputStream(u) }, 256)
                        } else {
                            editing?.photoPath?.let { path ->
                                ImageUtil.decodeSampled({ File(path).takeIf { it.exists() }?.inputStream() }, 256)
                            }
                        }
                    }
                    if (bmp != null) {
                        Image(bmp.asImageBitmap(), contentDescription = stringResource(R.string.photo_cd), modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Image(
                            painterResource(DroneImages.defaultRes(context, type)),
                            contentDescription = stringResource(R.string.model_image_cd),
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.name)) },
                    placeholder = { Text(stringResource(R.string.name_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(stringResource(R.string.photo_hint), color = Muted, fontSize = 12.sp)

            // Favorito y "usar ahora" solo existen para drones ya guardados.
            editing?.let { e ->
                val isFav = e.id in vm.favorites
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(stringResource(R.string.favorite) + if (isFav) " ★" else "", isFav, accent, Modifier.weight(1f)) {
                        vm.toggleFavorite(e.id)
                    }
                    SmallButton(stringResource(R.string.use_drone), stringResource(R.string.use_drone), Modifier.weight(2f)) {
                        vm.selectDrone(e.id)
                        vm.tab = com.dronecompanion.Tab.HOME
                        resetForm()
                    }
                }
            }

            val cameraTypes = DroneType.entries.filter { isCamera(it) }
            val fpvTypes = DroneType.entries.filter { !isCamera(it) }

            if (cameraTypes.isNotEmpty()) {
                SectionLabel(stringResource(R.string.category))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip(stringResource(R.string.cat_fpv), !camera, accent, Modifier.weight(1f)) {
                        camera = false
                        if (isCamera(type)) {
                            type = DroneType.INCH_5
                            battery = type.defaultBattery
                        }
                    }
                    Chip(stringResource(R.string.cat_camera), camera, accent, Modifier.weight(1f)) {
                        camera = true
                        if (!isCamera(type)) {
                            type = cameraTypes.first()
                            battery = type.defaultBattery
                        }
                    }
                }
            }

            if (!camera) {
                SectionLabel(stringResource(R.string.size))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    fpvTypes.forEach { t ->
                        Chip(t.label, type == t, accent) {
                            type = t
                            battery = t.defaultBattery
                        }
                    }
                }

                SectionLabel(stringResource(R.string.battery))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BatteryType.entries.forEach { b ->
                        Chip(b.label, battery == b, accent) { battery = b }
                    }
                }
                Text(stringResource(R.string.battery_hint), color = Muted, fontSize = 12.sp)
            } else {
                SectionLabel(stringResource(R.string.model))
                cameraTypes.groupBy { cameraFamilyRes(it) }.forEach { (familyRes, models) ->
                    Text(stringResource(familyRes), color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        models.forEach { t ->
                            Chip(t.label, type == t, accent) {
                                type = t
                                battery = t.defaultBattery
                            }
                        }
                    }
                }
            }

            PrimaryButton(stringResource(if (editing == null) R.string.save_drone else R.string.save_changes), accent, {
                val e = editing
                if (e == null) vm.addDrone(name, type, battery, photo) else vm.updateDrone(e.id, name, type, battery, photo)
                resetForm()
            })
            editing?.let { e ->
                SmallButton(stringResource(R.string.delete_drone), stringResource(R.string.delete_cd, e.name), Modifier.fillMaxWidth()) {
                    vm.deleteDrone(e.id)
                    resetForm()
                }
            }
        }
    }
}
