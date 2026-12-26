package com.capy.launcher

import android.content.Context
import java.io.File
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.fabric.FabricVersions
import com.movtery.zalithlauncher.game.addons.modloader.fabriclike.quilt.QuiltVersions
import com.movtery.zalithlauncher.game.addons.modloader.forgelike.forge.ForgeVersions
import com.movtery.zalithlauncher.game.addons.modloader.forgelike.neoforge.NeoForgeVersions
import com.movtery.zalithlauncher.game.addons.modloader.optifine.OptiFineVersions
import com.movtery.zalithlauncher.game.download.game.GameDownloadInfo
import com.movtery.zalithlauncher.game.download.game.GameInstaller
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Capy "Yeni instance" kurulumu. Oyun motorunun (GameInstaller) uzerinden calisir. */
object CapyInstall {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    var installer by mutableStateOf<GameInstaller?>(null)
    var preparing by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var doneName by mutableStateOf<String?>(null)
    private var playAfter = false
    private var last: List<String>? = null
    private var job: kotlinx.coroutines.Job? = null
    /** Ilk acilis kurulumu bu oturumda bir kez denenir. */
    var autoTried = false
    var currentName by mutableStateOf("")
    var panelOpen by mutableStateOf(false)

    fun busy() = preparing || installer != null

    fun reset() {
        error = null
        doneName = null
    }

    fun safeName(s: String): String {
        val tr = "çÇğĞıİöÖşŞüÜ"
        val en = "cCgGiIoOsSuU"
        val plain = s.map { c -> tr.indexOf(c).let { if (it >= 0) en[it] else c } }.joinToString("")
        return plain.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().ifBlank { "Capy" }
    }

    fun retry(ctx: Context) {
        val l = last ?: return
        reset()
        start(ctx, l[0], l[1], l[2], playAfter)
    }

    fun start(ctx: Context, nameIn: String, mc: String, loader: String, play: Boolean = false) {
        if (busy()) return
        reset()
        playAfter = play
        val name = safeName(nameIn)
        last = listOf(name, mc, loader)
        currentName = name
        if (VersionsManager.isVersionExists(name)) {
            // yarim kalmis kurulumdan kalan klasor: icinde dunya yoksa temizle
            val folder = File(com.movtery.zalithlauncher.game.path.getVersionsHome(), name)
            val listed = VersionsManager.versions.value.any { it.getVersionName() == name && it.isValid() }
            val hasWorlds = File(folder, "saves").list()?.isNotEmpty() == true
            if (listed || hasWorlds) {
                error = "Bu isimde bir instance zaten var: $name"
                return
            }
            folder.deleteRecursively()
        }
        val app = ctx.applicationContext
        preparing = true
        job = scope.launch {
            run(app, name, mc, loader, 1)
        }
    }

    private suspend fun run(app: Context, name: String, mc: String, loader: String, attempt: Int) {
            try {
                val info: GameDownloadInfo = when (loader) {
                    "Vanilla" -> GameDownloadInfo(mc, name)
                    "Fabric" -> {
                        val l = FabricVersions.fetchFabricLoaderList(mc)
                        val v = l?.firstOrNull { it.stable } ?: l?.firstOrNull()
                            ?: throw RuntimeException("Bu sürüm için Fabric bulunamadı")
                        GameDownloadInfo(mc, name, fabric = v)
                    }
                    "Quilt" -> {
                        val l = QuiltVersions.fetchQuiltLoaderList(mc)
                        val v = l?.firstOrNull { it.stable } ?: l?.firstOrNull()
                            ?: throw RuntimeException("Bu sürüm için Quilt bulunamadı")
                        GameDownloadInfo(mc, name, quilt = v)
                    }
                    "Forge" -> {
                        val l = ForgeVersions.fetchForgeList(mc)
                        val v = l?.firstOrNull { it.isRecommended } ?: l?.firstOrNull()
                            ?: throw RuntimeException("Bu sürüm için Forge bulunamadı")
                        GameDownloadInfo(mc, name, forge = v)
                    }
                    "NeoForge" -> {
                        val l = NeoForgeVersions.fetchNeoForgeList(gameVersion = mc)
                        val v = l?.firstOrNull()
                            ?: throw RuntimeException("Bu sürüm için NeoForge bulunamadı")
                        GameDownloadInfo(mc, name, neoforge = v)
                    }
                    "OptiFine" -> {
                        val v = OptiFineVersions.fetchOptiFineList(gameVersion = mc)
                            ?.firstOrNull()
                            ?: throw RuntimeException("Bu sürüm için OptiFine bulunamadı")
                        GameDownloadInfo(mc, name, optifine = v)
                    }
                    else -> throw RuntimeException("$loader henüz desteklenmiyor")
                }
                val inst = GameInstaller(app, info, scope)
                installer = inst
                preparing = false
                inst.installGame(
                    onInstalled = { v ->
                        installer = null
                        VersionsManager.refresh("[Capy] install", v)
                        doneName = v
                        if (playAfter) {
                            playAfter = false
                            VersionsManager.saveCurrentVersion(v)
                            CapyBridge.play()
                        }
                    },
                    onError = { th ->
                        // yarim kalan instance klasorunu sil (inen oyun dosyalari durur)
                        inst.cancelInstall()
                        installer = null
                        if (attempt < 3) {
                            preparing = true
                            job = scope.launch {
                                delay(3000)
                                run(app, name, mc, loader, attempt + 1)
                            }
                        } else {
                            error = friendly(th)
                        }
                    },
                    onGameAlreadyInstalled = {
                        installer = null
                        error = "Bu instance zaten kurulu"
                    }
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                preparing = false
                installer = null
                error = friendly(e)
            }
    }

    /** Ekrana teknik hata, dosya yolu veya paket adi yazilmaz (ayrinti gunlukte kalir). */
    private fun friendly(th: Throwable): String {
        val m = th.message ?: ""
        return if (m.startsWith("Bu sürüm için")) m else "Instance kurulamadı, tekrar deneyiniz."
    }

    fun cancel() {
        job?.cancel()
        installer?.cancelInstall()
        installer = null
        preparing = false
    }
}
