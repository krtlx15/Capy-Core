package com.capy.launcher

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlinx.coroutines.launch

data class Inst(
    val name: String,
    val version: String,
    val loader: String,
    val controls: String = "default.json",
    val jvm: String = "",
    val java: String = "Otomatik",
    val renderer: String = "LTW"
)

data class KeyDef(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val mapping: String = "",
    val toggle: Boolean = false,
    val alpha: Float = 0.8f,
    val corner: Float = 8f,    // koşe yaricapi, yuzde 0-100
    val stroke: Float = 0f,    // vurgu (cerceve) genisligi, yuzde 0-100
    val bg: Int = 0xFF000000.toInt(),     // arka plan rengi (ARGB)
    val line: Int = 0xFFFFFFFF.toInt()    // cerceve rengi (ARGB)
)

val KEY_GROUPS: List<Pair<String, List<String>>> = listOf(
    "Fare" to listOf("Sol tık", "Sağ tık", "Orta tık", "Scroll yukarı", "Scroll aşağı"),
    "Hareket" to listOf("W", "A", "S", "D", "Space", "↑ Yukarı", "↓ Aşağı", "← Sol", "→ Sağ"),
    "Harf" to ('A'..'Z').map { it.toString() },
    "Rakam" to (0..9).map { it.toString() },
    "F tuşları" to (1..12).map { "F" + it },
    "Özel" to listOf(
        "Shift", "Sol Shift", "Sağ Shift", "Ctrl", "Sol Ctrl", "Sağ Ctrl", "Alt", "Sol Alt", "Sağ Alt",
        "Tab", "Esc", "Enter", "Backspace", "Caps Lock", "Insert", "Delete", "Home", "End",
        "Page Up", "Page Down", "Print Screen", "Pause", "Süper"
    ),
    "Numpad" to (0..9).map { "Num " + it } + listOf("Num +", "Num -", "Num *", "Num /", "Num .", "Num Enter", "Num Lock"),
    "Sembol" to listOf("`", "-", "=", "[", "]", "\\", ";", "'", ",", ".", "/"),
    "Launcher" to listOf("Klavye aç", "GUI gizle", "Fare aç/kapa", "Menü", "Yok")
)

val KEY_OPTIONS: List<String> = KEY_GROUPS.flatMap { it.second }.distinct()

/** Kontrol tuvalinin yuksekligi: genislik 960 birim, yukseklik cihazin gercek oranina gore. */
var REF_H: Float = 540f

/** 1 dp kac tuval birimi (tuval 960 genislikte, gercek ekran dp genisligine bolunur). */
var DP_F: Float = 1f

/** Pojav varsayilan kontrol duzeni (default.json, version 4): kucuk tuslar, 2dp bosluk. */
fun defaultKeys(): List<KeyDef> {
    val f = DP_F
    val m = 2f * f
    val sw = 960f
    val sh = REF_H
    val bw = 80f * f
    val bh = 30f * f
    val s = 50f * f
    val bot = sh - s
    val rgt = sw - bw
    return listOf(
        KeyDef("kbd", "Klavye", 3 * m + 2 * bw, m, bw, bh, "Klavye aç"),
        KeyDef("gui", "GUI", m, bot - m, s, s, "GUI gizle"),
        KeyDef("pri", "Sol tık", m, sh - 3 * m - 3 * s, s, s, "Sol tık"),
        KeyDef("sec", "Sağ tık", 3 * m + 2 * s, sh - 3 * m - 3 * s, s, s, "Sağ tık"),
        KeyDef("mouse", "Fare", rgt, m, bw, bh, "Fare aç/kapa"),
        KeyDef("debug", "Debug", m, m, bw, bh, "F3"),
        KeyDef("chat", "Chat", 2 * m + bw, m, bw, bh, "T"),
        KeyDef("tab", "Tab", 4 * m + 3 * bw, m, bw, bh, "Tab"),
        KeyDef("3rd", "3rd", m, bh + m, bw, bh, "F5"),
        KeyDef("up", "▲", 2 * m + s, bot - 3 * m - 2 * s, s, s, "W"),
        KeyDef("left", "◀", m, bot - 2 * m - s, s, s, "A"),
        KeyDef("down", "▼", 2 * m + s, bot - m, s, s, "S"),
        KeyDef("right", "▶", 3 * m + 2 * s, bot - 2 * m - s, s, s, "D"),
        KeyDef("inv", "Inv", 3 * m + 2 * s, bot - m, s, s, "E"),
        KeyDef("shift", "◇", 2 * m + s, sh - 2 * m - 2 * s, s, s, "Sol Shift", true),
        KeyDef("jump", "⬛", sw - s - 2 * m - s, bot - 2 * m - s, s, s, "Space")
    )
}

