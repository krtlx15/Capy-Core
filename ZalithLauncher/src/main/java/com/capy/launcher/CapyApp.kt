package com.capy.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay

@Composable
fun CapyApp(st: AppState) {
    var stack by remember { mutableStateOf(listOf("splash")) }
    val nav = remember {
        Nav(
            go = { r ->
                when (r) {
                    "accounts" -> CapyBridge.openEngine("accounts")
                    "settings", "control" -> CapyBridge.openEngine("settings")
                    "instance" -> CapyBridge.openEngine("versions")
                    "loading" -> CapyBridge.play()
                    else -> stack = stack + r
                }
            },
            back = { if (stack.size > 1) stack = stack.dropLast(1) },
            home = { stack = listOf("home") },
            reset = { r -> stack = listOf(r) }
        )
    }
    val engVersions by com.movtery.zalithlauncher.game.version.installed.VersionsManager.versions.collectAsState()
    val engCurV by com.movtery.zalithlauncher.game.version.installed.VersionsManager.currentVersion.collectAsState()
    val engAccs by com.movtery.zalithlauncher.game.account.AccountsManager.accountsFlow.collectAsState()
    val engCurA by com.movtery.zalithlauncher.game.account.AccountsManager.currentAccountFlow.collectAsState()
    LaunchedEffect(engVersions, engCurV) {
        st.applyVersions(engVersions, engCurV?.getVersionName())
    }
    LaunchedEffect(engAccs, engCurA) {
        st.applyAccounts(engAccs.map { it.username }, engCurA?.username)
    }
    BackHandler(enabled = stack.size > 1) { nav.back() }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val scale = (maxWidth.value / 1000f).coerceIn(0.6f, 2.5f)
        val d0 = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d0.density * scale, d0.fontScale)) {
        AnimatedContent(
            targetState = stack.last(),
            transitionSpec = {
                (fadeIn(tween(450)) + slideInVertically(tween(450), initialOffsetY = { it / 14 })) togetherWith fadeOut(tween(150))
            },
            label = "nav"
        ) { r ->
            when (r) {
                "splash" -> Splash(st, nav)
                "login" -> Login(st, nav)
                "home" -> HomeScreen(st, nav)
                "mods" -> ModsScreen(st, nav)
                "settings" -> SettingsScreen(st, nav)
                "control" -> ControlScreen(st, nav)
                "accounts" -> AccountsScreen(st, nav)
                "info" -> InfoScreen(st, nav)
                "instance" -> InstanceScreen(st, nav)
                "newinstance" -> NewInstanceScreen(st, nav)
                "loading" -> LoadingScreen(st, nav)
                else -> HomeScreen(st, nav)
            }
        }
        }
    }
}

@Composable
fun SceneBg(alpha: Float = 0.45f, seed: Int = 0) {
    SceneVar(seed, alpha)
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xCC140D08), Color(0xF0140D08)))
        )
    )
}

@Composable
fun Splash(st: AppState, nav: Nav) {
    var done by remember { mutableStateOf(false) }
    fun next() {
        if (done) return
        done = true
        if (st.account == null) nav.reset("login") else nav.home()
    }
    LaunchedEffect(Unit) {
        delay(2400)
        next()
    }
    val t = rememberInfiniteTransition(label = "bob")
    val dy by t.animateFloat(
        0f, -10f,
        infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse), label = "dy"
    )
    Box(Modifier.fillMaxSize().background(Color(0xFF140D08)).clickable { next() }) {
        SceneBg(0.5f, 2)
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painterResource(com.movtery.zalithlauncher.R.drawable.capy_logo), "Capy Launcher",
                Modifier.size(220.dp).graphicsLayer { translationY = dy * density },
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.height(6.dp))
            Row {
                Text("CAPY ", color = C.gold, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 5.sp)
                Text("LAUNCHER", color = C.cream, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 5.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text("Devam etmek için dokun", color = C.mute, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun Login(st: AppState, nav: Nav) {
    var name by remember { mutableStateOf("") }
    val ok = Regex("^[A-Za-z0-9_]{3,16}$").matches(name)
    var msDialog by remember { mutableStateOf(false) }
    if (msDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { msDialog = false },
            containerColor = Color(0xFF2D2016),
            title = { Text("Microsoft girişi", color = C.cream, fontWeight = FontWeight.ExtraBold) },
            text = { Text("Krtlx_15 Microsoft girişleri için izin alamadı, o yüzden cracked kullan.", color = C.cream, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            confirmButton = { CapyBtn("Tamam", primary = true) { msDialog = false } }
        )
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF140D08)), contentAlignment = Alignment.Center) {
        SceneBg(0.4f, 4)
        Column(
            Modifier.width(420.dp).card(22).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Hesap ekle", color = C.cream, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(4.dp))
            Text("Oynamak için bir hesap seç", color = C.mute, fontSize = 13.sp)
            Spacer(Modifier.height(16.dp))
            CapyBtn("Microsoft ile giriş", Modifier.fillMaxWidth()) { msDialog = true }
            Spacer(Modifier.height(14.dp))
            Label("Çevrimdışı oyuncu adı")
            Spacer(Modifier.height(6.dp))
            CapyField(name, { name = it.take(16) }, "Oyuncu adı (3-16, harf/rakam/_)", Modifier.fillMaxWidth())
            Spacer(Modifier.height(14.dp))
            CapyBtn("Çevrimdışı devam", Modifier.fillMaxWidth(), primary = true, enabled = ok) {
                st.addAccount(name)
                nav.home()
            }
        }
    }
}

@Composable
fun LoadingScreen(st: AppState, nav: Nav) {
    val stages = listOf("Hesap kontrol ediliyor", "Oyun dosyaları kontrol ediliyor", "Java hazırlanıyor", "Oyun başlatılıyor")
    var step by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (step < stages.size) {
            delay(900)
            step++
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF140D08)), contentAlignment = Alignment.Center) {
        SceneBg(0.55f, 5)
        Column(Modifier.width(460.dp).card(22).padding(22.dp)) {
            Text(st.cur().name, color = C.cream, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(12.dp))
            for ((i, s) in stages.withIndex()) {
                Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (i < step) Text("✓", color = C.sage, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(30.dp))
                    else if (i == step) CircularProgressIndicator(Modifier.size(20.dp), color = C.gold, strokeWidth = 3.dp)
                    else Text("•", color = C.mute, fontSize = 18.sp, modifier = Modifier.width(30.dp))
                    if (i == step) Spacer(Modifier.width(10.dp))
                    Text(s, color = if (i <= step) C.cream else C.mute, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (step >= stages.size) {
                Column(
                    Modifier.fillMaxWidth().card(14).background(C.bad.copy(alpha = 0.10f)).padding(14.dp)
                ) {
                    Text(
                        "Oyun çekirdeği bu sürümde henüz yok.",
                        color = C.bad, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Arayüz hazır ama Minecraft'ı çalıştıran kısım henüz eklenmedi. Bu yüzden oyun açılmıyor.",
                        color = C.cream, fontSize = 13.sp
                    )
                }
                Spacer(Modifier.height(12.dp))
                CapyBtn("Geri dön", Modifier.fillMaxWidth(), primary = true) { nav.home() }
            } else {
                Text("Yüzde göstermiyorum: gerçek ilerlemeyi bilmiyorum.", color = C.mute, fontSize = 12.sp, textAlign = TextAlign.Start)
                Spacer(Modifier.height(12.dp))
                CapyBtn("İptal", Modifier.fillMaxWidth()) { nav.home() }
            }
        }
    }
}
