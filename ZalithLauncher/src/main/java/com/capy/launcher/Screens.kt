package com.capy.launcher

import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.game.launch.executeJarWithUri
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.wardrobe.skin.DefaultSkins
import com.movtery.zalithlauncher.game.multirt.RuntimesManager
import com.movtery.zalithlauncher.game.renderer.Renderers
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.setting.ControlSettings
import com.movtery.zalithlauncher.setting.GameSettings
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.enums.MouseControlMode
import com.movtery.zalithlauncher.setting.unit.getOrMin
import com.movtery.zalithlauncher.utils.platform.getMaxMemoryForSettings
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------- ORTAK PARCALAR ----------------

@Composable
fun SideTabs(tabs: List<String>, selected: String, onPick: (String) -> Unit) {
    Column(
        Modifier.width(190.dp).fillMaxHeight().card(18).verticalScroll(rememberScrollState()).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (t in tabs) {
            val on = t == selected
            Text(
                t, color = if (on) C.gold2 else C.cream, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(if (on) C.gold.copy(alpha = 0.16f) else Color.Transparent)
                    .clickable { onPick(t) }.padding(horizontal = 12.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
fun SetRow(label: String, desc: String = "", content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x0DFFFFFF))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, color = C.cream, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        if (desc.isNotBlank()) Text(desc, color = C.mute, fontSize = 11.sp)
        content()
    }
}

@Composable
fun SwitchRow(label: String, desc: String, value: Boolean, onChange: (Boolean) -> Unit) {
    var v by remember { mutableStateOf(value) }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x0DFFFFFF))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = C.cream, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            if (desc.isNotBlank()) Text(desc, color = C.mute, fontSize = 11.sp)
        }
        Switch(
            checked = v,
            onCheckedChange = { v = it; onChange(it) },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF2A1A08), checkedTrackColor = C.gold,
                uncheckedThumbColor = C.mute, uncheckedTrackColor = Color(0xFF3A2A1B),
                uncheckedBorderColor = Color(0xFF5A4029)
            )
        )
    }
}

@Composable
fun SliderRow(label: String, desc: String, value: Int, from: Int, to: Int, unit: String, onDone: (Int) -> Unit) {
    var v by remember { mutableStateOf(value.coerceIn(from, to).toFloat()) }
    SetRow(label + ":  " + v.roundToInt() + " " + unit, desc) {
        Slider(
            value = v,
            onValueChange = { v = it },
            onValueChangeFinished = { onDone(v.roundToInt()) },
            valueRange = from.toFloat()..to.toFloat(),
            colors = SliderDefaults.colors(thumbColor = C.gold, activeTrackColor = C.gold, inactiveTrackColor = Color(0xFF3A2A1B))
        )
    }
}

