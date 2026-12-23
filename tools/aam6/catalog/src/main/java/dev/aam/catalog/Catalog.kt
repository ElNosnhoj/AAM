package dev.aam.catalog

import android.app.Presentation
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

private fun trace(message: String) = Log.i("CatalogTest", message)
private val ink = Color(0xff101b29)
private val mint = Color(0xff83ebc2)
private val titleStyle = TextStyle(color = Color.White, fontSize = 18.sp)

class Catalog : ComponentActivity() {
    private lateinit var content: ComposeView
    private lateinit var host: LinearLayout
    private lateinit var button: Button
    private var dialog: Presentation? = null
    private var output: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var query by mutableStateOf("")
    private var track by mutableStateOf<Int?>(null)
    private val position = LazyListState()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        host = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        button = Button(this).apply {
            text = "Move to presentation"
            setOnClickListener { if (dialog == null) move() else restore() }
        }
        host.addView(button, -1, 110)
        content = ComposeView(this).apply { setContent { Library() } }
        host.addView(content, -1, -1)
        setContentView(host)
    }

    private fun move() {
        val sink = ImageReader.newInstance(800, 400, PixelFormat.RGBA_8888, 3)
        reader = sink
        var frames = 0
        var changes = 0
        var previous = 0
        var last = 0L
        sink.setOnImageAvailableListener({ src ->
            src.acquireLatestImage()?.use { frame ->
                val plane = frame.planes[0]
                var hash = 0
                for (y in 150..290 step 10) for (x in 300..500 step 10)
                    hash = hash * 31 + plane.buffer.getInt(y * plane.rowStride + x * plane.pixelStride)
                if (previous != hash) changes++
                previous = hash
                frames++
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - last > 1000) {
                    trace("track=$track frames=$frames centerChanges=$changes")
                    last = now
                }
            }
        }, android.os.Handler(mainLooper))
        val vd = getSystemService(DisplayManager::class.java).createVirtualDisplay(
            "AAM6 Catalog", 800, 400, 160, sink.surface,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION or DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY)
        output = vd
        val p = Presentation(this, vd.display)
        dialog = p
        host.removeView(content)
        p.window!!.decorView.apply {
            setViewTreeLifecycleOwner(this@Catalog)
            setViewTreeViewModelStoreOwner(this@Catalog)
            setViewTreeSavedStateRegistryOwner(this@Catalog)
        }
        p.setContentView(content)
        p.show()
        button.text = "Return to main screen"
        trace("moved id=${vd.display.displayId} query=$query")
    }

    private fun restore() {
        (content.parent as? ViewGroup)?.removeView(content)
        closeOutput()
        host.addView(content, -1, -1)
        button.text = "Move to presentation"
        trace("returned query=$query track=$track")
    }

    private fun closeOutput() {
        dialog?.dismiss()
        dialog = null
        output?.release()
        output = null
        reader?.close()
        reader = null
    }

    override fun onDestroy() { closeOutput(); super.onDestroy() }
    override fun onStop() { trace("host stopped"); super.onStop() }
    override fun onResume() { super.onResume(); trace("host resumed") }

    @Composable private fun Library() {
        val item = track
        val density = LocalDensity.current.density
        Column(Modifier.fillMaxSize().background(ink).onSizeChangedForLog(density)) {
            if (item == null) {
                BasicTextField(query, {
                    query = it
                    trace("search=$it")
                }, Modifier.fillMaxWidth().background(Color(0xff22364b)).padding(14.dp),
                    textStyle = titleStyle, singleLine = true, cursorBrush = SolidColor(mint),
                    decorationBox = { field ->
                        Box {
                            if (query.isEmpty()) BasicText("Search tracks", style = titleStyle.copy(color = mint))
                            field()
                        }
                    })
                val matches = (1..60).filter { "Track $it".contains(query, true) }
                LaunchedEffect(Unit) {
                    snapshotFlow { position.firstVisibleItemIndex }.collect { trace("first=$it results=${matches.size}") }
                }
                LazyColumn(state = position) {
                    items(matches, key = { it }) { id ->
                        Row(Modifier.fillMaxWidth().height(64.dp).clickable {
                            trace("selected=$id query=$query")
                            track = id
                        }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Image(androidx.compose.ui.res.painterResource(android.R.drawable.ic_media_play),
                                "Play", Modifier.size(48.dp).background(Color.hsv(id * 43f % 360, .65f, .72f)))
                            Spacer(Modifier.width(16.dp))
                            BasicText("Track $id", style = titleStyle)
                        }
                    }
                }
            } else {
                BasicText("‹   Library     /     Track $item", Modifier.fillMaxWidth().clickable {
                    trace("back index=${position.firstVisibleItemIndex}")
                    track = null
                }.padding(14.dp), style = titleStyle.copy(color = mint))
                AndroidView(factory = { ctx ->
                    VideoView(ctx).apply {
                        setOnPreparedListener { it.isLooping = true; start(); trace("prepared") }
                        setOnInfoListener { _, what, _ -> trace("video info=$what"); false }
                        setOnErrorListener { _, what, extra -> trace("error=$what/$extra"); true }
                        setVideoPath("android.resource://$packageName/${R.raw.pattern}")
                    }
                }, modifier = Modifier.fillMaxSize(), onReset = null, onRelease = { it.stopPlayback() })
            }
        }
    }

    private fun Modifier.onSizeChangedForLog(density: Float) = this.onSizeChanged {
        trace("size=$it density=$density view=${System.identityHashCode(content)} display=${content.display?.displayId}")
    }
}
