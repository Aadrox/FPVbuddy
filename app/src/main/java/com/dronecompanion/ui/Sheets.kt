package com.dronecompanion.ui

import android.Manifest
import android.app.Activity
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dronecompanion.AppViewModel
import com.dronecompanion.R
import com.dronecompanion.Tab
import com.dronecompanion.data.ImageUtil
import com.dronecompanion.data.LocationHelper
import com.dronecompanion.model.AppData
import com.dronecompanion.model.BatteryType
import com.dronecompanion.model.Drone
import com.dronecompanion.model.DroneType
import com.dronecompanion.model.FlightLogic
import com.dronecompanion.model.Place
import com.dronecompanion.model.Status
import com.dronecompanion.model.WidgetId
import java.io.File
import java.util.Locale

// ---------- Base ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        contentColor = Dark
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun SheetTitle(title: String, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Dark, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(Light).clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = Dark) }
    }
}

@Composable
internal fun SectionLabel(text: String) {
    Text(text, color = Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
}

@Composable
internal fun SmallButton(text: String, description: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(2.dp, Line, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = description }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = Dark, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center) }
}

@Composable
internal fun Chip(text: String, selected: Boolean, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bg = if (selected) accent else Color.White
    Box(
        modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(2.dp, if (selected) accent else Line, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = if (selected) onColor(accent) else Dark, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold) }
}

// ---------- Drones (piezas compartidas con el Hangar) ----------

internal fun isCamera(t: DroneType) = t.name.startsWith("DJI")

/** Agrupa los modelos de cámara por familia para no mostrar una lista interminable. */
@StringRes
internal fun cameraFamilyRes(t: DroneType): Int = when {
    t.name.startsWith("DJI_NEO") || t.name.startsWith("DJI_FLIP") -> R.string.fam_neo
    t.name.contains("MINI") -> R.string.fam_mini
    t.name.contains("AIR") -> R.string.fam_air
    t.name.startsWith("DJI_AVATA") || t.name == "DJI_FPV" -> R.string.fam_avata
    t.name.startsWith("DJI_MAVIC") -> R.string.fam_mavic
    else -> R.string.fam_pro
}

@Composable
internal fun NewTile(label: String, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Light)
            .border(2.dp, Color(0xFF9A9A9A), shape)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.Add, contentDescription = null, tint = Dark, modifier = Modifier.size(32.dp))
        Text(label, color = Dark, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
    }
}

private val StarOn = Color(0xFFFFB300)
private val StarOff = Color(0xFF9A9A9A)

/**
 * Cuadrado de un dron: foto o imagen del modelo, nombre, estrella de favorito
 * y (si [onEdit] no es null) un lápiz para editarlo.
 */
@Composable
internal fun DroneTile(
    drone: Drone,
    active: Boolean,
    favorite: Boolean,
    modifier: Modifier,
    onSelect: () -> Unit,
    onFavorite: () -> Unit,
    onEdit: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(12.dp)
    val photo = remember(drone.photoPath) {
        drone.photoPath?.let { p -> ImageUtil.decodeSampled({ File(p).takeIf { it.exists() }?.inputStream() }, 256) }
    }
    Box(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Light)
            .border(if (active) 3.dp else 1.dp, if (active) Dark else Line, shape)
            .clickable(onClick = onSelect)
            .semantics { this.selected = active }
    ) {
        if (photo != null) {
            Image(photo.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Image(
                painterResource(DroneImages.defaultRes(context, drone.type)),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 40.dp),
                contentScale = ContentScale.Fit
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Text(drone.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (active) stringResource(R.string.active) else drone.type.label, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val favCd = stringResource(if (favorite) R.string.fav_remove_cd else R.string.fav_add_cd, drone.name)
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(4.dp)
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.9f))
                .clickable(onClick = onFavorite)
                .semantics { contentDescription = favCd; this.selected = favorite },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Star, contentDescription = null, tint = if (favorite) StarOn else StarOff, modifier = Modifier.size(20.dp)) }
        if (onEdit != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f))
                    .clickable(onClick = onEdit),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit_cd, drone.name), tint = Dark, modifier = Modifier.size(18.dp)) }
        }
    }
}

