package stream.engfaris.player

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.core.content.IntentCompat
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

@OptIn(ExperimentalFoundationApi::class)
class MainActivity : ComponentActivity() {
    private var fu: ListenableFuture<MediaController>? = null
    private var ctl by mutableStateOf<MediaController?>(null)

    // ملف وصل من تطبيق آخر (فتح بواسطة / مشاركة)
    private var ext by mutableStateOf<Uri?>(null)

    private fun take(i: Intent?) {
        val u = when (i?.action) {
            Intent.ACTION_VIEW -> i.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        }
        if (u != null) ext = u
    }

    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i)
        setIntent(i)
        take(i)
    }

    private fun nameOf(u: Uri): String = runCatching {
        contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()?.substringBeforeLast('.') ?: (u.lastPathSegment ?: "")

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
        if (s == null) take(intent)
        val sp = getSharedPreferences("p", MODE_PRIVATE)
        val s0 = sp.getString("fs", null) ?: sp.getString("f", null) ?: ""

        val tk = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        fu = MediaController.Builder(this, tk).buildAsync().also { x ->
            x.addListener({ ctl = runCatching { x.get() }.getOrNull() }, ContextCompat.getMainExecutor(this))
        }

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(primary = AC, background = BG, surface = DL),
                typography = TY
            ) {
              CompositionLocalProvider(LocalTextStyle provides TextStyle(fontFamily = TJ)) {
                var fs by remember { mutableStateOf(s0.split("\n").filter { it.isNotBlank() }.map { it.toUri() }) }
                var f by remember { mutableStateOf(fs.firstOrNull()) }
                var fav by remember { mutableStateOf(false) }
                var fv by remember { mutableStateOf(sp.getStringSet("fv", emptySet())?.toSet() ?: emptySet()) }
                var hd by remember { mutableStateOf(sp.getStringSet("hd", emptySet())?.toSet() ?: emptySet()) }
                var rv by remember { mutableStateOf(0) }
                var ex by remember { mutableStateOf(false) }
                var mn by remember { mutableStateOf<Uri?>(null) }
                var rn by remember { mutableStateOf<DocumentFile?>(null) }
                var rt by remember { mutableStateOf("") }
                var dl by remember { mutableStateOf<DocumentFile?>(null) }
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

                fun hide(n: Set<String>) {
                    hd = n
                    sp.edit().putStringSet("hd", HashSet(n)).apply()
                }

                fun setFav(n: Set<String>) {
                    fv = n
                    sp.edit().putStringSet("fv", HashSet(n)).apply()
                }

                fun noPerm() {
                    Toast.makeText(
                        this@MainActivity,
                        "لا يوجد إذن تعديل لهذا المجلد. أزله ثم أضفه من جديد",
                        Toast.LENGTH_LONG
                    ).show()
                }

                fun tf() {
                    val u = v?.toString() ?: return
                    fv = if (u in fv) fv - u else fv + u
                    sp.edit().putStringSet("fv", HashSet(fv)).apply()
                }

                fun mark() {
                    if (ex) return  // ملف خارجي: إذنه مؤقت، فلا نحفظه للمتابعة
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
                    ex = false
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
                    ex = false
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
                        runCatching {
                            contentResolver.takePersistableUriPermission(
                                d, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            )
                        }.onFailure {
                            contentResolver.takePersistableUriPermission(d, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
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

                val raw = remember(f, fav, fv, rv) { if (fav) favs(fv) else lst(f) }
                val q = raw.filter { it.uri.toString() !in hd }
                val qf = if (sq.isBlank()) q else q.filter { it.name?.contains(sq, ignoreCase = true) == true }
                val fn = if (fav) "المفضلة" else ns.getOrNull(fs.indexOf(f)) ?: ""

                val tfc = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TX, unfocusedTextColor = TX,
                    focusedBorderColor = AC, unfocusedBorderColor = GB,
                    focusedLabelColor = AC, unfocusedLabelColor = DM,
                    focusedPlaceholderColor = DM, unfocusedPlaceholderColor = DM,
                    cursorColor = AC
                )

                // تشغيل الملف القادم من "فتح بواسطة" أو "مشاركة"
                LaunchedEffect(c, ext) {
                    val u = ext
                    val x = c
                    if (u != null && x != null) {
                        x.setMediaItem(
                            MediaItem.Builder()
                                .setUri(u)
                                .setMediaId(u.toString())
                                .setMediaMetadata(MediaMetadata.Builder().setTitle(nameOf(u)).build())
                                .build()
                        )
                        x.prepare()
                        x.play()
                        ex = true
                        pf = null
                        a = null
                        b = null
                        cn = 0
                        sh = true
                        ti++
                        ext = null
                    }
                }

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

                // نافذة إعادة التسمية: تغيّر اسم الملف نفسه في الهاتف
                rn?.let { x ->
                    val ext = x.name?.substringAfterLast('.', "")?.let { if (it.isEmpty()) "" else ".$it" } ?: ""
                    AlertDialog(
                        onDismissRequest = { rn = null },
                        containerColor = DL,
                        title = { Text("إعادة التسمية", color = TX) },
                        text = {
                            OutlinedTextField(
                                value = rt,
                                onValueChange = { rt = it },
                                singleLine = true,
                                colors = tfc,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val nn = rt.trim()
                                if (nn.isNotEmpty()) {
                                    val old = x.uri
                                    val nu = runCatching {
                                        DocumentsContract.renameDocument(contentResolver, old, nn + ext)
                                    }.getOrNull()
                                    if (nu == null) noPerm() else {
                                        val o = old.toString()
                                        if (o in fv) setFav(fv - o + nu.toString())
                                        if (o in hd) hide(hd - o)
                                        rv++
                                    }
                                }
                                rn = null
                            }) { Text("حفظ", color = AC) }
                        },
                        dismissButton = {
                            TextButton(onClick = { rn = null }) { Text("إلغاء", color = TX) }
                        }
                    )
                }

                // تأكيد الحذف من الهاتف (لا يمكن التراجع)
                dl?.let { x ->
                    AlertDialog(
                        onDismissRequest = { dl = null },
                        containerColor = DL,
                        title = { Text("حذف من الهاتف", color = TX) },
                        text = {
                            Text(
                                "سيُحذف «${x.name?.substringBeforeLast('.') ?: ""}» من هاتفك نهائيًا.\nلا يمكن التراجع عن هذا.",
                                color = DM
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                if (x.uri == v) close()
                                val ok = runCatching { DocumentsContract.deleteDocument(contentResolver, x.uri) }.getOrDefault(false)
                                if (!ok) noPerm() else {
                                    val o = x.uri.toString()
                                    if (o in fv) setFav(fv - o)
                                    if (o in hd) hide(hd - o)
                                    rv++
                                }
                                dl = null
                            }) { Text("حذف", color = RD) }
                        },
                        dismissButton = {
                            TextButton(onClick = { dl = null }) { Text("إلغاء", color = TX) }
                        }
                    )
                }

                if (cf) {
                    AlertDialog(
                        onDismissRequest = { cf = false },
                        containerColor = DL,
                        title = { Text("إزالة المجلد", color = TX) },
                        text = {
                            Text(
                                "هل أنت متأكد من إزالة مجلد «$fn» من التطبيق؟\nالملفات نفسها لن تُحذف من هاتفك.",
                                color = DM
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val x = f
                                if (x != null) {
                                    runCatching {
                                        contentResolver.releasePersistableUriPermission(
                                            x, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                                        )
                                    }.onFailure {
                                        runCatching {
                                            contentResolver.releasePersistableUriPermission(x, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                    }
                                    save(fs - x)
                                    f = fs.firstOrNull()
                                }
                                cf = false
                            }) { Text("إزالة", color = RD) }
                        },
                        dismissButton = {
                            TextButton(onClick = { cf = false }) { Text("إلغاء", color = TX) }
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
                                Glyph(I_NOTE, TX.copy(alpha = 0.85f), Modifier.size(48.dp))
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
                                        Ctl("", icon = I_PREV) { go(-1); ti++ }
                                        Ctl("-$st") { sb(-st); ti++ }
                                        Ctl("", true, if (pg) I_PAUSE else I_PLAY) {
                                            ctl?.let { x -> if (x.isPlaying) x.pause() else x.play() }
                                            ti++
                                        }
                                        Ctl("+$st") { sb(st); ti++ }
                                        Ctl("", icon = I_NEXT) { go(1); ti++ }
                                    }
                                    Row(
                                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(tm(pos / 1000), color = Color.White, fontSize = 11.sp)
                                        Seek(
                                            pos.toFloat(),
                                            dur.toFloat(),
                                            Modifier.weight(1f).padding(horizontal = 10.dp),
                                            onMove = {
                                                dg = true
                                                pos = it.toInt()
                                                ti++
                                            },
                                            onDone = {
                                                ctl?.seekTo(pos.toLong())
                                                dg = false
                                            }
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
                            .w11Bg()
                            .systemBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // ١) نافذة الأقسام: المجلدات + المفضلة، ثم إضافة وإزالة
                        Win(null) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                                    fs.forEachIndexed { i, u ->
                                        Tab(ns[i], u == f && !fav) { f = u; fav = false; sq = "" }
                                    }
                                    Tab("مفضلة", fav) { fav = true; sq = "" }
                                }
                                IconBtn(I_ADD, sz = 30) { p.launch(null) }
                                if (f != null && !fav) IconBtn(I_DEL, RD, 30) { cf = true }
                            }
                        }

                        // متابعة آخر مقطع
                        if (v == null && lv != null) {
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GL)
                                    .border(1.dp, GB, RoundedCornerShape(10.dp))
                                    .clickable { resume() }
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Glyph(I_PLAY, AC, Modifier.size(16.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "تابع: $lnm",
                                    color = TX,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(tm(lps / 1000), color = DM, fontSize = 12.sp)
                                IconBtn(I_X, DM) {
                                    lv = null
                                    sp.edit().remove("lv").apply()
                                }
                            }
                        }

                        // ٢) نافذة شاشة العرض
                        if (v != null) {
                            // بلا شريط عنوان: الاسم والتكبير والإغلاق تظهر داخل الفيديو عند الضغط
                            Win(null) {
                                Plr(
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                        }

                        // ٣) نافذة الخيارات: أزرار مربعة
                        Win(null) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                SqBtn(if (rp == 1) I_REP1 else I_REP, rp != 0, listOf("", "المقطع", "الكل")[rp]) {
                                    rp = (rp + 1) % 3
                                    sp.edit().putInt("rp", rp).apply()
                                }
                                SqBtn(I_TMR, k > 0 || o, if (k > 0) tm(k) else "") {
                                    if (k > 0) {
                                        k = 0
                                        ctl?.volume = 1f
                                    } else o = !o
                                }
                                SqBtn(
                                    I_AB, a != null,
                                    when {
                                        a != null && b != null -> "A-B"
                                        a != null -> "A"
                                        else -> ""
                                    }
                                ) {
                                    // ضغطة ١: A، ضغطة ٢: B، ضغطة ٣: إلغاء
                                    val m = ctl
                                    if (m != null && v != null) {
                                        val x = m.currentPosition.toInt()
                                        val ax = a
                                        if (ax == null) {
                                            a = x
                                            b = null
                                        } else if (b == null && x > ax + 300) {
                                            b = x
                                        } else {
                                            a = null
                                            b = null
                                        }
                                        cn = 0
                                    }
                                }
                                SqBtn(
                                    I_MEM, nx != 0,
                                    when {
                                        nx == 0 -> ""
                                        a != null && b != null -> "${cn + 1}/$nx"
                                        else -> "×$nx"
                                    }
                                ) {
                                    nx = CNT[(CNT.indexOf(nx) + 1) % CNT.size]
                                    cn = 0
                                }
                                SqBtn(
                                    I_SPD, spd != 1f,
                                    if (spd != 1f) SPN[SPD.indexOf(spd).coerceAtLeast(0)] else ""
                                ) {
                                    spd = SPD[(SPD.indexOf(spd) + 1) % SPD.size]
                                    sp.edit().putFloat("spd", spd).apply()
                                }
                                val isF = v?.toString()?.let { it in fv } == true
                                SqBtn(if (isF) I_FAVF else I_FAV, isF) { tf() }
                            }

                            // اختيار مدة المؤقت
                            if (o && k == 0) {
                                Row(Modifier.padding(top = 4.dp).horizontalScroll(rememberScrollState())) {
                                    listOf(15, 30, 60, 90).forEach { m ->
                                        Tab("$m د", false) { k = m * 60; o = false }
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
                                    Tab("ابدأ", true) {
                                        k = (t.toIntOrNull() ?: 0) * 60
                                        o = false
                                    }
                                }
                            }
                        }

                        // ٤) نافذة الملفات
                        if (f != null || fav) {
                            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                            Win(
                                if (sq.isBlank()) "$fn — ${q.size} ملف" else "$fn — ${qf.size} من ${q.size}",
                                Modifier.weight(1f),
                                actions = {
                                    IconBtn(I_FIND, sz = 32) {
                                        so = !so
                                        if (!so) sq = ""
                                    }
                                }
                            ) {
                                if (so) {
                                    OutlinedTextField(
                                        value = sq,
                                        onValueChange = { sq = it },
                                        placeholder = { Text("ابحث باسم المقطع") },
                                        singleLine = true,
                                        colors = tfc,
                                        trailingIcon = { IconBtn(I_X, DM) { sq = ""; so = false } },
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                                    )
                                }
                                if (fav && q.isEmpty()) {
                                    Text(
                                        "شغّل مقطعًا ثم اضغط زر القلب ليُضاف هنا",
                                        color = DM,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                                LazyColumn(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    itemsIndexed(qf) { _, x ->
                                        val on = x.uri == v
                                        val isA = x.type?.startsWith("audio/") == true
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (on) Color(0x1AFFFFFF) else Color.Transparent)
                                                .drawBehind {
                                                    if (on) {
                                                        val w = 3.dp.toPx()
                                                        val h = size.height * 0.5f
                                                        drawRect(
                                                            AC,
                                                            Offset(if (rtl) size.width - w else 0f, (size.height - h) / 2),
                                                            Size(w, h)
                                                        )
                                                    }
                                                }
                                                .combinedClickable(
                                                    onClick = { startL(q, q.indexOf(x)) },
                                                    onLongClick = { mn = x.uri }
                                                )
                                                .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Glyph(if (isA) I_NOTE else I_PLAY, AC, Modifier.size(16.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                x.name?.substringBeforeLast('.') ?: "",
                                                color = TX,
                                                fontSize = 14.sp,
                                                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            // قائمة الخيارات: ثلاث نقاط أو ضغط مطوّل
                                            Box {
                                                IconBtn(I_MORE, DM, 36) { mn = x.uri }
                                                DropdownMenu(
                                                    expanded = mn == x.uri,
                                                    onDismissRequest = { mn = null },
                                                    modifier = Modifier.background(DL)
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { Text("إعادة التسمية", color = TX) },
                                                        onClick = {
                                                            mn = null
                                                            rt = x.name?.substringBeforeLast('.') ?: ""
                                                            rn = x
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("إخفاء من القائمة", color = TX) },
                                                        onClick = {
                                                            mn = null
                                                            hide(hd + x.uri.toString())
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("حذف من الهاتف", color = RD) },
                                                        onClick = {
                                                            mn = null
                                                            dl = x
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    // إرجاع المقاطع المخفية في هذا القسم
                                    val hn = raw.size - q.size
                                    if (hn > 0) {
                                        item {
                                            Text(
                                                "إظهار المخفية ($hn)",
                                                color = AC,
                                                fontSize = 13.sp,
                                                modifier = Modifier
                                                    .padding(top = 6.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { hide(hd - raw.map { it.uri.toString() }.toSet()) }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Win("ابدأ") {
                                Text(
                                    "اضغط زر «+» في نافذة الأقسام واختر مجلدًا فيه فيديوهات أو صوتيات",
                                    color = DM,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(4.dp)
                                )
                            }
                        }
                    }
                }
              }
            }
        }
    }

    override fun onDestroy() {
        fu?.let { MediaController.releaseFuture(it) }
        ctl = null
        super.onDestroy()
    }
}
