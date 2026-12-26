package stream.engfaris.player

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// تشويش رياضي يصنع عروق الخشب (AGSL يعمل على كرت الشاشة)
private val NOISE = """
uniform float seed;
float h(float2 p) { return fract(sin(dot(p, float2(127.1, 311.7)) + seed) * 43758.5453); }
float n(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(h(i), h(i + float2(1.0, 0.0)), f.x),
               mix(h(i + float2(0.0, 1.0)), h(i + float2(1.0, 1.0)), f.x), f.y);
}
float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int k = 0; k < 4; k++) { v += a * n(p); p *= 2.0; a *= 0.5; }
    return v;
}
"""

// الخلفية: خشب غامق بعروق أفقية
private val WOOD = """
uniform float2 sz;
""" + NOISE + """
half4 main(float2 c) {
    float g = fbm(float2(c.x * 0.004, c.y * 0.05));
    float g2 = fbm(float2(c.x * 0.03, c.y * 0.5) + 3.0);
    float s = sin(c.y * 0.045 + g * 16.0) * 0.5 + 0.5;
    float3 col = float3(0.29, 0.18, 0.10) * (0.68 + 0.4 * g) * (0.86 + 0.14 * s) * (0.92 + 0.12 * g2);
    float2 u = c / sz - 0.5;
    col *= 1.0 - 0.6 * dot(u, u);
    return half4(half3(col), 1.0);
}
"""

// الشريحة: لحاء خشن على الحواف + خشب فاتح في الوسط
private val SLAB = """
uniform float2 sz;
uniform float bw;
uniform float rad;
uniform float3 wood;
uniform float hasIn;
""" + NOISE + """
float box(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}
half4 main(float2 c) {
    float2 p = c - sz * 0.5;
    float d = box(p, sz * 0.5 - 1.0, rad);
    float e = d + (fbm(c * 0.09) - 0.5) * bw * 0.9;
    if (e > 0.5) { return half4(0.0); }
    float inn = d + bw + (fbm(c * 0.13 + 7.0) - 0.5) * bw * 0.7;
    float dx = sz.x * 0.5 - abs(p.x);
    float dy = sz.y * 0.5 - abs(p.y);
    float2 q = dx < dy ? float2(c.y, c.x) : c;
    float cr = n(float2(q.x * 0.07, q.y * 0.7));
    float cr2 = fbm(float2(q.x * 0.03, q.y * 0.25) + 11.0);
    float3 bk = float3(0.13, 0.075, 0.04) * (0.55 + 0.9 * cr2);
    bk = mix(bk, float3(0.36, 0.26, 0.18), smoothstep(0.62, 0.85, cr) * 0.7);
    bk *= 0.75 + 0.25 * smoothstep(0.0, 0.25, cr);
    float g = fbm(float2(c.x * 0.012, c.y * 0.22) + 5.0);
    float s = sin(c.y * 0.3 + g * 10.0) * 0.5 + 0.5;
    float3 w = wood * (0.8 + 0.3 * g) * (0.9 + 0.1 * s);
    w *= 1.0 - 0.3 * smoothstep(-8.0, 0.0, inn);
    float t = smoothstep(-1.0, 1.0, inn);
    float3 col = mix(w, bk, t);
    float a = clamp(0.5 - e, 0.0, 1.0);
    if (hasIn < 0.5) { a *= t; }
    return half4(half3(col * a), half(a));
}
"""

// الخلفية الخشبية
fun Modifier.woodBg(): Modifier =
    if (Build.VERSION.SDK_INT >= 33) woodShader(this) else this.background(BG)

@RequiresApi(33)
private fun woodShader(m: Modifier): Modifier = m.drawWithCache {
    val s = RuntimeShader(WOOD)
    s.setFloatUniform("sz", size.width, size.height)
    s.setFloatUniform("seed", 3f)
    val b = ShaderBrush(s)
    onDrawBehind { drawRect(b) }
}

// شريحة جذع بلحاء. inner = false تعني إطار لحاء فقط (لشاشة العرض)
fun Modifier.slab(
    wood: Color = WB,
    seed: Float = 1f,
    bw: Dp = 6.dp,
    rad: Dp = 9.dp,
    inner: Boolean = true
): Modifier =
    if (Build.VERSION.SDK_INT >= 33) slabShader(this, wood, seed, bw, rad, inner)
    else this.drawBehind {
        val r = rad.toPx()
        drawRoundRect(Color(0xFF24140A), cornerRadius = CornerRadius(r))
        if (inner) {
            val b = bw.toPx()
            drawRoundRect(
                wood,
                topLeft = Offset(b, b),
                size = Size(size.width - 2 * b, size.height - 2 * b),
                cornerRadius = CornerRadius((r - b / 2).coerceAtLeast(0f))
            )
        }
    }

@RequiresApi(33)
private fun slabShader(m: Modifier, wood: Color, seed: Float, bw: Dp, rad: Dp, inner: Boolean): Modifier =
    m.drawWithCache {
        val s = RuntimeShader(SLAB)
        s.setFloatUniform("sz", size.width, size.height)
        s.setFloatUniform("bw", bw.toPx())
        s.setFloatUniform("rad", rad.toPx())
        s.setFloatUniform("wood", wood.red, wood.green, wood.blue)
        s.setFloatUniform("hasIn", if (inner) 1f else 0f)
        s.setFloatUniform("seed", seed)
        val b = ShaderBrush(s)
        val sh = 3.dp.toPx()
        val r = rad.toPx()
        onDrawBehind {
            drawRoundRect(Color.Black.copy(alpha = 0.28f), topLeft = Offset(0f, sh), size = size, cornerRadius = CornerRadius(r))
            drawRect(b)
        }
    }