/** Selector rápido de dron (botón de arriba a la izquierda): favoritos primero y filtro de favoritos. */
@Composable
fun DronePickerSheet(vm: AppViewModel, accent: Color) {
    var onlyFav by remember { mutableStateOf(false) }
    val list = vm.dronesSorted.filter { !onlyFav || it.id in vm.favorites }

    AppSheet(onDismiss = { vm.sheet = null }) {
        SheetTitle(stringResource(R.string.pick_drone)) { vm.sheet = null }
        Text(stringResource(R.string.pick_hint), color = Muted, fontSize = 13.sp)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(stringResource(R.string.filter_all), !onlyFav, accent, Modifier.weight(1f)) { onlyFav = false }
            Chip(stringResource(R.string.filter_fav), onlyFav, accent, Modifier.weight(1f)) { onlyFav = true }
        }

        if (list.isEmpty()) {
            Text(
                stringResource(if (vm.data.drones.isEmpty()) R.string.no_drones else R.string.no_favs),
                color = Muted, fontSize = 14.sp
            )
        } else {
            list.chunked(3).forEach { rowTiles ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowTiles.forEach { d ->
                        DroneTile(
                            drone = d,
                            active = d.id == vm.data.activeDroneId,
                            favorite = d.id in vm.favorites,
                            modifier = Modifier.weight(1f),
                            onSelect = {
                                vm.selectDrone(d.id)
                                vm.sheet = null
                            },
                            onFavorite = { vm.toggleFavorite(d.id) }
                        )
                    }
                    repeat(3 - rowTiles.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        SmallButton(stringResource(R.string.go_hangar), stringResource(R.string.go_hangar), Modifier.fillMaxWidth()) {
            vm.sheet = null
            vm.tab = Tab.HANGAR
        }
    }
}

// ---------- Ubicación ----------

private fun parseCoords(s: String): Pair<Double, Double>? {
    val parts = s.replace(';', ',').split(',').map { it.trim() }.filter { it.isNotEmpty() }
    if (parts.size != 2) return null
    val lat = parts[0].toDoubleOrNull() ?: return null
    val lon = parts[1].toDoubleOrNull() ?: return null
    if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
    return lat to lon
}

@Composable
private fun zoneText(s: Status) = stringResource(
    when (s) {
        Status.OK -> R.string.zone_free
        Status.CAUTION -> R.string.zone_check
        Status.NO -> R.string.zone_banned
    }
)

private fun shortCoords(p: Place) = String.format(Locale.US, "%.2f, %.2f", p.lat, p.lon)

private data class PlaceTileSpec(val kind: Int, val place: Place? = null)

@Composable
private fun PlaceTile(
    title: String,
    subtitle: String,
    zoneLabel: String?,
    zoneColor: Color,
    active: Boolean,
    modifier: Modifier,
    onSelect: () -> Unit,
    onEdit: (() -> Unit)?
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(Light)
            .border(if (active) 3.dp else 1.dp, if (active) Dark else Line, shape)
            .clickable(onClick = onSelect)
            .semantics { this.selected = active }
    ) {
        Column(
            Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Dark, modifier = Modifier.size(24.dp))
            Text(title, color = Dark, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(subtitle, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            if (zoneLabel != null) {
                Box(
                    Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(zoneColor)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) { Text(zoneLabel, color = onColor(zoneColor), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold) }
            }
        }
        if (onEdit != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.9f))
                    .clickable(onClick = onEdit),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit_cd, title), tint = Dark, modifier = Modifier.size(18.dp)) }
        }
    }
}

