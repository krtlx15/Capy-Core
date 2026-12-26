package com.capy.launcher

import android.content.Context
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
import kotlinx.coroutines.launch

/** Capy "Yeni instance" kurulumu. Oyun motorunun (GameInstaller) uzerinden calisir. */
object CapyInstall {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    var installer by mutableStateOf<GameInstaller?>(null)
    var preparing by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var doneName by mutableStateOf<String?>(null)
    private var playAfter = false

    fun busy() = preparing || installer != null

    fun reset() {
        error = null
        doneName = null
    }

    fun safeName(s: String) = s.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().ifBlank { "Capy" }

    fun start(ctx: Context, nameIn: String, mc: String, loader: String, play: Boolean = false) {
        if (busy()) return
        reset()
        playAfter = play
        val name = safeName(nameIn)
        if (VersionsManager.isVersionExists(name)) {
            error = "Bu isimde bir instance zaten var: $name"
            return
        }
        val app = ctx.applicationContext
        preparing = true
        scope.launch {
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
                        installer = null
                        error = th.message ?: th.toString()
                    },
                    onGameAlreadyInstalled = {
                        installer = null
                        error = "Bu instance zaten kurulu"
                    }
                )
            } catch (e: Exception) {
                preparing = false
                installer = null
                error = e.message ?: e.toString()
            }
        }
    }

    fun cancel() {
        installer?.cancelInstall()
        installer = null
        preparing = false
    }
}
