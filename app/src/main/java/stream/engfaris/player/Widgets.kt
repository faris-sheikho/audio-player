package stream.engfaris.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// خلفية ويندوز ١١: توهج أزرق وبنفسجي هادئ
fun Modifier.w11Bg(): Modifier = this.drawBehind {
    drawRect(BG)
    val r = size.maxDimension * 0.75f
    val p1 = Offset(size.width * 0.2f, size.height * 0.15f)
    val p2 = Offset(size.width * 0.85f, size.height * 0.8f)
    drawCircle(Brush.radialGradient(listOf(G1, Color.Transparent), p1, r), r, p1)
    drawCircle(Brush.radialGradient(listOf(G2, Color.Transparent), p2, r), r, p2)
}

// أيقونة Fluent (مساحة رسم 24×24، تُرسم ممتلئة)
@Composable
fun Glyph(d: String, c: Color, m: Modifier = Modifier) {
    val p = remember(d) { PathParser().parsePathString(d).toPath() }
    Canvas(m) {
        val z = size.minDimension
        translate((size.width - z) / 2, (size.height - z) / 2) {
            scale(z / 24f, z / 24f, Offset.Zero) { drawPath(p, c) }
        }
    }
}

// زر أيقونة صغير بلا خلفية (للأشرطة)
@Composable
fun IconBtn(d: String, c: Color = TX, sz: Int = 36, onClick: () -> Unit) {
    Glyph(
        d, c,
        Modifier.size(sz.dp).clip(RoundedCornerShape(6.dp)).clickable { onClick() }.padding((sz * 0.22f).dp)
    )
}

// نافذة زجاجية بشريط عنوان
@Composable
fun Win(
    title: String?,
    m: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        m.fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(GL)
            .border(1.dp, GB, RoundedCornerShape(10.dp))
    ) {
        if (title != null) {
            Row(
                Modifier.fillMaxWidth().height(34.dp).padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title, color = TX.copy(alpha = 0.9f), fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                )
                actions()
            }
            Column(Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp), content = content)
        } else {
            // نافذة مضغوطة بلا شريط عنوان
            Column(Modifier.padding(horizontal = 6.dp, vertical = 5.dp), content = content)
        }
    }
}

// قسم أو خيار
@Composable
fun Tab(s: String, on: Boolean, onClick: () -> Unit) {
    Text(
        s,
        color = TX,
        fontSize = 12.sp,
        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
        modifier = Modifier
            .padding(end = 6.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (on) Color(0x29FFFFFF) else Color(0x0FFFFFFF))
            .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(6.dp))
            .drawBehind {
                if (on) {
                    val w = 2.dp.toPx()
                    drawRect(AC, Offset(size.width * 0.3f, size.height - w), androidx.compose.ui.geometry.Size(size.width * 0.4f, w))
                }
            }
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 4.dp)
    )
}

// زر مربع بأسلوب الإعدادات السريعة في ويندوز ١١ (القيمة في شارة على حافته)
@Composable
fun SqBtn(d: String, on: Boolean, label: String = "", onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pr by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pr) 0.94f else 1f, label = "sc")
    Box(Modifier.padding(bottom = 4.dp), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier
                .scale(sc)
                .size(36.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (on) AC else Color(0x12FFFFFF))
                .border(1.dp, if (on) AC else Color(0x1FFFFFFF), RoundedCornerShape(7.dp))
                .clickable(src, null) { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Glyph(d, if (on) AD else TX, Modifier.size(18.dp))
        }
        if (label.isNotEmpty()) {
            Text(
                label, color = LB, fontSize = 9.sp, maxLines = 1, lineHeight = 13.sp,
                modifier = Modifier
                    .offset(y = 6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(AD)
                    .padding(horizontal = 4.dp)
            )
        }
    }
}

// خط التقدم: رفيع ورأسه نقطة مضيئة
@Composable
fun Seek(v: Float, max: Float, m: Modifier, onMove: (Float) -> Unit, onDone: () -> Unit) {
    Canvas(
        m.height(28.dp)
            .pointerInput(max) {
                detectTapGestures(onPress = { o ->
                    onMove((o.x / size.width).coerceIn(0f, 1f) * max)
                    if (tryAwaitRelease()) onDone()
                })
            }
            .pointerInput(max) {
                detectHorizontalDragGestures(
                    onDragEnd = { onDone() },
                    onDragCancel = { onDone() }
                ) { ch, _ -> onMove((ch.position.x / size.width).coerceIn(0f, 1f) * max) }
            }
    ) {
        val y = size.height / 2
        val x = (if (max > 0f) (v / max).coerceIn(0f, 1f) else 0f) * size.width
        val th = 2.5.dp.toPx()
        val c = Offset(x, y)
        drawLine(Color.White.copy(alpha = 0.3f), Offset(0f, y), Offset(size.width, y), th, StrokeCap.Round)
        drawLine(AC, Offset(0f, y), c, th, StrokeCap.Round)
        val g = 12.dp.toPx()
        drawCircle(Brush.radialGradient(listOf(AC.copy(alpha = 0.6f), Color.Transparent), c, g), g, c)
        drawCircle(Color.White, 5.dp.toPx(), c)
        drawCircle(AC, 2.5.dp.toPx(), c)
    }
}

// أزرار التحكم فوق الفيديو
@Composable
fun Ctl(s: String, big: Boolean = false, icon: String? = null, onClick: () -> Unit) {
    Box(
        Modifier
            .size(if (big) 52.dp else 42.dp)
            .clip(CircleShape)
            .background(if (big) AC else Color.White.copy(alpha = 0.18f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Glyph(icon, if (big) AD else Color.White, Modifier.size(if (big) 22.dp else 18.dp))
        } else {
            Text(s, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}
