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

// ألوان الهوية: خشب غامق + شرائح جذع + ماء
val BG = Color(0xFF3E2616)   // خشب الخلفية (احتياطي للهواتف القديمة)
val CR = Color(0xFFF1DCC0)   // نص كريمي فوق الخشب الغامق
val DK = Color(0xFF2A160A)   // نص غامق فوق الشرائح
val DM = Color(0xFF5A3A22)   // نص باهت فوق الشرائح
val IC = Color(0xFF4A2A12)   // رموز فوق الشرائح
val AC = Color(0xFF3F8FD0)   // أزرق الماء
val RD = Color(0xFFEF6B5B)   // الإزالة
val WA = Color(0xFFA87A4E)   // شريحة: قسم غير محدد
val WB = Color(0xFFC08A58)   // شريحة: قسم محدد / صف القائمة
val WC = Color(0xFFD9AE7E)   // شريحة: المقطع الذي يعمل الآن

fun tm(x: Int) = "%d:%02d".format(Locale.ROOT, x / 60, x % 60)
