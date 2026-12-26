package stream.engfaris.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// قسم أو خيار على شكل شريحة جذع
@Composable
fun Tab(s: String, on: Boolean, seed: Float = 1f, onClick: () -> Unit) {
    Text(
        s,
        color = if (on) DK else DK.copy(alpha = 0.78f),
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .padding(end = 6.dp, bottom = 3.dp)
            .slab(if (on) WB else WA, seed, bw = 5.dp, rad = 7.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

// أزرار التحكم فوق الفيديو
@Composable
fun Ctl(s: String, big: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .size(if (big) 50.dp else 40.dp)
            .clip(CircleShape)
            .background(if (big) AC else Color.White.copy(alpha = 0.2f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            s,
            color = Color.White,
            fontSize = if (big) 20.sp else 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
