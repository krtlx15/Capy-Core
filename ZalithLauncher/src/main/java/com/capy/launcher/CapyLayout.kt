package com.capy.launcher

import androidx.compose.ui.graphics.Color
import com.movtery.layer_controller.data.ButtonPosition
import com.movtery.layer_controller.data.ButtonShape
import com.movtery.layer_controller.data.ButtonSize
import com.movtery.layer_controller.data.ButtonStyle
import com.movtery.layer_controller.data.NormalData
import com.movtery.layer_controller.data.TextAlignment
import com.movtery.layer_controller.data.VisibilityType
import com.movtery.layer_controller.data.lang.TranslatableString
import com.movtery.layer_controller.event.ClickEvent
import com.movtery.layer_controller.layout.ControlLayer
import com.movtery.layer_controller.layout.ControlLayout
import java.util.UUID
import kotlin.math.roundToInt

/** Capy editorundeki tuslari oyun motorunun kontrol duzeni bicimine cevirir. */
object CapyLayout {
    private fun id() = UUID.randomUUID().toString().replace("-", "").take(18)

    private fun text(s: String) = TranslatableString(s, emptyList())

    private fun key(k: String) = ClickEvent(ClickEvent.Type.Key, k)

    private fun launcher(k: String) = ClickEvent(ClickEvent.Type.LauncherEvent, k)

    private val named = mapOf(
        "Space" to "SPACE", "Shift" to "LEFT_SHIFT", "Sol Shift" to "LEFT_SHIFT", "Sağ Shift" to "RIGHT_SHIFT",
        "Ctrl" to "LEFT_CONTROL", "Sol Ctrl" to "LEFT_CONTROL", "Sağ Ctrl" to "RIGHT_CONTROL",
        "Alt" to "LEFT_ALT", "Sol Alt" to "LEFT_ALT", "Sağ Alt" to "RIGHT_ALT",
        "Tab" to "TAB", "Esc" to "ESCAPE", "Enter" to "ENTER", "Backspace" to "BACKSPACE",
        "Caps Lock" to "CAPS_LOCK", "Insert" to "INSERT", "Delete" to "DELETE", "Home" to "HOME", "End" to "END",
        "Page Up" to "PAGE_UP", "Page Down" to "PAGE_DOWN", "Print Screen" to "PRINT_SCREEN", "Pause" to "PAUSE",
        "Süper" to "LEFT_SUPER", "↑ Yukarı" to "UP", "↓ Aşağı" to "DOWN", "← Sol" to "LEFT", "→ Sağ" to "RIGHT",
        "Num +" to "KP_ADD", "Num -" to "KP_SUBTRACT", "Num *" to "KP_MULTIPLY", "Num /" to "KP_DIVIDE",
        "Num ." to "KP_DECIMAL", "Num Enter" to "KP_ENTER", "Num Lock" to "NUM_LOCK",
        "`" to "GRAVE_ACCENT", "-" to "MINUS", "=" to "EQUAL", "[" to "LEFT_BRACKET", "]" to "RIGHT_BRACKET",
        "\\" to "BACKSLASH", ";" to "SEMICOLON", "'" to "APOSTROPHE", "," to "COMMA", "." to "PERIOD", "/" to "SLASH"
    )

    private fun event(name: String): ClickEvent? = when (name) {
        "Sol tık" -> launcher("GLFW_MOUSE_BUTTON_LEFT")
        "Sağ tık" -> launcher("GLFW_MOUSE_BUTTON_RIGHT")
        "Orta tık" -> launcher("GLFW_MOUSE_BUTTON_MIDDLE")
        "Scroll yukarı" -> launcher("launcher.event.scroll_up")
        "Scroll aşağı" -> launcher("launcher.event.scroll_down")
        "Klavye aç" -> launcher("launcher.event.switch_ime")
        "Menü", "Fare aç/kapa" -> launcher("launcher.event.switch_menu")
        else -> {
            val code = named[name]
                ?: if (name.startsWith("Num ") && name.length == 5) "KP_" + name.last()
                else if (name.matches(Regex("[A-Z]|[0-9]|F([1-9]|1[0-2])"))) name
                else null
            code?.let { key("GLFW_KEY_$it") }
        }
    }