/** Secenek listesi: her secenek (deger, gorunen ad). */
@Composable
fun PickRow(label: String, desc: String, options: List<Pair<String, String>>, value: String, onPick: (String) -> Unit) {
    var v by remember { mutableStateOf(value) }
    var open by remember { mutableStateOf(false) }
    SetRow(label, desc) {
        CapyBtn((options.firstOrNull { it.first == v }?.second ?: options.firstOrNull()?.second ?: "-") + "   ▾", Modifier.fillMaxWidth(), fontSize = 14) {
            open = true
        }
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = Color(0xFF2D2016),
            title = { Text(label, color = C.cream, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for ((key, name) in options) {
                        val on = key == v
                        Text(
                            (if (on) "✓  " else "     ") + name,
                            color = if (on) C.gold2 else C.cream, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                .background(if (on) C.gold.copy(alpha = 0.15f) else Color(0xFF1C130C))
                                .clickable { v = key; onPick(key); open = false }.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = { CapyBtn("Kapat", primary = true) { open = false } }
        )
    }
}

private fun runtimeOptions(first: String): List<Pair<String, String>> =
    listOf("" to first) + RuntimesManager.getRuntimes().filter { it.isCompatible() }
        .map { it.name to ("Java " + it.javaVersion + "  (" + it.name + ")") }

private fun rendererOptions(first: String?): List<Pair<String, String>> =
    (if (first != null) listOf("" to first) else emptyList()) +
        Renderers.getRenderers().map { it.getUniqueIdentifier() to it.getRendererName() }

// ---------------- AYARLAR ----------------

@Composable
fun SettingsScreen(st: AppState, nav: Nav) {
    val ctx = LocalContext.current
    val tabs = listOf("Görüntü", "Performans ve Java", "Kontroller", "JAR çalıştır", "Launcher")
    val jarPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            var host: android.content.Context = ctx
            while (host is android.content.ContextWrapper && host !is android.app.Activity) host = host.baseContext
            val activity = host as? android.app.Activity
            var file = ""
            ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) file = c.getString(idx)
            }
            if (!file.endsWith(".jar", ignoreCase = true)) toast(ctx, "Bu bir .jar dosyası değil")
            else if (activity != null) executeJarWithUri(activity, uri)
        }
    }
    var tab by rememberSaveable { mutableStateOf(tabs[0]) }
    Shell("", "Ayarlar", "Capy ayarları", true, nav, st) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SideTabs(tabs, tab) { tab = it }
            androidx.compose.runtime.key(tab) {
                val scroll = rememberScrollState()
                Column(
                    Modifier.weight(1f).fillMaxHeight().card(18).vScrollbar(scroll).verticalScroll(scroll).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (tab) {
                        "Görüntü" -> {
                            val renderers = remember { rendererOptions(null) }
                            PickRow(
                                "Görüntü motoru", "Siyah ekran veya çökme olursa başka birini seç.",
                                renderers, RendererSettings.renderer.getValue()
                            ) { RendererSettings.renderer.save(it) }
                            PickRow(
                                "Çözünürlük", "Oyun kasıyorsa düşür. %100 yapınca oyun içi düğmeler küçülür.",
                                RESOLUTIONS, ((RendererSettings.resolutionRatio.getValue() + 5) / 10 * 10).coerceIn(50, 150).toString()
                            ) { RendererSettings.resolutionRatio.save(it.toInt()) }
                            SwitchRow("Tam ekran", "Oyun çentik dahil bütün ekranı kullanır.", RendererSettings.gameFullScreen.getValue()) { RendererSettings.gameFullScreen.save(it) }
                            SwitchRow("Yüksek yenileme hızı", "Ekran destekliyorsa 60'tan fazla kare.", RendererSettings.requestMaxRefreshRate.getValue()) { RendererSettings.requestMaxRefreshRate.save(it) }
                            SwitchRow("Sürekli performans", "Cihaz ısınınca ani yavaşlamayı azaltır.", RendererSettings.sustainedPerformance.getValue()) { RendererSettings.sustainedPerformance.save(it) }
                            SwitchRow("Zink'te VSync", "Sadece Zink motoru için.", RendererSettings.vsyncInZink.getValue()) { RendererSettings.vsyncInZink.save(it) }
                        }
                        "Performans ve Java" -> {
                            val max = remember { getMaxMemoryForSettings(ctx).coerceAtLeast(512) }
                            SliderRow(
                                "Ayrılan RAM", "Fazla vermek oyunu kapatabilir. Çoğu sürüm için 2000-3000 MB yeter.",
                                GameSettings.ramAllocation.getValue() ?: GameSettings.ramAllocation.getOrMin(), 256, max, "MB"
                            ) { GameSettings.ramAllocation.save(it) }
                            SwitchRow("Java'yı otomatik seç", "Oyun sürümüne uygun Java kullanılır. Açık kalsın.", GameSettings.autoPickJavaRuntime.getValue()) { GameSettings.autoPickJavaRuntime.save(it) }
                            val runtimes = remember { runtimeOptions("Seçilmedi") }
                            PickRow("Java sürümü", "Otomatik seçim kapalıyken kullanılır.", runtimes, GameSettings.javaRuntime.getValue()) { GameSettings.javaRuntime.save(it) }
                            SetRow("Java argümanları", "İleri düzey. Boş kalabilir.") {
                                var args by remember { mutableStateOf(GameSettings.jvmArgs.getValue()) }
                                CapyField(args, { args = it; GameSettings.jvmArgs.save(it) }, "-Xss1M", Modifier.fillMaxWidth())
                            }
                            SwitchRow("Her instance ayrı klasör", "Modlar ve dünyalar birbirine karışmaz.", GameSettings.versionIsolation.getValue()) { GameSettings.versionIsolation.save(it) }
                            SwitchRow("Dosya kontrolünü atla", "Oyun daha hızlı açılır ama bozuk dosya fark edilmez.", GameSettings.skipGameIntegrityCheck.getValue()) { GameSettings.skipGameIntegrityCheck.save(it) }
                            SwitchRow("Oyun açılırken günlüğü göster", "", GameSettings.showLogAutomatic.getValue()) { GameSettings.showLogAutomatic.save(it) }
                        }
                        "Kontroller" -> {
                            CapyBtn("Ekran tuşlarını düzenle", Modifier.fillMaxWidth(), primary = true) { nav.go("control") }
                            SliderRow("Kamera hızı", "Ekranı kaydırınca dönme hızı.", ControlSettings.mouseCaptureSensitivity.getValue(), 25, 300, "%") { ControlSettings.mouseCaptureSensitivity.save(it) }
                            SliderRow("Menüde imleç hızı", "", ControlSettings.cursorSensitivity.getValue(), 25, 300, "%") { ControlSettings.cursorSensitivity.save(it) }
                            SliderRow("İmleç boyutu", "", ControlSettings.mouseSize.getValue() ?: 24, 5, 50, "") { ControlSettings.mouseSize.save(it) }
                            PickRow(
                                "Menüde fare", "",
                                listOf(MouseControlMode.SLIDE.name to "Kaydırarak", MouseControlMode.CLICK.name to "Dokunduğun yere"),
                                ControlSettings.mouseControlMode.getValue().name
                            ) { ControlSettings.mouseControlMode.save(MouseControlMode.valueOf(it)) }
                            SliderRow("Basılı tutma süresi", "", ControlSettings.mouseLongPressDelay.getValue(), 100, 1000, "ms") { ControlSettings.mouseLongPressDelay.save(it) }
                            SwitchRow("Dokunma hareketleri", "Dokun: koy/vur, basılı tut: kır.", ControlSettings.gestureControl.getValue()) { ControlSettings.gestureControl.save(it) }
                            SwitchRow("Çift dokunuşla el değiştir", "Alttaki eşya çubuğunda iki kez dokun: eşya diğer eline geçer.", GameUiSettings.hotbarDoubleClick.getValue()) { GameUiSettings.hotbarDoubleClick.save(it) }
                            SwitchRow("Jiroskop", "Tableti çevirerek bakın.", ControlSettings.gyroscopeControl.getValue()) { ControlSettings.gyroscopeControl.save(it) }
                            SliderRow("Jiroskop hızı", "", ControlSettings.gyroscopeSensitivity.getValue(), 25, 300, "%") { ControlSettings.gyroscopeSensitivity.save(it) }
                            SwitchRow("Oyun kolu", "", ControlSettings.gamepadControl.getValue()) { ControlSettings.gamepadControl.save(it) }
                        }
                        "JAR çalıştır" -> {
                            Text("Mod kurucuları gibi .jar dosyalarını burada açarsın. Dosyayı seç, kendiliğinden çalışır.", color = C.mute, fontSize = 13.sp)
                            CapyBtn("Jar dosyası seç ve çalıştır", Modifier.fillMaxWidth(), primary = true) { jarPicker.launch(arrayOf("*/*")) }
                            Text("Sadece güvendiğin yerden indirdiğin dosyaları çalıştır.", color = C.mute, fontSize = 12.sp)
                        }
                        else -> {
                            SwitchRow("Launcher tam ekran", "Uygulamayı yeniden açınca uygulanır.", LauncherSettings.launcherFullScreen.getValue()) { LauncherSettings.launcherFullScreen.save(it) }
                            CapyBtn("Dosyalarım", Modifier.fillMaxWidth()) { nav.go("files") }
                            CapyBtn("Hesaplarım", Modifier.fillMaxWidth()) { nav.go("accounts") }
                            CapyBtn("Hakkında", Modifier.fillMaxWidth()) { nav.go("info") }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- HESAPLAR VE SKIN ----------------

/** Skin ekraninin hangi hesap icin acildigi. */
var skinTarget by mutableStateOf<String?>(null)

/** Turkce harfleri cevirir, gecersiz karakterleri atar. */
fun cleanPlayerName(s: String): String {
    val tr = "çÇğĞıİöÖşŞüÜ"
    val en = "cCgGiIoOsSuU"
    return s.map { c -> tr.indexOf(c).let { if (it >= 0) en[it] else c } }
        .filter { it == '_' || it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }
        .joinToString("").take(16)
}

@Composable
fun NameForm(st: AppState, onAdded: () -> Unit) {
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    fun add() {
        if (busy) return
        if (name.length < 3) {
            toast(ctx, "İsim en az 3 harf olmalı")
            return
        }
        if (st.accounts.any { it.equals(name, ignoreCase = true) }) {
            toast(ctx, "Bu isimde hesap zaten var")
            return
        }
        busy = true
        focus.clearFocus()
        scope.launch {
            val err = st.addAccount(name)
            busy = false
            if (err == null) {
                toast(ctx, name + " eklendi")
                name = ""
                onAdded()
            } else toast(ctx, err)
        }
    }
    CapyField(
        name, { name = cleanPlayerName(it) }, "Oyuncu adı (en az 3)", Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onDone = { add() })
    )
    CapyBtn(if (busy) "Ekleniyor…" else "Ekle", Modifier.fillMaxWidth(), primary = true) { add() }
}

@Composable
fun Head(st: AppState, name: String, size: Int) {
    val hb = remember(name, st.skinTick) { st.skinHead(name) }
    val mod = Modifier.size(size.dp).clip(RoundedCornerShape(8.dp))
    if (hb != null) Image(hb.asImageBitmap(), null, mod, contentScale = ContentScale.Crop, filterQuality = FilterQuality.None)
    else Image(painterResource(R.drawable.capy_head), null, mod, contentScale = ContentScale.Crop)
}

@Composable
fun AccountsScreen(st: AppState, nav: Nav) {
    var ms by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf<String?>(null) }
    Shell("", "Hesaplar", "Oyuncu hesapların", true, nav, st) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(
                Modifier.weight(1f).fillMaxHeight().card(18).verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (st.accounts.isEmpty()) Text("Henüz hesap yok. Sağdan ekle.", color = C.mute, fontSize = 14.sp)
                for (a in st.accounts.toList()) {
                    val used = a == st.account
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (used) C.gold.copy(alpha = 0.12f) else Color(0x0DFFFFFF))
                            .border(if (used) 2.dp else 0.dp, if (used) C.gold else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable { st.useAccount(a) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Head(st, a, 48)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a, color = C.cream, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            Text(if (used) "Cracked · kullanılıyor" else "Cracked", color = if (used) C.sage else C.mute, fontSize = 11.sp)
                        }
                        CapyBtn("Skin", fontSize = 13) { skinTarget = a; nav.go("skin") }
                        Spacer(Modifier.width(6.dp))
                        CapyBtn("Sil", fontSize = 13) { del = a }
                    }
                }
            }
            Column(
                Modifier.width(260.dp).fillMaxHeight().card(18).verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Yeni oyuncu", color = C.gold2, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                NameForm(st) {}
                CapyBtn("Microsoft hesabı", Modifier.fillMaxWidth(), fontSize = 14) { ms = true }
                Text("Cracked hesap tek oyunculuda ve çevrimdışı sunucularda çalışır.", color = C.mute, fontSize = 11.sp)
            }
        }
    }
    if (ms) MicrosoftDialog { ms = false }
    val d = del
    if (d != null) ConfirmDialog("Hesap silinsin mi?", d, onNo = { del = null }) { st.removeAccount(d); del = null }
}

