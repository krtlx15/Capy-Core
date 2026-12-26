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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
    var forward by remember { mutableStateOf(true) }
    val nav = remember {
        Nav(
            go = { r ->
                if (r == "loading") CapyBridge.play()
                else if (r != stack.last()) { forward = true; stack = stack + r }
            },
            back = { if (stack.size > 1) { forward = false; stack = stack.dropLast(1) } },
            home = { if (stack != listOf("home")) { forward = false; stack = listOf("home") } },
            reset = { r -> forward = true; stack = listOf(r) }
        )
    }
    // kurulum basarisizsa ana menuye don ve kisa bir uyari goster
    val installError = CapyInstall.error
    val appContext = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(installError) {
        if (installError != null) {
            toast(appContext, installError)
            CapyInstall.reset()
            CapyInstall.panelOpen = false
            nav.home()
        }
    }
    val installed = CapyInstall.doneName
    LaunchedEffect(installed) {
        if (installed != null) {
            toast(appContext, "Kuruldu: " + installed)
            CapyInstall.reset()
            CapyInstall.panelOpen = false
        }
    }
    // controlmap klasoru ilk acilistan itibaren dolu olsun
    LaunchedEffect(Unit) { st.applyLayoutToGame() }
    val pending = CapyBridge.route
    LaunchedEffect(pending) {
        if (pending != null) {
            if (pending == "home") nav.home() else nav.go(pending)
            CapyBridge.route = null
        }
    }
    val skinRevision by com.movtery.zalithlauncher.game.account.wardrobe.skin.AccountSkinStore.revision.collectAsState()
    LaunchedEffect(skinRevision) { st.skinTick++ }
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
                val dir = if (forward) 1 else -1
                (slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { dir * it / 8 } + fadeIn(tween(220)) +
                    scaleIn(tween(260, easing = FastOutSlowInEasing), initialScale = 0.97f)) togetherWith
                    (slideOutHorizontally(tween(200)) { -dir * it / 12 } + fadeOut(tween(160)))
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
                "files" -> FilesScreen(st, nav)
                "skin" -> SkinScreen(st, nav)
                "instance" -> InstanceScreen(st, nav)
                "newinstance" -> NewInstanceScreen(st, nav)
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
        delay(900)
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
    var msDialog by remember { mutableStateOf(false) }
    if (msDialog) MicrosoftDialog { msDialog = false }
    Box(Modifier.fillMaxSize().background(Color(0xFF140D08)), contentAlignment = Alignment.Center) {
        SceneBg(0.4f, 4)
        Column(
            Modifier.imePadding().padding(vertical = 8.dp).width(420.dp).card(22)
                .verticalScroll(rememberScrollState()).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Hesap ekle", color = C.cream, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
            NameForm(st) { nav.home() }
            CapyBtn("Microsoft ile giriş", Modifier.fillMaxWidth()) { msDialog = true }
        }
    }
}
