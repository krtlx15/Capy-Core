package com.capy.launcher

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.activity.compose.BackHandler
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// ---------------- MODLAR (Modrinth) ----------------
val ICON_CACHE = android.util.LruCache<String, Bitmap>(80)

@Composable
fun NetIcon(url: String, size: Int) {
    val cdir = LocalContext.current.cacheDir
    val bmp by produceState<Bitmap?>(ICON_CACHE.get(url), url) {
        if (url.isBlank()) {
            value = null
        } else if (ICON_CACHE.get(url) != null) {
            value = ICON_CACHE.get(url)
        } else {
            val b = withContext(Dispatchers.IO) { Modrinth.icon(url, cdir) }
            if (b != null) ICON_CACHE.put(url, b)
            value = b
        }
    }
    val b = bmp
    if (b != null) {
        Image(
            b.asImageBitmap(), null,
            Modifier.size(size.dp).clip(RoundedCornerShape(12.dp)),
            contentScale = ContentScale.Crop
        )
    } else Box(Modifier.size(size.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF3A2A1B)))
}

fun loaderName(x: String): String = when (x) {
    "fabric" -> "Fabric"; "quilt" -> "Quilt"; "forge" -> "Forge"; "neoforge" -> "NeoForge"
    "optifine" -> "OptiFine"; "iris" -> "Iris"; "vanilla" -> "Vanilla"; "canvas" -> "Canvas"
    "liteloader" -> "LiteLoader"; "rift" -> "Rift"; "modloader" -> "ModLoader"; "minecraft" -> "Minecraft"
    "bukkit" -> "Bukkit"; "spigot" -> "Spigot"; "paper" -> "Paper"; "purpur" -> "Purpur"; "sponge" -> "Sponge"
    "folia" -> "Folia"; "datapack" -> "Datapack"; "velocity" -> "Velocity"; "bungeecord" -> "BungeeCord"; "waterfall" -> "Waterfall"
    else -> x.replaceFirstChar { it.uppercase() }
}

class PickState(val hit: Hit, val vers: List<Modrinth.Ver>)

