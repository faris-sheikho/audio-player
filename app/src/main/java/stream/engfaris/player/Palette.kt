package stream.engfaris.player

import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import java.util.Locale

// خط تجوّل
val TJ = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_bold, FontWeight.Bold)
)

val TY = Typography().let { d ->
    Typography(
        titleLarge = d.titleLarge.copy(fontFamily = TJ),
        titleMedium = d.titleMedium.copy(fontFamily = TJ),
        titleSmall = d.titleSmall.copy(fontFamily = TJ),
        headlineSmall = d.headlineSmall.copy(fontFamily = TJ),
        bodyLarge = d.bodyLarge.copy(fontFamily = TJ),
        bodyMedium = d.bodyMedium.copy(fontFamily = TJ),
        bodySmall = d.bodySmall.copy(fontFamily = TJ),
        labelLarge = d.labelLarge.copy(fontFamily = TJ),
        labelMedium = d.labelMedium.copy(fontFamily = TJ),
        labelSmall = d.labelSmall.copy(fontFamily = TJ)
    )
}

// ألوان ثيم ويندوز ١١
val BG = Color(0xFF1B2230)   // الخلفية الأساسية
val G1 = Color(0xFF4A6FA8)   // توهج أزرق في الخلفية
val G2 = Color(0xFF7A4F9A)   // توهج بنفسجي في الخلفية
val TX = Color.White          // النص
val DM = Color(0x99FFFFFF)   // نص باهت
val AC = Color(0xFF60CDFF)   // أزرق ويندوز ١١ (التحديد والزر المفعّل)
val AD = Color(0xFF0B1A2B)   // رمز داخل الزر المفعّل
val LB = Color(0xFF9FDCFF)   // القيمة تحت الزر
val GL = Color(0x14FFFFFF)   // زجاج النافذة
val GB = Color(0x24FFFFFF)   // حدود الزجاج
val DL = Color(0xFF2B3242)   // خلفية النوافذ المنبثقة
val RD = Color(0xFFFF99A4)   // الإزالة

fun tm(x: Int) = "%d:%02d".format(Locale.ROOT, x / 60, x % 60)
