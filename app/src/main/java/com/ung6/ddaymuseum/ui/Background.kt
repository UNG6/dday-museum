package com.ung6.ddaymuseum.ui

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
import androidx.compose.ui.platform.LocalLifecycleOwner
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
        val move = Modifier.graphicsLayer {
            scaleX = bg.scale; scaleY = bg.scale
            translationX = bg.offsetX * w; translationY = bg.offsetY * h
        }
        val blur = if (bg.blur > 0f) Modifier.blur((bg.blur * 28).dp) else Modifier
        when (bg.type) {
            BgType.NONE -> Unit
            BgType.COLOR -> Box(Modifier.fillMaxSize().background(parseColor(bg.color1)))
            BgType.GRADIENT -> Box(
                Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(parseColor(bg.color1), parseColor(bg.color2)))),
            )
            BgType.IMAGE, BgType.GIF -> {
                val file = bg.file?.let(::File)
                if (file != null && file.exists()) {
                    val loader = Images.get(LocalContext.current)
                    if (bg.fit != BgFit.CROP) {
                        Underlay(bg) {
                            AsyncImage(file, null, loader, Modifier.fillMaxSize().blur(36.dp), contentScale = ContentScale.Crop)
                        }
                    }
                    AsyncImage(
                        model = file,
                        contentDescription = null,
                        imageLoader = loader,
                        modifier = Modifier.fillMaxSize().then(move).then(blur),
                        contentScale = if (bg.fit == BgFit.CROP) ContentScale.Crop else ContentScale.Fit,
                    )
                }
            }
            BgType.VIDEO -> {
                val file = bg.file?.let(::File)
                if (file != null && file.exists()) {
                    if (bg.fit != BgFit.CROP) {
                        Underlay(bg) { VideoFrame(file, Modifier.fillMaxSize().blur(36.dp)) }
                    }
                    VideoLayer(bg, file, w, h, Modifier.then(move).then(blur), muted)
                }
            }
        }
        if (bg.dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = bg.dim * 0.85f)))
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
private fun VideoLayer(bg: Background, file: File, w: Float, h: Float, modifier: Modifier, muted: Boolean) {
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
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { TextureView(it).also { tv -> player.setVideoTextureView(tv) } },
            update = { tv -> player.setVideoTextureView(tv) },
            modifier = with(density) { Modifier.requiredSize(tw.toDp(), th.toDp()) }.then(modifier),
        )
    }
}