class AppState(val ctx: Context) {
    val sp = ctx.getSharedPreferences("capy", Context.MODE_PRIVATE)
    val instances = mutableStateListOf<Inst>()
    var selected by mutableIntStateOf(0)
    var account by mutableStateOf<String?>(null)
    val accounts = mutableStateListOf<String>()
    val keys = mutableStateListOf<KeyDef>()

    var layout: String = sp.getString("layout", "default") ?: "default"

    init {
        val dmi = ctx.resources.displayMetrics
        val bigPx = maxOf(dmi.widthPixels, dmi.heightPixels).toFloat()
        val smallPx = minOf(dmi.widthPixels, dmi.heightPixels).toFloat()
        REF_H = sp.getFloat("refh", (960f * smallPx / bigPx).coerceIn(400f, 700f))
        DP_F = 960f / (bigPx / dmi.density).coerceIn(500f, 2000f)
        load()
        ensureDirs()
    }

    fun cur(): Inst = if (instances.isEmpty()) Inst("Sürüm yok", "", "") else instances[selected.coerceIn(0, instances.size - 1)]

    private fun load() {
        try {
            val arr = JSONArray(sp.getString("instances", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                instances.add(
                    Inst(
                        o.getString("name"), o.getString("version"), o.getString("loader"),
                        o.optString("controls", "default.json"), o.optString("jvm", ""),
                        o.optString("java", "Otomatik"), o.optString("renderer", "LTW")
                    )
                )
            }
        } catch (e: Exception) {
        }
        instances.clear()
        selected = 0
        account = null
        try {
            // hesaplar artik oyun motorundan gelir
        } catch (e: Exception) {
        }
        try {
            val k = JSONArray(sp.getString("keys2", "[]"))
            for (i in 0 until k.length()) {
                val o = k.getJSONObject(i)
                keys.add(
                    KeyDef(
                        o.getString("id"), o.getString("label"),
                        o.getDouble("x").toFloat(), o.getDouble("y").toFloat(),
                        o.getDouble("w").toFloat(), o.getDouble("h").toFloat(),
                        o.optString("mapping", ""), o.optBoolean("toggle", false),
                        o.optDouble("alpha", 0.8).toFloat(),
                        o.optDouble("corner", 8.0).toFloat(), o.optDouble("stroke", 0.0).toFloat(),
                        o.optInt("bg", 0xFF000000.toInt()), o.optInt("line", 0xFFFFFFFF.toInt())
                    )
                )
            }
        } catch (e: Exception) {
        }
        if (keys.isEmpty()) keys.addAll(defaultKeys())
    }

    fun saveInstances() {
        val arr = JSONArray()
        for (i in instances) {
            arr.put(
                JSONObject().put("name", i.name).put("version", i.version).put("loader", i.loader)
                    .put("controls", i.controls).put("jvm", i.jvm).put("java", i.java)
                    .put("renderer", i.renderer)
            )
        }
        sp.edit().putString("instances", arr.toString()).putInt("selected", selected).apply()
    }

    fun select(i: Int) {
        selected = i
        instances.getOrNull(i)?.let { com.movtery.zalithlauncher.game.version.installed.VersionsManager.saveCurrentVersion(it.name) }
    }

    private val instDirs = HashMap<String, File>()

    fun applyVersions(list: List<com.movtery.zalithlauncher.game.version.installed.Version>, current: String?) {
        instances.clear()
        instDirs.clear()
        for (v in list) {
            val n = v.getVersionName()
            val info = v.getVersionInfo()
            val loader = info?.primaryLoader?.loader?.displayName?.takeIf { it.isNotBlank() } ?: "Vanilla"
            instances.add(Inst(n, info?.minecraftVersion ?: n, loader))
            try { instDirs[n] = v.getGameDir() } catch (e: Exception) { }
        }
        val names = list.map { it.getVersionName() }
        selected = names.indexOf(current).let { if (it < 0) 0 else it }
    }

    /** Secili surumun gercek oyun klasoru (mods, resourcepacks, shaderpacks burada). */
    fun instanceDir(name: String): File =
        instDirs[name] ?: File(gameDir(), "instances/" + safe(name))

    fun applyAccounts(names: List<String>, current: String?) {
        accounts.clear()
        accounts.addAll(names.distinct())
        account = current
    }

    fun addInstance(i: Inst) {
        instances.add(i)
        selected = instances.size - 1
        saveInstances()
        ensureDirs()
    }

    private fun engineVersion(name: String) =
        com.movtery.zalithlauncher.game.version.installed.VersionsManager.versions.value
            .firstOrNull { it.getVersionName() == name }

    fun updateCurrent(i: Inst) {
        val old = instances.getOrNull(selected)
        if (old != null && i.name != old.name) {
            val v = engineVersion(old.name)
            if (v != null) {
                try {
                    com.movtery.zalithlauncher.game.version.installed.VersionsManager.renameVersion(v, i.name)
                } catch (e: Exception) { }
                return
            }
        }
        instances[selected] = i
        saveInstances()
        ensureDirs()
    }

    fun deleteCurrent(): Boolean {
        val n = instances.getOrNull(selected)?.name ?: return false
        val v = engineVersion(n) ?: return false
        com.movtery.zalithlauncher.game.version.installed.VersionsManager.deleteVersion(v)
        return true
    }

    fun addAccount(name: String) {
        com.movtery.zalithlauncher.game.account.localLogin(name, null)
    }

    fun useAccount(name: String) {
        com.movtery.zalithlauncher.game.account.AccountsManager.accountsFlow.value
            .firstOrNull { it.username == name }
            ?.let { com.movtery.zalithlauncher.game.account.AccountsManager.setCurrentAccount(it) }
    }

    var skinTick by mutableIntStateOf(0)

    fun skinFile(n: String) = File(gameDir(), "skins/" + safe(n) + ".png")

    fun hasSkin(n: String) = skinFile(n).exists()

    /** Hesaba ozel skin (64x64 veya 64x32 PNG). Mesaj dondurur. */
    fun setSkin(name: String, uri: Uri): String {
        val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return "Dosya okunamadı"
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return "Bu bir PNG resmi değil"
        if (bmp.width != 64 || (bmp.height != 64 && bmp.height != 32)) return "Skin 64x64 veya 64x32 olmalı (bu: " + bmp.width + "x" + bmp.height + ")"
        val f = skinFile(name)
        f.parentFile?.mkdirs()
        f.writeBytes(bytes)
        skinTick++
        val acc = com.movtery.zalithlauncher.game.account.AccountsManager.accountsFlow.value
            .firstOrNull { it.username == name }
        if (acc != null) {
            val model = if (bmp.height == 64 && android.graphics.Color.alpha(bmp.getPixel(55, 20)) == 0) com.movtery.zalithlauncher.game.account.wardrobe.skin.SkinModelType.ALEX
                else com.movtery.zalithlauncher.game.account.wardrobe.skin.SkinModelType.STEVE
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                try {
                    val store = com.movtery.zalithlauncher.game.account.wardrobe.skin.AccountSkinStore
                    val r = store.importSkin(bytes, model)
                    store.applyLibrary(acc, r.entry.sha256)
                } catch (e: Exception) { }
            }
        }
        return "Skin eklendi: " + name
    }

