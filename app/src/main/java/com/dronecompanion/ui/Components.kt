package com.dronecompanion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dronecompanion.model.Status
import com.dronecompanion.model.ThemeColors

val Dark = Color(0xFF1F1F1F)
val Muted = Color(0xFF5A5A5A)
val Light = Color(0xFFF2F2F2)
val Line = Color(0xFFD0D0D0)

/** Color de texto (blanco u oscuro) con mejor contraste sobre [c]. */
fun onColor(c: Color): Color {
    val l = c.luminance()
    val white = 1.05f / (l + 0.05f)
    val dark = (l + 0.05f) / 0.06f
    return if (white >= dark) Color.White else Color(0xFF1A1A1A)
}

fun ThemeColors.statusColor(s: Status): Color = when (s) {
    Status.OK -> Color(ok)
    Status.CAUTION -> Color(caution)
    Status.NO -> Color(no)
}

/** Relieve estilo Kahoot: una sombra plana oscura debajo. */
fun Modifier.relief(shape: Shape, depth: Dp = 5.dp): Modifier =
    this.background(Color.Black.copy(alpha = 0.28f), shape).padding(bottom = depth)

@Composable
fun PillButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Box(modifier.relief(shape, 4.dp)) {
        Row(
            Modifier
                .heightIn(min = 44.dp)
                .clip(shape)
                .background(Color.White)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = Dark, modifier = Modifier.size(20.dp))
            Text(text, color = Dark, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun RoundButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.relief(CircleShape)) {
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(Color.White).clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = description, tint = Dark, modifier = Modifier.size(26.dp))
        }
    }
}

@Composable
fun PrimaryButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Box(modifier.fillMaxWidth().relief(shape, 4.dp)) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(shape).background(color).clickable(onClick = onClick).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text, color = onColor(color), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        }
    }
}

/** Tarjeta de semáforo: color sólido según estado, valor grande y etiqueta en texto.  */
@Composable
fun StatusCard(
    title: String,
    value: String,
    sub: String,
    label: String,
    color: Color,
    large: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val fg = onColor(color)
    val shape = RoundedCornerShape(12.dp)
    val pill = if (fg == Color.White) Color.Black.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.12f)
    Box(modifier.relief(shape)) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (large) 120.dp else 148.dp)
                .clip(shape)
                .background(color)
                .let { if (onClick != null) it.clickable(onClick = onClick) else it }
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(title, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Column(Modifier.padding(vertical = 6.dp)) {
                Text(value, color = fg, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 29.sp)
                Text(sub, color = fg, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 4.dp))
            }
            Box(Modifier.clip(RoundedCornerShape(50)).background(pill).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
