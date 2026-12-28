package com.ung6.ddaymuseum.system

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.Surface
import android.view.SurfaceHolder
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.BgType
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Repo
import com.ung6.ddaymuseum.ui.LayoutSpec
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.time.LocalDate

/**
 * 라이브 배경화면: 고른 D-day(없으면 대표)의 배경과 글자를 바탕화면에 띄운다.
 * 사진·GIF·색은 Canvas로, 영상은 OpenGL로 영상 위에 글자를 얹는다.
 */
class DDayWallpaper : WallpaperService() {
    override fun onCreateEngine(): Engine = DDayEngine()

    inner class DDayEngine : Engine() {
        private val main = Handler(Looper.getMainLooper())
        private val repo = Repo.get(this@DDayWallpaper)
        private var w = 0
        private var h = 0
        private var visible = false
        private var shownKey = ""
        private var day = LocalDate.now()

        // Canvas 모드
        private var still: Bitmap? = null
        private var anim: Drawable? = null
        private var overlay: Bitmap? = null

        // 영상 모드
        private var gl: VideoGL? = null

        private val listener: (AppData) -> Unit = { main.post { reload(force = false) } }
        private val tick = object : Runnable {
            override fun run() {
                if (!visible) return
                if (LocalDate.now() != day) { day = LocalDate.now(); reload(force = true); return }
                if (anim != null) { drawCanvas(); main.postDelayed(this, 33) } else main.postDelayed(this, 60_000)
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            repo.listeners += listener
        }

        override fun onDestroy() {
            repo.listeners -= listener
            main.removeCallbacksAndMessages(null)
            stopAll()
            super.onDestroy()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            w = width; h = height
            reload(force = true)
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            stopAll()
            super.onSurfaceDestroyed(holder)
        }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            gl?.setPlaying(v)
            main.removeCallbacks(tick)
            if (v) {
                if (LocalDate.now() != day) { day = LocalDate.now(); reload(force = true) } else if (gl == null) drawCanvas()
                main.post(tick)
            }
        }

        private fun current(): Pair<AppData, DDay?> {
            val data = repo.data.value
            return data to Render.pick(data, data.settings.wallpaperDDay)
        }

        private fun stopAll() {
            gl?.release(); gl = null
            (anim as? AnimatedImageDrawable)?.stop(); anim = null
            still = null
        }

        /** 데이터가 바뀌면 다시 준비. 같은 배경이면 글자만 다시 그린다. */
        private fun reload(force: Boolean) {
            if (w == 0 || h == 0) return
            val (data, d) = current()
            val bg = d?.decor?.bg
            val key = "${d?.id}|${bg?.type}|${bg?.file}|${bg?.trimStartMs}|${bg?.trimEndMs}"
            if (force || key != shownKey) {
                stopAll()
                shownKey = key
                if (bg != null && bg.type == BgType.VIDEO && bg.file != null && File(bg.file).exists()) {
                    gl = runCatching { VideoGL(surfaceHolder.surface, w, h, bg).also { it.setPlaying(visible) } }.getOrNull()
                } else if (bg != null && bg.type == BgType.GIF && bg.file != null) {
                    anim = runCatching { ImageDecoder.decodeDrawable(ImageDecoder.createSource(File(bg.file))) }.getOrNull()
                    (anim as? AnimatedImageDrawable)?.apply { repeatCount = AnimatedImageDrawable.REPEAT_INFINITE; start() }
                } else if (bg != null) {
                    still = Render.loadFor(bg, w.toFloat(), h.toFloat())?.let { Render.blurred(it, bg.blur) }
                }
            }
            overlay = makeOverlay(data, d, withDim = gl != null || anim != null)
            gl?.setOverlay(overlay!!)
            if (gl == null) drawCanvas()
            main.removeCallbacks(tick)
            if (visible) main.post(tick)
        }

        /** 글자(+영상·GIF일 때는 어둡게 덮기)를 투명한 그림 한 장에 그려 둔다. */
        private fun makeOverlay(data: AppData, d: DDay?, withDim: Boolean): Bitmap {
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            if (d == null) return bmp
            if (withDim && d.decor.bg.dim > 0f) c.drawColor(Color.argb((d.decor.bg.dim * Render.DIM * 255).toInt(), 0, 0, 0))
            val density = resources.displayMetrics.density
            val tgt = LayoutSpec.load(this@DDayWallpaper).screen("deco", "tgt")
            val blockH = (d.decor.text.sizeSp * 1.25f + 16f * 2.6f) * density
            val y = data.settings.wallpaperTextY
            val top = h * (if (y > 0f) y else tgt.y / 100f)
            Render.drawText(this@DDayWallpaper, c, d, data, w / 2f, top + blockH / 2, w * 0.92f, h * 0.5f, density, w = w.toFloat(), h = h.toFloat())
            return bmp
        }

        private fun drawCanvas() {
            if (gl != null || w == 0) return
            val holder = surfaceHolder
            val c = runCatching { holder.lockHardwareCanvas() }.getOrNull() ?: return
            try {
                val (_, d) = current()
                val bg = d?.decor?.bg
                if (bg == null) c.drawColor(Render.color("#16141C"))
                else if (anim != null) {
                    c.drawColor(Color.BLACK)
                    val a = anim!!
                    val r = Render.placement(bg, a.intrinsicWidth.coerceAtLeast(1), a.intrinsicHeight.coerceAtLeast(1), w.toFloat(), h.toFloat())
                    a.setBounds(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt())
                    a.draw(c)
                } else Render.drawBackground(c, bg.copy(blur = 0f), still, w.toFloat(), h.toFloat())
                overlay?.let { c.drawBitmap(it, 0f, 0f, null) }
            } finally {
                holder.unlockCanvasAndPost(c)
            }
        }
    }
}

