package dev.rec877.north.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
class NIcon(
    val strokes: List<String> = emptyList(),
    val fills: List<String> = emptyList(),
    val strokeWidth: Float = 1.8f,
    val viewport: Float = 24f,
    /** viewBox の左上座標（スパークルのみ -128 から始まる） */
    val origin: Float = 0f,
)

object NIcons {
    /** Web版のアンケートと同じ図柄（丸3つ＋行3本）。 */
    val Poll = NIcon(strokes = listOf(
        "M4 7a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0-3 0Z",
        "M4 12a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0-3 0Z",
        "M4 17a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0-3 0Z",
        "M9 7h10M9 12h10M9 17h10",
    ))
    /** 返信できる人の選択に使う地球儀。 */
    val Globe = NIcon(strokes = listOf(
        "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0-17 0Z",
        "M8.4 12a3.6 8.5 0 1 0 7.2 0a3.6 8.5 0 1 0-7.2 0Z",
        "M3.9 9.2h16.2M3.9 14.8h16.2",
    ), strokeWidth = 1.6f)
    /** 角丸の枠に「GIF」。アンケートと見分けられるよう、文字の形をそのまま線で描く。 */
    val Gif = NIcon(strokes = listOf(
        "M5 5h14a2.5 2.5 0 0 1 2.5 2.5v9A2.5 2.5 0 0 1 19 19H5a2.5 2.5 0 0 1-2.5-2.5v-9A2.5 2.5 0 0 1 5 5Z",
        "M10 10.1A2.3 2.3 0 0 0 5.6 11v2a2.2 2.2 0 0 0 4.4 0v-.7H8.3",
        "M12.8 9v6",
        "M18.4 9h-2.9v6M15.5 12h2.4",
    ), strokeWidth = 1.5f)
    /** アプリ一覧（4つのタイル） */
    val Apps = NIcon(strokes = listOf(
        "M4.5 4.5h5.5v5.5H4.5Z", "M14 4.5h5.5v5.5H14Z", "M4.5 14h5.5v5.5H4.5Z", "M14 14h5.5v5.5H14Z",
    ))
    val Coin = NIcon(
        strokes = listOf("M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0-17 0Z"),
        fills = listOf("M12 6.6C12.3 11 13.2 11.8 17 12C13.2 12.2 12.3 13 12 17.4C11.7 13 10.8 12.2 7 12C10.8 11.8 11.7 11 12 6.6Z"),
    )
    val Up = NIcon(strokes = listOf("M12 19V5", "m6 11 6-6 6 6"), strokeWidth = 2f)
    val Message = NIcon(strokes = listOf("M3 5h18v14H3Z", "m3 5 9 7 9-7"))
    val Reply = NIcon(strokes = listOf(
        "M4 11.5c0-3.6 3.1-6.5 7-6.5h2c3.9 0 7 2.9 7 6.5S16.9 18 13 18h-1.5L7 21.2V17.4C5.2 16.2 4 14 4 11.5Z"
    ))
    val Repost = NIcon(strokes = listOf(
        "M6.5 20V7.5A2.5 2.5 0 0 1 9 5h8",
        "m14.5 2.4 3 2.6-3 2.6",
        "M17.5 4v12.5a2.5 2.5 0 0 1-2.5 2.5H7",
        "m9.5 21.6-3-2.6 3-2.6",
    ))
    val Like = NIcon(strokes = listOf(
        "M12 20.3 4.9 13.6a4.6 4.6 0 0 1 0-6.6 4.9 4.9 0 0 1 7.1.5 4.9 4.9 0 0 1 7.1-.5 4.6 4.6 0 0 1 0 6.6z"
    ))
    /** X系のブックマークを示す、しおり形のアイコン。 */
    val Bookmark = NIcon(strokes = listOf(
        "M6.5 4.5h11a1.5 1.5 0 0 1 1.5 1.5v14l-7-4.2L5 20V6a1.5 1.5 0 0 1 1.5-1.5Z"
    ))
    val Share = NIcon(strokes = listOf(
        "M12 15.5V4", "m8 8 4-4 4 4", "M5 12.5v6a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-6"
    ))
    val Image = NIcon(strokes = listOf(
        "M6 4.5h12a2.5 2.5 0 0 1 2.5 2.5v10a2.5 2.5 0 0 1-2.5 2.5H6a2.5 2.5 0 0 1-2.5-2.5V7A2.5 2.5 0 0 1 6 4.5Z",
        "M6.9 9.5a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0-3.2 0Z",
        "m4.5 17 4.6-4.6 3.4 3.4 2.6-2.6 4.4 4.4",
    ))
    val Home = NIcon(strokes = listOf(
        "M4 11.2 12 4l8 7.2V19a1.5 1.5 0 0 1-1.5 1.5H15v-5.5H9v5.5H5.5A1.5 1.5 0 0 1 4 19Z"
    ))
    val Search = NIcon(strokes = listOf(
        "M11 4.5a6.5 6.5 0 1 0 0 13a6.5 6.5 0 1 0 0-13Z",
        "m20 20-4.2-4.2",
    ), strokeWidth = 2f)
    val Bell = NIcon(strokes = listOf(
        // 他のナビアイコンと描画の中心を揃える（元のパスを2単位上へ）。
        "M6 15v-5.5a6 6 0 1 1 12 0V15l1.6 2.2H4.4Z",
        "M10 19.5a2.2 2.2 0 0 0 4 0",
    ))
    val Person = NIcon(strokes = listOf(
        "M12 12a4 4 0 1 0 0-8a4 4 0 0 0 0 8Z",
        "M4.5 20.5a7.5 7.5 0 0 1 15 0",
    ))
    val Edit = NIcon(strokes = listOf(
        "M4 20h4L19 9a2.1 2.1 0 0 0-3-3L5 17v3Z",
        "m14.5 7.5 2 2",
    ))
    val Back = NIcon(strokes = listOf("M19 12H5", "m11 18-6-6 6-6"), strokeWidth = 2.2f)
    val Plus = NIcon(strokes = listOf("M12 5v14", "M5 12h14"), strokeWidth = 2.2f)
    /** 検索の絞り込み（スライダー） */
    val Filter = NIcon(strokes = listOf("M4 8h16", "M4 16h16", "M9 5v6", "M15 13v6"), strokeWidth = 2f)
    val Close = NIcon(strokes = listOf("M6 6l12 12M18 6L6 18"), strokeWidth = 2.2f)
    val More = NIcon(fills = listOf(
        "M5 10.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3Z",
        "M12 10.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3Z",
        "M19 10.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3Z",
    ))
    val Pin = NIcon(strokes = listOf(
        "m8 4 8 0", "m9 4 1 6-3 3h10l-3-3 1-6", "M12 13v7", "m10 20 2 2 2-2",
    ))
    val Stats = NIcon(strokes = listOf("M5 20V11", "M12 20V4", "M19 20v-6"), strokeWidth = 2.2f)
    val Sparkle = NIcon(
        fills = listOf("M0 -118 C 1.4 -24 15 -2.2 80 0 C 15 2.2 1.4 24 0 118 C -1.4 24 -15 2.2 -80 0 C -15 -2.2 -1.4 -24 0 -118 Z"),
        viewport = 256f,
        origin = -128f,
    )
}

@Composable
fun NorthIcon(
    icon: NIcon,
    tint: Color,
    size: Dp = 20.dp,
    filled: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val vector = remember(icon, tint, filled, size) {
        ImageVector.Builder(
            defaultWidth = size,
            defaultHeight = size,
            viewportWidth = icon.viewport,
            viewportHeight = icon.viewport,
        ).apply {
            if (icon.origin != 0f) addGroup(translationX = -icon.origin, translationY = -icon.origin)
            icon.strokes.forEach { d ->
                addPath(
                    pathData = addPathNodes(d),
                    fill = if (filled) SolidColor(tint) else null,
                    stroke = SolidColor(tint),
                    strokeLineWidth = icon.strokeWidth,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
            icon.fills.forEach { d ->
                addPath(pathData = addPathNodes(d), fill = SolidColor(tint))
            }
        }.build()
    }
    Image(
        painter = rememberVectorPainter(vector),
        contentDescription = null,
        modifier = modifier,
    )
}
