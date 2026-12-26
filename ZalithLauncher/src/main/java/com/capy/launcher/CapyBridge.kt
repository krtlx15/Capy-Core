package com.capy.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Capy arayuzu ile oyun cekirdegi arasindaki kopru. MainActivity doldurur. */
object CapyBridge {
    var play: () -> Unit = {}
    /** Cekirdegin istedigi Capy sayfasi ("home", "accounts"...). */
    var route by mutableStateOf<String?>(null)
}