    fun clearSkin(name: String) {
        skinFile(name).delete()
        skinTick++
    }

    /** Skin'in yuz kismi (8x8, sapka katmani ustte), buyutulmus. */
    fun skinHead(name: String): Bitmap? {
        return try {
            val b = BitmapFactory.decodeFile(skinFile(name).absolutePath) ?: return null
            val out = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
            val c = android.graphics.Canvas(out)
            c.drawBitmap(Bitmap.createBitmap(b, 8, 8, 8, 8), 0f, 0f, null)
            if (b.height == 64) c.drawBitmap(Bitmap.createBitmap(b, 40, 8, 8, 8), 0f, 0f, null)
            Bitmap.createScaledBitmap(out, 64, 64, false)
        } catch (e: Exception) {
            null
        }
    }

    fun removeAccount(name: String) {
        com.movtery.zalithlauncher.game.account.AccountsManager.accountsFlow.value
            .filter { it.username == name }
            .forEach { com.movtery.zalithlauncher.game.account.AccountsManager.deleteAccount(it) }
    }

    private fun persistAccounts() {
        val a = JSONArray()
        for (n in accounts) a.put(n)
        sp.edit().putString("accounts", a.toString()).putString("account", account).apply()
    }

    private fun keysJson(list: List<KeyDef>): String {
        val k = JSONArray()
        for (d in list) {
            k.put(
                JSONObject().put("id", d.id).put("label", d.label).put("x", d.x.toDouble())
                    .put("y", d.y.toDouble()).put("w", d.w.toDouble()).put("h", d.h.toDouble())
                    .put("mapping", d.mapping).put("toggle", d.toggle).put("alpha", d.alpha.toDouble())
                    .put("corner", d.corner.toDouble()).put("stroke", d.stroke.toDouble())
                    .put("bg", d.bg).put("line", d.line)
            )
        }
        return k.toString()
    }

