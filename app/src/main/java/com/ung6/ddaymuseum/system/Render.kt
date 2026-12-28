package com.ung6.ddaymuseum.system

import com.ung6.ddaymuseum.logic.Place
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import androidx.core.content.res.ResourcesCompat
import com.ung6.ddaymuseum.R
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.Background
import com.ung6.ddaymuseum.data.BgFit
import com.ung6.ddaymuseum.data.BgType
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.FontKeys
import com.ung6.ddaymuseum.logic.DDayCalc
import java.io.File
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

/**
 * 위젯·라이브 배경화면용 그리기. 앱 화면(Compose)과 같은 규칙으로
 * 배경(꽉 채우기·전체 보이기·위치·확대·흐림·어둡게)과 D-day 글자를 Canvas에 그린다.
 */
object Render {
    /** '어둡게 덮기' 100일 때 검정의 진하기(앱·위젯·배경화면 같게). */
    const val DIM = 0.85f

    fun color(hex: String, fallback: Int = Color.WHITE): Int = runCatching { Color.parseColor(hex) }.getOrDefault(fallback)

    /** 보여 줄 D-day: 위젯·배경화면에서 고른 것, 없으면 대표, 없으면 첫 번째. */
    fun pick(data: AppData, id: String?): DDay? =
        data.ddays.find { it.id == id && id.isNotEmpty() }
            ?: data.ddays.find { it.id == data.representativeId && !it.hidden }
            ?: data.ddays.firstOrNull { !it.hidden }

