package stream.engfaris.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import java.util.Locale

data class Pal(
    val bg: Color, val c1: Color, val c2: Color,
    val tx: Color, val dm: Color, val ac: Color,
    val on: Color, val lt: Boolean
)

val DARK = Pal(
    Color(0xFF0E1116), Color(0xFF181C23), Color(0xFF232833),
    Color.White, Color(0xFF8A93A3), Color(0xFF2DD4BF),
    Color(0xFF0E1116), false
)
val DIM = Pal(
    Color(0xFF2A2F3A), Color(0xFF353B48), Color(0xFF444B59),
    Color.White, Color(0xFFB4BCCA), Color(0xFF5EEAD4),
    Color(0xFF1B1F27), false
)
val LIGHT = Pal(
    Color(0xFFF2F4F7), Color.White, Color(0xFFE5E9EF),
    Color(0xFF14171C), Color(0xFF6B7280), Color(0xFF0D9488),
    Color.White, true
)
val TH = listOf(DARK, DIM, LIGHT)
val THN = listOf("🌙 داكن", "🌗 وسط", "\u2600\uFE0F فاتح")
val RD = Color(0xFFEF4444)

var P by mutableStateOf(DARK)

fun tm(x: Int) = "%d:%02d".format(Locale.ROOT, x / 60, x % 60)