    private val moveKeys = setOf("W", "A", "S", "D", "Space", "Shift", "Sol Shift")

    fun build(name: String, keys: List<KeyDef>, refH: Float, screenWidthPx: Float): ControlLayout {
        val pxPerUnit = screenWidthPx / 960f
        val styles = ArrayList<ButtonStyle>()
        val main = ArrayList<NormalData>()
        val gui = ArrayList<NormalData>()
        val mainUuid = id()

        for (k in keys) {
            val maps = k.mapping.split("|").filter { it.isNotBlank() }
            val isHide = "GUI gizle" in maps
            val events = if (isHide) listOf(ClickEvent(ClickEvent.Type.SwitchLayer, mainUuid))
            else maps.mapNotNull { event(it) }

            val bg = Color(k.bg).copy(alpha = (0.55f * k.alpha).coerceIn(0f, 1f))
            val line = Color(k.line).copy(alpha = 0.8f)
            val light = 0.299f * Color(k.bg).red + 0.587f * Color(k.bg).green + 0.114f * Color(k.bg).blue > 0.6f
            val content = if (light) Color.Black else Color.White
            val radius = ButtonShape((k.corner / 100f * minOf(k.w, k.h) * pxPerUnit / 2f).coerceIn(0f, 100f))
            // cerceve yalnizca kullanici vurgu genisligi verdiyse cizilir
            val border = if (k.stroke <= 0f) 0 else (k.stroke / 100f * 5f).roundToInt().coerceIn(1, 50)
            val cfg = ButtonStyle.StyleConfig(
                alpha = 1f,
                pressedAlpha = 1f,
                backgroundColor = bg,
                pressedBackgroundColor = Color.Gray.copy(alpha = 0.7f),
                contentColor = content,
                pressedContentColor = Color.White,
                fontSize = null,
                pressedFontSize = null,
                borderWidth = border,
                pressedBorderWidth = border,
                borderColor = line,
                pressedBorderColor = line,
                borderRadius = radius,
                pressedBorderRadius = radius
            )
            val styleId = id()
            styles.add(ButtonStyle(k.label, styleId, false, true, cfg, cfg))

            val w = k.w.coerceIn(10f, 960f)
            val h = k.h.coerceIn(10f, refH)
            val x = if (960f - w > 0f) (k.x / (960f - w) * 10000f).roundToInt().coerceIn(0, 10000) else 0
            val y = if (refH - h > 0f) (k.y / (refH - h) * 10000f).roundToInt().coerceIn(0, 10000) else 0

            val button = NormalData(
                text = text(k.label),
                uuid = id(),
                position = ButtonPosition(x, y),
                buttonSize = ButtonSize(
                    type = ButtonSize.Type.Percentage,
                    widthDp = 50f,
                    heightDp = 50f,
                    widthPercentage = (w / 960f * 10000f).roundToInt().coerceIn(100, 10000),
                    heightPercentage = (h / refH * 10000f).roundToInt().coerceIn(100, 10000),
                    widthReference = ButtonSize.Reference.ScreenWidth,
                    heightReference = ButtonSize.Reference.ScreenHeight
                ),
                buttonStyle = styleId,
                textAlignment = TextAlignment.Center,
                textBold = true,
                visibilityType = if (maps.any { it in moveKeys }) VisibilityType.IN_GAME else VisibilityType.ALWAYS,
                _clickEvents = events,
                isSwipple = false,
                isPenetrable = maps.any { it == "Sol tık" || it == "Sağ tık" },
                isToggleable = k.toggle
            )
            if (isHide) gui.add(button) else main.add(button)
        }

        fun layer(layerName: String, uuid: String, buttons: List<NormalData>) = ControlLayer(
            name = layerName,
            uuid = uuid,
            hide = false,
            hideWhenMouse = true,
            hideWhenGamepad = true,
            visibilityType = VisibilityType.ALWAYS,
            normalButtons = buttons
        )

        return ControlLayout(
            info = ControlLayout.Info(
                name = text("Capy - $name"),
                author = text("Capy Launcher"),
                description = text(""),
                versionCode = 1,
                versionName = "1.0"
            ),
            layers = listOf(layer("tuslar", mainUuid, main), layer("gizle", id(), gui)),
            styles = styles,
            editorVersion = 12
        )
    }
}