/** 영상 배경 + 글자 그림을 OpenGL로 겹쳐 그린다. */
private class VideoGL(private val surface: Surface, private val w: Int, private val h: Int, private val bg: com.ung6.ddaymuseum.data.Background) {
    private val thread = HandlerThread("wallpaper-gl").apply { start() }
    private val handler = Handler(thread.looper)
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var oesTex = 0
    private var overlayTex = 0
    private var progOes = 0
    private var prog2d = 0
    private var st: android.graphics.SurfaceTexture? = null
    private var videoSurface: Surface? = null
    private var player: MediaPlayer? = null
    private val texM = FloatArray(16)
    private val identity = FloatArray(16).also { android.opengl.Matrix.setIdentityM(it, 0) }
    private var videoQuad: FloatBuffer = quad(-1f, -1f, 1f, 1f, flipV = false)
    private val fullQuad: FloatBuffer = quad(-1f, -1f, 1f, 1f, flipV = true)
    private var pendingOverlay: Bitmap? = null
    private var released = false
    private val loop = object : Runnable {
        override fun run() {
            val p = player ?: return
            val end = if (bg.trimEndMs > 0) bg.trimEndMs else bg.durationMs
            if (end > 0 && runCatching { p.currentPosition }.getOrDefault(0) >= end - 30) p.seekTo(bg.trimStartMs.toInt())
            handler.postDelayed(this, 100)
        }
    }

    init {
        val ready = java.util.concurrent.CountDownLatch(1)
        var err: Throwable? = null
        handler.post {
            try { setup() } catch (t: Throwable) { err = t }
            ready.countDown()
        }
        ready.await()
        err?.let { release(); throw it }
    }

