package com.ung6.ddaymuseum.logic

import com.ung6.ddaymuseum.data.Background
import com.ung6.ddaymuseum.data.BgFit
import kotlin.math.max
import kotlin.math.min

/**
 * 배경 그림이 화면 어디에 놓이는지 계산한다. 앱 화면·위젯·라이브 배경화면이 모두 이 계산 하나를 쓴다.
 * '꽉 채우기'에서는 그림이 화면보다 작아지거나 화면 밖으로 밀려 빈 바탕이 보이는 일이 없게 막는다.
 */
object Place {
    data class Rect(val left: Float, val top: Float, val width: Float, val height: Float) {
        val right get() = left + width
        val bottom get() = top + height
    }

    /** 확대하기 전, 화면에 맞춘 배율. */
    fun base(fit: BgFit, iw: Int, ih: Int, w: Float, h: Float): Float =
        if (fit == BgFit.CROP) max(w / iw, h / ih) else min(w / iw, h / ih)

    /** 꽉 채우기일 때 빈 곳이 안 생기는 범위로 확대·위치를 맞춘다. */
    fun clamp(bg: Background, iw: Int, ih: Int, w: Float, h: Float): Background {
        if (bg.fit != BgFit.CROP || iw <= 0 || ih <= 0 || w <= 0f || h <= 0f) return bg
        val s = bg.scale.coerceAtLeast(1f)
        val k = base(BgFit.CROP, iw, ih, w, h) * s
        val mx = max(0f, (iw * k - w) / 2f / w)
        val my = max(0f, (ih * k - h) / 2f / h)
        return bg.copy(scale = s, offsetX = bg.offsetX.coerceIn(-mx, mx), offsetY = bg.offsetY.coerceIn(-my, my))
    }

    fun of(bg: Background, iw: Int, ih: Int, w: Float, h: Float): Rect {
        val b = clamp(bg, iw, ih, w, h)
        val s = base(b.fit, iw, ih, w, h) * b.scale
        val dw = iw * s
        val dh = ih * s
        return Rect(w / 2 + b.offsetX * w - dw / 2, h / 2 + b.offsetY * h - dh / 2, dw, dh)
    }

    /** 폰 화면에서 고른 부분(가운데 지점)이 다른 크기의 칸에서도 가운데에 오게 바꾼다(위젯용). */
    fun refocus(bg: Background, iw: Int, ih: Int, fromW: Float, fromH: Float, toW: Float, toH: Float): Background {
        if (bg.fit != BgFit.CROP) return bg.copy(offsetX = 0f, offsetY = 0f)
        val a = clamp(bg, iw, ih, fromW, fromH)
        val k1 = base(BgFit.CROP, iw, ih, fromW, fromH) * a.scale
        val k2 = base(BgFit.CROP, iw, ih, toW, toH) * a.scale
        val x = a.offsetX * fromW / (iw * k1) * (iw * k2) / toW
        val y = a.offsetY * fromH / (ih * k1) * (ih * k2) / toH
        return clamp(a.copy(offsetX = x, offsetY = y), iw, ih, toW, toH)
    }

    /** 보조 글씨(80% 흰색)까지 4.5:1로 읽히는 가장 밝은 바탕(sRGB 0~1). */
    const val READABLE = 0.385f

    /** 밝기 luma(0~1)인 바탕 위 칸이 흰 글씨를 읽게 하려면 검정을 얼마나 덮어야 하는지. */
    fun panelFloor(luma: Float): Float = if (luma <= READABLE) 0f else 1f - READABLE / luma
}
