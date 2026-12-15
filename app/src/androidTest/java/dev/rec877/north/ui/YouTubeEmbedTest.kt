package dev.rec877.north.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** 音だけ鳴って映像が黒いままになる不具合の再発防止（要ネットワーク）。 */
@RunWith(AndroidJUnit4::class)
class YouTubeEmbedTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun playerDrawsPicture() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        rule.setContent {
            Column(Modifier.fillMaxSize()) {
                PostLinks("https://www.youtube.com/watch?v=aqz-KE-bpKQ", null, ImageLoader(ctx), {})
            }
        }
        rule.onNodeWithText("▶").performClick()
        // サムネイルが消えて、プレーヤーに切り替わったことを確かめてから撮る
        rule.waitForIdle()
        rule.onNodeWithText("▶").assertDoesNotExist()
        Thread.sleep(8_000)
        var bright = 0.0
        repeat(12) {
            Thread.sleep(2_500)
            val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
                .copy(Bitmap.Config.ARGB_8888, false)
            File(ctx.getExternalFilesDir(null), "youtube.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bright = brightRatio(shot)
            if (bright > 0.2) return
        }
        assertTrue("プレーヤーの領域がほぼ真っ黒です (明るい画素の割合=$bright)", false)
    }

    /** 画面上部のプレーヤー付近で、真っ黒ではない画素の割合 */
    private fun brightRatio(b: Bitmap): Double {
        val top = (b.height * 0.14).toInt()
        val bottom = top + (b.width * 9 / 16 * 0.7).toInt()
        var lit = 0; var n = 0
        for (y in top until bottom step 12) for (x in b.width / 8 until b.width * 7 / 8 step 12) {
            val p = b.getPixel(x, y); n++
            if (((p shr 16) and 255) + ((p shr 8) and 255) + (p and 255) > 60) lit++
        }
        return lit.toDouble() / n
    }
}
