package stream.engfaris.player

import androidx.documentfile.provider.DocumentFile
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player

val SPD = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
val SPN = listOf("0.75×", "1×", "1.25×", "1.5×", "2×")
val CNT = listOf(0, 3, 5, 7, 10, 20)
val RPM = listOf(Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ONE, Player.REPEAT_MODE_ALL)

fun mi(d: DocumentFile): MediaItem = MediaItem.Builder()
    .setUri(d.uri)
    .setMediaId(d.uri.toString())
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(d.name?.substringBeforeLast('.') ?: "")
            .build()
    )
    .build()