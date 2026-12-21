package com.ung6.ddaymuseum.ui

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 화면 배치 에디터의 칸 하나(design/layout.json).
 * x·y·w는 폰 화면에 대한 퍼센트, pa는 칸 바탕의 진하기, r은 모서리(dp 기준 에디터 px).
 */
data class Box(
    val show: Boolean = true,
    val x: Float = 4.17f,
    val y: Float = 10f,
    val w: Float = 91.66f,
    val s: Float = 1f,
    val tc: Color = Color.White,
    val pa: Float = 0.28f,
    val r: Float = 12f,
)

class LayoutSpec(private val home: Map<String, Box>, private val screens: Map<String, Map<String, Box>>) {
    fun home(key: String) = home[key] ?: Box()
    fun screen(screen: String, key: String) = screens[screen]?.get(key) ?: Box()

    companion object {
        fun load(context: Context): LayoutSpec = try {
            val root = Json.parseToJsonElement(context.assets.open("layout.json").bufferedReader().readText()).jsonObject
            // 칸이 아닌 값(예: "_auto": false)은 건너뛴다.
            fun boxes(o: JsonObject?) = o.orEmpty().mapNotNull { (k, v) -> (v as? JsonObject)?.let { k to box(it) } }.toMap()
            val home = boxes(root["els"] as? JsonObject)
            val sc = (root["sc"] as? JsonObject).orEmpty().mapNotNull { (k, v) -> (v as? JsonObject)?.let { k to boxes(it) } }.toMap()
            LayoutSpec(home, sc)
        } catch (e: Exception) {
            LayoutSpec(emptyMap(), emptyMap())
        }

        private fun box(o: JsonObject): Box {
            fun f(k: String, d: Float) = (o[k] as? JsonPrimitive)?.floatOrNull ?: d
            return Box(
                show = f("show", 1f) != 0f,
                x = f("x", 4.17f), y = f("y", 10f), w = f("w", 91.66f), s = f("s", 1f),
                tc = (o["tc"] as? JsonPrimitive)?.content?.let(::parseColor) ?: Color.White,
                pa = f("pa", 0.28f), r = f("r", 12f),
            )
        }
    }
}

fun parseColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (e: Exception) {
    Color.White
}

fun Color.toHex(): String {
    val argb = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())
    return String.format("#%06X", 0xFFFFFF and argb)
}
