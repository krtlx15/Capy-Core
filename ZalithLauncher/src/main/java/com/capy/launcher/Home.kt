package com.capy.launcher

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun toast(ctx: android.content.Context, msg: String) {
    Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
}

@Composable
fun Tile(title: String, desc: String, emoji: String, chip: String?, modifier: Modifier, onClick: (() -> Unit)?) {
    Box(
        modifier
            .card(22)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(10.dp)
    ) {
        if (chip != null) Box(Modifier.align(Alignment.TopEnd)) { Chip(chip) }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(50)).background(C.gold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) { Text(emoji, fontSize = 22.sp) }
            Spacer(Modifier.height(6.dp))
            Text(title, color = C.cream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(desc, color = C.mute, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
fun HomeScreen(st: AppState, nav: Nav) {
    var open by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    // ilk acilista hazir bir Vanilla 1.12.2 kurulur (indirmesi kisa)
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1500)
        if (!st.getB("default_done", false) && !CapyInstall.autoTried) {
            val hasAny = withContext(Dispatchers.IO) {
                java.io.File(com.movtery.zalithlauncher.game.path.getVersionsHome()).listFiles()
                    ?.any { java.io.File(it, it.name + ".json").exists() } == true
            }
            if (hasAny) st.setB("default_done", true)
            else if (!CapyInstall.busy() && CapyInstall.error == null) {
                CapyInstall.autoTried = true
                CapyInstall.start(ctx, "1.12.2", "1.12.2", "Vanilla")
            }
        }
    }
    val installing = CapyInstall.busy()
    val rot by animateFloatAsState(if (open) 180f else 0f, tween(300), label = "rot")
    val cur = st.cur()
    Shell("home", "Merhaba, kaşif!", "Bugün hangi dünyaya gidiyoruz?", false, nav, st) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().weight(1f).card(24)) {
                Image(
                    painterResource(com.movtery.zalithlauncher.R.drawable.capy_scene), null,
                    Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.7f),
                    contentScale = ContentScale.Crop, alignment = Alignment.CenterEnd
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(listOf(C.cardTop, C.cardTop.copy(alpha = 0.85f), Color.Transparent))
                    )
                )
                Column(Modifier.align(Alignment.CenterStart).offset(y = 46.dp).padding(26.dp)) {
                    Chip(if (installing) "KURULUYOR…" else if (CapyInstall.error != null) "KURULAMADI" else "SEÇİLİ SÜRÜM")
                    Spacer(Modifier.height(6.dp))
                    val title = if (st.instances.isEmpty() && (installing || CapyInstall.error != null)) CapyInstall.currentName else cur.name
                    Text(title, color = C.cream, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text("Minecraft Java Edition", color = C.mute, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val none = st.instances.isEmpty()
                        CapyBtn(
                            if (!none) "▶  OYNA" else if (installing || CapyInstall.error != null) "Durumu gör" else "+  Kur",
                            Modifier.width(200.dp).height(58.dp), primary = true, fontSize = if (none) 18 else 22
                        ) {
                            if (none && installing) CapyInstall.panelOpen = true
                            else nav.go(if (none) "newinstance" else "loading")
                        }
                        Spacer(Modifier.width(12.dp))
                        Row(
                            Modifier.card(18).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (st.instances.isNotEmpty()) {
                                LoaderIcon(cur.loader, 42)
                                Spacer(Modifier.width(8.dp))
                            }
                            Column(Modifier.width(170.dp)) {
                                Text(cur.name, color = C.cream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                Text("Seçili instance", color = C.mute, fontSize = 12.sp)
                            }
                            Box {
                                Box(Modifier.graphicsLayer { rotationZ = rot }) {
                                    IconBtn(Icons.Filled.KeyboardArrowDown, "Instance listesi", { open = !open }, 42)
                                }
                                DropdownMenu(
                                    expanded = open,
                                    onDismissRequest = { open = false },
                                    modifier = Modifier.background(Color(0xFF2D2016)).width(260.dp)
                                ) {
                                    for ((i, ins) in st.instances.withIndex()) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    (if (i == st.selected) "✓  " else "     ") + ins.name,
                                                    color = if (i == st.selected) C.gold2 else C.cream,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            onClick = {
                                                st.select(i)
                                                open = false
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("+  Yeni instance", color = C.gold, fontWeight = FontWeight.ExtraBold) },
                                        onClick = {
                                            open = false
                                            nav.go("newinstance")
                                        }
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            IconBtn(Icons.Filled.Edit, "Instance ayarları", { nav.go("instance") }, 42)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().weight(0.64f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tile("Kontrol Şeması", "Tuşlarını ekrana yerleştir", "🎮", null, Modifier.weight(1f).fillMaxHeight()) { nav.go("control") }
                Tile("Launcher Mesajı", "Duyurular burada görünecek", "✉", "Yakında", Modifier.weight(1f).fillMaxHeight(), null)
                Tile("Dosyalarım", "Modlar, dünyalar, görseller", "📁", null, Modifier.weight(1f).fillMaxHeight()) { nav.go("files") }
            }
        }
    }
}

@Composable
fun LoaderIcon(name: String, size: Int) {
    val shape = RoundedCornerShape((size / 6).dp)
    val res = when (name) {
        "NeoForge" -> com.movtery.zalithlauncher.R.drawable.loader_neoforge
        "OptiFine" -> com.movtery.zalithlauncher.R.drawable.loader_optifine
        "Fabric" -> com.movtery.zalithlauncher.R.drawable.loader_fabric
        "Quilt" -> com.movtery.zalithlauncher.R.drawable.loader_quilt
        "Forge" -> com.movtery.zalithlauncher.R.drawable.loader_forge
        else -> com.movtery.zalithlauncher.R.drawable.loader_vanilla
    }
    androidx.compose.foundation.Image(
        painter = androidx.compose.ui.res.painterResource(res),
        contentDescription = name,
        modifier = Modifier.size(size.dp).clip(shape)
    )
}

@Composable
fun NewInstanceScreen(st: AppState, nav: Nav) {
    val ctx = LocalContext.current
    var loader by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf("Release") }
    var ver by remember { mutableStateOf("") }
    var q by remember { mutableStateOf("") }
    var iname by remember { mutableStateOf("") }
    var all by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var vErr by remember { mutableStateOf(false) }
    BackHandler(enabled = loader != null) { loader = null }
    var retry by remember { mutableStateOf(0) }
    LaunchedEffect(retry) {
        vErr = false
        try {
            val live = withContext(Dispatchers.IO) { Modrinth.mcVersions() }
            all = live
            st.setS("mcv_cache", live.joinToString(",") { it.first + ":" + it.second })
        } catch (e: Exception) {
            vErr = true
            val c = st.getS("mcv_cache", "")
            all = if (c.isNotBlank()) {
                c.split(",").mapNotNull { p -> p.split(":").let { if (it.size == 2) Pair(it[0], it[1]) else null } }
            } else {
                val rel = listOf(
                    "1.21.11", "1.21.10", "1.21.9", "1.21.8", "1.21.7", "1.21.6", "1.21.5", "1.21.4", "1.21.3", "1.21.2", "1.21.1", "1.21",
                    "1.20.6", "1.20.5", "1.20.4", "1.20.3", "1.20.2", "1.20.1", "1.20",
                    "1.19.4", "1.19.3", "1.19.2", "1.19.1", "1.19",
                    "1.18.2", "1.18.1", "1.18",
                    "1.17.1", "1.17",
                    "1.16.5", "1.16.4", "1.16.3", "1.16.2", "1.16.1", "1.16",
                    "1.15.2", "1.15.1", "1.15", "1.14.4", "1.14.3", "1.14.2", "1.14.1", "1.14",
                    "1.13.2", "1.13.1", "1.13", "1.12.2", "1.12.1", "1.12", "1.11.2", "1.11", "1.10.2", "1.10",
                    "1.9.4", "1.9", "1.8.9", "1.8.8", "1.8", "1.7.10", "1.7.2", "1.6.4", "1.5.2", "1.4.7", "1.3.2", "1.2.5", "1.1", "1.0"
                )
                rel.map { Pair(it, "release") }
            }
        }
        val first = all.firstOrNull { it.second == "release" }
        if (first != null && ver.isBlank()) ver = first.first
    }
    val loaders = listOf("Vanilla", "OptiFine", "Fabric", "Quilt", "Forge", "NeoForge")
    val type = when (tab) {
        "Release" -> "release"
        "Snapshot" -> "snapshot"
        "Beta" -> "old_beta"
        else -> "old_alpha"
    }
    Shell("", "Yeni instance", "Yükleyici ve sürüm seç", true, nav, st) {
        val l = loader
        if (l == null) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Ne kurmak istiyorsun?", color = C.mute, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                for (row in loaders.chunked(3)) {
                    Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        for (n in row) {
                            Column(
                                Modifier.weight(1f).fillMaxHeight().card(16).clickable { loader = n }.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                LoaderIcon(n, 42)
                                Spacer(Modifier.height(8.dp))
                                Text(n, color = C.cream, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                                Text(if (n in setOf("Fabric", "Quilt", "Forge", "NeoForge")) "Modlu" else "Düz", color = C.mute, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().card(18).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Select(tab, listOf("Release", "Snapshot", "Beta", "Alpha"), { tab = it })
                    }
                    CapyField(q, { q = it }, "Sürüm ara (örn. 1.20)", Modifier.fillMaxWidth())
                    val list = all.filter { it.second == type && it.first.contains(q, ignoreCase = true) }
                    if (all.isEmpty()) Text("Sürümler yükleniyor…", color = C.mute, fontSize = 13.sp)
                    LazyVerticalGrid(
                        GridCells.Fixed(4), Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        gridItems(list) { p ->
                            val v = p.first
                            val on = v == ver
                            val sh = RoundedCornerShape(10.dp)
                            Box(
                                Modifier.fillMaxWidth().clip(sh)
                                    .background(if (on) C.gold.copy(alpha = 0.2f) else Color(0xFF1C130C))
                                    .border(2.dp, if (on) C.gold else Color(0xFF4A3524), sh)
                                    .clickable { ver = v }.padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(v, color = if (on) C.gold2 else C.cream, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            }
                        }
                    }
                    if (vErr) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("İnternet yok: kayıtlı liste gösteriliyor.", color = C.bad, fontSize = 11.sp, modifier = Modifier.weight(1f))
                            CapyBtn("Yenile", fontSize = 12) { retry++ }
                        }
                    }
                }
                Column(
                    Modifier.width(230.dp).fillMaxHeight().card(18).verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LoaderIcon(l, 30)
                        Spacer(Modifier.width(8.dp))
                        Text(l + " " + ver, color = C.gold2, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("İsim (istersen yaz)", color = C.cream, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    CapyField(iname, { iname = it.take(24) }, l + " " + ver, Modifier.fillMaxWidth())
                    val free = ver.isNotBlank() && !CapyInstall.busy()
                    CapyBtn("Kur", Modifier.fillMaxWidth(), primary = true, enabled = free, fontSize = 16) {
                        CapyInstall.start(ctx, iname.ifBlank { l + " " + ver }, ver, l)
                        nav.home()
                    }
                    CapyBtn("Kur ve oyna", Modifier.fillMaxWidth(), enabled = free, fontSize = 15) {
                        CapyInstall.start(ctx, iname.ifBlank { l + " " + ver }, ver, l, play = true)
                        nav.home()
                    }
                    if (CapyInstall.busy()) Text("Başka bir kurulum sürüyor, bitmesini bekle.", color = C.mute, fontSize = 12.sp)
                    CapyBtn("Geri", Modifier.fillMaxWidth(), fontSize = 14) { loader = null }
                }
            }
        }
    }
}


/** Sag ustteki indirme tusu: kurulum surerken gorunur. */
@Composable
fun InstallButton() {
    val inst = CapyInstall.installer
    var label = "⬇  İndiriliyor"
    if (inst != null) {
        val tasks by inst.tasksFlow.collectAsState()
        var done = 0
        for (t in tasks) {
            val stage by t.task.stage.collectAsState()
            if (stage == com.movtery.zalithlauncher.coroutine.TaskStage.COMPLETED) done++
        }
        if (tasks.isNotEmpty()) label = "⬇  " + done + "/" + tasks.size
    }
    CapyBtn(label, primary = true, fontSize = 14) { CapyInstall.panelOpen = !CapyInstall.panelOpen }
}

/** Sagdan acilan gorev listesi; arkadaki ekran kullanilmaya devam eder. */
@Composable
fun InstallDrawer(modifier: Modifier) {
    BackHandler { CapyInstall.panelOpen = false }
    val inst = CapyInstall.installer
    Column(
        modifier.width(320.dp).fillMaxHeight().card(18).clickable(enabled = true, onClick = {}).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Görev ilerliyor", color = C.gold2, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Text(CapyInstall.currentName, color = C.mute, fontSize = 12.sp, maxLines = 1)
            }
            CapyBtn("✕", fontSize = 14) { CapyInstall.panelOpen = false }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (inst == null) {
                Text("Sürüm bilgisi alınıyor…", color = C.mute, fontSize = 13.sp)
            } else {
                val tasks by inst.tasksFlow.collectAsState()
                for (t in tasks) {
                    val stage by t.task.stage.collectAsState()
                    val pr by t.task.progress.collectAsState()
                    val running = stage == com.movtery.zalithlauncher.coroutine.TaskStage.RUNNING
                    val done = stage == com.movtery.zalithlauncher.coroutine.TaskStage.COMPLETED
                    Column {
                        Text(
                            (if (done) "✓  " else if (running) "…  " else "•  ") +
                                com.movtery.zalithlauncher.ui.resolveAndroidString(t.title).text +
                                (if (running && pr >= 0f) "  %" + (pr * 100).toInt() else ""),
                            color = if (running) C.cream else if (done) C.sage else C.mute,
                            fontSize = 13.sp, fontWeight = FontWeight.Bold
                        )
                        if (running && pr >= 0f) Box(
                            Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)).background(Color(0xFF1C130C))
                        ) {
                            Box(Modifier.fillMaxWidth(pr.coerceIn(0f, 1f)).height(5.dp).background(C.gold))
                        }
                    }
                }
            }
        }
        CapyBtn("İptal et", Modifier.fillMaxWidth(), fontSize = 14) {
            CapyInstall.cancel()
            CapyInstall.panelOpen = false
        }
    }
}
