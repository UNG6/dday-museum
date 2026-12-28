package com.ung6.ddaymuseum.ui

import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import java.io.File

/** 사진·영상 경로든 인터넷 주소든 Coil이 읽을 수 있게. */
fun imageModel(s: String?): Any? = when {
    s == null -> null
    s.startsWith("http") -> s
    else -> File(s)
}

/** 썸네일(사진·GIF·영상 첫 장면·인터넷 그림). */
@Composable
fun Thumb(src: String?, desc: String, modifier: Modifier = Modifier, crop: Boolean = true) {
    val ctx = LocalContext.current
    Box(modifier.background(Color(0xFF2A2733))) {
        if (src != null) AsyncImage(
            model = imageModel(src),
            imageLoader = Images.get(ctx),
            contentDescription = desc,
            contentScale = if (crop) ContentScale.Crop else ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** 유튜브 플레이어를 바깥에서 다루는 손잡이. */
class YtControl {
    internal var web: WebView? = null
    var current by mutableFloatStateOf(0f)
    var duration by mutableFloatStateOf(0f)
    var error by mutableStateOf<String?>(null)
    private fun js(s: String) { web?.evaluateJavascript(s, null) }
    fun replay() = js("replay()")
    /** 구간을 처음부터 끝까지 한 번만 보여 준다. */
    fun preview() = js("preview()")
    fun pause() = js("if(player&&player.pauseVideo)player.pauseVideo()")
    fun setMuted(m: Boolean) = js("setMute(${m})")
    fun seek(sec: Float) = js("seek($sec)")
    fun setRange(start: Float, end: Float) = js("setRange($start,$end)")
}

/**
 * 유튜브 영상을 앱 안에서 재생한다. start~end 구간만 반복(loop).
 * 유튜브 공식 iframe 플레이어를 쓴다(광고·정책은 유튜브 그대로).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubePlayer(videoId: String, start: Float, end: Float, muted: Boolean, control: YtControl, modifier: Modifier = Modifier, loop: Boolean = true) {
    val main = remember { Handler(Looper.getMainLooper()) }
    val html = remember(videoId) {
        """
        <!DOCTYPE html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>html,body{margin:0;background:#000;height:100%;overflow:hidden}#p{position:absolute;top:0;left:0;width:100%;height:100%}</style></head>
        <body><div id="p"></div>
        <script>
        var S=$start,E=$end,LOOP=$loop,PREV=false,player=null;
        var tag=document.createElement('script');tag.src='https://www.youtube.com/iframe_api';document.head.appendChild(tag);
        function onYouTubeIframeAPIReady(){
          player=new YT.Player('p',{videoId:'$videoId',
            playerVars:{playsinline:1,start:Math.floor(S),rel:0,controls:1,mute:${if (muted) 1 else 0},origin:'https://ung6.github.io'},
            events:{
              onReady:function(e){e.target.seekTo(S,true);e.target.playVideo();tick();},
              onStateChange:function(e){if(e.data===0&&LOOP){player.seekTo(S,true);player.playVideo();}},
              onError:function(e){Android.err(''+e.data);}
            }});
        }
        function tick(){try{var t=player.getCurrentTime(),d=player.getDuration();if(E>S&&t>=E){if(PREV){PREV=false;player.pauseVideo();}else if(LOOP){player.seekTo(S,true);}}Android.time(t,d);}catch(x){}setTimeout(tick,250);}
        function replay(){if(player){player.seekTo(S,true);player.playVideo();}}
        function preview(){if(player){PREV=E>S;player.seekTo(S,true);player.playVideo();}}
        function setMute(m){if(!player)return;if(m)player.mute();else player.unMute();}
        function seek(t){if(player)player.seekTo(t,true);}
        function setRange(s,e){S=s;E=e;PREV=false;}
        </script></body></html>
        """.trimIndent()
    }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = WebChromeClient()
                addJavascriptInterface(object {
                    @JavascriptInterface fun time(t: Double, d: Double) = main.post { control.current = t.toFloat(); control.duration = d.toFloat() }.let { }
                    @JavascriptInterface fun err(code: String) = main.post {
                        control.error = when (code) {
                            "101", "150" -> "이 영상은 올린 사람이 다른 앱에서 재생을 막아 두었어요. 'YT 앱으로'를 눌러 보세요."
                            "100" -> "영상을 찾을 수 없어요(지워졌거나 비공개)."
                            else -> "재생할 수 없어요 (오류 $code)."
                        }
                    }.let { }
                }, "Android")
                control.web = this
                loadDataWithBaseURL("https://ung6.github.io/", html, "text/html", "utf-8", null)
            }
        },
        update = { control.web = it },
        onRelease = { it.destroy(); control.web = null },
    )
    // 앱을 나가면 멈추고, 돌아오면 다시 볼 수 있게.
    PauseWithApp({ control.pause(); control.web?.onPause() }, { control.web?.onResume() })
    LaunchedEffect(muted) { control.setMuted(muted) }
    LaunchedEffect(start, end) { control.setRange(start, end) }
}

@Composable
private fun PauseWithApp(onPause: () -> Unit, onResume: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val p by rememberUpdatedState(onPause)
    val r by rememberUpdatedState(onResume)
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_PAUSE) p() else if (e == Lifecycle.Event.ON_RESUME) r()
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
}

/** 앱 안의 영상 파일 재생(재생 막대 포함). */
@OptIn(UnstableApi::class)
@Composable
fun VideoPlayer(path: String, muted: Boolean, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val player = remember(path) {
        ExoPlayer.Builder(ctx).build().apply {
            setMediaItem(MediaItem.fromUri(File(path).toURI().toString()))
            repeatMode = Player.REPEAT_MODE_ONE
            prepare()
            playWhenReady = true
        }
    }
    LaunchedEffect(muted) { player.volume = if (muted) 0f else 1f }
    DisposableEffect(player) { onDispose { player.release() } }
    PauseWithApp({ player.pause() }, {})
    AndroidView(
        modifier = modifier,
        factory = { PlayerView(it).apply { this.player = player; setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING) } },
        update = { it.player = player },
    )
}