@Composable
fun ModsScreen(st: AppState, nav: Nav) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cur = st.cur()
    val modded = cur.loader in listOf("Fabric", "Quilt", "Forge", "NeoForge")
    var tab by remember { mutableStateOf("Mod") }
    var q by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf(0) }
    var loaderSel by remember { mutableStateOf("Hepsi") }
    var mcSel by remember { mutableStateOf(cur.version) }
    var mcAll by remember { mutableStateOf(true) }
    var verOpen by remember { mutableStateOf(false) }
    val cache = remember { HashMap<String, List<Hit>>() }
    var mcList by remember { mutableStateOf<List<String>>(emptyList()) }
    var toInst by remember { mutableStateOf(true) }
    var results by remember { mutableStateOf<List<Hit>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val status = remember { mutableStateMapOf<String, String>() }
    var detailHit by remember { mutableStateOf<Hit?>(null) }
    var pick by remember { mutableStateOf<PickState?>(null) }
    var lastMs by remember { mutableStateOf(0L) }
    var lastDl by remember { mutableStateOf("") }
    val filtScroll = rememberScrollState()
    val type = when (tab) {
        "Mod" -> "mod"
        "Kaynak paketi" -> "resourcepack"
        else -> "shader"
    }
    val sub = when (tab) {
        "Mod" -> "mods"
        "Kaynak paketi" -> "resourcepacks"
        else -> "shaderpacks"
    }
    val loader: String? = if (tab == "Mod" && loaderSel != "Hepsi") loaderSel.lowercase() else null
    val canInst = tab != "Mod" || modded
    val ver = if (mcAll) "" else mcSel
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val n = st.importFile(uri, sub)
                toast(ctx, "Kuruldu: $n")
            } catch (e: Exception) {
                toast(ctx, "Kurulamadı: " + e.message)
            }
        }
    }
    suspend fun doDownload(v: Modrinth.Ver, hitId: String = ""): String = withContext(Dispatchers.IO) {
        if (v.url.isBlank()) throw RuntimeException("Bu dosya dışarıdan indirmeye kapalı")
        val tmp = File(ctx.cacheDir, v.filename)
        val t0 = System.currentTimeMillis()
        Modrinth.fetchTo(v.url, tmp) { pr -> if (hitId.isNotBlank()) status[hitId] = "İniyor %" + pr }
        val sec = ((System.currentTimeMillis() - t0) / 100) / 10.0
        lastDl = sec.toString() + " sn, " + (tmp.length() / 1024) + " KB"
        val w = st.saveToDownloads(tmp, v.filename)
        if (toInst && canInst) {
            val dir = File(st.instanceDir(cur.name), sub)
            dir.mkdirs()
            tmp.copyTo(File(dir, v.filename), true)
        }
        tmp.delete()
        w
    }
    LaunchedEffect(Unit) {
        try {
            val rel = Regex("^\\d+\\.\\d+(\\.\\d+)?$")
            val live = withContext(Dispatchers.IO) { Modrinth.mcVersions() }
            st.setS("mcv_cache", live.joinToString(",") { it.first + ":" + it.second })
            mcList = live.filter { it.second == "release" && rel.matches(it.first) }.map { it.first }
        } catch (e: Exception) {
            val rel = Regex("^\\d+\\.\\d+(\\.\\d+)?$")
            val c = st.getS("mcv_cache", "")
            val fromCache = c.split(",").mapNotNull { x -> x.split(":").let { if (it.size == 2 && it[1] == "release" && rel.matches(it[0])) it[0] else null } }
            mcList = if (fromCache.isNotEmpty()) fromCache else listOf(
                "1.21.11", "1.21.8", "1.21.4", "1.21.1", "1.20.6", "1.20.4", "1.20.1", "1.19.4", "1.19.2", "1.18.2", "1.17.1", "1.16.5", "1.15.2", "1.14.4", "1.12.2", "1.8.9"
            )
        }
    }
    val inflight = remember { HashSet<String>() }
    fun keyFor(t: String, l2: String?) = t + "|" + ver + "|" + (l2 ?: "") + "|"
    fun prefetch() {
        for (t in listOf("mod", "resourcepack", "shader")) {
            val l2: String? = if (t == "mod" && loaderSel != "Hepsi") loaderSel.lowercase() else null
            val k2 = keyFor(t, l2)
            if (cache[k2] != null || !inflight.add(k2)) continue
            val v2 = ver
            scope.launch {
                try {
                    val disk = withContext(Dispatchers.IO) { Modrinth.loadHits(ctx.cacheDir, k2) }
                    if (disk != null) cache[k2] = disk
                    val r = withContext(Dispatchers.IO) { Modrinth.search("", t, v2, l2) }
                    cache[k2] = r
                    withContext(Dispatchers.IO) { Modrinth.saveHits(ctx.cacheDir, k2, r) }
                } catch (e: Exception) {
                }
                inflight.remove(k2)
            }
        }
    }
    LaunchedEffect(tab, trigger, loaderSel, ver, q) {
        if (q.isNotBlank()) kotlinx.coroutines.delay(450)   // yazarken her harfte arama yapma
        val ck = type + "|" + ver + "|" + (loader ?: "") + "|" + q
        val fromMem = cache[ck] != null
        var shown = cache[ck]
        if (shown == null) {
            // diskteki eski kayit varsa hemen goster, arkada yeniler
            shown = withContext(Dispatchers.IO) { Modrinth.loadHits(ctx.cacheDir, ck) }
        }
        err = null
        if (shown != null) {
            results = shown
            loading = false
        } else {
            results = emptyList()
            loading = true
        }
        if (!fromMem) {
            try {
                val t0 = System.currentTimeMillis()
                val r = withContext(Dispatchers.IO) { Modrinth.search(q, type, ver, loader) }
                lastMs = System.currentTimeMillis() - t0
                cache[ck] = r
                results = r
                withContext(Dispatchers.IO) { Modrinth.saveHits(ctx.cacheDir, ck, r) }
            } catch (e: Exception) {
                if (shown == null) {
                    results = emptyList()
                    err = "Bağlanılamadı. İnternetini kontrol et."
                }
            }
        }
        loading = false
        if (err == null && q.isBlank()) prefetch()
    }
    Shell("mods", "Modlar", "İndirilenler/CapyLauncher klasörüne iner", false, nav, st) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // SOL: arama + sonuclar
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CapyField(q, { q = it }, "Ara", Modifier.weight(1f))
                    CapyBtn("Ara", primary = true, fontSize = 14) { trigger++ }
                }
                if (tab == "Mod" && !modded) Text(cur.loader + " instance'ında mod çalışmaz. Sağdan Fabric/Forge instance'ı seç.", color = C.bad, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (loading) Text("Yükleniyor…", color = C.mute, fontSize = 13.sp)
                if (err != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(err ?: "", color = C.bad, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        CapyBtn("Tekrar dene", fontSize = 12) { trigger++ }
                    }
                }
                if (!loading && err == null && results.isEmpty()) Text("Sonuç yok.", color = C.mute, fontSize = 13.sp)
                if (lastMs > 0) Text("Modrinth yanıt süresi: " + (lastMs / 100) / 10.0 + " sn" + (if (lastDl.isNotBlank()) "  ·  Son indirme: " + lastDl else ""), color = C.mute, fontSize = 10.sp)
                val listState = rememberLazyListState()
                Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(end = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(results) { h ->
                        Row(Modifier.fillMaxWidth().card(14).clickable { detailHit = h }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            NetIcon(h.icon, 46)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(h.title, color = C.cream, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                Text(h.desc, color = C.mute, fontSize = 11.sp, maxLines = 2)
                                Text("⬇ " + h.downloads, color = C.gold2, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(8.dp))
                            val s = status[h.id]
                            CapyBtn(s ?: "İndir", Modifier.width(88.dp), primary = s == null, enabled = s == null || s.startsWith("Hata") || s.startsWith("✓"), fontSize = 13) {
                                status[h.id] = "Bakılıyor…"
                                scope.launch {
                                    try {
                                        val list = withContext(Dispatchers.IO) { Modrinth.versions(h.id, ver, loader) }
                                        if (list.isEmpty()) throw RuntimeException("Bu filtreye uygun dosya yok")
                                        val filtered = ver.isNotBlank() && (tab != "Mod" || loader != null)
                                        if (filtered && list[0].deps.isEmpty()) {
                                            status[h.id] = "İniyor…"
                                            val where = doDownload(list[0], h.id)
                                            status[h.id] = "✓ Tamam"
                                            toast(ctx, "İndirildi: " + where + (if (toInst && canInst) " (instance'a da kuruldu)" else ""))
                                        } else {
                                            status.remove(h.id)
                                            pick = PickState(h, list)
                                        }
                                    } catch (e: Exception) {
                                        status[h.id] = "Hata"
                                        toast(ctx, "İndirilemedi: " + e.message)
                                    }
                                }
                            }
                        }
                    }
                }
                ListScrollbar(listState, Modifier.align(Alignment.CenterEnd))
                }
            }
            // SAG: filtreler
            Column(
                Modifier.width(250.dp).fillMaxHeight().card(16).vScrollbar(filtScroll).verticalScroll(filtScroll).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Filtre", color = C.gold2, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Label("Tür")
                for (t in listOf("Mod", "Kaynak paketi", "Shader")) {
                    val on = t == tab
                    val sh = RoundedCornerShape(10.dp)
                    Box(
                        Modifier.fillMaxWidth().clip(sh)
                            .background(if (on) C.gold.copy(alpha = 0.2f) else Color(0xFF1C130C))
                            .border(2.dp, if (on) C.gold else Color(0xFF4A3524), sh)
                            .clickable { tab = t }.padding(vertical = 5.dp, horizontal = 10.dp)
                    ) { Text(t, color = if (on) C.gold2 else C.cream, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
                if (tab == "Mod") {
                    Label("Yükleyici")
                    for (row in listOf("Hepsi", "Fabric", "Quilt", "Forge", "NeoForge").chunked(3)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (l in row) {
                                val on = l == loaderSel
                                val sh = RoundedCornerShape(10.dp)
                                Box(
                                    Modifier.clip(sh)
                                        .background(if (on) C.gold.copy(alpha = 0.2f) else Color(0xFF1C130C))
                                        .border(2.dp, if (on) C.gold else Color(0xFF4A3524), sh)
                                        .clickable { loaderSel = l }.padding(horizontal = 8.dp, vertical = 6.dp)
                                ) { Text(l, color = if (on) C.gold2 else C.cream, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                            }
                        }
                    }
                }
                Label("Minecraft sürümü")
                CapyBtn((if (mcAll) "Hepsi" else mcSel) + "  ▾", Modifier.fillMaxWidth(), fontSize = 14) { verOpen = true }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = toInst && canInst, onCheckedChange = { if (canInst) toInst = it }, enabled = canInst)
                    Spacer(Modifier.width(8.dp))
                    Text("Instance'a da kur: " + cur.name, color = C.cream, fontSize = 11.sp, maxLines = 2, modifier = Modifier.weight(1f))
                }
                CapyBtn("Dosyadan kur", Modifier.fillMaxWidth(), fontSize = 13) { picker.launch(arrayOf("*/*")) }
                CapyBtn("Dosyalarım", Modifier.fillMaxWidth(), fontSize = 13) { nav.go("files") }
            }
        }
    }

    if (verOpen) {
        val vlist = (listOf(cur.version) + mcList).distinct()
        AlertDialog(
            onDismissRequest = { verOpen = false },
            containerColor = Color(0xFF2D2016),
            title = { Text("Minecraft sürümü", color = C.cream, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (v in listOf("Hepsi") + vlist) {
                        val on = if (v == "Hepsi") mcAll else (!mcAll && v == mcSel)
                        Text(
                            (if (on) "✓  " else "     ") + v,
                            color = if (on) C.gold2 else C.cream, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(if (on) C.gold.copy(alpha = 0.15f) else Color(0xFF1C130C))
                                .clickable {
                                    if (v == "Hepsi") mcAll = true else { mcAll = false; mcSel = v }
                                    verOpen = false
                                }.padding(horizontal = 14.dp, vertical = 11.dp)
                        )
                    }
                }
            },
            confirmButton = { CapyBtn("Kapat", primary = true) { verOpen = false } }
        )
    }

    val pk = pick
    if (pk != null) {
        val isMod = tab == "Mod"
        val known = listOf("fabric", "quilt", "forge", "neoforge")
        var mcPick by remember(pk.hit.id) { mutableStateOf(ver) }
        var ldPick by remember(pk.hit.id) { mutableStateOf(loader ?: "") }
        var idx by remember(pk.hit.id) { mutableStateOf(0) }
        var withDeps by remember(pk.hit.id) { mutableStateOf(true) }
        var busy by remember(pk.hit.id) { mutableStateOf(false) }
        val mcOptions = pk.vers.flatMap { it.mc }.distinct().sortedBy { x -> mcList.indexOf(x).let { if (it < 0) 9999 else it } }
        val ldOptions = pk.vers.filter { mcPick.isBlank() || mcPick in it.mc }.flatMap { it.loaders }.distinct()
        val ldEff = ldPick.ifBlank { if (ldOptions.size == 1) ldOptions[0] else "" }
        val stage = if (mcPick.isBlank()) 0 else if (ldEff.isBlank() && ldOptions.size > 1) 1 else 2
        val files = pk.vers.filter { mcPick.isBlank() || mcPick in it.mc }.filter { ldEff.isBlank() || ldEff in it.loaders }
        val sv = if (stage == 2 && files.isNotEmpty()) files[idx.coerceIn(0, files.size - 1)] else null
        var deps by remember(pk.hit.id, sv?.url) { mutableStateOf<List<Hit>?>(null) }
        LaunchedEffect(pk.hit.id, sv?.url) {
            deps = if (sv == null) null else try { withContext(Dispatchers.IO) { Modrinth.projects(sv.deps.distinct()) } } catch (e: Exception) { emptyList() }
        }
        AlertDialog(
            onDismissRequest = { if (!busy) pick = null },
            containerColor = Color(0xFF2D2016),
            title = {
                Column {
                    Text(pk.hit.title, color = C.cream, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text(
                        when (stage) { 0 -> "1/3  Minecraft sürümünü seç"; 1 -> "2/3  Platformu seç (" + mcPick + ")"; else -> "3/3  Dosyayı seç  ·  " + mcPick + (if (ldEff.isNotBlank() && ldEff != "minecraft") " · " + loaderName(ldEff) else "") },
                        color = C.gold2, fontSize = 12.sp, fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (stage == 0) {
                        for (x in mcOptions) {
                            Text(
                                x, color = C.cream, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF1C130C))
                                    .clickable { mcPick = x; idx = 0 }.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    } else if (stage == 1) {
                        for (x in ldOptions) {
                            Text(
                                loaderName(x), color = C.cream, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF1C130C))
                                    .clickable { ldPick = x; idx = 0 }.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    } else {
                        val dl = deps
                        if (dl != null && dl.isNotEmpty()) {
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(C.gold.copy(alpha = 0.12f)).padding(10.dp)) {
                                Text("Bu mod için gerekli kütüphane:", color = C.gold2, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                for (d in dl) Text("• " + d.title, color = C.cream, fontSize = 13.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(checked = withDeps, onCheckedChange = { withDeps = it })
                                    Spacer(Modifier.width(8.dp))
                                    Text("Bunları da indir", color = C.cream, fontSize = 13.sp)
                                }
                            }
                        }
                        if (files.isEmpty()) Text("Bu seçime uygun dosya yok.", color = C.bad, fontSize = 13.sp)
                        for ((i, v) in files.take(40).withIndex()) {
                            val on = i == idx
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .background(if (on) C.gold.copy(alpha = 0.15f) else Color(0xFF1C130C))
                                    .border(1.dp, if (on) C.gold else Color(0xFF4A3524), RoundedCornerShape(10.dp))
                                    .clickable { idx = i }.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text((if (on) "✓ " else "") + v.number.ifBlank { v.name }, color = if (on) C.gold2 else C.cream, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                Text(v.filename, color = C.mute, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (stage == 2) {
                    CapyBtn(if (busy) "İniyor…" else "İndir", primary = true, enabled = !busy && sv != null) {
                        val chosen = sv
                        if (chosen != null) {
                            busy = true
                            val hitId = pk.hit.id
                            scope.launch {
                                try {
                                    status[hitId] = "İniyor…"
                                    var count = 1
                                    doDownload(chosen, hitId)
                                    if (withDeps) {
                                        val ld: String? = ldEff.ifBlank { null }
                                        for (d in (deps ?: emptyList())) {
                                            try {
                                                val dv = withContext(Dispatchers.IO) { Modrinth.versions(d.id, mcPick, ld) }
                                                if (dv.isNotEmpty()) { doDownload(dv[0]); count++ }
                                            } catch (e: Exception) { }
                                        }
                                    }
                                    status[hitId] = "✓ Tamam"
                                    toast(ctx, "İndirildi: " + count + " dosya (İndirilenler/CapyLauncher)")
                                } catch (e: Exception) {
                                    status[hitId] = "Hata"
                                    toast(ctx, "İndirilemedi: " + e.message)
                                }
                                busy = false
                                pick = null
                            }
                        }
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (stage > 0 && !busy && (ver.isBlank() || stage == 2 && loader == null && ldOptions.size > 1)) {
                        CapyBtn("← Geri") {
                            if (stage == 2 && ldEff.isNotBlank() && loader == null && ldOptions.size > 1) ldPick = "" else mcPick = ""
                            idx = 0
                        }
                    }
                    CapyBtn("Vazgeç", enabled = !busy) { pick = null }
                }
            }
        )
    }

    val dh = detailHit
    if (dh != null) {
        var lang by remember(dh.id) { mutableStateOf("Türkçe") }
        var detail by remember(dh.id) { mutableStateOf<Modrinth.Detail?>(null) }
        var tr by remember(dh.id) { mutableStateOf<String?>(null) }
        var dErr by remember(dh.id) { mutableStateOf(false) }
        LaunchedEffect(dh.id) {
            try {
                val d = withContext(Dispatchers.IO) { Modrinth.detail(dh.id) }
                detail = d
                val en = dh.desc + "\n\n" + Modrinth.stripMd(d.body).take(2500)
                tr = withContext(Dispatchers.IO) { Modrinth.translate(en) }
            } catch (e: Exception) {
                dErr = true
            }
        }
        val d = detail
        val enText = if (d == null) dh.desc else dh.desc + "\n\n" + Modrinth.stripMd(d.body).take(2500)
        AlertDialog(
            onDismissRequest = { detailHit = null },
            containerColor = Color(0xFF2D2016),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NetIcon(dh.icon, 44)
                    Spacer(Modifier.width(10.dp))
                    Text(dh.title, color = C.cream, fontWeight = FontWeight.ExtraBold, maxLines = 2)
                }
            },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Select(lang, listOf("Türkçe", "English"), { lang = it })
                    if (d != null) {
                        Text(
                            "⬇ " + dh.downloads + "   ♥ " + d.followers + (if (d.license.isNotBlank()) "   Lisans: " + d.license else ""),
                            color = C.gold2, fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                        if (d.loaders.isNotEmpty()) Text("Yükleyici: " + d.loaders.joinToString(", "), color = C.mute, fontSize = 12.sp)
                        if (d.categories.isNotEmpty()) Text("Kategori: " + d.categories.joinToString(", "), color = C.mute, fontSize = 12.sp)
                        if (d.gameVersions.isNotEmpty()) Text(
                            "Sürümler: " + d.gameVersions.takeLast(6).joinToString(", ") + (if (d.gameVersions.size > 6) " … (" + d.gameVersions.size + " sürüm)" else ""),
                            color = C.mute, fontSize = 12.sp
                        )
                    }
                    if (lang == "Türkçe") {
                        val t = tr
                        if (t != null) {
                            Text(t, color = C.cream, fontSize = 14.sp)
                            Text("Otomatik çeviri. Hatalı olabilir.", color = C.mute, fontSize = 11.sp)
                        } else if (dErr) {
                            Text("Çeviri alınamadı. İngilizcesi:", color = C.bad, fontSize = 12.sp)
                            Text(enText, color = C.cream, fontSize = 14.sp)
                        } else Text("Yükleniyor ve çevriliyor…", color = C.mute, fontSize = 13.sp)
                    } else {
                        Text(enText, color = C.cream, fontSize = 14.sp)
                    }
                }
            },
            confirmButton = { CapyBtn("Kapat", primary = true) { detailHit = null } }
        )
    }
}

// ---------------- KONTROL EDITORU ----------------
@Composable
fun KeyPicker(selected: List<String>, onPick: (String) -> Unit) {
    var grp by remember { mutableStateOf(KEY_GROUPS[0].first) }
    val items = KEY_GROUPS.firstOrNull { it.first == grp }?.second ?: emptyList()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in KEY_GROUPS.map { it.first }.chunked(5)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (g in row) {
                    val on = g == grp
                    val sh = RoundedCornerShape(10.dp)
                    Box(
                        Modifier.clip(sh)
                            .background(if (on) C.gold else Color(0xFF3A2A1B))
                            .clickable { grp = g }.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text(g, color = if (on) Color(0xFF2A1A08) else C.cream, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold) }
                }
            }
        }
        for (row in items.chunked(5)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (o in row) {
                    val on = o in selected
                    val sh = RoundedCornerShape(10.dp)
                    Box(
                        Modifier.clip(sh)
                            .background(if (on) C.gold.copy(alpha = 0.2f) else Color(0xFF1C130C))
                            .border(2.dp, if (on) C.gold else Color(0xFF4A3524), sh)
                            .clickable { onPick(o) }.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) { Text(o, color = if (on) C.gold2 else C.cream, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
fun KeyEditDialog(k: KeyDef, onDone: (KeyDef) -> Unit, onCancel: () -> Unit) {
    var label by remember { mutableStateOf(k.label) }
    var maps by remember { mutableStateOf(k.mapping.split("|").filter { it.isNotBlank() }) }
    var toggle by remember { mutableStateOf(k.toggle) }
    var ws by remember { mutableStateOf(k.w.roundToInt().toString()) }
    var hs by remember { mutableStateOf(k.h.roundToInt().toString()) }
    var xs by remember { mutableStateOf(k.x.roundToInt().toString()) }
    var ys by remember { mutableStateOf(k.y.roundToInt().toString()) }
    var alpha by remember { mutableStateOf(k.alpha) }
    val sc = SliderDefaults.colors(thumbColor = C.gold, activeTrackColor = C.gold, inactiveTrackColor = Color(0xFF3A2A1B))
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Color(0xFF2D2016),
        title = { Text("Tuşu düzenle", color = C.cream, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Label("Tuşun adı")
                CapyField(label, { label = it.take(10) }, "Ad", Modifier.fillMaxWidth())
                Label("Bu tuş ne yapsın? En fazla 4 tuş seç (örn. F3 + F4)")
                Text(
                    if (maps.isEmpty()) "Seçili: yok" else "Seçili (" + maps.size + "/4): " + maps.joinToString(" + "),
                    color = C.gold2, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold
                )
                KeyPicker(maps) { o ->
                    maps = if (o in maps) maps - o else if (maps.size < 4) maps + o else maps
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Basınca kalsın (aç/kapa)", color = C.cream, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Switch(
                        checked = toggle, onCheckedChange = { toggle = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF2A1A08), checkedTrackColor = C.gold,
                            uncheckedThumbColor = C.mute, uncheckedTrackColor = Color(0xFF3A2A1B),
                            uncheckedBorderColor = Color(0xFF5A4029)
                        )
                    )
                }
                Label("Boyut ve konum (birim)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Genişlik", color = C.mute, fontSize = 11.sp)
                        CapyField(ws, { ws = it.filter { c -> c.isDigit() }.take(3) }, "100", Modifier.fillMaxWidth())
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Yükseklik", color = C.mute, fontSize = 11.sp)
                        CapyField(hs, { hs = it.filter { c -> c.isDigit() }.take(3) }, "100", Modifier.fillMaxWidth())
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("X (soldan)", color = C.mute, fontSize = 11.sp)
                        CapyField(xs, { xs = it.filter { c -> c.isDigit() }.take(3) }, "0", Modifier.fillMaxWidth())
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Y (yukarıdan)", color = C.mute, fontSize = 11.sp)
                        CapyField(ys, { ys = it.filter { c -> c.isDigit() }.take(3) }, "0", Modifier.fillMaxWidth())
                    }
                }
                Text("Saydamlık: " + (alpha * 100).roundToInt() + "%", color = C.cream, fontSize = 13.sp)
                Slider(alpha, { alpha = it }, valueRange = 0.1f..1f, colors = sc)
            }
        },
        confirmButton = {
            CapyBtn("Tamam", primary = true) {
                val nw = (ws.toFloatOrNull() ?: k.w).coerceIn(10f, 960f)
                val nh = (hs.toFloatOrNull() ?: k.h).coerceIn(10f, REF_H)
                val nx = (xs.toFloatOrNull() ?: k.x).coerceIn(0f, 960f - nw)
                val ny = (ys.toFloatOrNull() ?: k.y).coerceIn(0f, REF_H - nh)
                onDone(k.copy(label = label.ifBlank { k.label }, mapping = maps.joinToString("|"), toggle = toggle, w = nw, h = nh, x = nx, y = ny, alpha = alpha))
            }
        },
        dismissButton = { CapyBtn("İptal") { onCancel() } }
    )
}

@Composable
fun MiniBtn(text: String, onClick: () -> Unit) {
    Box(
        Modifier.height(32.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xE63E2B1B)).border(1.dp, C.gold, RoundedCornerShape(8.dp))
            .clickable { onClick() }.padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) { Text(text, color = C.gold2, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold) }
}

@Composable
fun ColorRow(current: Int, onPick: (Int) -> Unit) {
    val cols = listOf(
        0xFF000000, 0xFF3A3A3A, 0xFFFFFFFF, 0xFFE53935, 0xFFFB8C00, 0xFFFDD835,
        0xFF43A047, 0xFF00ACC1, 0xFF1E88E5, 0xFF8E24AA, 0xFFEC407A, 0xFF795548
    ).map { it.toInt() }
    for (row in cols.chunked(6)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (c in row) {
                val on = (c and 0xFFFFFF) == (current and 0xFFFFFF)
                Box(
                    Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(Color(c))
                        .border(if (on) 3.dp else 1.dp, if (on) C.gold else Color(0xFF6B4D30), RoundedCornerShape(8.dp))
                        .clickable { onPick(c) }
                )
            }
        }
    }
}

