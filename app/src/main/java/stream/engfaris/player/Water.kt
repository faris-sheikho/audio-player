package stream.engfaris.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

// ميلان الهاتف بالدرجات (يحدّثه حساس التسارع في MainActivity)
val TILT = mutableFloatStateOf(0f)

fun pp(s: String): Path = PathParser().parsePathString(s).toPath()

// رمز: خطوط + أجزاء ممتلئة + خطوط منقطة (مساحة الرسم 24×24)
class Sym(val d: String, val fill: String? = null, val dash: String? = null)

val S_REP = Sym("M7 9a4 4 0 1 0 0 6c2-1 4-5 5-6s3-3 5-3a4 4 0 1 1 0 8c-2 0-3-1.5-5-3M14.5 11.5L12 9l3.2-.6")
val S_TMR = Sym("M7 3h10M7 21h10M8 3c0 5 8 6 8 9s-8 4-8 9M16 3c0 5-8 6-8 9s8 4 8 9", fill = "M9.5 19.5h5L12 17z")
val S_AB = Sym("M3 16h18M6 16V9M18 16V9M4 9.5L6 7l2 2.5M16 9.5L18 7l2 2.5", fill = "M12 14.4a1.6 1.6 0 1 1 0 3.2a1.6 1.6 0 1 1 0-3.2z")
val S_MEM = Sym("M9.6 8.9a2.4 2.2 0 1 1 2.5 2.6a2.4 2.3 0 1 1-2.7 2.9", dash = "M12 4a8 8 0 1 1 0 16a8 8 0 1 1 0-16")
val S_SPD = Sym("M14 5c3 4 5 6.5 5 9a5 5 0 0 1-10 0c0-2.5 2-5 5-9zM3 10h4M2 14h5M4 18h4")
val S_FAV = Sym("M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z")

// أيقونات صغيرة فوق الشرائح
const val G_NOTE = "M9 17a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0zM19 15a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0zM9 17V5l10-2v12"
const val G_PLAY = "M8 5l11 7l-11 7z"
const val G_FIND = "M10.5 17a6.5 6.5 0 1 0 0-13a6.5 6.5 0 1 0 0 13zM15.5 15.5L20 20"
const val G_PLUS = "M12 5v14M5 12h14"
const val G_DEL = "M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2zM9 13h6"

private class SymP(s: Sym) {
    val d = pp(s.d)
    val f = s.fill?.let { pp(it) }
    val ds = s.dash?.let { pp(it) }
}

private fun DrawScope.sym(p: SymP, c: Color, w: Float, filled: Boolean) {
    val st = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (filled) drawPath(p.d, c)
    drawPath(p.d, c, style = st)
    p.f?.let { drawPath(it, c) }
    p.ds?.let {
        drawPath(it, c, style = Stroke(w, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.2f, 2.4f))))
    }
}

