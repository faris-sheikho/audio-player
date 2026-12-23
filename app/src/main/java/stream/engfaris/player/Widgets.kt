package stream.engfaris.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Pill(s: String, on: Boolean, sm: Boolean = false, onClick: () -> Unit) {
    Text(
        s,
        color = if (on) P.on else P.tx,
        fontSize = if (sm) 12.sp else 14.sp,
        fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
        modifier = Modifier
            .padding(end = 6.dp)
            .clip(CircleShape)
            .background(if (on) P.ac else P.c2)
            .clickable { onClick() }
            .padding(
                horizontal = if (sm) 10.dp else 16.dp,
                vertical = if (sm) 5.dp else 9.dp
            )
    )
}

@Composable
fun Ctl(s: String, big: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .size(if (big) 50.dp else 40.dp)
            .clip(CircleShape)
            .background(if (big) P.ac else Color.White.copy(alpha = 0.2f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            s,
            color = if (big) P.on else Color.White,
            fontSize = if (big) 20.sp else 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun Frame(m: Modifier = Modifier, pd: Int = 12, c: @Composable ColumnScope.() -> Unit) {
    Column(
        m.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(P.c1)
            .padding(pd.dp),
        content = c
    )
}