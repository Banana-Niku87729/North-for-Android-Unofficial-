package dev.rec877.north.ui

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityOptionsCompat
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import dev.rec877.north.Collectible
import dev.rec877.north.Config
import dev.rec877.north.DisplayedBadge
import dev.rec877.north.badgeDef
import dev.rec877.north.MainViewModel
import dev.rec877.north.NorthApi
import dev.rec877.north.NorthApp
import dev.rec877.north.Tokens
import dev.rec877.north.ui.theme.NorthTheme
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Collections

/**
 * ログイン後の画面をひととおり操作する。公式API(/2)は偽の応答に差し替え、
 * ログイン不要の公開情報（バッジ・装飾）だけ本物の north.rip から読む（要ネットワーク）。
 */
@OptIn(ExperimentalLayoutApi::class)
@RunWith(AndroidJUnit4::class)
class AppShellTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val app get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as NorthApp
    private val requests: MutableList<Request> = Collections.synchronizedList(ArrayList())
    private var prepared = false
    private var pickedMime: String? = null

    @Before fun setUp() {
        assumeFalse("本物のアカウントでログイン中の端末では実行しない", app.auth.isLoggedIn())
        prepared = true
        val fake = OkHttpClient.Builder().addInterceptor { chain ->
            val req = chain.request()
            requests.add(req)
            if (req.url.toString().startsWith(Config.WEB_BASE)) chain.proceed(req)
            else Response.Builder().request(req).protocol(Protocol.HTTP_1_1).code(200).message("OK")
                .body(body(req).toResponseBody("application/json".toMediaType())).build()
        }.build()
        NorthApi::class.java.getDeclaredField("http").apply { isAccessible = true }.set(app.api, fake)
        app.secrets.put("tokens", Json.encodeToString(Tokens("test", "test", Long.MAX_VALUE)))
    }

    @After fun tearDown() {
        if (!prepared) return
        app.getSharedPreferences("north_secrets", Context.MODE_PRIVATE).edit().clear().commit()
        app.getSharedPreferences("north_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun user(handle: String) =
        """{"id":"u-$handle","handle":"$handle","name":"$handle さん","bio":"自己紹介です","tweetCount":3,"following":true}"""

    private fun posts(label: String, handle: String = "taro") =
        """{"data":{"items":[${(1..6).joinToString { """{"id":"${label.hashCode()}$it","text":"$label の投稿 $it","createdAt":"2026-12-01T00:0$it:00Z","author":${user(handle)}}""" }}]}}"""

    private fun body(req: Request): String {
        val path = req.url.encodedPath
        return when {
            path == "/2/users/me" -> """{"data":${user("me")}}"""
            path == "/2/timelines/home" -> posts(if (req.url.query?.contains("ranked") == true) "おすすめ" else "最新")
            path == "/2/tweets/search" -> posts("検索")
            path == "/2/media/upload" -> """{"data":{"id":"m-gif","kind":"GIF","url":"","status":"READY"}}"""
            path == "/2/lists" -> """{"data":{"items":[{"id":"42","name":"友だちリスト","owner":${user("me")}}]}}"""
            path == "/2/lists/42/timeline" -> posts("リスト")
            path.endsWith("/followers") -> """{"data":{"items":[${user("hanako")}]}}"""
            path.endsWith("/unread-count") || path.endsWith("/unread_count") -> """{"data":{"count":0}}"""
            path.matches(Regex("/2/users/[^/]+")) -> """{"data":${user(path.substringAfterLast('/'))}}"""
            path.matches(Regex("/2/users/[^/]+/tweets")) -> posts("本人", path.split('/')[3])
            else -> """{"data":{"items":[]}}"""
        }
    }

    private fun shot(name: String, waitMs: Long = 700) {
        rule.waitForIdle()
        Thread.sleep(waitMs)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot().copy(Bitmap.Config.ARGB_8888, false)
        File(app.getExternalFilesDir(null), "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun waitText(text: String) =
        rule.waitUntil(15_000) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun start(pickerResult: Uri? = null): MainViewModel {
        lateinit var vm: MainViewModel
        rule.runOnUiThread { vm = MainViewModel(app) }
        // ファイル選択画面は開かず、選び終えた結果だけを返す
        val picker = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                    pickedMime = input as? String
                    dispatchResult(requestCode, Activity.RESULT_OK, Intent().setData(pickerResult))
                }
            }
        }
        rule.setContent {
            NorthTheme(colors = vm.themeColors) {
                if (pickerResult == null) AppShell(vm, ImageLoader(app))
                else CompositionLocalProvider(LocalActivityResultRegistryOwner provides picker) { AppShell(vm, ImageLoader(app)) }
            }
        }
        waitText("最新 の投稿 1")
        rule.waitForIdle()
        // 初回だけ出る通知の案内
        if (rule.onAllNodesWithText("今はしない").fetchSemanticsNodes().isNotEmpty()) rule.onNodeWithText("今はしない").performClick()
        return vm
    }

    @Test fun pollFromHomeComposer() {
        val vm = start()
        shot("1-home")

        // ホームの投稿欄からアンケートを付ける
        rule.onNodeWithContentDescription("アンケート", substring = true).performClick()
        rule.waitForIdle()
        shot("2-poll")
        val options = rule.onAllNodes(hasSetTextAction() and hasAnyAncestor(isDialog()))
        options[0].performTextInput("はい")
        options[1].performTextInput("いいえ")
        rule.onNodeWithText("完了").performClick()
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("どっち？")
        shot("2b-poll-attached")
        rule.onNodeWithText("ポストする").performClick()
        rule.waitUntil(15_000) { synchronized(requests) { requests.any { it.method == "POST" && it.url.encodedPath == "/2/tweets" } } }
        val sent = synchronized(requests) { requests.first { it.method == "POST" && it.url.encodedPath == "/2/tweets" } }
        val json = Buffer().also { sent.body!!.writeTo(it) }.readUtf8()
        assertTrue(json, json.contains("どっち？") && json.contains("はい") && json.contains("いいえ") && json.contains("1440"))
        println("sent: $json")
    }

    @Test fun gifIsUploadedAndAttached() {
        val gif = Base64.decode("R0lGODlhAQABAIAAAP8AAAAAACwAAAAAAQABAAACAkQBADs=", Base64.DEFAULT)
        val uri = app.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "north-test.gif")
                put(MediaStore.Images.Media.MIME_TYPE, "image/gif")
            },
        )!!
        try {
            app.contentResolver.openOutputStream(uri)!!.use { it.write(gif) }
            start(pickerResult = uri)
            rule.onNodeWithContentDescription("GIFを追加").performClick()
            assertEquals("image/gif", pickedMime)
            rule.onNodeWithText("ポストする").performClick()
            fun sent(path: String) = synchronized(requests) { requests.firstOrNull { it.method == "POST" && it.url.encodedPath == path } }
                ?.let { r -> Buffer().also { r.body!!.writeTo(it) }.readUtf8() }
            rule.waitUntil(15_000) { sent("/2/tweets") != null }
            assertTrue(sent("/2/media/upload")!!.contains("Content-Type: image/gif"))
            assertTrue(sent("/2/tweets")!!.contains("m-gif"))
        } finally {
            app.contentResolver.delete(uri, null, null)
        }
    }

    @Test fun collectibleBadgesAreDrawn() {
        val items = listOf("✦" to "blue", "☾" to "violet", "❄" to "blue", "✿" to "pink", "✧" to "green", "💩" to "amber", "☕" to "amber")
            .mapIndexed { i, (symbol, tone) ->
                badgeDef(DisplayedBadge("coin:$i", collectible = Collectible("$i", symbol, listOf("NORMAL", "RARE", "EPIC")[i % 3], symbol, tone)))!!
            }
        rule.setContent { NorthTheme { FlowRow(Modifier.safeDrawingPadding()) { items.forEach { BadgeIcon(it, 130.dp) } } } }
        shot("9-badges")
    }

    @Test fun fullScreenComposerIcons() {
        start()
        // 右下の鉛筆ボタン
        rule.onRoot().performTouchInput { click(Offset(width * .89f, height * .826f)) }
        rule.waitForIdle()
        shot("8-full", 1_500)
        rule.onNodeWithText("全員が返信できます").assertIsDisplayed()
    }

    @Test fun timelines() {
        val vm = start()
        rule.onNodeWithText("全ユーザー").performClick()
        waitText("検索 の投稿 1")

        rule.onNodeWithContentDescription("タイムラインを編集").performClick()
        waitText("友だちリスト")
        shot("3-editor")
        listOf("フォロワー", "ランダム", "友だちリスト").forEach {
            rule.onNodeWithContentDescription("${it}を追加").performScrollTo().performClick()
        }
        rule.onNodeWithContentDescription("ランダムを前へ").performScrollTo().performClick()
        rule.onNodeWithText("保存").performClick()
        rule.waitForIdle()
        assertEquals(listOf("latest", "following", "all", "random", "followers", "list:42"), vm.homeTabs.map { it.id })

        rule.onNodeWithText("フォロワー").performScrollTo().performClick()
        waitText("本人 の投稿 6")
        rule.onNodeWithText("友だちリスト").performScrollTo().performClick()
        waitText("リスト の投稿 1")
        shot("4-tabs")
        // 横にスクロールしたタブ列の上を右へなぞっても、ドロワーは開かない
        rule.onNodeWithText("友だちリスト").performTouchInput { swipeRight(startX = 0f, endX = 600f) }
        rule.waitForIdle()
        rule.onNodeWithText("統計").assertDoesNotExist()

        // 作り直しても、保存した構成と選択中のタブが戻る
        lateinit var again: MainViewModel
        rule.runOnUiThread { again = MainViewModel(app) }
        rule.waitUntil(15_000) { again.homeTabs.size == 6 }
        assertEquals("list:42", again.homeTab.id)
    }

    @Test fun drawerAppsAndProfile() {
        val vm = start()
        rule.onRoot().performTouchInput { swipeRight(startX = width * .1f, endX = width * .9f) }
        waitText("統計")
        rule.onNodeWithText("リスト").assertIsDisplayed()
        shot("5-drawer")
        rule.onNodeWithText("アプリ").performClick()
        rule.onNodeWithText("northコイン").assertIsDisplayed()
        shot("6-apps")

        // 装飾と画像バッジを公開しているプロフィール
        rule.runOnUiThread { vm.openUser("23") }
        waitText("この装飾を非表示")
        // タイマーで1文字ずつ現れる装飾。最後の「子」は最初は隠れている
        waitText("子")
        shot("7-profile")
        rule.onNodeWithText("この装飾を非表示").performClick()
        rule.onNodeWithText("装飾を表示").assertIsDisplayed()

        // Web側の /api に、アプリのトークンを送っていないこと
        val web = synchronized(requests) { requests.filter { it.url.toString().startsWith(Config.WEB_BASE + "/") } }
        assertTrue(web.isNotEmpty())
        web.forEach { assertEquals(it.url.toString(), null, it.header("Authorization")) }
    }
}