@Composable
fun PlaceSheet(vm: AppViewModel, accent: Color) {
    val context = LocalContext.current
    val theme = vm.data.theme
    val current = vm.data.currentPlace
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Place?>(null) }
    var pname by remember { mutableStateOf("") }
    var pcoords by remember { mutableStateOf("") }
    var afterPermission by remember { mutableStateOf(0) }
    val placeCoordsName = stringResource(R.string.place_coords_name)

    fun backToList() {
        editing = null
        pname = ""
        pcoords = ""
        showForm = false
    }

    /** Pide la ubicación y abre el formulario de "nuevo lugar" con las coordenadas ya rellenas. */
    fun saveCurrent() {
        vm.fetchLocation { loc ->
            if (loc != null) {
                editing = null
                pname = ""
                pcoords = String.format(Locale.US, "%.5f, %.5f", loc.first, loc.second)
                showForm = true
            }
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) {
            if (afterPermission == 2) saveCurrent() else vm.useGps()
        } else {
            vm.message = R.string.msg_no_permission
        }
    }

    /** action 1 = usar mi ubicación; action 2 = guardarla como lugar. */
    fun withLocation(action: Int) {
        if (LocationHelper.hasPermission(context)) {
            if (action == 2) saveCurrent() else vm.useGps()
        } else {
            afterPermission = action
            permLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
    }

    AppSheet(onDismiss = { vm.sheet = null }) {
        if (!showForm) {
            // ----- Lista de lugares en cuadrados -----
            SheetTitle(stringResource(R.string.location_title)) { vm.sheet = null }
            Text(stringResource(R.string.location_hint), color = Muted, fontSize = 13.sp)

            val tiles = listOf(PlaceTileSpec(0), PlaceTileSpec(1)) + vm.data.savedPlaces.map { PlaceTileSpec(2, it) }
            tiles.chunked(3).forEach { rowTiles ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowTiles.forEach { spec ->
                        when (spec.kind) {
                            0 -> {
                                val active = current.isCurrentLocation
                                val z = FlightLogic.zoneFor(current.lat, current.lon).status
                                PlaceTile(
                                    title = stringResource(R.string.my_location),
                                    subtitle = if (active) shortCoords(current) else stringResource(R.string.gps),
                                    zoneLabel = if (active) zoneText(z) else null,
                                    zoneColor = theme.statusColor(z),
                                    active = active,
                                    modifier = Modifier.weight(1f),
                                    onSelect = { withLocation(1) },
                                    onEdit = null
                                )
                            }
                            1 -> NewTile(stringResource(R.string.new_place_tile), Modifier.weight(1f)) {
                                backToList()
                                showForm = true
                            }
                            else -> {
                                val p = spec.place!!
                                val z = FlightLogic.zoneFor(p.lat, p.lon).status
                                PlaceTile(
                                    title = p.name,
                                    subtitle = shortCoords(p),
                                    zoneLabel = zoneText(z),
                                    zoneColor = theme.statusColor(z),
                                    active = current.id == p.id,
                                    modifier = Modifier.weight(1f),
                                    onSelect = { vm.setPlace(p) },
                                    onEdit = {
                                        editing = p
                                        pname = p.name
                                        pcoords = String.format(Locale.US, "%.5f, %.5f", p.lat, p.lon)
                                        showForm = true
                                    }
                                )
                            }
                        }
                    }
                    repeat(3 - rowTiles.size) { Spacer(Modifier.weight(1f)) }
                }
            }

            PrimaryButton(stringResource(if (vm.locating) R.string.save_current_busy else R.string.save_current), accent, { withLocation(2) })
            Text(stringResource(R.string.save_current_hint), color = Muted, fontSize = 12.sp)
        } else {
            // ----- Formulario: nuevo lugar o edición -----
            SheetTitle(stringResource(if (editing == null) R.string.new_place else R.string.edit_place)) { vm.sheet = null }
            SmallButton(stringResource(R.string.back_to_location), stringResource(R.string.back_to_location_cd), Modifier.fillMaxWidth()) { backToList() }

            OutlinedTextField(
                value = pname,
                onValueChange = { pname = it },
                label = { Text(stringResource(R.string.name)) },
                placeholder = { Text(stringResource(R.string.place_name_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pcoords,
                onValueChange = { pcoords = it },
                label = { Text(stringResource(R.string.coords_label)) },
                placeholder = { Text("40.4168, -3.7038") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            PrimaryButton(stringResource(if (editing == null) R.string.save_place else R.string.save_changes), accent, {
                val c = parseCoords(pcoords)
                if (c == null) {
                    vm.message = R.string.msg_bad_coords
                } else {
                    val e = editing
                    if (e == null) vm.savePlace(pname, c.first, c.second) else vm.updatePlace(e.id, pname, c.first, c.second)
                    backToList()
                }
            })
            val e = editing
            if (e == null) {
                SmallButton(stringResource(R.string.use_unsaved), stringResource(R.string.use_unsaved_cd), Modifier.fillMaxWidth()) {
                    val c = parseCoords(pcoords)
                    if (c == null) vm.message = R.string.msg_bad_coords else vm.setPlace(Place(-1L, placeCoordsName, c.first, c.second))
                }
            } else {
                SmallButton(stringResource(R.string.delete_place), stringResource(R.string.delete_cd, e.name), Modifier.fillMaxWidth()) {
                    vm.deletePlace(e.id)
                    backToList()
                }
            }
        }
    }
}

// ---------- Widgets ----------

@StringRes
fun WidgetId.titleRes(): Int = when (this) {
    WidgetId.VERDICT -> R.string.w_verdict
    WidgetId.WIND -> R.string.w_wind
    WidgetId.TEMP -> R.string.w_temp
    WidgetId.RAIN -> R.string.w_rain
    WidgetId.LIGHT -> R.string.w_light
    WidgetId.ZONE -> R.string.w_zone
    WidgetId.VISIBILITY -> R.string.w_visibility
    WidgetId.KP -> R.string.w_kp
}

@Composable
private fun presetName(name: String): String = when (name) {
    "Océano" -> stringResource(R.string.preset_ocean)
    "Claro" -> stringResource(R.string.preset_light)
    "Oscuro" -> stringResource(R.string.preset_dark)
    else -> name
}


@Composable
fun WidgetsSheet(vm: AppViewModel, accent: Color) {
    AppSheet(onDismiss = { vm.sheet = null }) {
        SheetTitle(stringResource(R.string.edit_widgets_title)) { vm.sheet = null }
        Text(stringResource(R.string.widgets_hint), color = Muted, fontSize = 13.sp)

        vm.data.widgets.forEachIndexed { i, w ->
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Light).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(w.id.titleRes()), color = if (w.visible) Dark else Muted, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Chip(
                        stringResource(if (w.visible) R.string.visible else R.string.hidden), selected = w.visible, accent = accent,
                        modifier = Modifier.width(88.dp)
                    ) { vm.toggleWidget(w.id) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallButton("↑", stringResource(R.string.up_cd, stringResource(w.id.titleRes())), Modifier.width(48.dp)) { vm.moveWidget(i, -1) }
                    SmallButton("↓", stringResource(R.string.down_cd, stringResource(w.id.titleRes())), Modifier.width(48.dp)) { vm.moveWidget(i, 1) }
                    SmallButton(
                        stringResource(if (w.large) R.string.size_big else R.string.size_small), stringResource(R.string.size_cd, stringResource(w.id.titleRes())),
                        Modifier.width(96.dp)
                    ) { vm.toggleWidgetSize(w.id) }
                }
            }
        }
    }
}

// ---------- Ajustes de color ----------

private val PALETTE_GENERAL = listOf(
    0xFF46178F, 0xFF1368CE, 0xFF26890C, 0xFFFFA602, 0xFFE21B3C, 0xFFC2185B, 0xFF0A7F8F, 0xFF1F1F1F, 0xFFF2F2F2
)
private val PALETTE_OK = listOf(0xFF26890C, 0xFF2E7D32, 0xFF00897B, 0xFF1B8A5A, 0xFF0A7F8F, 0xFF1368CE)
private val PALETTE_CAUTION = listOf(0xFFFFA602, 0xFFFF8F00, 0xFFF4B400, 0xFFFB8C00, 0xFFFFC107, 0xFFE8710A)
private val PALETTE_NO = listOf(0xFFE21B3C, 0xFFC62828, 0xFFD81B60, 0xFFB71C1C, 0xFFE64A19, 0xFFAD1457)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SwatchRow(label: String, palette: List<Long>, selected: Long, onPick: (Long) -> Unit) {
    SectionLabel(label)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        palette.forEach { c ->
            val sel = c == selected
            val colorCd = stringResource(R.string.color_cd, "%06X".format(c and 0xFFFFFF))
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onPick(c) }
                    .semantics(mergeDescendants = true) {
                        contentDescription = colorCd
                        this.selected = sel
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(c))
                        .border(if (sel) 3.dp else 1.dp, if (sel) Dark else Color(0xFFBDBDBD), CircleShape)
                )
            }
        }
    }
}