@Composable
fun MicrosoftDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Color(0xFF2D2016),
        title = { Text("Microsoft girişi", color = C.cream, fontWeight = FontWeight.ExtraBold) },
        text = { Text("Krtlx_15 Microsoft girişleri için izin alamadı, o yüzden cracked kullan.", color = C.cream, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        confirmButton = { CapyBtn("Tamam", primary = true, onClick = onClose) }
    )
}

@Composable
fun ConfirmDialog(title: String, text: String, onNo: () -> Unit, onYes: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo,
        containerColor = Color(0xFF2D2016),
        title = { Text(title, color = C.cream, fontWeight = FontWeight.ExtraBold) },
        text = { Text(text, color = C.cream, fontSize = 14.sp) },
        confirmButton = { CapyBtn("Sil", primary = true, onClick = onYes) },
        dismissButton = { CapyBtn("Vazgeç", onClick = onNo) }
    )
}

@Composable
fun SkinScreen(st: AppState, nav: Nav) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val who = skinTarget ?: st.account
    var slim by rememberSaveable(who) { mutableStateOf(who != null && st.skinSlim(who)) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val target = skinTarget ?: st.account
        if (uri != null && target != null) scope.launch {
            toast(ctx, st.setSkin(target, uri, slim))
            st.skinTick++
        }
    }
    Shell("", "Skin", who ?: "Hesap yok", true, nav, st) {
        if (who == null) {
            Text("Önce bir hesap ekle.", color = C.cream, fontSize = 16.sp)
        } else {
            fun run(block: suspend () -> String) {
                scope.launch {
                    toast(ctx, block())
                    st.skinTick++
                }
            }
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    Modifier.width(260.dp).fillMaxHeight().card(18).verticalScroll(rememberScrollState()).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Head(st, who, 96)
                    Text("Kol tipi", color = C.mute, fontSize = 12.sp)
                    Select(if (slim) "İnce" else "Geniş", listOf("Geniş", "İnce"), {
                        slim = it == "İnce"
                        if (st.hasSkin(who)) run { st.setSlim(who, slim) }
                    })
                    CapyBtn("Kendi PNG skinini seç", Modifier.fillMaxWidth(), primary = true, fontSize = 14) { picker.launch(arrayOf("image/png")) }
                    CapyBtn("Skini kaldır", Modifier.fillMaxWidth(), fontSize = 14) { run { st.clearSkin(who) } }
                }
                Column(
                    Modifier.weight(1f).fillMaxHeight().card(18).verticalScroll(rememberScrollState()).padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Hazır skinler (dokun, seçilsin)", color = C.gold2, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    for (row in DefaultSkins.slots.chunked(3)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (skin in row) {
                                val face = remember(skin.id, slim) {
                                    runCatching {
                                        val b = st.defaultSkinBytes(skin, slim)
                                        android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size)?.let { st.headOf(it) }
                                    }.getOrNull()
                                }
                                Column(
                                    Modifier.weight(1f).card(14).clickable { run { st.setDefaultSkin(who, skin, slim) } }.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (face != null) Image(face.asImageBitmap(), null, Modifier.size(56.dp), filterQuality = FilterQuality.None)
                                    Text(skin.id.replaceFirstChar { it.uppercase() }, color = C.cream, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- DOSYALAR ----------------

private val FILE_TABS = listOf(
    "Modlar" to "mods",
    "Kaynak paketleri" to "resourcepacks",
    "Shaderlar" to "shaderpacks",
    "Dünyalar" to "saves",
    "Ekran görüntüleri" to "screenshots",
    "Günlükler" to "logs"
)

/** Secili instance'in dosyalari, tek ekranda. */
@Composable
fun FilesScreen(st: AppState, nav: Nav) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(FILE_TABS[0].first) }
    var tick by remember { mutableStateOf(0) }
    var del by remember { mutableStateOf<File?>(null) }
    val sub = FILE_TABS.firstOrNull { it.first == tab }?.second ?: "mods"
    val cur = st.cur()
    val dir = File(st.instanceDir(cur.name), sub)
    val files by androidx.compose.runtime.produceState(emptyList<File>(), dir.path, tick) {
        value = withContext(Dispatchers.IO) { dir.listFiles()?.sortedBy { it.name.lowercase() } ?: emptyList() }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val msg = withContext(Dispatchers.IO) {
                try { "Eklendi: " + st.importFile(uri, FILE_TABS.first { it.first == tab }.second) }
                catch (e: Exception) { "Hata: " + e.message }
            }
            toast(ctx, msg)
            tick++
        }
    }
    val canAdd = sub == "mods" || sub == "resourcepacks" || sub == "shaderpacks"
    Shell("", "Dosyalarım", cur.name, true, nav, st) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.width(190.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) { SideTabs(FILE_TABS.map { it.first }, tab) { tab = it } }
                CapyBtn("📂 Dosya yöneticisi", Modifier.fillMaxWidth(), primary = true, fontSize = 13) {
                    openFileManager(ctx, if (cur.version.isBlank()) null else cur.name)
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight().card(18).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tab + " (" + files.size + ")", color = C.gold2, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    if (canAdd) CapyBtn("+ Dosya ekle", primary = true, fontSize = 13) { picker.launch(arrayOf("*/*")) }
                }
                if (files.isEmpty()) Text("Burada henüz dosya yok.", color = C.mute, fontSize = 14.sp)
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(files, key = { it.name }) { f ->
                        val off = f.name.endsWith(".disabled")
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF1C130C)).padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                (if (f.isDirectory) "📁 " else "") + f.name.removeSuffix(".disabled") + (if (off) "  (kapalı)" else ""),
                                color = if (off) C.mute else C.cream, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                maxLines = 2, modifier = Modifier.weight(1f)
                            )
                            if (sub == "mods" && f.isFile) CapyBtn(if (off) "Aç" else "Kapat", fontSize = 12) {
                                f.renameTo(File(f.parentFile, if (off) f.name.removeSuffix(".disabled") else f.name + ".disabled"))
                                tick++
                            }
                            if (f.isFile) CapyBtn("Dışa aktar", fontSize = 12) {
                                scope.launch {
                                    val msg = withContext(Dispatchers.IO) {
                                        try { "Kopyalandı: " + st.saveToDownloads(f, f.name) } catch (e: Exception) { "Hata: " + e.message }
                                    }
                                    toast(ctx, msg)
                                }
                            }
                            CapyBtn("Sil", fontSize = 12) { del = f }
                        }
                    }
                }
            }
        }
    }
    val d = del
    if (d != null) ConfirmDialog(
        "Silinsin mi?", d.name + (if (d.isDirectory) "\n\nBu klasörün içindeki her şey silinir." else ""),
        onNo = { del = null }
    ) {
        del = null
        scope.launch {
            withContext(Dispatchers.IO) { d.deleteRecursively() }
            tick++
        }
    }
}