    fun saveKeys() {
        val j = keysJson(keys.toList())
        sp.edit().putString("keys2", j).putString("layout", layout).apply()
        try {
            File(gameDir(), "controlmap").mkdirs()
            File(gameDir(), "controlmap/" + safe(layout) + ".json").writeText(j)
        } catch (e: Exception) {
        }
    }

    fun listLayouts(): List<String> {
        val d = File(gameDir(), "controlmap")
        d.mkdirs()
        val n = (d.listFiles() ?: emptyArray()).filter { it.isFile && it.name.endsWith(".json") }
            .map { it.name.removeSuffix(".json") }.toMutableList()
        if (!n.contains(layout)) n.add(layout)
        return n.sorted()
    }

    /** Duzeni dosyadan yukler. Basariliysa true. */
    fun loadLayout(name: String): Boolean {
        val f = File(gameDir(), "controlmap/" + safe(name) + ".json")
        if (!f.exists()) return false
        val txt = f.readText()
        val list = parseKeys(txt) ?: return false
        if (!txt.trimStart().startsWith("[")) {
            // baska launcher'dan gelen dosya: ozgun kopyasini sakla, dosyayi Capy bicimine cevir
            try {
                val bak = File(f.parentFile, safe(name) + ".orijinal.txt")
                if (!bak.exists()) bak.writeText(txt)
                f.writeText(keysJson(list))
            } catch (e: Exception) {
            }
        }
        keys.clear()
        keys.addAll(list)
        layout = name
        sp.edit().putString("layout", name).putString("keys2", keysJson(list)).apply()
        return true
    }

