package com.capy.launcher

/** Capy arayuzu ile oyun motoru (Zalith cekirdegi) arasindaki kopru. MainActivity doldurur. */
object CapyBridge {
    var play: () -> Unit = {}
    /** hedef: "accounts", "settings", "download", "versions", "main" */
    var openEngine: (String) -> Unit = {}
}