/** Telefonun dosya yoneticisini Capy'nin instance klasorunde acar. */
fun openFileManager(ctx: android.content.Context, instance: String?) {
    val authority = ctx.packageName + ".document.provider"
    val docId = ctx.packageName + "/instances" + (if (instance != null) "/" + instance else "")
    val tries = listOf(
        DocumentsContract.buildDocumentUri(authority, docId) to DocumentsContract.Document.MIME_TYPE_DIR,
        DocumentsContract.buildRootUri(authority, ctx.packageName) to "vnd.android.document/root"
    )
    for ((uri, type) in tries) {
        try {
            ctx.startActivity(
                Intent(Intent.ACTION_VIEW).setDataAndType(uri, type).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            )
            return
        } catch (e: Exception) {
        }
    }
    toast(ctx, "Açılamadı. Dosyalar uygulamasını aç, soldaki menüden Capy Launcher'a dokun.")
}

// ---------------- INSTANCE ----------------

@Composable
fun InstanceScreen(st: AppState, nav: Nav) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cur = st.cur()
    val version = st.version(cur.name)
    var del by remember { mutableStateOf(false) }
    Shell("", "Instance ayarları", cur.name, true, nav, st) {
        if (version == null) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Henüz kurulu instance yok.", color = C.cream, fontSize = 16.sp)
                CapyBtn("Yeni instance kur", primary = true) { nav.go("newinstance") }
            }
        } else androidx.compose.runtime.key(cur.name) {
            val cfg = remember { version.getVersionConfig() }
            var name by remember { mutableStateOf(cur.name) }
            var ownRam by remember { mutableStateOf(cfg.ramAllocation >= 256) }
            var ram by remember { mutableStateOf(if (cfg.ramAllocation >= 256) cfg.ramAllocation else 2048) }
            var java by remember { mutableStateOf(cfg.javaRuntime) }
            var renderer by remember { mutableStateOf(cfg.renderer) }
            var args by remember { mutableStateOf(cfg.jvmArgs) }
            var control by remember { mutableStateOf(cfg.control) }
            val layouts = remember {
                listOf("" to "Genel (seçili düzen)") + st.listLayouts().map { "capy_" + st.safe(it) + ".json" to it }
            }
            val runtimes = remember { runtimeOptions("Genel ayar (otomatik)") }
            val renderers = remember { rendererOptions("Genel ayar") }

            fun save() {
                val newName = if (name.trim().isBlank()) "" else CapyInstall.safeName(name.trim())
                if (newName != cur.name && (newName.isBlank() || VersionsManager.isVersionExists(newName))) {
                    toast(ctx, "Bu isim kullanılamıyor")
                    return
                }
                cfg.ramAllocation = if (ownRam) ram else -1
                cfg.javaRuntime = java
                cfg.renderer = renderer
                cfg.jvmArgs = args
                cfg.control = control
                scope.launch {
                    val msg = withContext(Dispatchers.IO) {
                        try {
                            if (control.isNotBlank()) st.exportLayout(control.removePrefix("capy_").removeSuffix(".json"))
                            cfg.saveWithThrowable()
                            if (newName != cur.name) {
                                val from = File(PathManager.DIR_FILES_EXTERNAL, "instances/" + cur.name)
                                val to = File(PathManager.DIR_FILES_EXTERNAL, "instances/" + newName)
                                if (to.list()?.all { it == "instance.json" } == true) to.deleteRecursively()
                                if (from.isDirectory && !from.renameTo(to)) throw RuntimeException("İsim kullanılamıyor")
                                try {
                                    VersionsManager.renameVersion(version, newName)
                                } catch (e: Exception) {
                                    to.renameTo(from)
                                    throw e
                                }
                            }
                            "Kaydedildi"
                        } catch (e: Exception) {
                            "Kaydedilemedi: " + e.message
                        }
                    }
                    toast(ctx, msg)
                    nav.home()
                }
            }

            Column(
                Modifier.fillMaxSize().card(22).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LoaderIcon(cur.loader, 56)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(cur.name, color = C.cream, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        Text(cur.loader + " · Minecraft " + cur.version, color = C.mute, fontSize = 13.sp)
                    }
                    CapyBtn("Dosyaları", fontSize = 14) { nav.go("files") }
                }
                SetRow("İsim") { CapyField(name, { name = it.take(32) }, "Instance adı", Modifier.fillMaxWidth()) }
                PickRow("Kontrol düzeni", "Bu instance'ta kullanılacak ekran tuşları.", layouts, control) { control = it }
                SwitchRow("Bu instance'a özel RAM", "Kapalıysa genel ayar kullanılır.", ownRam) { ownRam = it }
                if (ownRam) {
                    val max = remember { getMaxMemoryForSettings(ctx).coerceAtLeast(512) }
                    SliderRow("RAM", "", ram, 256, max, "MB") { ram = it }
                }
                PickRow("Java", "", runtimes, java) { java = it }
                PickRow("Görüntü motoru", "", renderers, renderer) { renderer = it }
                SetRow("Java argümanları") { CapyField(args, { args = it }, "Boşsa genel ayar", Modifier.fillMaxWidth()) }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CapyBtn("Kaydet", Modifier.weight(1f), primary = true) { save() }
                    CapyBtn("Instance'ı sil", Modifier.weight(1f)) { del = true }
                }
            }
        }
    }
    if (del && version != null) ConfirmDialog(
        "Instance silinsin mi?", cur.name + "\n\nİçindeki dünyalar ve modlar da silinir.",
        onNo = { del = false }
    ) {
        del = false
        scope.launch {
            withContext(Dispatchers.IO) {
                VersionsManager.deleteVersion(version)
                if (cur.name.isNotBlank()) File(PathManager.DIR_FILES_EXTERNAL, "instances/" + cur.name).deleteRecursively()
            }
            toast(ctx, "Silindi")
            nav.home()
        }
    }
}

