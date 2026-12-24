package com.capy.launcher

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.gestures.detectDragGestures
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object C {
    val cream = Color(0xFFF7E8C9)
    val gold = Color(0xFFF5B934)
    val gold2 = Color(0xFFFFD668)
    val goldD = Color(0xFFB87C10)
    val mute = Color(0xFFB59C78)
    val bad = Color(0xFFE5735B)
    val sage = Color(0xFF9CC27C)
    val line = Color(0xFF473320)
    val cardTop = Color(0xFF2D2016)
    val cardBot = Color(0xFF241810)
    val bgTop = Color(0xFF3B2918)
    val bgBot = Color(0xFF140D08)
}

class Nav(val go: (String) -> Unit, val back: () -> Unit, val home: () -> Unit, val reset: (String) -> Unit)

fun Modifier.card(radius: Int = 18): Modifier {
    val s = RoundedCornerShape(radius.dp)
    return this.clip(s)
        .background(Brush.verticalGradient(listOf(C.cardTop, C.cardBot)))
        .border(1.5.dp, C.line, s)
}

@Composable
fun CapyBtn(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    fontSize: Int = 16,
    onClick: () -> Unit = {}
) {
    val shape = RoundedCornerShape(14.dp)
    val bg = if (primary) Brush.verticalGradient(listOf(C.gold2, C.gold))
    else Brush.verticalGradient(listOf(Color(0xFF5A4029), Color(0xFF3E2B1B)))
    Box(
        modifier
            .height(46.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .background(bg)
            .border(2.dp, if (primary) C.goldD else Color(0xFF6B4D30), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (primary) Color(0xFF2A1A08) else C.cream,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize.sp
        )
    }
}

@Composable
fun IconBtn(icon: ImageVector, desc: String, onClick: () -> Unit, size: Int = 44) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .size(size.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF5A4029), Color(0xFF3E2B1B))))
            .border(2.dp, Color(0xFF6B4D30), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, desc, tint = C.cream, modifier = Modifier.size((size * 0.5f).dp))
    }
}

@Composable
fun Chip(text: String, color: Color = C.gold) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun CapyField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(color = C.cream, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
        cursorBrush = SolidColor(C.gold),
        modifier = modifier.height(46.dp),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(Color(0xFF1C130C))
                    .border(2.dp, Color(0xFF4A3524), shape)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) Text(hint, color = C.mute, fontSize = 15.sp)
                inner()
            }
        }
    )
}

