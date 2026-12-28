package com.ung6.ddaymuseum.ui

import kotlin.math.roundToInt
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import com.ung6.ddaymuseum.logic.Place
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.ung6.ddaymuseum.data.Background
import com.ung6.ddaymuseum.data.BgFit
import com.ung6.ddaymuseum.data.BgType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** GIF까지 움직이게 보여 주는 이미지 로더(앱에 하나). */
object Images {
    @Volatile private var loader: ImageLoader? = null
    fun get(context: Context): ImageLoader = loader ?: synchronized(this) {
        loader ?: ImageLoader.Builder(context.applicationContext)
            .components {
                if (Build.VERSION.SDK_INT >= 28) add(ImageDecoderDecoder.Factory()) else add(GifDecoder.Factory())
                add(coil.decode.VideoFrameDecoder.Factory())
            }
            .build().also { loader = it }
    }
}

/**
 * 꾸밈 배경을 화면 가득 그린다.
 * 꽉 채우기에서는 끌어서 옮긴 위치·확대(영역 자르기)를 적용한다.
 */
@Composable
fun BackgroundLayer(bg: Background, modifier: Modifier = Modifier, muted: Boolean = false) {
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds().background(Ink.bg)) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        // 흐림은 화면 크기의 바깥 칸에 건다(확대한 큰 그림에 걸면 무겁다).
        val blur = if (bg.blur > 0f) Modifier.fillMaxSize().blur((bg.blur * 28).dp) else Modifier.fillMaxSize()
        when (bg.type) {
            BgType.NONE -> Unit
            BgType.COLOR -> Box(Modifier.fillMaxSize().background(parseColor(bg.color1)))
            BgType.GRADIENT -> Box(
                Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(parseColor(bg.color1), parseColor(bg.color2)))),
            )
            BgType.IMAGE, BgType.GIF -> {
                val file = bg.file?.let(::File)
                val size = rememberMediaSize(bg.file)
                if (file != null && size != null) {
                    val loader = Images.get(LocalContext.current)
                    if (bg.fit != BgFit.CROP) {
                        Underlay(bg) {
                            AsyncImage(file, null, loader, Modifier.fillMaxSize().blur(36.dp), contentScale = ContentScale.Crop)
                        }
                    }
                    Box(blur) {
                        AsyncImage(
                            model = file,
                            contentDescription = null,
                            imageLoader = loader,
                            modifier = Modifier.placed(bg, size, w, h),
                            contentScale = if (bg.fit == BgFit.CROP) ContentScale.Crop else ContentScale.Fit,
                        )
                    }
                }
            }
            BgType.VIDEO -> {
                val file = bg.file?.let(::File)
                if (file != null && file.exists()) {
                    if (bg.fit != BgFit.CROP) {
                        Underlay(bg) { VideoFrame(file, Modifier.fillMaxSize().blur(36.dp)) }
                    }
                    Box(blur) { VideoLayer(bg, file, w, h, muted) }
                }
            }
        }
        if (bg.dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = bg.dim * com.ung6.ddaymuseum.system.Render.DIM)))
    }
}

/** 그림 전체를 (잘라 내지 않고) 제자리에 놓는다. 넘치는 부분은 화면 밖에 그대로 있어서 끌면 나온다. */
private fun Modifier.placed(bg: Background, size: Pair<Int, Int>, w: Float, h: Float): Modifier {
    val b = Place.clamp(bg, size.first, size.second, w, h)
    val k = Place.base(b.fit, size.first, size.second, w, h)
    val dw = (size.first * k).roundToInt().coerceIn(1, 60_000)
    val dh = (size.second * k).roundToInt().coerceIn(1, 30_000)
    return this
        .layout { m, c ->
            val p = m.measure(Constraints.fixed(dw, dh))
            layout(c.maxWidth, c.maxHeight) { p.place(((w - dw) / 2).roundToInt(), ((h - dh) / 2).roundToInt()) }
        }
        .graphicsLayer {
            scaleX = b.scale; scaleY = b.scale
            translationX = b.offsetX * w; translationY = b.offsetY * h
        }
}

/** 전체 보이기일 때 빈 곳: 단색 또는 같은 배경의 흐린 확대본. */
@Composable
private fun Underlay(bg: Background, blurred: @Composable () -> Unit) {
    if (bg.fit == BgFit.FIT_BLUR) Box(Modifier.fillMaxSize()) { blurred() }
    else Box(Modifier.fillMaxSize().background(parseColor(bg.color1)))
}

/** 영상의 한 장면(흐린 확대본 바탕용). */
@Composable
private fun VideoFrame(file: File, modifier: Modifier) {
    var frame by remember(file) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(file) {
        frame = withContext(Dispatchers.IO) {
            try {
                MediaMetadataRetriever().run {
                    setDataSource(file.absolutePath)
                    val b = getFrameAtTime(0)
                    release()
                    b
                }
            } catch (e: Exception) {
                null
            }
        }
    }
    frame?.let { Image(it.asImageBitmap(), null, modifier, contentScale = ContentScale.Crop) }
}

/** 영상 배경: 반복 재생, 구간 자르기, 소리(기본 끔). 앱이 가려지면 멈춘다(배터리 절약). */
@Composable
private fun VideoLayer(bg: Background, file: File, w: Float, h: Float, muted: Boolean) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var size by remember(file) { mutableStateOf(VideoSize.UNKNOWN) }
    val player = remember(file, bg.trimStartMs, bg.trimEndMs) {
        ExoPlayer.Builder(context).build().apply {
            val clip = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(bg.trimStartMs)
                .setEndPositionMs(if (bg.trimEndMs > bg.trimStartMs) bg.trimEndMs else C.TIME_END_OF_SOURCE)
                .build()
            setMediaItem(MediaItem.Builder().setUri(android.net.Uri.fromFile(file)).setClippingConfiguration(clip).build())
            repeatMode = Player.REPEAT_MODE_ONE
            addListener(object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) { size = videoSize }
            })
            prepare()
            playWhenReady = true
        }
    }
    // 폰이 무음·진동이면 소리를 내지 않는다.
    val audio = context.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
    val ringerOn = audio.ringerMode == android.media.AudioManager.RINGER_MODE_NORMAL
    player.volume = if (bg.sound && !muted && ringerOn) bg.volume else 0f

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(player, lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> player.pause()
                Lifecycle.Event.ON_RESUME -> player.play()
                else -> Unit
            }
        }
        lifecycle.addObserver(obs)
        onDispose {
            lifecycle.removeObserver(obs)
            player.release()
        }
    }

    // 영상 비율을 지키며 꽉 채우기 / 전체 보이기.
    val vw = size.width.toFloat() * size.pixelWidthHeightRatio
    val vh = size.height.toFloat()
    val (tw, th) = if (vw > 0 && vh > 0) {
        val k = if (bg.fit == BgFit.CROP) maxOf(w / vw, h / vh) else minOf(w / vw, h / vh)
        vw * k to vh * k
    } else w to h
    val b = if (vw > 0 && vh > 0) Place.clamp(bg, vw.roundToInt(), vh.roundToInt(), w, h) else bg
    val modifier = Modifier.graphicsLayer {
        scaleX = b.scale; scaleY = b.scale
        translationX = b.offsetX * w; translationY = b.offsetY * h
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { TextureView(it).also { tv -> player.setVideoTextureView(tv) } },
            update = { tv -> player.setVideoTextureView(tv) },
            modifier = with(density) { Modifier.requiredSize(tw.toDp(), th.toDp()) }.then(modifier),
        )
    }
}