// ---------------- BILGI ----------------

@Composable
fun InfoScreen(st: AppState, nav: Nav) {
    val ctx = LocalContext.current
    var licences by remember { mutableStateOf(false) }
    Shell("info", "Bilgi", "Capy Launcher hakkında", false, nav, st) {
        Column(
            Modifier.fillMaxSize().card(18).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("🦫 Capy Launcher", color = C.gold2, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text("Android için Minecraft Java Edition başlatıcısı.", color = C.cream, fontSize = 15.sp)
            Text("Capy Launcher açık kaynaklıdır ve GPL-3.0 lisansıyla dağıtılır.", color = C.cream, fontSize = 14.sp)
            CapyBtn("Lisanslar ve emeği geçenler") { licences = true }
            CapyBtn("Kaynak kodu") { openUrl(ctx, "https://github.com/krtlx15/Capy-Core") }
            CapyBtn("GPL-3.0 lisansı") { openUrl(ctx, "https://www.gnu.org/licenses/gpl-3.0.txt") }
        }
    }
    // GPL-3.0 geregi asil yazarlarin bildirimi korunur
    if (licences) AlertDialog(
        onDismissRequest = { licences = false },
        containerColor = Color(0xFF2D2016),
        title = { Text("Lisanslar", color = C.cream, fontWeight = FontWeight.ExtraBold) },
        text = {
            Text(
                "Capy Launcher, Zalith Launcher 2'nin (© MovTery ve katkıda bulunanlar) değiştirilmiş bir sürümüdür. " +
                    "Oyun başlatma kodunun bir kısmı PojavLauncher projesinden gelir.",
                color = C.cream, fontSize = 14.sp
            )
        },
        confirmButton = { CapyBtn("Kapat", primary = true) { licences = false } }
    )
}