// زر زجاجي فيه ماء: on يرفع الماء، label رقم صغير تحته
@Composable
fun WaterBtn(s: Sym, on: Boolean, label: String = "", filled: Boolean = false, i: Int = 0, onClick: () -> Unit) {
    val lv by animateFloatAsState(if (on) 0.72f else 0.3f, tween(700), label = "lv")
    val inf = rememberInfiniteTransition(label = "w")
    val ph by inf.animateFloat(
        0f, (2 * PI).toFloat(),
        infiniteRepeatable(tween(2600 + i * 230, easing = LinearEasing)), label = "ph"
    )
    val bt by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(3400, easing = LinearEasing)), label = "bt")
    val rip = remember { Animatable(1f) }
    val sc = rememberCoroutineScope()
    val p = remember(s) { SymP(s) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier
                .size(52.dp)
                .clickable(remember { MutableInteractionSource() }, indication = null) {
                    sc.launch { rip.snapTo(0f); rip.animateTo(1f, tween(650)) }
                    onClick()
                }
        ) {
            val c = center
            val R = size.minDimension / 2f - 2.dp.toPx()
            val dp1 = 1.dp.toPx()

            // ظل الكرة على الخشب
            val so = c + Offset(0f, 4 * dp1)
            drawCircle(
                Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent), so, R * 1.15f),
                R * 1.15f, so
            )
            // جسم الزجاج
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0x8CFFFFFF), Color(0x47D2E4EE), Color(0x593C5A6E)),
                    Offset(c.x - R * 0.24f, c.y - R * 0.4f), R * 1.5f
                ),
                R, c
            )

            // الماء داخل الكرة
            val r = R - 3 * dp1
            val clip = Path().apply { addOval(Rect(c, r)) }
            clipPath(clip) {
                rotate(TILT.floatValue, c) {
                    val y0 = c.y + r - lv * 2 * r
                    val amp = 2.2f * dp1 * (1f + (1f - rip.value) * 1.6f)
                    val x0 = c.x - r * 1.6f
                    val x1 = c.x + r * 1.6f
                    fun wave(y: Float, q: Float, close: Boolean): Path {
                        val w = Path()
                        var x = x0
                        w.moveTo(x, y + amp * sin(q))
                        while (x < x1) {
                            x += 2f
                            w.lineTo(x, y + amp * sin((x - x0) / r * 2.2f + q))
                        }
                        if (close) {
                            w.lineTo(x1, c.y + r * 2f)
                            w.lineTo(x0, c.y + r * 2f)
                            w.close()
                        }
                        return w
                    }
                    drawPath(wave(y0 - 2 * dp1, ph + 1.7f, true), Color(0x997CC3EE))
                    drawPath(
                        wave(y0, ph, true),
                        Brush.verticalGradient(
                            listOf(Color(0xFF5FB0E6), Color(0xFF2A74B3), Color(0xFF123F6B)),
                            startY = y0 - amp, endY = c.y + r
                        )
                    )
                    drawPath(wave(y0, ph, false), Color(0xBFDCF5FF), style = Stroke(1.2f * dp1))
                    // فقاعات
                    for (k in 0..1) {
                        val t = (bt + k * 0.5f + i * 0.13f) % 1f
                        val by = c.y + r - t * (c.y + r - y0)
                        val bx = c.x + (if (k == 0) -0.3f else 0.25f) * r + sin(t * 6f + k) * 1.5f * dp1
                        drawCircle(Color.White.copy(alpha = 0.7f * sin(t * PI.toFloat())), 1.5f * dp1, Offset(bx, by))
                    }
                }
                // تموجة عند الضغط
                if (rip.value < 1f) {
                    drawCircle(
                        Color.White.copy(alpha = 0.8f * (1f - rip.value)),
                        r * 0.15f + r * rip.value, c, style = Stroke(2 * dp1)
                    )
                }
            }

            // ظل داخلي وحافة الزجاج
            drawCircle(
                Brush.radialGradient(listOf(Color.Transparent, Color(0x80082440)), Offset(c.x, c.y - R * 0.25f), R * 1.2f),
                R, c
            )
            drawCircle(Color(0x59FFFFFF), R, c, style = Stroke(dp1))

            // الرمز: ظل ثم أبيض
            val z = 24 * dp1
            translate(c.x - z / 2, c.y - z / 2) {
                scale(z / 24f, z / 24f, Offset.Zero) {
                    translate(0f, 0.7f) { sym(p, Color(0xB3051A2D), 2.8f, filled) }
                    sym(p, Color.White, 2f, filled)
                }
            }

            // لمعة الضوء على الزجاج
            rotate(-20f, Offset(c.x - R * 0.26f, c.y - R * 0.56f)) {
                drawOval(
                    Brush.verticalGradient(
                        listOf(Color(0xF2FFFFFF), Color(0x00FFFFFF)),
                        startY = c.y - R * 0.82f, endY = c.y - R * 0.3f
                    ),
                    topLeft = Offset(c.x - R * 0.68f, c.y - R * 0.82f),
                    size = Size(R * 0.84f, R * 0.52f)
                )
            }
            drawCircle(Color(0x99FFFFFF), R * 0.09f, Offset(c.x + R * 0.5f, c.y + R * 0.55f))
        }
        Text(label, color = CR, fontSize = 11.sp, maxLines = 1, modifier = Modifier.height(16.dp))
    }
}

// أيقونة خطية صغيرة
@Composable
fun Glyph(d: String, c: Color, m: Modifier = Modifier, w: Float = 2f, filled: Boolean = false) {
    val p = remember(d) { pp(d) }
    Canvas(m) {
        val z = size.minDimension
        translate((size.width - z) / 2, (size.height - z) / 2) {
            scale(z / 24f, z / 24f, Offset.Zero) {
                if (filled) drawPath(p, c)
                drawPath(p, c, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