@Composable
fun Select(
    selected: String,
    options: List<String>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (o in options) {
            val on = o == selected
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier
                    .clip(shape)
                    .background(if (on) C.gold.copy(alpha = 0.18f) else Color(0xFF1C130C))
                    .border(2.dp, if (on) C.gold else Color(0xFF4A3524), shape)
                    .clickable { onPick(o) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(o, color = if (on) C.gold2 else C.cream, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun Label(text: String) {
    Text(text.uppercase(), color = C.mute, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
}

fun openUrl(ctx: android.content.Context, url: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
    }
}

@Composable
fun RailItem(label: String, icon: ImageVector, on: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (on) C.gold.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .width(76.dp)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, label, tint = if (on) C.gold2 else C.cream, modifier = Modifier.size(26.dp))
        Text(label, color = if (on) C.gold2 else C.cream, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Shell(
    active: String,
    title: String,
    sub: String,
    back: Boolean,
    nav: Nav,
    state: AppState,
    content: @Composable BoxScope.() -> Unit
) {
    val ctx = LocalContext.current
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.bgTop, C.bgBot)))) {
    SceneVar(kotlin.math.abs(title.hashCode()), 0.3f)
    Row(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .width(92.dp)
                .fillMaxHeight()
                .background(Color(0xFF1C130C))
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painterResource(com.movtery.zalithlauncher.R.drawable.capy_logo), "Capy Launcher",
                Modifier
                    .width(70.dp)
                    .height(48.dp)
                    .clickable { nav.home() },
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(8.dp))
            RailItem("Ana", Icons.Filled.Home, active == "home") { nav.home() }
            RailItem("Modlar", Icons.Filled.Build, active == "mods") { nav.go("mods") }
            RailItem("Discord", Icons.Filled.Email, false) { openUrl(ctx, "https://discord.com/app") }
            RailItem("Bilgi", Icons.Filled.Info, active == "info") { nav.go("info") }
            Spacer(Modifier.weight(1f))
            Image(
                painterResource(com.movtery.zalithlauncher.R.drawable.capy_head), "Kapibara",
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .border(2.dp, C.gold, CircleShape),
                contentScale = ContentScale.Crop
            )
        }
        Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                if (back) {
                    IconBtn(Icons.Filled.ArrowBack, "Geri", { nav.back() })
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(title, color = C.cream, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text(sub, color = C.mute, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF3A2A1B))
                        .border(2.dp, Color(0xFF5A4029), RoundedCornerShape(14.dp))
                        .clickable { nav.go("accounts") }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val acc = state.account
                    if (acc == null) {
                        Text("Hesap ekle", color = C.cream, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    } else {
                        val hb = androidx.compose.runtime.remember(acc, state.skinTick) { if (state.hasSkin(acc)) state.skinHead(acc) else null }
                        if (hb != null) {
                            Image(
                                hb.asImageBitmap(), null,
                                Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop, filterQuality = androidx.compose.ui.graphics.FilterQuality.None
                            )
                        } else {
                            Image(
                                painterResource(com.movtery.zalithlauncher.R.drawable.capy_head), null,
                                Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop
                            )
                        }
                        Column(
                            Modifier.padding(horizontal = 12.dp).widthIn(min = 64.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(acc, color = C.cream, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            Text("Cracked", color = Color(0xFF9A9A9A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(38.dp))   // isim tam ortada dursun diye sol kafayla dengelenir
                    }
                }
                Spacer(Modifier.width(10.dp))
                IconBtn(Icons.Filled.Settings, "Ayarlar", { nav.go("settings") })
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.weight(1f).fillMaxWidth(), content = content)
        }
    }
    }
}


/** Her ekran icin farkli gorunen arka plan: ayni resim, farkli yakinlik/yon/renk. */
@Composable
fun SceneVar(seed: Int, alpha: Float) {
    val v = seed % 6
    val zoom = listOf(1f, 1.7f, 1.35f, 2.1f, 1.55f, 1.9f)[v]
    val ax = listOf(0f, -1f, 1f, 0f, -0.7f, 0.9f)[v]
    val ay = listOf(0f, -0.6f, 0.9f, 1f, -1f, 0.2f)[v]
    val tint = listOf(
        Color(0x00000000), Color(0x40305020), Color(0x40203A55),
        Color(0x40603020), Color(0x40402060), Color(0x40205040)
    )[v]
    Box(Modifier.fillMaxSize()) {
        Image(
            painterResource(com.movtery.zalithlauncher.R.drawable.capy_scene), null,
            Modifier.fillMaxSize().alpha(alpha)
                .graphicsLayer(scaleX = if (v % 2 == 1) -zoom else zoom, scaleY = zoom),
            contentScale = ContentScale.Crop,
            alignment = androidx.compose.ui.BiasAlignment(ax, ay)
        )
        Box(Modifier.fillMaxSize().background(tint))
    }
}


/** Sag kenarda ince altin kaydirma cubugu (kaydirilabilir oldugunu gosterir). */
fun Modifier.vScrollbar(st: androidx.compose.foundation.ScrollState): Modifier = this.drawWithContent {
    drawContent()
    val max = st.maxValue
    if (max > 0) {
        val vh = size.height
        val th = (vh * vh / (vh + max)).coerceAtLeast(28f)
        val ty = (vh - th) * st.value / max
        drawRoundRect(
            Color(0xEEF2B93B),
            androidx.compose.ui.geometry.Offset(size.width - 8.dp.toPx(), ty),
            androidx.compose.ui.geometry.Size(5.dp.toPx(), th),
            androidx.compose.ui.geometry.CornerRadius(2.dp.toPx())
        )
    }
}


/** Liste icin surukleyip kaydirilabilen kalin kaydirma cubugu (sag kenar). */
@Composable
fun ListScrollbar(state: androidx.compose.foundation.lazy.LazyListState, modifier: Modifier = Modifier) {
    val info = state.layoutInfo
    val total = info.totalItemsCount
    if (total < 2) return
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val dens = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.width(20.dp).fillMaxHeight()) {
        val h = constraints.maxHeight.toFloat()
        val visible = info.visibleItemsInfo.size.coerceAtLeast(1)
        val thumbH = (h * visible / total).coerceIn(70f, h)
        val frac = (state.firstVisibleItemIndex.toFloat() / (total - visible).coerceAtLeast(1)).coerceIn(0f, 1f)
        val top = (h - thumbH) * frac
        Box(
            Modifier.fillMaxSize().pointerInput(total) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val f = (change.position.y / h).coerceIn(0f, 1f)
                    scope.launch { state.scrollToItem((f * (total - 1)).toInt()) }
                }
            }
        ) {
            Box(Modifier.align(Alignment.Center).width(6.dp).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(Color(0x33FFFFFF)))
            Box(
                Modifier.align(Alignment.TopCenter)
                    .offset(y = with(dens) { top.toDp() })
                    .width(12.dp).height(with(dens) { thumbH.toDp() })
                    .clip(RoundedCornerShape(6.dp)).background(Color(0xFFF2B93B))
            )
        }
    }
}
