package com.capy.launcher

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Hit(val id: String, val title: String, val desc: String, val icon: String, val downloads: Long)

/** Modrinth acik API'si (anahtar gerekmez). Arama ve indirme gercekten calisir; internet gerekir. */
object Modrinth {
    private const val UA = "CapyLauncher/0.6 (github.com/krtlx15/CapyLauncher)"

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun open(url: String): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA)
        c.connectTimeout = 15000
        c.readTimeout = 30000
        return c
    }

    private fun getText(url: String): String {
        val c = open(url)
        try {
            if (c.responseCode != 200) throw RuntimeException("Sunucu hatası: " + c.responseCode)
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    fun search(query: String, type: String, version: String, loader: String?): List<Hit> {
        val f = StringBuilder("[[\"project_type:" + type + "\"]")
        if (version.isNotBlank()) f.append(",[\"versions:" + version + "\"]")
        if (loader != null) f.append(",[\"categories:" + loader + "\"]")
        f.append("]")
        val url = "https://api.modrinth.com/v2/search?limit=20&index=downloads&query=" + enc(query) + "&facets=" + enc(f.toString())
        val hits = JSONObject(getText(url)).getJSONArray("hits")
        val out = ArrayList<Hit>()
        for (i in 0 until hits.length()) {
            val h = hits.getJSONObject(i)
            out.add(
                Hit(
                    h.getString("project_id"),
                    h.getString("title"),
                    if (h.isNull("description")) "" else h.getString("description"),
                    if (h.isNull("icon_url")) "" else h.getString("icon_url"),
                    h.optLong("downloads", 0L)
                )
            )
        }
        return out
    }

    /** Projenin secili surume uygun en yeni dosyasini indirir. Dosya adini dondurur. */
    fun download(projectId: String, version: String, loader: String?, dir: File): String {
        val q = StringBuilder("https://api.modrinth.com/v2/project/" + projectId + "/version?game_versions=" + enc("[\"" + version + "\"]"))
        if (loader != null) q.append("&loaders=" + enc("[\"" + loader + "\"]"))
        val arr: JSONArray = JSONArray(getText(q.toString()))
        if (arr.length() == 0) throw RuntimeException("Bu sürüme uygun dosya yok")
        val files = arr.getJSONObject(0).getJSONArray("files")
        var f = files.getJSONObject(0)
        for (i in 0 until files.length()) {
            if (files.getJSONObject(i).optBoolean("primary", false)) f = files.getJSONObject(i)
        }
        val name = f.getString("filename").replace(Regex("[^A-Za-z0-9._ -]"), "_")
        dir.mkdirs()
        val out = File(dir, name)
        val c = open(f.getString("url"))
        try {
            c.inputStream.use { input -> out.outputStream().use { o -> input.copyTo(o, 65536) } }
        } finally {
            c.disconnect()
        }
        return name
    }


    data class Ver(
        val name: String,
        val number: String,
        val mc: List<String>,
        val loaders: List<String>,
        val filename: String,
        val url: String,
        val deps: List<String> = emptyList()
    )

    /** Proje kimliklerinden (id) basliklari alir. */
    fun projects(ids: List<String>): List<Hit> {
        if (ids.isEmpty()) return emptyList()
        val arr = JSONArray(getText("https://api.modrinth.com/v2/projects?ids=" + enc(JSONArray(ids).toString())))
        val out = ArrayList<Hit>()
        for (i in 0 until arr.length()) {
            val h = arr.getJSONObject(i)
            out.add(Hit(h.getString("id"), h.getString("title"), h.optString("description", ""), if (h.isNull("icon_url")) "" else h.getString("icon_url"), h.optLong("downloads", 0L)))
        }
        return out
    }

    /** Projenin dosya surumleri (en yeni basta). mc/loader bos ise filtre yok. */
    fun versions(projectId: String, mc: String, loader: String?): List<Ver> {
        val q = StringBuilder("https://api.modrinth.com/v2/project/" + projectId + "/version?")
        val parts = ArrayList<String>()
        if (mc.isNotBlank()) parts.add("game_versions=" + enc("[\"" + mc.trim() + "\"]"))
        if (loader != null) parts.add("loaders=" + enc("[\"" + loader + "\"]"))
        q.append(parts.joinToString("&"))
        val arr = JSONArray(getText(q.toString()))
        val out = ArrayList<Ver>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val files = o.getJSONArray("files")
            if (files.length() == 0) continue
            var f = files.getJSONObject(0)
            for (j in 0 until files.length()) if (files.getJSONObject(j).optBoolean("primary", false)) f = files.getJSONObject(j)
            out.add(
                Ver(
                    o.optString("name", ""), o.optString("version_number", ""),
                    strList(o.optJSONArray("game_versions")), strList(o.optJSONArray("loaders")),
                    f.getString("filename").replace(Regex("[^A-Za-z0-9._ -]"), "_"), f.getString("url"),
                    run {
                        val d = o.optJSONArray("dependencies")
                        val ids = ArrayList<String>()
                        if (d != null) for (j in 0 until d.length()) {
                            val x = d.getJSONObject(j)
                            if (x.optString("dependency_type") == "required" && !x.isNull("project_id")) ids.add(x.getString("project_id"))
                        }
                        ids
                    }
                )
            )
        }
        return out
    }

    fun fetchTo(url: String, out: File, onProgress: ((Int) -> Unit)? = null) {
        val c = open(url)
        try {
            val total = c.contentLengthLong
            c.inputStream.use { input ->
                out.outputStream().use { o ->
                    val buf = ByteArray(65536)
                    var done = 0L
                    var last = -1
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        o.write(buf, 0, n)
                        done += n
                        if (onProgress != null && total > 0) {
                            val p = (done * 100 / total).toInt()
                            if (p != last) { last = p; onProgress(p) }
                        }
                    }
                }
            }
        } finally {
            c.disconnect()
        }
    }

    data class Detail(
        val body: String,
        val categories: List<String>,
        val loaders: List<String>,
        val gameVersions: List<String>,
        val followers: Long,
        val license: String
    )

    fun stripMd(s: String): String {
        var t = s
        t = t.replace(Regex("!\\[[^\\]]*\\]\\([^)]*\\)"), "")
        t = t.replace(Regex("\\[([^\\]]*)\\]\\([^)]*\\)"), "$1")
        t = t.replace(Regex("<[^>]+>"), "")
        t = t.replace(Regex("[#*`>_~]"), "")
        t = t.replace(Regex("\\n{3,}"), "\n\n")
        return t.trim()
    }

    private fun strList(a: JSONArray?): List<String> {
        val out = ArrayList<String>()
        if (a != null) for (i in 0 until a.length()) out.add(a.getString(i))
        return out
    }

    fun detail(projectId: String): Detail {
        val o = JSONObject(getText("https://api.modrinth.com/v2/project/" + projectId))
        val lic = o.optJSONObject("license")
        return Detail(
            if (o.isNull("body")) "" else o.getString("body"),
            strList(o.optJSONArray("categories")),
            strList(o.optJSONArray("loaders")),
            strList(o.optJSONArray("game_versions")),
            o.optLong("followers", 0L),
            if (lic == null) "" else lic.optString("name", "")
        )
    }

    /** Otomatik makine cevirisi (Google Translate herkese acik ucu). Basarisiz olursa hata verir. */
    fun translate(text: String): String {
        val parts = ArrayList<String>()
        var cur = StringBuilder()
        for (p in text.split("\n\n")) {
            if (cur.length + p.length > 1200 && cur.isNotEmpty()) {
                parts.add(cur.toString())
                cur = StringBuilder()
            }
            cur.append(p).append("\n\n")
        }
        if (cur.isNotEmpty()) parts.add(cur.toString())
        val out = StringBuilder()
        for (part in parts.take(4)) {
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=tr&dt=t&q=" + enc(part)
            val arr = JSONArray(getText(url)).getJSONArray(0)
            for (i in 0 until arr.length()) out.append(arr.getJSONArray(i).getString(0))
        }
        return out.toString().trim()
    }

    /** Mojang surum listesi: (id, tur). tur: release, snapshot, old_beta, old_alpha. En yeni basta. */
    fun mcVersions(): List<Pair<String, String>> {
        val arr = JSONObject(getText("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json")).getJSONArray("versions")
        val out = ArrayList<Pair<String, String>>()
        for (i in 0 until arr.length()) {
            val v = arr.getJSONObject(i)
            out.add(Pair(v.getString("id"), v.getString("type")))
        }
        return out
    }

    private fun hash(s: String): String = Integer.toHexString(s.hashCode()) + "_" + s.length

    /** Arama sonuclarini diske kaydeder: sonraki acilista aninda gorunur. */
    fun saveHits(dir: File, key: String, list: List<Hit>) {
        try {
            val d = File(dir, "mcache")
            d.mkdirs()
            val a = JSONArray()
            for (h in list) a.put(JSONObject().put("id", h.id).put("t", h.title).put("d", h.desc).put("i", h.icon).put("n", h.downloads))
            File(d, hash(key) + ".json").writeText(a.toString())
        } catch (e: Exception) {
        }
    }

    fun loadHits(dir: File, key: String): List<Hit>? {
        return try {
            val f = File(File(dir, "mcache"), hash(key) + ".json")
            if (!f.exists() || System.currentTimeMillis() - f.lastModified() > 3L * 24 * 3600 * 1000) return null
            val a = JSONArray(f.readText())
            val out = ArrayList<Hit>()
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                out.add(Hit(o.getString("id"), o.getString("t"), o.getString("d"), o.getString("i"), o.getLong("n")))
            }
            out
        } catch (e: Exception) {
            null
        }
    }

    /** Ikon: once diskten, yoksa indirir, kucultur (96px) ve diske yazar. */
    fun icon(url: String, dir: File? = null): Bitmap? {
        return try {
            val f = if (dir != null) File(File(dir, "icons"), hash(url) + ".png") else null
            if (f != null && f.exists()) {
                val b = BitmapFactory.decodeFile(f.absolutePath)
                if (b != null) return b
            }
            val bytes = run {
                val c = open(url)
                try {
                    c.inputStream.use { it.readBytes() }
                } finally {
                    c.disconnect()
                }
            }
            val bo = BitmapFactory.Options()
            bo.inJustDecodeBounds = true
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bo)
            var ss = 1
            while (bo.outWidth / (ss * 2) >= 128) ss *= 2
            val opt = BitmapFactory.Options()
            opt.inSampleSize = ss
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opt)
            if (bmp != null && f != null) {
                try {
                    f.parentFile?.mkdirs()
                    f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                } catch (e: Exception) {
                }
            }
            bmp
        } catch (e: Exception) {
            null
        }
    }
}
