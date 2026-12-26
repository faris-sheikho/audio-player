package stream.engfaris.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.documentfile.provider.DocumentFile
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.PlayerView
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.delay
import kotlin.math.atan2

class MainActivity : ComponentActivity() {
    private var fu: ListenableFuture<MediaController>? = null
    private var ctl by mutableStateOf<MediaController?>(null)

    // حساس التسارع لميلان الماء: يعمل فقط والتطبيق ظاهر
    private var sm: SensorManager? = null
    private val sl = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            val a = Math.toDegrees(atan2(e.values[0].toDouble(), e.values[1].toDouble())).toFloat()
            TILT.floatValue += (a.coerceIn(-35f, 35f) - TILT.floatValue) * 0.15f
        }
        override fun onAccuracyChanged(s: Sensor?, a: Int) {}
    }

    private fun lst(u: Uri?): List<DocumentFile> = runCatching {
        u?.let { DocumentFile.fromTreeUri(this, it) }
            ?.listFiles()
            ?.filter {
                val ty = it.type ?: ""
                ty.startsWith("video/") || ty.startsWith("audio/")
            }
            ?.sortedBy { it.name }
    }.getOrNull() ?: emptyList()

    // ملفات المفضلة: نتجاهل ما حُذف أو أُزيل مجلده
    private fun favs(s: Set<String>): List<DocumentFile> = s.mapNotNull { x ->
        runCatching { DocumentFile.fromSingleUri(this, x.toUri())?.takeIf { it.exists() } }.getOrNull()
    }.sortedBy { it.name }

    override fun onCreate(s: Bundle?) {
        val tr = android.graphics.Color.TRANSPARENT
        enableEdgeToEdge(SystemBarStyle.dark(tr), SystemBarStyle.dark(tr))
        super.onCreate(s)
        sm = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sp = getSharedPreferences("p", MODE_PRIVATE)
        val s0 = sp.getString("fs", null) ?: sp.getString("f", null) ?: ""

        val tk = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        fu = MediaController.Builder(this, tk).buildAsync().also { x ->
            x.addListener({ ctl = runCatching { x.get() }.getOrNull() }, ContextCompat.getMainExecutor(this))
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(primary = AC, background = BG, surface = Color(0xFF2A1A0E)),
                typography = TY
            ) {
              CompositionLocalProvider(LocalTextStyle provides TextStyle(fontFamily = TJ)) {
                var fs by remember { mutableStateOf(s0.split("\n").filter { it.isNotBlank() }.map { it.toUri() }) }
                var f by remember { mutableStateOf(fs.firstOrNull()) }
                var fav by remember { mutableStateOf(false) }
                var fv by remember { mutableStateOf(sp.getStringSet("fv", emptySet())?.toSet() ?: emptySet()) }
                var pf by remember { mutableStateOf<Uri?>(null) }
                var v by remember { mutableStateOf<Uri?>(null) }
                var nm by remember { mutableStateOf("") }
                var au by remember { mutableStateOf(false) }
                var rp by remember { mutableStateOf(sp.getInt("rp", 0).coerceIn(0, 2)) }
                var o by remember { mutableStateOf(false) }
                var t by remember { mutableStateOf("") }
                var k by remember { mutableStateOf(0) }
                var a by remember { mutableStateOf<Int?>(null) }
                var b by remember { mutableStateOf<Int?>(null) }
                var nx by remember { mutableStateOf(0) }
                var cn by remember { mutableStateOf(0) }
                var cf by remember { mutableStateOf(false) }
                var st by remember { mutableStateOf(5) }
                var spd by remember { mutableStateOf(sp.getFloat("spd", 1f)) }
                var pos by remember { mutableStateOf(0) }
                var dur by remember { mutableStateOf(0) }
                var pg by remember { mutableStateOf(false) }
                var dg by remember { mutableStateOf(false) }
                var so by remember { mutableStateOf(false) }
                var sq by remember { mutableStateOf("") }
                var sh by remember { mutableStateOf(false) }
                var ti by remember { mutableStateOf(0) }
                var fb by remember { mutableStateOf("") }
                var fi by remember { mutableStateOf(0) }
                var lv by remember { mutableStateOf(sp.getString("lv", null)) }
                var lnm by remember { mutableStateOf(sp.getString("ln", "") ?: "") }
                var lps by remember { mutableStateOf(sp.getInt("lp", 0)) }
                var lf by remember { mutableStateOf(sp.getString("lf", null)) }

                val c = ctl
                val land = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                val fm = land && v != null

                fun save(n: List<Uri>) {
                    fs = n
                    sp.edit().putString("fs", n.joinToString("\n")).apply()
                }

                fun tf() {
                    val u = v?.toString() ?: return
                    fv = if (u in fv) fv - u else fv + u
                    sp.edit().putStringSet("fv", HashSet(fv)).apply()
                }

                fun mark() {
                    val u = v ?: return
                    lv = u.toString()
                    lnm = nm
                    lps = pos
                    lf = pf?.toString()
                    sp.edit()
                        .putString("lv", lv)
                        .putString("ln", lnm)
                        .putInt("lp", lps)
                        .putString("lf", lf)
                        .apply()
                }

                fun startL(l: List<DocumentFile>, i: Int, p: Long = 0L) {
                    val x = ctl ?: return
                    x.setMediaItems(l.map { mi(it) }, i, p)
                    x.prepare()
                    x.play()
                    pf = f
                    a = null
                    b = null
                    cn = 0
                    sh = true
                    ti++
                }

                fun resume() {
                    val u = lv ?: return
                    lf?.toUri()?.let { x -> if (x in fs) { f = x; fav = false } }
                    val l = lst(lf?.toUri())
                    val i = l.indexOfFirst { it.uri.toString() == u }
                    if (i >= 0) {
                        startL(l, i, lps.toLong())
                    } else {
                        val x = ctl ?: return
                        x.setMediaItem(
                            MediaItem.Builder()
                                .setUri(u.toUri())
                                .setMediaId(u)
                                .setMediaMetadata(MediaMetadata.Builder().setTitle(lnm).build())
                                .build(),
                            lps.toLong()
                        )
                        x.prepare()
                        x.play()
                        pf = f
                        sh = true
                        ti++
                    }
                }

                fun sb(d: Int) {
                    ctl?.let { x ->
                        x.seekTo((x.currentPosition + d * 1000L).coerceIn(0L, x.duration.coerceAtLeast(0L)))
                    }
                }

                fun go(d: Int) {
                    val x = ctl ?: return
                    if (x.mediaItemCount == 0) return
                    if (d > 0) {
                        if (x.hasNextMediaItem()) x.seekToNextMediaItem() else x.seekTo(0, 0L)
                    } else {
                        if (x.hasPreviousMediaItem()) x.seekToPreviousMediaItem()
                        else x.seekTo(x.mediaItemCount - 1, 0L)
                    }
                    x.play()
                }

                fun full(on: Boolean) {
                    requestedOrientation = if (on)
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    else
                        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }

                fun close() {
                    mark()
                    ctl?.stop()
                    ctl?.clearMediaItems()
                    v = null
                    a = null
                    b = null
                    sh = false
                    if (land) full(false)
                }

                BackHandler(enabled = v != null) {
                    if (land) full(false) else close()
                }

                val p = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { d ->
                    if (d != null) {
                        contentResolver.takePersistableUriPermission(d, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        if (d !in fs) save(fs + d)
                        f = d
                        fav = false
                    }
                }

                val ns = remember(fs) {
                    fs.map { u ->
                        runCatching { DocumentFile.fromTreeUri(this@MainActivity, u)?.name }.getOrNull() ?: "؟"
                    }
                }

                val q = remember(f, fav, fv) { if (fav) favs(fv) else lst(f) }
                val qf = if (sq.isBlank()) q else q.filter { it.name?.contains(sq, ignoreCase = true) == true }
                val fn = if (fav) "المفضلة" else ns.getOrNull(fs.indexOf(f)) ?: ""

                val tfc = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = CR, unfocusedTextColor = CR,
                    focusedBorderColor = CR, unfocusedBorderColor = CR.copy(alpha = 0.5f),
                    focusedLabelColor = CR, unfocusedLabelColor = CR.copy(alpha = 0.7f),
                    focusedPlaceholderColor = CR.copy(alpha = 0.6f), unfocusedPlaceholderColor = CR.copy(alpha = 0.6f),
                    cursorColor = CR
                )

                LaunchedEffect(c, rp) { c?.repeatMode = RPM[rp] }
                LaunchedEffect(c, spd) { c?.setPlaybackSpeed(spd) }

                LaunchedEffect(k) {
                    if (k > 0) {
                        delay(1000)
                        k--
                        ctl?.volume = if (k < 30) k / 30f else 1f
                        if (k == 0) {
                            ctl?.pause()
                            ctl?.volume = 1f
                        }
                    }
                }

                LaunchedEffect(a, b) {
                    val ax = a
                    val bx = b
                    if (ax != null && bx != null) {
                        while (true) {
                            ctl?.let { m ->
                                if (m.currentPosition >= bx) {
                                    if (nx == 0 || cn + 1 < nx) {
                                        cn++
                                        m.seekTo(ax.toLong())
                                    } else {
                                        a = null
                                        b = null
                                    }
                                }
                            }
                            delay(150)
                        }
                    }
                }

                LaunchedEffect(c) {
                    var n = 0
                    var last: String? = null
                    while (true) {
                        val m = ctl
                        if (m != null) {
                            val ci = m.currentMediaItem
                            if (ci != null && m.mediaItemCount > 0) {
                                val id = ci.mediaId
                                if (id != last) {
                                    last = id
                                    a = null
                                    b = null
                                    cn = 0
                                }
                                v = id.toUri()
                                nm = ci.mediaMetadata.title?.toString() ?: ""
                            } else {
                                v = null
                                last = null
                            }
                            if (!dg) pos = m.currentPosition.toInt()
                            dur = m.duration.coerceAtLeast(0L).toInt()
                            pg = m.isPlaying
                            au = m.playbackState == Player.STATE_READY &&
                                    !m.currentTracks.containsType(C.TRACK_TYPE_VIDEO)
                            if (m.playerError != null) {
                                m.stop()
                                m.clearMediaItems()
                                lv = null
                                sp.edit().remove("lv").apply()
                            }
                        }
                        n++
                        if (pg && n % 10 == 0) mark()
                        delay(300)
                    }
                }

                LaunchedEffect(sh, ti, pg) {
                    if (sh && pg) {
                        delay(3000)
                        sh = false
                    }
                }

                LaunchedEffect(fi) {
                    if (fb.isNotEmpty()) {
                        delay(700)
                        fb = ""
                    }
                }

                LaunchedEffect(fm) {
                    val wc = WindowCompat.getInsetsController(window, window.decorView)
                    if (fm) {
                        wc.hide(WindowInsetsCompat.Type.systemBars())
                        wc.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    } else {
                        wc.show(WindowInsetsCompat.Type.systemBars())
                    }
                }

                if (cf) {
                    AlertDialog(
                        onDismissRequest = { cf = false },
                        containerColor = Color(0xFF2A1A0E),
                        title = { Text("إزالة المجلد", color = CR) },
                        text = {
                            Text(
                                "هل أنت متأكد من إزالة مجلد «$fn» من التطبيق؟\nالملفات نفسها لن تُحذف من هاتفك.",
                                color = CR.copy(alpha = 0.75f)
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val x = f
                                if (x != null) {
                                    runCatching {
                                        contentResolver.releasePersistableUriPermission(
                                            x, Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        )
                                    }
                                    save(fs - x)
                                    f = fs.firstOrNull()
                                }
                                cf = false
                            }) { Text("إزالة", color = RD) }
                        },
                        dismissButton = {
                            TextButton(onClick = { cf = false }) { Text("إلغاء", color = CR) }
                        }
                    )
                }

                @Composable
                fun Plr(m: Modifier) {
                    Box(m.background(Color.Black)) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { cx -> PlayerView(cx).apply { useController = false } },
                            update = { pv ->
                                pv.player = ctl
                                pv.keepScreenOn = pg && !au
                            }
                        )
                        if (au) {
                            Column(
                                Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Glyph(G_NOTE, CR, Modifier.size(48.dp), w = 1.6f)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    nm,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }
                        Box(
                            Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = {
                                            sh = !sh
                                            ti++
                                        },
                                        onDoubleTap = { o2 ->
                                            val fw = o2.x > size.width / 2
                                            sb(if (fw) st else -st)
                                            fb = if (fw) "+$st" else "-$st"
                                            fi++
                                        }
                                    )
                                }
                        )
                        if (fb.isNotEmpty() && !sh) {
                            Text(
                                fb,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                        if (sh) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(start = 12.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        nm,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${st}ث",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.2f))
                                            .clickable { st = if (st == 5) 10 else 5; ti++ }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                    Text(
                                        if (land) "\u2199\uFE0E" else "\u26F6\uFE0E",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { full(!land); ti++ }
                                            .padding(10.dp)
                                    )
                                    Text(
                                        "✕",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { close() }
                                            .padding(10.dp)
                                    )
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        Modifier.align(Alignment.Center),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Ctl("\u23EE\uFE0E") { go(-1); ti++ }
                                        Ctl("-$st") { sb(-st); ti++ }
                                        Ctl(if (pg) "\u23F8\uFE0E" else "\u25B6\uFE0E", true) {
                                            ctl?.let { x -> if (x.isPlaying) x.pause() else x.play() }
                                            ti++
                                        }
                                        Ctl("+$st") { sb(st); ti++ }
                                        Ctl("\u23ED\uFE0E") { go(1); ti++ }
                                    }
                                    Row(
                                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(tm(pos / 1000), color = Color.White, fontSize = 11.sp)
                                        Slider(
                                            value = pos.toFloat().coerceIn(0f, dur.coerceAtLeast(1).toFloat()),
                                            onValueChange = {
                                                dg = true
                                                pos = it.toInt()
                                                ti++
                                            },
                                            onValueChangeFinished = {
                                                ctl?.seekTo(pos.toLong())
                                                dg = false
                                            },
                                            valueRange = 0f..dur.coerceAtLeast(1).toFloat(),
                                            colors = SliderDefaults.colors(
                                                thumbColor = AC,
                                                activeTrackColor = AC,
                                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                            ),
                                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                                        )
                                        Text(tm(dur / 1000), color = Color.White, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                if (fm) {
                    Plr(Modifier.fillMaxSize())
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .woodBg()
                            .systemBarsPadding()
                            .padding(horizontal = 14.dp)
                    ) {
                        // ١) الأقسام: المجلدات + المفضلة، ثم إضافة وإزالة
                        Row(
                            Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                                fs.forEachIndexed { i, u ->
                                    Tab(ns[i], u == f && !fav, i + 1f) { f = u; fav = false; sq = "" }
                                }
                                Tab("مفضلة", fav, 9f) { fav = true; sq = "" }
                            }
                            Glyph(
                                G_PLUS, CR,
                                Modifier.padding(start = 6.dp).size(38.dp).clip(CircleShape)
                                    .clickable { p.launch(null) }.padding(8.dp)
                            )
                            if (f != null && !fav) {
                                Glyph(
                                    G_DEL, RD,
                                    Modifier.size(38.dp).clip(CircleShape)
                                        .clickable { cf = true }.padding(8.dp),
                                    w = 1.8f
                                )
                            }
                        }

                        if (v == null && lv != null) {
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    .slab(WB, 21f, bw = 5.dp)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "تابع: $lnm",
                                    color = DK,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .clickable { resume() }
                                        .padding(8.dp)
                                )
                                Text(tm(lps / 1000), color = DM, fontSize = 12.sp)
                                Text(
                                    "✕",
                                    color = DM,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable {
                                            lv = null
                                            sp.edit().remove("lv").apply()
                                        }
                                        .padding(8.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                        }

                        // ٢) شاشة العرض داخل إطار لحاء
                        if (v != null) {
                            Box(
                                Modifier.fillMaxWidth()
                                    .slab(seed = 31f, bw = 8.dp, rad = 12.dp, inner = false)
                                    .padding(8.dp)
                            ) {
                                Plr(
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                        }

                        // ٣) شريط الخيارات: أزرار الماء
                        Row(
                            Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            WaterBtn(S_REP, rp != 0, listOf("", "1", "∞")[rp], i = 0) {
                                rp = (rp + 1) % 3
                                sp.edit().putInt("rp", rp).apply()
                            }
                            WaterBtn(S_TMR, k > 0 || o, if (k > 0) tm(k) else "", i = 1) {
                                if (k > 0) {
                                    k = 0
                                    ctl?.volume = 1f
                                } else o = !o
                            }
                            WaterBtn(
                                S_AB, a != null,
                                when {
                                    a != null && b != null -> "A-B"
                                    a != null -> "A"
                                    else -> ""
                                },
                                i = 2
                            ) {
                                val m = ctl
                                if (m != null && v != null) {
                                    val ax = a
                                    when {
                                        ax == null -> { a = m.currentPosition.toInt(); b = null; cn = 0 }
                                        b == null -> if (m.currentPosition > ax) { b = m.currentPosition.toInt(); cn = 0 }
                                        else -> { a = null; b = null; cn = 0 }
                                    }
                                }
                            }
                            WaterBtn(
                                S_MEM, nx != 0,
                                when {
                                    nx == 0 -> ""
                                    a != null && b != null -> "${cn + 1}/$nx"
                                    else -> "×$nx"
                                },
                                i = 3
                            ) {
                                nx = CNT[(CNT.indexOf(nx) + 1) % CNT.size]
                                cn = 0
                            }
                            WaterBtn(
                                S_SPD, spd != 1f,
                                if (spd != 1f) SPN[SPD.indexOf(spd).coerceAtLeast(0)] else "",
                                i = 4
                            ) {
                                spd = SPD[(SPD.indexOf(spd) + 1) % SPD.size]
                                sp.edit().putFloat("spd", spd).apply()
                            }
                            val isF = v?.toString()?.let { it in fv } == true
                            WaterBtn(S_FAV, isF, "", filled = isF, i = 5) { tf() }
                        }

                        // اختيار مدة المؤقت
                        if (o && k == 0) {
                            Row(Modifier.padding(top = 4.dp).horizontalScroll(rememberScrollState())) {
                                listOf(15, 30, 60, 90).forEachIndexed { j, m ->
                                    Tab("$m د", false, 40f + j) { k = m * 60; o = false }
                                }
                            }
                            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = t,
                                    onValueChange = { t = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("مدة أخرى بالدقائق") },
                                    singleLine = true,
                                    colors = tfc,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Tab("ابدأ", true, 50f) {
                                    k = (t.toIntOrNull() ?: 0) * 60
                                    o = false
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))

                        // ٤) قائمة الملفات
                        if (f != null || fav) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    fn,
                                    color = CR,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    if (sq.isBlank()) "${q.size} ملف" else "${qf.size} من ${q.size}",
                                    color = CR.copy(alpha = 0.65f),
                                    fontSize = 12.sp
                                )
                                Glyph(
                                    G_FIND, CR,
                                    Modifier.padding(start = 4.dp).size(36.dp).clip(CircleShape)
                                        .clickable {
                                            so = !so
                                            if (!so) sq = ""
                                        }
                                        .padding(8.dp)
                                )
                            }
                            if (so) {
                                OutlinedTextField(
                                    value = sq,
                                    onValueChange = { sq = it },
                                    placeholder = { Text("ابحث باسم المقطع") },
                                    singleLine = true,
                                    colors = tfc,
                                    trailingIcon = {
                                        Text(
                                            "✕",
                                            color = CR,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { sq = ""; so = false }
                                                .padding(8.dp)
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                )
                            }
                            if (fav && q.isEmpty()) {
                                Text(
                                    "شغّل مقطعًا ثم اضغط زر القلب ليُضاف هنا",
                                    color = CR.copy(alpha = 0.75f),
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                            LazyColumn(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(top = 6.dp, bottom = 10.dp)
                            ) {
                                itemsIndexed(qf) { j, x ->
                                    val on = x.uri == v
                                    val isA = x.type?.startsWith("audio/") == true
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .slab(if (on) WC else WB, 60f + j)
                                            .clickable { startL(q, q.indexOf(x)) }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Glyph(
                                            if (isA) G_NOTE else G_PLAY, IC,
                                            Modifier.size(18.dp),
                                            filled = !isA
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            x.name?.substringBeforeLast('.') ?: "",
                                            color = DK,
                                            fontSize = 14.sp,
                                            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                "اضغط زر «+» في الأعلى واختر مجلدًا فيه فيديوهات أو صوتيات",
                                color = CR.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
              }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        sm?.let { m ->
            m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { m.registerListener(sl, it, SensorManager.SENSOR_DELAY_UI) }
        }
    }

    override fun onPause() {
        sm?.unregisterListener(sl)
        super.onPause()
    }

    override fun onDestroy() {
        fu?.let { MediaController.releaseFuture(it) }
        ctl = null
        super.onDestroy()
    }
}