    private fun setup() {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val ver = IntArray(2)
        check(EGL14.eglInitialize(display, ver, 0, ver, 1))
        val attrs = intArrayOf(
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_NONE,
        )
        val configs = arrayOfNulls<EGLConfig>(1)
        val num = IntArray(1)
        check(EGL14.eglChooseConfig(display, attrs, 0, configs, 0, 1, num, 0) && num[0] > 0)
        context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        eglSurface = EGL14.eglCreateWindowSurface(display, configs[0], surface, intArrayOf(EGL14.EGL_NONE), 0)
        check(eglSurface != EGL14.EGL_NO_SURFACE)
        check(EGL14.eglMakeCurrent(display, eglSurface, eglSurface, context))

        progOes = program(VS, FS_OES)
        prog2d = program(VS, FS_2D)
        val t = IntArray(2)
        GLES20.glGenTextures(2, t, 0)
        oesTex = t[0]; overlayTex = t[1]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTex)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTex)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

        // 영상 크기(돌려 찍은 영상은 가로세로를 바꾼다)로 화면에 놓일 자리를 정한다.
        val (vw, vh) = MediaMetadataRetriever().run {
            setDataSource(bg.file)
            val ww = extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: w
            val hh = extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: h
            val rot = extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            release()
            if (rot == 90 || rot == 270) hh to ww else ww to hh
        }
        val r = Render.placement(bg, vw, vh, w.toFloat(), h.toFloat())
        videoQuad = quad(r.left / w * 2 - 1, 1 - r.bottom / h * 2, r.right / w * 2 - 1, 1 - r.top / h * 2, flipV = false)

        st = android.graphics.SurfaceTexture(oesTex).apply { setOnFrameAvailableListener({ handler.post { drawFrame(true) } }, handler) }
        videoSurface = Surface(st)
        player = MediaPlayer().apply {
            setDataSource(bg.file)
            setSurface(videoSurface)
            setVolume(0f, 0f)
            isLooping = bg.trimStartMs == 0L && bg.trimEndMs == 0L
            setOnCompletionListener { seekTo(bg.trimStartMs.toInt()); start() }
            prepare()
            if (bg.trimStartMs > 0) seekTo(bg.trimStartMs.toInt())
        }
        handler.post(loop)
    }

    fun setPlaying(on: Boolean) = handler.post {
        val p = player ?: return@post
        if (on && !p.isPlaying) p.start() else if (!on && p.isPlaying) p.pause()
    }

    fun setOverlay(b: Bitmap) = handler.post {
        pendingOverlay = b
        drawFrame(false)
    }

    private fun drawFrame(newVideo: Boolean) {
        if (released || eglSurface == EGL14.EGL_NO_SURFACE) return
        pendingOverlay?.let {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, overlayTex)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, it, 0)
            pendingOverlay = null
            hasOverlay = true
        }
        if (newVideo) { st?.updateTexImage(); st?.getTransformMatrix(texM) }
        GLES20.glViewport(0, 0, w, h)
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        GLES20.glDisable(GLES20.GL_BLEND)
        draw(progOes, GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTex, videoQuad, texM)
        if (hasOverlay) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            draw(prog2d, GLES20.GL_TEXTURE_2D, overlayTex, fullQuad, identity)
        }
        EGL14.eglSwapBuffers(display, eglSurface)
    }
    private var hasOverlay = false

    private fun draw(prog: Int, target: Int, tex: Int, q: FloatBuffer, m: FloatArray) {
        GLES20.glUseProgram(prog)
        val aPos = GLES20.glGetAttribLocation(prog, "aPos")
        val aTex = GLES20.glGetAttribLocation(prog, "aTex")
        q.position(0)
        GLES20.glVertexAttribPointer(aPos, 2, GLES20.GL_FLOAT, false, 16, q)
        GLES20.glEnableVertexAttribArray(aPos)
        q.position(2)
        GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 16, q)
        GLES20.glEnableVertexAttribArray(aTex)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(prog, "uTexM"), 1, false, m, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(target, tex)
        GLES20.glUniform1i(GLES20.glGetUniformLocation(prog, "sTex"), 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
    }

    fun release() {
        val done = java.util.concurrent.CountDownLatch(1)
        handler.post {
            released = true
            handler.removeCallbacks(loop)
            runCatching { player?.release() }; player = null
            runCatching { videoSurface?.release() }; videoSurface = null
            runCatching { st?.release() }; st = null
            if (display != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, eglSurface)
                if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
                EGL14.eglTerminate(display)
            }
            eglSurface = EGL14.EGL_NO_SURFACE
            done.countDown()
        }
        done.await(2, java.util.concurrent.TimeUnit.SECONDS)
        thread.quitSafely()
    }

    companion object {
        const val VS = "attribute vec4 aPos; attribute vec2 aTex; uniform mat4 uTexM; varying vec2 vTex;" +
            "void main(){ gl_Position = aPos; vTex = (uTexM * vec4(aTex, 0.0, 1.0)).xy; }"
        const val FS_OES = "#extension GL_OES_EGL_image_external : require\nprecision mediump float; varying vec2 vTex;" +
            "uniform samplerExternalOES sTex; void main(){ gl_FragColor = texture2D(sTex, vTex); }"
        const val FS_2D = "precision mediump float; varying vec2 vTex; uniform sampler2D sTex;" +
            "void main(){ gl_FragColor = texture2D(sTex, vTex); }"

        /** 사각형 4점(x, y, u, v). flipV: 그림(위가 0)용. */
        fun quad(l: Float, b: Float, r: Float, t: Float, flipV: Boolean): FloatBuffer {
            val v0 = if (flipV) 1f else 0f
            val v1 = if (flipV) 0f else 1f
            val arr = floatArrayOf(l, b, 0f, v0, r, b, 1f, v0, l, t, 0f, v1, r, t, 1f, v1)
            return ByteBuffer.allocateDirect(arr.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(arr); position(0) }
        }

        fun program(vs: String, fs: String): Int {
            fun shader(type: Int, src: String): Int {
                val s = GLES20.glCreateShader(type)
                GLES20.glShaderSource(s, src)
                GLES20.glCompileShader(s)
                val ok = IntArray(1)
                GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
                check(ok[0] != 0) { GLES20.glGetShaderInfoLog(s) }
                return s
            }
            val p = GLES20.glCreateProgram()
            GLES20.glAttachShader(p, shader(GLES20.GL_VERTEX_SHADER, vs))
            GLES20.glAttachShader(p, shader(GLES20.GL_FRAGMENT_SHADER, fs))
            GLES20.glLinkProgram(p)
            return p
        }
    }
}