    fun newLayout(name: String) {
        val n = safe(name.trim())
        if (n.isBlank()) return
        layout = n
        saveKeys()
    }

    fun deleteLayout(name: String) {
        if (name == "default") return
        File(gameDir(), "controlmap/" + safe(name) + ".json").delete()
        if (layout == name) {
            if (!loadLayout("default")) resetKeys()
        }
    }

    /** Secilen dosyayi controlmap klasorune kopyalar ve yukler. Mesaj dondurur. */
    fun importLayout(uri: Uri): String {
        var name = "ice_aktarilan.json"
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) name = c.getString(idx)
        }
        val text = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: return "Dosya okunamadı"
        val list = parseKeys(text) ?: return "Bu dosyayı anlayamadım (JSON kontrol düzeni değil)"
        val base = safe(name.removeSuffix(".json")).ifBlank { "ice_aktarilan" }
        File(gameDir(), "controlmap").mkdirs()
        File(gameDir(), "controlmap/" + base + ".json").writeText(keysJson(list))
        loadLayout(base)
        return base + ": " + list.size + " tuş yüklendi"
    }

    /** Capy formati (dizi) veya Pojav/Mojo formati (mControlDataList). */
    fun parseKeys(text: String): List<KeyDef>? {
        try {
            val t = text.trim()
            if (t.startsWith("[")) {
                val k = JSONArray(t)
                val out = ArrayList<KeyDef>()
                for (i in 0 until k.length()) {
                    val o = k.getJSONObject(i)
                    out.add(
                        KeyDef(
                            o.getString("id"), o.getString("label"),
                            o.getDouble("x").toFloat(), o.getDouble("y").toFloat(),
                            o.getDouble("w").toFloat(), o.getDouble("h").toFloat(),
                            o.optString("mapping", ""), o.optBoolean("toggle", false),
                            o.optDouble("alpha", 0.8).toFloat(),
                            o.optDouble("corner", 8.0).toFloat(), o.optDouble("stroke", 0.0).toFloat(),
                            o.optInt("bg", 0xFF000000.toInt()), o.optInt("line", 0xFFFFFFFF.toInt())
                        )
                    )
                }
                return if (out.isEmpty()) null else out
            }
            val root = JSONObject(t)
            val arr = root.optJSONArray("mControlDataList") ?: return null
            val android = root.optInt("version", 0) >= 9   // Mojo v9: Android KeyEvent kodlari, eskiler: GLFW
            val dm = ctx.resources.displayMetrics
            val d = dm.density
            val wdp = (maxOf(dm.widthPixels, dm.heightPixels) / d).coerceIn(500f, 2000f)
            val hdp = wdp * REF_H / 960f          // tuval 960x540 oldugu icin sanal ekran
            val f = 960f / wdp                   // dp -> tuval birimi
            val out = ArrayList<KeyDef>()
            fun add(o: JSONObject, nameOverride: String?, mapOverride: String?) {
                val wdpKey = o.optDouble("width", 50.0).toFloat()
                val hdpKey = o.optDouble("height", 50.0).toFloat()
                val wpx = wdpKey * d
                val hpx = hdpKey * d
                val xpx = evalExpr(o.optString("dynamicX", "0"), wpx, hpx, d, wdp * d, hdp * d)
                val ypx = evalExpr(o.optString("dynamicY", "0"), wpx, hpx, d, wdp * d, hdp * d)
                if (wdpKey < 3f || hdpKey < 3f) return   // Mojo'da gizlenmis (boyutu ~0) tus: ekleme
                val kw = (wdpKey * f).coerceIn(8f, 960f)
                val kh = (hdpKey * f).coerceIn(8f, REF_H)
                val kx = (xpx / d * f).coerceIn(0f, 960f - kw)
                val ky = (ypx / d * f).coerceIn(0f, REF_H - kh)
                var map = mapOverride ?: ""
                if (mapOverride == null) {
                    val codes = o.optJSONArray("keycodes")
                    if (codes != null) {
                        val names = ArrayList<String>()
                        for (ci in 0 until minOf(4, codes.length())) {
                            val nm = codeName(codes.optInt(ci, 0), android)
                            if (nm.isNotBlank() && nm != "Yok") names.add(nm)
                        }
                        map = names.joinToString("|")
                    }
                }
                out.add(
                    KeyDef(
                        "p" + out.size, (nameOverride ?: o.optString("name", "?")).replace("\n", " "), kx, ky, kw, kh, map,
                        o.optBoolean("isToggle", false),
                        o.optDouble("opacity", 0.8).toFloat().coerceIn(0.1f, 1f),
                        o.optDouble("cornerRadius", 8.0).toFloat().coerceIn(0f, 100f),
                        o.optDouble("strokeWidth", 0.0).toFloat().coerceIn(0f, 100f),
                        (o.optInt("bgColor", 0xFF000000.toInt()) or 0xFF000000.toInt()),
                        (o.optInt("strokeColor", -1) or 0xFF000000.toInt())
                    )
                )
            }
            for (i in 0 until arr.length()) add(arr.getJSONObject(i), null, null)
            val js = root.optJSONArray("mJoystickDataList")
            if (js != null) for (i in 0 until js.length()) add(js.getJSONObject(i), "Joystick", "W|A|S|D")
            val dr = root.optJSONArray("mDrawerDataList")
            if (dr != null) for (i in 0 until dr.length()) {
                val p = dr.getJSONObject(i).optJSONObject("properties")
                if (p != null) add(p, null, null)
            }
            return if (out.isEmpty()) null else out
        } catch (e: Exception) {
            return null
        }
    }

    /** Pojav/Mojo GLFW tus kodlari ve ozel dugme kodlari (-1..-9). */
    private fun codeName(c: Int, android: Boolean): String {
        if (c in -9..-1) return specialName(c)
        return if (android) androidName(c) else glfwName(c)
    }

    private fun specialName(c: Int): String = when (c) {
        -1 -> "Klavye aç"; -2 -> "GUI gizle"; -3 -> "Sol tık"; -4 -> "Sağ tık"; -5 -> "Fare aç/kapa"
        -6 -> "Orta tık"; -7 -> "Scroll yukarı"; -8 -> "Scroll aşağı"; -9 -> "Menü"
        else -> ""
    }

    /** Mojo v9: Android KeyEvent kodlari. */
    private fun androidName(c: Int): String = when (c) {
        62 -> "Space"; 111 -> "Esc"; 66 -> "Enter"; 61 -> "Tab"; 67 -> "Backspace"; 112 -> "Delete"
        124 -> "Insert"; 122 -> "Home"; 123 -> "End"; 92 -> "Page Up"; 93 -> "Page Down"
        19 -> "↑ Yukarı"; 20 -> "↓ Aşağı"; 21 -> "← Sol"; 22 -> "→ Sağ"
        59 -> "Sol Shift"; 60 -> "Sağ Shift"; 113 -> "Sol Ctrl"; 114 -> "Sağ Ctrl"
        57 -> "Sol Alt"; 58 -> "Sağ Alt"; 117, 118 -> "Süper"
        115 -> "Caps Lock"; 143 -> "Num Lock"; 120 -> "Print Screen"; 121 -> "Pause"
        154 -> "Num /"; 155 -> "Num *"; 156 -> "Num -"; 157 -> "Num +"; 158 -> "Num ."; 160 -> "Num Enter"
        68 -> "`"; 69 -> "-"; 70 -> "="; 71 -> "["; 72 -> "]"; 73 -> "\\"; 74 -> ";"; 75 -> "'"
        76 -> "/"; 55 -> ","; 56 -> "."
        in 7..16 -> (c - 7).toString()
        in 29..54 -> ('A' + (c - 29)).toString()
        in 131..142 -> "F" + (c - 130)
        in 144..153 -> "Num " + (c - 144)
        else -> ""
    }

    private fun glfwName(c: Int): String = when (c) {
        -1 -> "Klavye aç"; -2 -> "GUI gizle"; -3 -> "Sol tık"; -4 -> "Sağ tık"; -5 -> "Fare aç/kapa"
        -6 -> "Orta tık"; -7 -> "Scroll yukarı"; -8 -> "Scroll aşağı"; -9 -> "Menü"
        32 -> "Space"; 256 -> "Esc"; 257 -> "Enter"; 258 -> "Tab"; 259 -> "Backspace"
        260 -> "Insert"; 261 -> "Delete"; 262 -> "→ Sağ"; 263 -> "← Sol"; 264 -> "↓ Aşağı"; 265 -> "↑ Yukarı"
        266 -> "Page Up"; 267 -> "Page Down"; 268 -> "Home"; 269 -> "End"; 280 -> "Caps Lock"
        282 -> "Num Lock"; 283 -> "Print Screen"; 284 -> "Pause"
        330 -> "Num ."; 331 -> "Num /"; 332 -> "Num *"; 333 -> "Num -"; 334 -> "Num +"; 335 -> "Num Enter"
        340 -> "Sol Shift"; 341 -> "Sol Ctrl"; 342 -> "Sol Alt"; 343 -> "Süper"
        344 -> "Sağ Shift"; 345 -> "Sağ Ctrl"; 346 -> "Sağ Alt"; 347 -> "Süper"
        39 -> "'"; 44 -> ","; 45 -> "-"; 46 -> "."; 47 -> "/"; 59 -> ";"; 61 -> "="
        91 -> "["; 92 -> "\\"; 93 -> "]"; 96 -> "`"
        in 48..57 -> (c - 48).toString()
        in 65..90 -> c.toChar().toString()
        in 290..301 -> "F" + (c - 289)
        in 320..329 -> "Num " + (c - 320)
        else -> ""
    }

    /**
     * Pojav'in ${margin}, ${width}, ${right}, dp(), px() ifadelerini piksel olarak hesaplar
     * (ControlData.java ile ayni degiskenler). Sonuc piksel.
     */
    private fun evalExpr(src: String, wpx: Float, hpx: Float, d: Float, swPx: Float, shPx: Float): Float {
        var e = src
        val vars = mapOf(
            "top" to 0f, "left" to 0f, "margin" to 2f * d, "width" to wpx, "height" to hpx,
            "right" to swPx - wpx, "bottom" to shPx - hpx,
            "screen_width" to swPx, "screen_height" to shPx, "preferred_scale" to 100f
        )
        for ((k, v) in vars) e = e.replace("\${" + k + "}", "(" + v.toString() + ")")
        e = e.replace(" ", "")
        var p = 0
        fun peek(): Char = if (p < e.length) e[p] else '\u0000'
        lateinit var expr: () -> Float
        fun atom(): Float {
            if (peek() == '(') {
                p++
                val v = expr()
                if (peek() == ')') p++
                return v
            }
            if (peek() == '-') {
                p++
                return -atom()
            }
            if (peek() == '+') {
                p++
                return atom()
            }
            if (peek().isLetter()) {
                val st = p
                while (peek().isLetter()) p++
                val fn = e.substring(st, p)
                var arg = 0f
                if (peek() == '(') {
                    p++
                    arg = expr()
                    if (peek() == ')') p++
                }
                return when (fn) {
                    "dp" -> arg / d
                    "px" -> arg * d
                    else -> arg
                }
            }
            val st = p
            while (peek().isDigit() || peek() == '.') p++
            return if (p > st) e.substring(st, p).toFloat() else 0f
        }
        fun term(): Float {
            var v = atom()
            while (peek() == '*' || peek() == '/') {
                val o = peek()
                p++
                val r = atom()
                v = if (o == '*') v * r else if (r != 0f) v / r else v
            }
            return v
        }
        expr = {
            var v = term()
            while (peek() == '+' || peek() == '-') {
                val o = peek()
                p++
                val r = term()
                v = if (o == '+') v + r else v - r
            }
            v
        }
        return try { expr() } catch (x: Exception) { 0f }
    }

    /** Klasorler onceden olusturulmaz: mods, resourcepacks vb. oyun acilinca veya dosya inince olusur. */
    fun ensureDirs() {
        try {
            val d = File(gameDir(), "controlmap")
            d.mkdirs()
            val df = File(d, "default.json")
            if (!df.exists() || sp.getInt("defv", 0) < 18) {
                df.writeText(keysJson(defaultKeys()))   // v16: kucuk Pojav tuslari
                if (layout == "default") {
                    keys.clear()
                    keys.addAll(defaultKeys())
                    sp.edit().putString("keys2", keysJson(keys.toList())).apply()
                }
                sp.edit().putInt("defv", 18).apply()
            }
            if (layout != "default" && !File(d, safe(layout) + ".json").exists()) layout = "default"
        } catch (e: Exception) {
        }
    }

    /** Pencere yuksekligi (tuval birimi) degisince alt yarıdaki tuslari kaydirir: alt kenar bosluklari korunur. */
    fun adaptRefH(newH: Float) {
        val old = REF_H
        if (kotlin.math.abs(newH - old) < 0.5f) return
        val delta = newH - old
        for (i in keys.indices) {
            val o = keys[i]
            val ny = if (o.y + o.h / 2f > old / 2f) o.y + delta else o.y
            keys[i] = o.copy(y = ny.coerceIn(0f, (newH - o.h).coerceAtLeast(0f)))
        }
        REF_H = newH
        sp.edit().putFloat("refh", newH).apply()
        saveKeys()
    }

    fun resetKeys() {
        keys.clear()
        keys.addAll(defaultKeys())
        saveKeys()
    }

    fun gameDir(): File = ctx.getExternalFilesDir(null) ?: ctx.filesDir

    fun safe(s: String) = s.replace(Regex("[^A-Za-z0-9._ -]"), "_")

    /** Secilen dosyayi instance klasorune kopyalar. Gercekten calisir. */
    fun importFile(uri: Uri, sub: String): String {
        var name = "dosya"
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) name = c.getString(idx)
        }
        val dir = File(instanceDir(cur().name), sub)
        dir.mkdirs()
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            File(dir, safe(name)).outputStream().use { out -> input.copyTo(out) }
        }
        return name
    }

    /** Dosyayi telefonun Indirilenler/CapyLauncher klasorune kopyalar. Konum yazisini dondurur. */
    fun saveToDownloads(src: File, name: String): String {
        if (Build.VERSION.SDK_INT >= 29) {
            val v = ContentValues()
            v.put(MediaStore.Downloads.DISPLAY_NAME, name)
            v.put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
            v.put(MediaStore.Downloads.RELATIVE_PATH, "Download/CapyLauncher")
            val uri = ctx.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v)
                ?: throw RuntimeException("İndirilenler'e yazılamadı")
            ctx.contentResolver.openOutputStream(uri)?.use { o -> src.inputStream().use { it.copyTo(o) } }
        } else {
            val d = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "CapyLauncher")
            d.mkdirs()
            src.copyTo(File(d, name), true)
        }
        return "İndirilenler/CapyLauncher/" + name
    }

    fun getB(key: String, def: Boolean) = sp.getBoolean(key, def)
    fun setB(key: String, v: Boolean) = sp.edit().putBoolean(key, v).apply()
    fun getF(key: String, def: Float) = sp.getFloat(key, def)
    fun setF(key: String, v: Float) = sp.edit().putFloat(key, v).apply()
    fun getS(key: String, def: String) = sp.getString(key, def) ?: def
    fun setS(key: String, v: String) = sp.edit().putString(key, v).apply()
}
