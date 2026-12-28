package com.ung6.ddaymuseum.logic

import com.ung6.ddaymuseum.data.Background
import com.ung6.ddaymuseum.data.BgFit
import com.ung6.ddaymuseum.data.BgType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

/** 기준 A1·A2·D2 */
class PlaceTest {
    private val w = 1440f
    private val h = 3120f

    private fun covers(r: Place.Rect, w: Float, h: Float) = r.left <= 0.5f && r.top <= 0.5f && r.right >= w - 0.5f && r.bottom >= h - 0.5f

    @Test fun cropNeverShowsBlank() {
        val rnd = Random(7)
        repeat(3000) {
            val iw = rnd.nextInt(50, 9000); val ih = rnd.nextInt(50, 9000)
            val bg = Background(type = BgType.IMAGE, scale = rnd.nextFloat() * 5, offsetX = rnd.nextFloat() * 10 - 5, offsetY = rnd.nextFloat() * 10 - 5)
            assertTrue("$iw x $ih $bg", covers(Place.of(bg, iw, ih, w, h), w, h))
            val ww = rnd.nextInt(60, 1200).toFloat(); val wh = rnd.nextInt(60, 1200).toFloat()
            assertTrue(covers(Place.of(Place.refocus(bg, iw, ih, w, h, ww, wh), iw, ih, ww, wh), ww, wh))
        }
    }

    @Test fun draggingRevealsTheHiddenSide() {
        // 가로로 긴 사진을 오른쪽 끝까지 끌면 사진의 왼쪽 끝이 화면 왼쪽에 온다.
        val r = Place.of(Background(type = BgType.IMAGE, offsetX = 5f), 4000, 2000, w, h)
        assertEquals(0f, r.left, 0.5f)
        assertTrue(r.right > w * 2)
    }

    @Test fun widgetKeepsTheChosenPart() {
        val bg = Background(type = BgType.IMAGE, scale = 2f, offsetX = 0.4f, offsetY = -0.2f)
        val iw = 3000; val ih = 4000
        fun focus(b: Background, w: Float, h: Float): Pair<Float, Float> { val r = Place.of(b, iw, ih, w, h); return (w / 2 - r.left) / r.width to (h / 2 - r.top) / r.height }
        val a = focus(bg, w, h)
        val b = focus(Place.refocus(bg, iw, ih, w, h, 600f, 500f), 600f, 500f)
        assertTrue(abs(a.first - b.first) < 0.01f && abs(a.second - b.second) < 0.01f)
    }

    @Test fun fitModesAreLeftAlone() {
        val bg = Background(fit = BgFit.FIT, scale = 0.5f, offsetX = 0.3f)
        assertEquals(bg, Place.clamp(bg, 100, 100, w, h))
    }

    @Test fun whiteTextReadsOnAnyBrightness() {
        fun lin(c: Double) = if (c <= 0.04045) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        for (i in 0..100) {
            val l = i / 100f
            val under = l * (1 - Place.panelFloor(l))
            // 80% 흰색(보조 글씨)
            val sub = under * 0.2 + 0.8
            val contrast = (lin(sub) + 0.05) / (lin(under.toDouble()) + 0.05)
            assertTrue("밝기 $l 대비 $contrast", contrast >= 4.5)
        }
    }
}