@Composable
fun KeyPanel(
    k: KeyDef,
    onChange: (KeyDef) -> Unit,
    onSlot: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sc = SliderDefaults.colors(thumbColor = C.gold, activeTrackColor = C.gold, inactiveTrackColor = Color(0xFF3A2A1B))
    var ws by remember(k.id, k.w.roundToInt()) { mutableStateOf(k.w.roundToInt().toString()) }
    var hs by remember(k.id, k.h.roundToInt()) { mutableStateOf(k.h.roundToInt().toString()) }
    var xs by remember(k.id, k.x.roundToInt()) { mutableStateOf(k.x.roundToInt().toString()) }
    var ys by remember(k.id, k.y.roundToInt()) { mutableStateOf(k.y.roundToInt().toString()) }
    val maps4 = (k.mapping.split("|").filter { it.isNotBlank() } + listOf("", "", "", "")).take(4)
    val ps = rememberScrollState()
    Column(
        modifier.width(250.dp).fillMaxHeight()
            .background(Color(0xF0181009))
            .vScrollbar(ps)
            .verticalScroll(ps)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tuşu düzenle", color = C.gold2, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            CapyBtn("✕", fontSize = 13) { onClose() }
        }
        Label("İsim")
        CapyField(k.label, { onChange(k.copy(label = it.take(12))) }, "Ad", Modifier.fillMaxWidth())
        Label("Boyut")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CapyField(ws, { v ->
                ws = v.filter { c -> c.isDigit() }.take(3)
                val n = ws.toFloatOrNull()
                if (n != null && n >= 10f) onChange(k.copy(w = n.coerceAtMost(960f - k.x)))
            }, "W", Modifier.weight(1f))
            Text("×", color = C.mute)
            CapyField(hs, { v ->
                hs = v.filter { c -> c.isDigit() }.take(3)
                val n = hs.toFloatOrNull()
                if (n != null && n >= 10f) onChange(k.copy(h = n.coerceAtMost(REF_H - k.y)))
            }, "H", Modifier.weight(1f))
        }
        Label("Konum (X, Y)")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CapyField(xs, { v ->
                xs = v.filter { c -> c.isDigit() }.take(3)
                val n = xs.toFloatOrNull()
                if (n != null) onChange(k.copy(x = n.coerceIn(0f, 960f - k.w)))
            }, "X", Modifier.weight(1f))
            Text(",", color = C.mute)
            CapyField(ys, { v ->
                ys = v.filter { c -> c.isDigit() }.take(3)
                val n = ys.toFloatOrNull()
                if (n != null) onChange(k.copy(y = n.coerceIn(0f, REF_H - k.h)))
            }, "Y", Modifier.weight(1f))
        }
        Label("Atama (bir tuşa en fazla 4)")
        for (r in 0..1) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (c in 0..1) {
                    val i = r * 2 + c
                    val nm = maps4[i]
                    if (c == 1) Text("+", color = C.gold2, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                            .background(if (nm.isBlank()) Color(0xFF1C130C) else C.gold.copy(alpha = 0.18f))
                            .border(1.dp, if (nm.isBlank()) Color(0xFF4A3524) else C.gold, RoundedCornerShape(8.dp))
                            .clickable { onSlot(i) }.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(nm.ifBlank { "Yok" }, color = if (nm.isBlank()) C.mute else C.gold2, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
        Text(
            "Hepsi aynı anda basılır: " + (maps4.filter { it.isNotBlank() }.joinToString(" + ").ifBlank { "atama yok" }),
            color = C.mute, fontSize = 11.sp
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Basınca kalsın", color = C.cream, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Switch(
                checked = k.toggle, onCheckedChange = { onChange(k.copy(toggle = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF2A1A08), checkedTrackColor = C.gold,
                    uncheckedThumbColor = C.mute, uncheckedTrackColor = Color(0xFF3A2A1B),
                    uncheckedBorderColor = Color(0xFF5A4029)
                )
            )
        }
        Text("Saydamlık: " + (k.alpha * 100).roundToInt() + "%", color = C.cream, fontSize = 12.sp)
        Slider(k.alpha, { onChange(k.copy(alpha = it)) }, valueRange = 0.1f..1f, colors = sc)
        Text("Köşe yarıçapı: " + k.corner.roundToInt() + "%", color = C.cream, fontSize = 12.sp)
        Slider(k.corner, { onChange(k.copy(corner = it)) }, valueRange = 0f..100f, colors = sc)
        Text("Vurgu genişliği: " + k.stroke.roundToInt() + "%", color = C.cream, fontSize = 12.sp)
        Slider(k.stroke, { onChange(k.copy(stroke = it)) }, valueRange = 0f..100f, colors = sc)
        Label("Arka plan rengi")
        ColorRow(k.bg) { onChange(k.copy(bg = it)) }
        Label("Çerçeve rengi")
        ColorRow(k.line) { onChange(k.copy(line = it)) }
    }
}

@Composable
fun ControlScreen(st: AppState, nav: Nav) {
    val ctx = LocalContext.current
    val dens = LocalDensity.current.density
    var sel by remember { mutableStateOf<String?>(null) }
    var slot by remember { mutableStateOf<Int?>(null) }
    var layoutsOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var tick by remember { mutableStateOf(0) }
    val saveScope = androidx.compose.runtime.rememberCoroutineScope()
    BackHandler { menuOpen = true }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val msg = try { st.importLayout(uri) } catch (e: Exception) { "Hata: " + e.message }
            toast(ctx, msg)
            sel = null
            tick++
        }
    }
    fun snap(v: Float) = (v / 5f).roundToInt() * 5f
    fun edge(v: Float, max: Float): Float = if (v < 15f) 0f else if (max - v < 15f) max else v
    // birakinca: komsu tuslarin kenar/orta cizgisine ve ekran kenarina yapis
    fun snapTo(o: KeyDef): KeyDef {
        val th = 12f
        var bx = o.x
        var by = o.y
        var bdx = th
        var bdy = th
        fun tryX(target: Float) { val d = kotlin.math.abs(target - o.x); if (d < bdx) { bdx = d; bx = target } }
        fun tryY(target: Float) { val d = kotlin.math.abs(target - o.y); if (d < bdy) { bdy = d; by = target } }
        for (t in st.keys) {
            if (t.id == o.id) continue
            tryX(t.x); tryX(t.x + t.w); tryX(t.x - o.w); tryX(t.x + t.w - o.w)
            tryX(t.x + t.w / 2f - o.w / 2f)
            tryY(t.y); tryY(t.y + t.h); tryY(t.y - o.h); tryY(t.y + t.h - o.h)
            tryY(t.y + t.h / 2f - o.h / 2f)
        }
        bx = bx.coerceIn(0f, 960f - o.w)
        by = by.coerceIn(0f, REF_H - o.h)
        if (bdx >= th) bx = edge(snap(bx).coerceIn(0f, 960f - o.w), 960f - o.w)
        if (bdy >= th) by = edge(snap(by).coerceIn(0f, REF_H - o.h), REF_H - o.h)
        // ekran kenari her zaman onde
        bx = edge(bx, 960f - o.w)
        by = edge(by, REF_H - o.h)
        return o.copy(x = bx, y = by)
    }
    fun upd(nk: KeyDef) {
        val i = st.keys.indexOfFirst { it.id == nk.id }
        if (i >= 0) st.keys[i] = nk
    }
    fun addKey() {
        val n = st.keys.size
        val nid = "k" + System.currentTimeMillis() + "_" + n
        st.keys.add(KeyDef(nid, "Yeni", 440f, REF_H / 2f - 40f, 80f, 80f, ""))
        sel = nid
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF140D08))) {
        SceneBg(0.3f, 3)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // tek olcek: tuval cihaz oraninda, tam ekran, hicbir tus kaymaz
            // tuval tam pencereyi kaplar: tuslar ekranin en ust/alt/yan kenarina tam yapisabilir
            val s = maxWidth.value / 960f
            val newH = (maxHeight.value / s).coerceIn(300f, 900f)
            if (kotlin.math.abs(newH - REF_H) > 0.5f) SideEffect { st.adaptRefH(newH) }
            val offX = 0f
            val offY = 0f
            LaunchedEffect(newH) {
                for (i in st.keys.indices) {
                    val o = st.keys[i]
                    val ny = o.y.coerceIn(0f, (REF_H - o.h).coerceAtLeast(0f))
                    if (ny != o.y) st.keys[i] = o.copy(y = ny)
                }
            }
            Box(
                Modifier.offset { IntOffset((offX * dens).roundToInt(), (offY * dens).roundToInt()) }
                    .size((960f * s).dp, (REF_H * s).dp)
                    .clickable { sel = null }
            )
            for (k0 in st.keys.toList()) {
                key(k0.id, tick) {
                    val k = st.keys.firstOrNull { it.id == k0.id } ?: k0
                    val shape = RoundedCornerShape((k.corner / 100f * minOf(k.w, k.h) * s / 2f).dp)
                    val on = sel == k.id
                    Box(
                        Modifier
                            .offset { IntOffset(((offX + k.x * s) * dens).roundToInt(), ((offY + k.y * s) * dens).roundToInt()) }
                            .size((k.w * s).dp, (k.h * s).dp)
                            .clip(shape)
                            .background(Color(k.bg).copy(alpha = 0.55f * k.alpha))
                            .then(
                                if (on) Modifier.border(2.dp, C.gold, shape)
                                else if (k.stroke > 0f) Modifier.border((k.stroke / 100f * 5f).coerceAtLeast(1f).dp, Color(k.line).copy(alpha = 0.8f), shape)
                                else Modifier
                            )
                            .pointerInput(k0.id, s) {
                                detectDragGestures(
                                    onDragStart = { sel = k0.id },
                                    onDragEnd = {
                                        val i = st.keys.indexOfFirst { it.id == k0.id }
                                        if (i >= 0) {
                                            val o = st.keys[i]
                                            st.keys[i] = snapTo(o)
                                        }
                                    }
                                ) { change, drag ->
                                    change.consume()
                                    val i = st.keys.indexOfFirst { it.id == k0.id }
                                    if (i >= 0) {
                                        val o = st.keys[i]
                                        st.keys[i] = o.copy(
                                            x = (o.x + drag.x / dens / s).coerceIn(0f, 960f - o.w),
                                            y = (o.y + drag.y / dens / s).coerceIn(0f, REF_H - o.h)
                                        )
                                    }
                                }
                            }
                            .clickable { sel = k0.id },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (st.getB("btn_caps", false)) k.label.uppercase() else k.label,
                            color = if ((0.299f * Color(k.bg).red + 0.587f * Color(k.bg).green + 0.114f * Color(k.bg).blue) > 0.6f) Color.Black else Color.White,
                            fontSize = (minOf(k.w, k.h) * s * 0.26f).coerceIn(9f, 16f).sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            // secili tusun boyut tutamaci (sag alt kose)
            val cs = st.keys.firstOrNull { it.id == sel }
            if (cs != null) {
                key(cs.id, "handle") {
                    Box(
                        Modifier
                            .offset { IntOffset(((offX + (cs.x + cs.w) * s) * dens).roundToInt() - (14 * dens).roundToInt(), ((offY + (cs.y + cs.h) * s) * dens).roundToInt() - (14 * dens).roundToInt()) }
                            .size(28.dp)
                            .clip(RoundedCornerShape(50))
                            .background(C.gold)
                            .border(2.dp, Color(0xFF2A1A08), RoundedCornerShape(50))
                            .pointerInput(cs.id, s) {
                                detectDragGestures(
                                    onDragEnd = {
                                        val i = st.keys.indexOfFirst { it.id == cs.id }
                                        if (i >= 0) {
                                            val o = st.keys[i]
                                            // sag/alt kenar komsu tusa yakinsa tam bitistir
                                            var w = snap(o.w)
                                            var h = snap(o.h)
                                            for (t in st.keys) {
                                                if (t.id == o.id) continue
                                                for (e in listOf(t.x, t.x + t.w)) if (kotlin.math.abs(o.x + o.w - e) < 12f) w = e - o.x
                                                for (e in listOf(t.y, t.y + t.h)) if (kotlin.math.abs(o.y + o.h - e) < 12f) h = e - o.y
                                            }
                                            st.keys[i] = o.copy(w = w.coerceAtLeast(20f), h = h.coerceAtLeast(20f))
                                        }
                                    }
                                ) { change, drag ->
                                    change.consume()
                                    val i = st.keys.indexOfFirst { it.id == cs.id }
                                    if (i >= 0) {
                                        val o = st.keys[i]
                                        st.keys[i] = o.copy(
                                            w = (o.w + drag.x / dens / s).coerceIn(20f, 960f - o.x),
                                            h = (o.h + drag.y / dens / s).coerceIn(20f, REF_H - o.y)
                                        )
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) { Text("⤡", color = Color(0xFF2A1A08), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold) }
                }
            }
            if (sel == null) {
                Text(
                    "Tuşa dokun: yan panel açılır. Sürükle: taşı. Menü için ⚙ düğmesine bas.",
                    color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).width(320.dp)
                )
            }
            // secili tusun ustunde kucuk Klonla / Sil dugmeleri
            val fk = st.keys.firstOrNull { it.id == sel }
            if (fk != null) {
                val above = fk.y * s > 40f
                val fy = if (above) fk.y * s - 36f else (fk.y + fk.h) * s + 4f
                val fx = (fk.x * s).coerceIn(2f, (maxWidth.value - 130f).coerceAtLeast(2f))
                Row(Modifier.offset(x = fx.dp, y = fy.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MiniBtn("Klonla") {
                        val nid = "k" + System.currentTimeMillis()
                        st.keys.add(fk.copy(id = nid, x = (fk.x + 20f).coerceAtMost(960f - fk.w), y = (fk.y + 20f).coerceAtMost(REF_H - fk.h)))
                        sel = nid
                    }
                    MiniBtn("Sil") {
                        st.keys.removeAll { it.id == fk.id }
                        sel = null
                    }
                }
            }
            // yan duzenleme paneli: tus sagdaysa panel solda, tus soldaysa panel sagda
            val cur = st.keys.firstOrNull { it.id == sel }
            if (cur != null) {
                val panelRight = cur.x + cur.w / 2f < 480f
                KeyPanel(
                    cur,
                    onChange = { upd(it) },
                    onSlot = { slot = it },
                    onClose = { sel = null },
                    modifier = Modifier.align(if (panelRight) Alignment.CenterEnd else Alignment.CenterStart)
                )
            }
            // ayar dugmesi: Fare tusunun biraz solunda (Pojav gibi), panel aciksa bile gorunur
            val mx = 960f - 80f * DP_F   // sabit: Fare tusu tasinsa da ayar dugmesi yerinde kalir
            val btnX = (offX + mx * s - 84f - 46f).coerceAtLeast(4f)
            Box(Modifier.offset(x = btnX.dp, y = 4.dp)) {
                CapyBtn("⚙", fontSize = 16) { menuOpen = true }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    modifier = Modifier.background(Color(0xFF2D2016)).width(240.dp)
                ) {
                    Text(st.layout + ".json  ·  " + st.keys.size + " tuş", color = C.mute, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                    DropdownMenuItem(
                        text = { Text("Kaydet ve çık", color = C.gold2, fontWeight = FontWeight.ExtraBold) },
                        onClick = {
                            menuOpen = false
                            st.saveKeys()
                            saveScope.launch {
                                toast(ctx, st.applyLayoutToGame())
                                nav.home()
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Tuş ekle", color = C.cream, fontWeight = FontWeight.Bold) },
                        onClick = { menuOpen = false; addKey() }
                    )
                    DropdownMenuItem(
                        text = { Text("Spear tuşu ekle", color = C.cream, fontWeight = FontWeight.Bold) },
                        onClick = {
                            menuOpen = false
                            // mizrakla hucum: sag tik basili tutulur
                            val nid = "spear" + System.currentTimeMillis()
                            st.keys.add(KeyDef(nid, "Spear", 440f, REF_H / 2f - 40f, 80f, 80f, "Sağ tık"))
                            sel = nid
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Düzenler / içe aktar", color = C.cream, fontWeight = FontWeight.Bold) },
                        onClick = { menuOpen = false; layoutsOpen = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Kaydetmeden çık", color = C.mute, fontWeight = FontWeight.Bold) },
                        onClick = { menuOpen = false; st.loadLayout(st.layout); nav.home() }
                    )
                }
            }
        }
    }
    val sl = slot
    val curSel = st.keys.firstOrNull { it.id == sel }
    if (sl != null && curSel != null) {
        val maps4 = (curSel.mapping.split("|").filter { it.isNotBlank() } + listOf("", "", "", "")).take(4)
        fun setSlot(v: String) {
            val m = maps4.toMutableList()
            m[sl] = v
            upd(curSel.copy(mapping = m.filter { it.isNotBlank() }.joinToString("|")))
            slot = null
        }
        AlertDialog(
            onDismissRequest = { slot = null },
            containerColor = Color(0xFF2D2016),
            title = { Text("Atama " + (sl + 1) + ": " + maps4[sl].ifBlank { "Yok" }, color = C.cream, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                    KeyPicker(listOf(maps4[sl])) { o -> setSlot(if (o == "Yok") "" else o) }
                }
            },
            confirmButton = { CapyBtn("Boş bırak", primary = true) { setSlot("") } },
            dismissButton = { CapyBtn("Kapat") { slot = null } }
        )
    }
    if (layoutsOpen) {
        AlertDialog(
            onDismissRequest = { layoutsOpen = false },
            containerColor = Color(0xFF2D2016),
            title = { Text("Kontrol düzenleri", color = C.cream, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("\"Kaydet ve çık\" deyince seçili düzen oyunda kullanılır.", color = C.mute, fontSize = 12.sp)
                    for (n in st.listLayouts()) {
                        val on = n == st.layout
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(if (on) C.gold.copy(alpha = 0.15f) else Color(0xFF1C130C)).padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text((if (on) "✓ " else "") + n, color = if (on) C.gold2 else C.cream, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(start = 6.dp))
                            if (!on) CapyBtn("Yükle", fontSize = 13) {
                                if (st.loadLayout(n)) { sel = null; tick++; layoutsOpen = false } else toast(ctx, "Yüklenemedi")
                            }
                            if (n != "default") CapyBtn("Sil", fontSize = 13) { st.deleteLayout(n); sel = null; tick++; layoutsOpen = false }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CapyField(newName, { newName = it }, "Yeni düzen adı", Modifier.weight(1f))
                        CapyBtn("Oluştur", fontSize = 13) {
                            if (newName.isNotBlank()) { st.newLayout(newName); newName = ""; layoutsOpen = false; tick++ }
                        }
                    }
                    CapyBtn("Dosyadan içe aktar (.json)", Modifier.fillMaxWidth(), fontSize = 14) {
                        layoutsOpen = false
                        picker.launch(arrayOf("*/*"))
                    }
                    CapyBtn("Varsayılana sıfırla", Modifier.fillMaxWidth(), fontSize = 14) {
                        st.resetKeys(); sel = null; tick++; layoutsOpen = false
                    }
                }
            },
            confirmButton = { CapyBtn("Kapat", primary = true) { layoutsOpen = false } }
        )
    }
}