    fun typeface(ctx: Context, key: String, data: AppData, bold: Boolean): Typeface {
        val base: Typeface? = runCatching {
            when {
                key == FontKeys.PRETENDARD -> ResourcesCompat.getFont(ctx, if (bold) R.font.pretendard_bold else R.font.pretendard_regular)
                key == FontKeys.GOWUN_DODUM -> ResourcesCompat.getFont(ctx, R.font.gowun_dodum)
                key == FontKeys.NANUM_MYEONGJO -> ResourcesCompat.getFont(ctx, if (bold) R.font.nanum_myeongjo_bold else R.font.nanum_myeongjo)
                key == FontKeys.NANUM_PEN -> ResourcesCompat.getFont(ctx, R.font.nanum_pen)
                key.startsWith("custom:") -> data.customFonts.find { FontKeys.custom(it.id) == key }?.let { Typeface.createFromFile(File(it.file)) }
                else -> null
            }
        }.getOrNull()
        return Typeface.create(base ?: Typeface.DEFAULT, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    /** 사진·GIF(첫 장)·영상(구간 시작 장면)을 알맞은 크기로 읽는다. */
    fun loadFrame(bg: Background, maxSide: Int): Bitmap? {
        val f = bg.file?.let(::File)?.takeIf { it.exists() } ?: return null
        return runCatching {
            when (bg.type) {
                BgType.VIDEO -> MediaMetadataRetriever().run {
                    setDataSource(f.absolutePath)
                    val b = getScaledFrameAtTime(bg.trimStartMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, maxSide, maxSide)
                    release()
                    b
                }
                BgType.IMAGE, BgType.GIF -> {
                    val src = ImageDecoder.createSource(f)
                    ImageDecoder.decodeBitmap(src) { dec, info, _ ->
                        val s = max(info.size.width, info.size.height)
                        if (s > maxSide) dec.setTargetSize(info.size.width * maxSide / s, info.size.height * maxSide / s)
                        dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                }
                else -> null
            }
        }.getOrNull() ?: runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    /** w×h 칸에 놓았을 때 흐려지지 않을 만큼만 크게 읽는다. */
    fun loadFor(bg: Background, w: Float, h: Float): Bitmap? {
        val size = com.ung6.ddaymuseum.ui.MediaInfo.size(bg.file) ?: return loadFrame(bg, max(w, h).toInt())
        val r = Place.of(bg, size.first, size.second, w, h)
        val need = min(max(r.width, r.height).toInt(), max(size.first, size.second))
        return loadFrame(bg, need.coerceIn(64, 4096))
    }

    /** 앱과 같은 맞추기 규칙으로 그림이 놓일 자리. */
    fun placement(bg: Background, iw: Int, ih: Int, w: Float, h: Float, fit: BgFit = bg.fit): RectF {
        val r = Place.of(bg.copy(fit = fit), iw, ih, w, h)
        return RectF(r.left, r.top, r.right, r.bottom)
    }

    /** 싸게 흐리기: 작게 줄였다 키운다. */
    fun blurred(src: Bitmap, amount: Float): Bitmap {
        if (amount <= 0.01f) return src
        val k = 1f + amount * 24f
        val sw = max(1, (src.width / k).toInt())
        val sh = max(1, (src.height / k).toInt())
        val small = Bitmap.createScaledBitmap(src, sw, sh, true)
        return Bitmap.createScaledBitmap(small, src.width, src.height, true)
    }

    /** 배경 전체(색·그라데이션·그림 + 어둡게)를 그린다. frame은 미리 읽은 그림. */
    fun drawBackground(c: Canvas, bg: Background, frame: Bitmap?, w: Float, h: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        when (bg.type) {
            BgType.NONE -> c.drawColor(color("#16141C"))
            BgType.COLOR -> c.drawColor(color(bg.color1))
            BgType.GRADIENT -> {
                p.shader = LinearGradient(0f, 0f, 0f, h, color(bg.color1), color(bg.color2), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w, h, p)
                p.shader = null
            }
            BgType.IMAGE, BgType.GIF, BgType.VIDEO -> {
                c.drawColor(Color.BLACK)
                if (frame != null) {
                    val img = blurred(frame, bg.blur)
                    if (bg.fit == BgFit.FIT_BLUR) c.drawBitmap(blurred(frame, 0.6f), null, placement(bg.copy(scale = 1f, offsetX = 0f, offsetY = 0f), frame.width, frame.height, w, h, BgFit.CROP), p)
                    c.drawBitmap(img, null, placement(bg, frame.width, frame.height, w, h), p)
                }
            }
        }
        if (bg.dim > 0f) c.drawColor(Color.argb((bg.dim * DIM * 255).toInt(), 0, 0, 0))
    }

    /**
     * D-day 글자(윗줄 이름, 큰 글자, 날짜)를 그린다.
     * centerY: 글자 묶음의 가운데 높이. maxW·maxH: 이 안에 들어가게 줄인다.
     * pxPerSp: 글씨 크기 단위(화면 밀도 × 배율).
     */
    fun drawText(ctx: Context, c: Canvas, d: DDay, data: AppData, cx: Float, centerY: Float, maxW: Float, maxH: Float, pxPerSp: Float, today: LocalDate = LocalDate.now(), applyOffset: Boolean = true, w: Float = 0f, h: Float = 0f, topAt: Float? = null, bottomAt: Float? = null) {
        val v = DDayCalc.view(d, today)
        val t = d.decor.text
        val key = t.font.ifEmpty { data.settings.appFont }
        val big = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typeface(ctx, key, data, t.bold)
            color = color(t.color)
            textAlign = Paint.Align.CENTER
            letterSpacing = t.letterSpacing / max(1f, t.sizeSp)
        }
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typeface(ctx, key, data, false)
            color = color(t.color)
            alpha = 220
            textAlign = Paint.Align.CENTER
        }
        var unit = pxPerSp
        // 넘치면 전체를 줄인다
        for (i in 0 until 14) {
            big.textSize = t.sizeSp * unit
            small.textSize = 16f * unit
            val total = big.fontSpacing + small.fontSpacing * 2
            if (big.measureText(v.label) <= maxW && small.measureText(v.caption) <= maxW && total <= maxH) break
            unit *= 0.85f
        }
        // 작은 위젯: 이름·날짜가 너무 작아 못 읽으면 숫자만 크게 보여 준다.
        val onlyBig = !applyOffset && 16f * unit / pxPerSp < 9f
        if (onlyBig) {
            unit = pxPerSp
            for (i in 0 until 20) {
                big.textSize = t.sizeSp * unit
                if (big.measureText(v.label) <= maxW && big.fontSpacing <= maxH) break
                unit *= 0.9f
            }
        }
        if (t.shadow) {
            big.setShadowLayer(big.textSize * 0.08f, 0f, big.textSize * 0.03f, Color.argb(150, 0, 0, 0))
            small.setShadowLayer(small.textSize * 0.15f, 0f, small.textSize * 0.05f, Color.argb(150, 0, 0, 0))
        }
        val smallH = if (onlyBig) 0f else small.fontSpacing
        val total = big.fontSpacing + smallH * 2
        // 위·아래에 붙일 때는 줄어든 글자 높이로 다시 잰다.
        val centerY = if (topAt != null) topAt + total / 2 else if (bottomAt != null) bottomAt - total / 2 else centerY
        c.save()
        if (applyOffset) {
            c.translate(t.offsetX * w, t.offsetY * h)
            c.rotate(t.rotation, cx, centerY)
        }
        var y = centerY - total / 2
        y += smallH
        if (!onlyBig) c.drawText(v.caption, cx, y - small.descent(), small)
        y += big.fontSpacing
        c.drawText(v.label, cx, y - big.descent(), big)
        y += smallH
        if (!onlyBig) c.drawText(v.dateText, cx, y - small.descent(), small)
        c.restore()
    }

    /** 위젯 한 장: 둥근 모서리 + 배경 + 글자. */
    fun widgetBitmap(ctx: Context, data: AppData, d: DDay?, wPx: Int, hPx: Int, density: Float): Bitmap {
        val bmp = Bitmap.createBitmap(max(1, wPx), max(1, hPx), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val w = wPx.toFloat()
        val h = hPx.toFloat()
        val r = 18 * density
        val path = android.graphics.Path().apply { addRoundRect(RectF(0f, 0f, w, h), r, r, android.graphics.Path.Direction.CW) }
        c.clipPath(path)
        if (d == null) {
            c.drawColor(color("#16141C"))
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 16 * density; textAlign = Paint.Align.CENTER }
            c.drawText("D-day를 추가해 주세요", w / 2, h / 2, p)
            return bmp
        }
        // 위젯 칸은 폰 화면과 모양이 달라서, 앱에서 고른 부분이 위젯 가운데에 오게 옮긴다.
        val dm = ctx.resources.displayMetrics
        val size = com.ung6.ddaymuseum.ui.MediaInfo.size(d.decor.bg.file)
        val bg = if (size == null) d.decor.bg else Place.refocus(d.decor.bg, size.first, size.second, min(dm.widthPixels, dm.heightPixels).toFloat(), max(dm.widthPixels, dm.heightPixels).toFloat(), w, h)
        val frame = loadFor(bg, w, h)
        drawBackground(c, bg, frame, w, h)
        val media = bg.type == BgType.IMAGE || bg.type == BgType.GIF || bg.type == BgType.VIDEO
        val at = data.settings.widgetText.let { if (h / density < 100f) "mid" else if (it == "auto") (if (media) "bottom" else "mid") else it }
        val pad = h * 0.05f
        drawText(
            ctx, c, d, data, w / 2, h / 2, w * 0.9f, if (at == "mid") h * 0.86f else h * 0.5f, density, applyOffset = false,
            topAt = if (at == "top") pad else null, bottomAt = if (at == "bottom") h - pad else null,
        )
        return bmp
    }
}
