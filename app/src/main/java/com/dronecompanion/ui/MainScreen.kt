package com.dronecompanion.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.dronecompanion.AppViewModel
import com.dronecompanion.R
import com.dronecompanion.Sheet
import com.dronecompanion.Tab
import com.dronecompanion.data.LocationHelper
import com.dronecompanion.model.BatteryType
import com.dronecompanion.model.DroneType
import com.dronecompanion.model.FlightLogic
import com.dronecompanion.model.Msg
import com.dronecompanion.model.WidgetId
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val ENAIRE_URL = "https://drones.enaire.es"

/** Convierte un texto de la lógica ([Msg]) en texto del idioma activo. */
@Composable
internal fun msgText(m: Msg): String = when (m) {
    is Msg.Raw -> m.text
    is Msg.Res -> stringResource(m.id, *m.args.toTypedArray())
}

@Composable
fun MainScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val theme = vm.data.theme
    val accent = Color(theme.accent)
    val bg = Color(theme.bg)

    val view = LocalView.current
    val lightBg = if (vm.tab == Tab.HOME) bg.luminance() > 0.5f else true
    SideEffect {
        val window = (context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = lightBg
        controller.isAppearanceLightNavigationBars = true // la barra inferior de la app es blanca
    }

    LaunchedEffect(Unit) {
        if (LocationHelper.hasPermission(context)) vm.useGps() else vm.refresh()
    }

    LaunchedEffect(vm.message) {
        vm.message?.let {
            Toast.makeText(context, context.getString(it), Toast.LENGTH_LONG).show()
            vm.message = null
        }
    }

    BackHandler(enabled = vm.tab != Tab.HOME) { vm.tab = Tab.HOME }

    Column(Modifier.fillMaxSize().background(if (vm.tab == Tab.HOME) bg else Color.White)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (vm.tab) {
                Tab.HOME -> HomeContent(vm)
                Tab.HANGAR -> HangarScreen(vm, accent)
                Tab.MORE -> MoreScreen()
            }
        }
        BottomNav(vm.tab, accent) { vm.tab = it }
    }

    when (vm.sheet) {
        Sheet.DRONE_PICKER -> DronePickerSheet(vm, accent)
        Sheet.PLACE -> PlaceSheet(vm, accent)
        Sheet.WIDGETS -> WidgetsSheet(vm, accent)
        Sheet.SETTINGS -> SettingsSheet(vm)
        null -> Unit
    }
}

// ---------- Barra inferior ----------

@Composable
private fun BottomNav(selected: Tab, accent: Color, onSelect: (Tab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NavItem(painterResource(R.drawable.ic_drone_quad), stringResource(R.string.nav_hangar), selected == Tab.HANGAR, accent, Modifier.weight(1f)) { onSelect(Tab.HANGAR) }
        NavItem(rememberVectorPainter(Icons.Filled.Home), stringResource(R.string.nav_home), selected == Tab.HOME, accent, Modifier.weight(1f)) { onSelect(Tab.HOME) }
        NavItem(rememberVectorPainter(Icons.Filled.Menu), stringResource(R.string.nav_more), selected == Tab.MORE, accent, Modifier.weight(1f)) { onSelect(Tab.MORE) }
    }
}

@Composable
private fun NavItem(icon: Painter, label: String, selected: Boolean, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val bg = if (selected) accent else Color.Transparent
    val fg = if (selected) onColor(accent) else Dark
    Column(
        modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(24.dp))
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
    }
}

// ---------- Más (para mas cosas en futuro) ----------

@Composable
private fun MoreScreen() {
    Column(
        Modifier.fillMaxSize().background(Color.White).statusBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(R.string.more_soon), color = Dark, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Spacer(Modifier.size(8.dp))
        Text(stringResource(R.string.more_soon_desc), color = Muted, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

// ---------- Inicio ----------

@Composable
private fun HomeContent(vm: AppViewModel) {
    val context = LocalContext.current
    val d = vm.data
    val theme = d.theme
    val bg = Color(theme.bg)
    val onBg = onColor(bg)
    val drone = vm.activeDrone
    val type = drone?.type ?: DroneType.INCH_5
    val battery = drone?.battery ?: BatteryType.LIPO_4S
    val place = d.currentPlace

    val zone = remember(place.lat, place.lon) { FlightLogic.zoneFor(place.lat, place.lon) }
    val eval = remember(type, battery, vm.weather, zone) { FlightLogic.evaluate(type, battery, vm.weather, zone) }

    val clock = remember(vm.updatedAt, vm.loading) { LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) }
    val status = when {
        vm.loading -> stringResource(R.string.updating)
        vm.failed -> stringResource(R.string.offline)
        vm.updatedAt != null -> stringResource(R.string.updated_at, vm.updatedAt ?: "")
        else -> ""
    }
    val droneLine = if (drone != null) {
        stringResource(R.string.flying_with, drone.name, drone.type.label, drone.battery.label)
    } else {
        stringResource(R.string.flying_none)
    }

    val visible = d.widgets.filter { it.visible }

    Box(Modifier.fillMaxSize().background(bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Selector rápido de dron (los drones se gestionan en el Hangar).
                PillButton(
                    text = drone?.name ?: stringResource(R.string.drones),
                    icon = Icons.Filled.ArrowDropDown,
                    onClick = { vm.sheet = Sheet.DRONE_PICKER },
                    modifier = Modifier.widthIn(max = 165.dp)
                )
                PillButton(
                    text = if (place.isCurrentLocation) stringResource(R.string.my_location) else place.name,
                    icon = Icons.Filled.LocationOn,
                    onClick = { vm.sheet = Sheet.PLACE },
                    modifier = Modifier.widthIn(max = 165.dp)
                )
            }

            Row(
                Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (drone != null) {
                    DroneAvatar(drone, Modifier.size(68.dp))
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.today_clock, clock), color = onBg, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Text(droneLine, color = onBg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    if (status.isNotEmpty()) Text(status, color = onBg, fontSize = 12.sp)
                }
                Box(
                    Modifier.size(48.dp).clickable { vm.refresh() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.refresh), tint = onBg)
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(visible, key = { it.id }, span = { GridItemSpan(if (it.large) 2 else 1) }) { w ->
                    val info = eval.cards[w.id]
                    if (info != null) {
                        StatusCard(
                            title = stringResource(w.id.titleRes()),
                            value = msgText(info.value),
                            sub = msgText(info.sub),
                            label = msgText(info.label),
                            color = theme.statusColor(info.status),
                            large = w.large,
                            onClick = if (w.id == WidgetId.ZONE) {
                                { openUrl(context, ENAIRE_URL) }
                            } else null
                        )
                    }
                }
            }
        }

        RoundButton(
            Icons.Filled.Settings, stringResource(R.string.settings_cd), { vm.sheet = Sheet.SETTINGS },
            Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 20.dp)
        )
        RoundButton(
            Icons.Filled.Edit, stringResource(R.string.edit_widgets_cd), { vm.sheet = Sheet.WIDGETS },
            Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 20.dp)
        )
    }
}

private fun openUrl(context: android.content.Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Toast.makeText(context, context.getString(R.string.no_browser), Toast.LENGTH_SHORT).show()
    }
}
