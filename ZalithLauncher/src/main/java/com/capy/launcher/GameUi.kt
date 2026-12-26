package com.capy.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.ControlSettings
import com.movtery.zalithlauncher.setting.GameUiSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.setting.enums.MouseControlMode
import kotlinx.coroutines.delay
import java.io.File

/** Cozunurluk secenekleri: onar onar. */
val RESOLUTIONS: List<Pair<String, String>> = (50..150 step 10).map { it.toString() to "%$it" }

/** Dokunuslar arkadaki oyuna gecmesin. */
@Composable
private fun Modifier.blockTouches(onClick: () -> Unit = {}): Modifier =
    clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

/** Oyun ilk kareyi cizene kadar gorunen Capy ekrani. */
@Composable
fun CapyGameLoading(version: String, onSkip: () -> Unit) {
    var late by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(90_000)
        late = true
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF140D08)).blockTouches()) {
        Image(painterResource(R.drawable.capy_scene), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alpha = 0.45f)
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(painterResource(R.drawable.capy_logo), "Capy Launcher", Modifier.size(150.dp))
            Text("Oyun açılıyor…", color = C.cream, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            Text(version, color = C.mute, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(Modifier.width(360.dp).height(8.dp), color = C.gold, trackColor = Color(0xFF3A2A1B))
            if (late) CapyBtn("Ekran takıldıysa dokun", fontSize = 13, onClick = onSkip)
        }
    }
}

/** Oyun icindeki Capy menusu (sagdan acilir). */
@Composable
fun CapyGameMenu(
    visible: Boolean,
    currentLayout: File?,
    onClose: () -> Unit,
    onKeyboard: () -> Unit,
    onLog: () -> Unit,
    onForceClose: () -> Unit,
    onResolution: () -> Unit,
    onLayout: (File) -> Unit
) {
    if (!visible) return
    val scroll = rememberScrollState()
    val layouts = remember {
        (PathManager.DIR_CONTROL_LAYOUTS.listFiles() ?: emptyArray())
            .filter { it.isFile && it.name.endsWith(".json") }.sortedBy { it.name }
    }
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).blockTouches(onClose)) {
        Column(
            Modifier.align(Alignment.CenterEnd).width(360.dp).fillMaxHeight().padding(8.dp).card(20)
                .blockTouches().verticalScroll(scroll).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Oyun menüsü", color = C.gold2, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                CapyBtn("✕", fontSize = 14, onClick = onClose)
            }
            CapyBtn("Oyuna dön", Modifier.fillMaxWidth(), primary = true, onClick = onClose)
            CapyBtn("Klavye aç", Modifier.fillMaxWidth()) { onClose(); onKeyboard() }
            PickRow("Çözünürlük", "", RESOLUTIONS, ((RendererSettings.resolutionRatio.getValue() + 5) / 10 * 10).coerceIn(50, 150).toString()) {
                RendererSettings.resolutionRatio.save(it.toInt())
                onResolution()
            }
            SliderRow("Kamera hızı", "", ControlSettings.mouseCaptureSensitivity.getValue(), 25, 300, "%") { ControlSettings.mouseCaptureSensitivity.save(it) }
            SliderRow("Tuş görünürlüğü", "", GameUiSettings.controlsOpacity.getValue(), 10, 100, "%") { GameUiSettings.controlsOpacity.save(it) }
            SwitchRow("Fare imleci", "Menülerde imleç göster.", ControlSettings.mouseControlMode.getValue() == MouseControlMode.SLIDE) {
                ControlSettings.mouseControlMode.save(if (it) MouseControlMode.SLIDE else MouseControlMode.CLICK)
            }
            if (layouts.size > 1) {
                PickRow("Kontrol düzeni", "", layouts.map { it.name to it.nameWithoutExtension.removePrefix("capy_") }, currentLayout?.name.orEmpty()) { name ->
                    layouts.firstOrNull { it.name == name }?.let(onLayout)
                }
            }
            CapyBtn("Günlüğü aç/kapat", Modifier.fillMaxWidth()) { onClose(); onLog() }
            CapyBtn("Oyunu zorla kapat", Modifier.fillMaxWidth()) { onClose(); onForceClose() }
        }
    }
}