@Composable
fun SettingsSheet(vm: AppViewModel) {
    val t = vm.data.theme
    val context = LocalContext.current
    val accent = Color(t.accent)
    AppSheet(onDismiss = { vm.sheet = null }) {
        SheetTitle(stringResource(R.string.settings_title)) { vm.sheet = null }

        SectionLabel(stringResource(R.string.language))
        listOf("" to R.string.lang_auto, "es" to R.string.lang_es, "en" to R.string.lang_en).forEach { (tag, label) ->
            Chip(stringResource(label), vm.language == tag, accent, Modifier.fillMaxWidth()) {
                if (vm.language != tag) {
                    vm.changeLanguage(tag)
                    // Recrea la pantalla para que todos los textos cambien de idioma.
                    (context as? Activity)?.recreate()
                }
            }
        }

        SectionLabel(stringResource(R.string.themes))
        AppData.PRESETS.chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { (name, colors) ->
                    val shape = RoundedCornerShape(10.dp)
                    Row(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(shape)
                            .border(2.dp, if (colors == t) Dark else Line, shape)
                            .clickable { vm.setTheme(colors) }
                            .semantics { this.selected = colors == t }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(Modifier.clip(RoundedCornerShape(6.dp))) {
                            listOf(colors.bg, colors.ok, colors.caution, colors.no).forEach { c ->
                                Box(Modifier.size(width = 12.dp, height = 28.dp).background(Color(c)))
                            }
                        }
                        Text(presetName(name), color = Dark, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        SwatchRow(stringResource(R.string.set_bg), PALETTE_GENERAL, t.bg) { vm.setTheme(t.copy(bg = it)) }
        SwatchRow(stringResource(R.string.set_ok), PALETTE_OK, t.ok) { vm.setTheme(t.copy(ok = it)) }
        SwatchRow(stringResource(R.string.set_caution), PALETTE_CAUTION, t.caution) { vm.setTheme(t.copy(caution = it)) }
        SwatchRow(stringResource(R.string.set_no), PALETTE_NO, t.no) { vm.setTheme(t.copy(no = it)) }
        SwatchRow(stringResource(R.string.set_accent), PALETTE_GENERAL, t.accent) { vm.setTheme(t.copy(accent = it)) }
    }
}