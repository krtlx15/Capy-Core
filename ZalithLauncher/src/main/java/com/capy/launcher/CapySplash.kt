package com.capy.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.movtery.zalithlauncher.components.InstallableItem
import com.movtery.zalithlauncher.ui.screens.splash.SplashOperation

/** Ilk acilis (bilesen cikarma) ekrani. Capy tasarimi, otomatik baslar. */
@Composable
fun CapySplashScreen(
    op: Any?,
    items: List<InstallableItem>,
    startAllTask: () -> Unit,
    onWelcomeFinished: () -> Unit,
    onExit: () -> Unit
) {
    LaunchedEffect(op) {
        when (op) {
            is SplashOperation.Welcome -> onWelcomeFinished()
            is SplashOperation.Unpacking -> startAllTask()
            else -> {}
        }
    }
    val states = items.map { it.state.collectAsState().value }
    val done = states.count { it == InstallableItem.State.FINISHED }
    val failed = states.any { it == InstallableItem.State.FAILED }
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(C.bgTop, C.bgBot))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.width(420.dp).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painterResource(com.movtery.zalithlauncher.R.drawable.capy_logo), null,
                Modifier.size(110.dp)
            )
            Text("Capy Launcher", color = C.gold2, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            when {
                op is SplashOperation.ArchMismatch -> {
                    Text("Bu APK cihazının işlemcisine uymuyor.", color = C.bad, fontSize = 15.sp, textAlign = TextAlign.Center)
                    CapyBtn("Çık", Modifier.fillMaxWidth(), primary = true) { onExit() }
                }
                op is SplashOperation.Unpacking && items.isNotEmpty() -> {
                    Text(
                        if (failed) "Bir şey ters gitti" else "İlk açılış için hazırlanıyor… (bir kere sürer)",
                        color = if (failed) C.bad else C.cream, fontSize = 15.sp, textAlign = TextAlign.Center
                    )
                    LinearProgressIndicator(
                        progress = { if (items.isEmpty()) 0f else done.toFloat() / items.size },
                        modifier = Modifier.fillMaxWidth().height(10.dp),
                        color = C.gold, trackColor = C.bgTop
                    )
                    Text("$done / ${items.size}", color = C.mute, fontSize = 13.sp)
                    if (failed) CapyBtn("Tekrar dene", Modifier.fillMaxWidth(), primary = true) { startAllTask() }
                }
                else -> {
                    Text("Açılıyor…", color = C.mute, fontSize = 15.sp)
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(Modifier.fillMaxWidth().height(6.dp), color = C.gold, trackColor = C.bgTop)
                }
            }
        }
    }
}
