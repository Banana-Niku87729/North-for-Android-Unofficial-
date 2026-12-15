package dev.rec877.north.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rec877.north.Config
import dev.rec877.north.ui.theme.North

/** north公式のWebページを、アプリ内ブラウザ（Custom Tabs）で開く */
internal fun openWebPage(context: Context, url: String) {
    runCatching { CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url)) }
        .onFailure { Toast.makeText(context, "ブラウザを開けませんでした", Toast.LENGTH_SHORT).show() }
}

/**
 * northのミニアプリ一覧。
 * コイン・ガチャ・装飾の編集は、外部アプリのトークンでは使えない（Webのログインが必要）ため、公式ページを開く。
 */
@Composable
internal fun AppsScreen(onBack: () -> Unit) {
    val c = North.colors
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().background(c.bg)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.size(28.dp).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
                NorthIcon(NIcons.Back, c.text, 22.dp, modifier = Modifier.size(22.dp))
            }
            Text("アプリ", color = c.text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        HorizontalDivider(color = c.border)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppCard(NIcons.Coin, "northコイン", "残高の確認、バッジガチャ、バッジの取引") { openWebPage(context, Config.COINS_PAGE) }
            AppCard(NIcons.Sparkle, "プロフィール装飾", "プロフィールに置く飾りを作成・公開") { openWebPage(context, Config.DECORATION_EDITOR_PAGE) }
            AppCard(NIcons.Edit, "装飾の仕様書", "装飾を書くための言語 NorthScript の説明") { openWebPage(context, Config.DECORATION_SPEC_PAGE) }
            Text(
                "これらはnorthのWebページで開きます。ブラウザ側でもnorthにログインしている必要があります。",
                color = c.textMuted, fontSize = 13.sp, lineHeight = 19.sp,
            )
        }
    }
}

@Composable
private fun AppCard(icon: NIcon, title: String, description: String, onClick: () -> Unit) {
    val c = North.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).border(1.dp, c.border, shape).clickable(role = Role.Button, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NorthIcon(icon, c.accent, 28.dp, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(description, color = c.textMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
