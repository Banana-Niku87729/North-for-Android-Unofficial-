package dev.rec877.north.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.rec877.north.HomeTab
import dev.rec877.north.MainViewModel
import dev.rec877.north.NorthLists
import dev.rec877.north.ui.theme.North

/** ホーム上部のタイムライン切り替え。収まらない分は横スクロールし、右端の「＋」で中身を編集する。 */
@Composable
internal fun HomeTimelineTabs(
    tabs: List<HomeTab>,
    selectedId: String,
    scroll: ScrollState,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    onSelect: (HomeTab) -> Unit,
) {
    val c = North.colors
    // 各タブの左端と右端（選んだタブを見える位置まで動かすのに使う）
    val edges = remember { mutableStateMapOf<String, Pair<Int, Int>>() }
    val edge = edges[selectedId]
    LaunchedEffect(selectedId, edge, scroll.viewportSize) {
        val (left, right) = edge ?: return@LaunchedEffect
        if (scroll.viewportSize <= 0) return@LaunchedEffect
        if (left < scroll.value) scroll.animateScrollTo(left)
        else if (right > scroll.value + scroll.viewportSize) scroll.animateScrollTo(right - scroll.viewportSize)
    }
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BoxWithConstraints(Modifier.weight(1f)) {
                val minWidth = maxWidth / tabs.size.coerceAtLeast(1)
                Row(Modifier.horizontalScroll(scroll)) {
                    tabs.forEach { tab ->
                        val on = tab.id == selectedId
                        Column(
                            Modifier.widthIn(min = minWidth)
                                .onGloballyPositioned {
                                    val x = it.positionInParent().x.toInt()
                                    edges[tab.id] = x to x + it.size.width
                                }
                                .semantics { selected = on }
                                .clickable(role = Role.Tab) { onSelect(tab) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                tab.name,
                                color = if (on) c.text else c.textMuted,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 200.dp).padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 11.dp),
                            )
                            Box(
                                Modifier.width(56.dp).height(4.dp).clip(RoundedCornerShape(4.dp))
                                    .background(if (on) c.accent else Color.Transparent)
                            )
                        }
                    }
                }
            }
            Box(
                Modifier.padding(horizontal = 6.dp).size(40.dp).clip(CircleShape)
                    .semantics { contentDescription = "タイムラインを編集" }
                    .clickable(role = Role.Button, onClick = onEdit),
                contentAlignment = Alignment.Center,
            ) { NorthIcon(NIcons.Plus, c.accent, 20.dp, modifier = Modifier.size(20.dp)) }
        }
        HorizontalDivider(color = c.border)
    }
}

/** ホームに並べるタイムラインの追加・取り外し・並べ替え。「保存」を押すまで反映しない。 */
@Composable
internal fun HomeTimelineEditor(vm: MainViewModel, onClose: () -> Unit) {
    var lists by remember { mutableStateOf<NorthLists?>(null) }
    var listsFailed by remember { mutableStateOf(false) }
    fun loadLists() {
        listsFailed = false
        vm.launchSafely(onError = { listsFailed = true }) { lists = vm.api.lists() }
    }
    LaunchedEffect(Unit) { loadLists() }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        HomeTimelineEditorContent(
            initial = vm.homeTabs,
            lists = lists?.let { l -> (l.items + l.followed).distinctBy { it.id }.map(HomeTab::ofList) },
            listsFailed = listsFailed,
            onRetryLists = ::loadLists,
            onSave = { vm.saveHomeTabs(it); onClose() },
            onClose = onClose,
        )
    }
}

/** [lists] は読み込み中なら null */
@Composable
internal fun HomeTimelineEditorContent(
    initial: List<HomeTab>,
    lists: List<HomeTab>?,
    listsFailed: Boolean,
    onRetryLists: () -> Unit,
    onSave: (List<HomeTab>) -> Unit,
    onClose: () -> Unit,
) {
    val c = North.colors
    var tabs by remember { mutableStateOf(initial) }
    Column(Modifier.fillMaxSize().background(c.bg).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            EditorIcon(NIcons.Close, "閉じる", true, onClose)
            Text(
                "タイムラインを編集", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(start = 10.dp).weight(1f),
            )
            TextButton(onClick = { onSave(tabs) }) { Text("保存", color = c.accent, fontWeight = FontWeight.Bold) }
        }
        HorizontalDivider(color = c.border)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)) {
            EditorHeading("ホームに表示")
            tabs.forEachIndexed { i, tab ->
                EditorRow(tab) {
                    if (tabs.size > 1) EditorIcon(NIcons.Up, "${tab.name}を前へ", i > 0) {
                        tabs = tabs.toMutableList().apply { add(i - 1, removeAt(i)) }
                    }
                    EditorButton("外す", "${tab.name}を外す", enabled = tabs.size > 1) { tabs = tabs - tab }
                }
            }
            Text("少なくとも1つのタイムラインを残してください。", color = c.textMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))

            val builtIn = HomeTab.BUILT_IN.filter { b -> tabs.none { it.id == b.id } }
            if (builtIn.isNotEmpty()) {
                EditorHeading("追加できるタイムライン")
                builtIn.forEach { tab -> EditorRow(tab) { EditorButton("追加", "${tab.name}を追加") { tabs = tabs + tab } } }
            }

            EditorHeading("リストから追加")
            when {
                lists != null -> {
                    val available = lists.filter { l -> tabs.none { it.id == l.id } }
                    if (available.isEmpty()) Text("追加できるリストはありません", color = c.textMuted, fontSize = 14.sp)
                    available.forEach { tab -> EditorRow(tab) { EditorButton("追加", "${tab.name}を追加") { tabs = tabs + tab } } }
                }
                listsFailed -> TextButton(onClick = onRetryLists) { Text("リストを再読み込み", color = c.accent) }
                else -> Text("読み込み中…", color = c.textMuted, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun EditorHeading(text: String) =
    Text(text, color = North.colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 18.dp, bottom = 6.dp))

@Composable
private fun EditorRow(tab: HomeTab, actions: @Composable () -> Unit) {
    val c = North.colors
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(tab.name, color = c.text, fontSize = 15.sp)
            tab.description?.let { Text(it, color = c.textMuted, fontSize = 12.sp) }
        }
        actions()
    }
}

@Composable
private fun EditorButton(text: String, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val c = North.colors
    Box(
        Modifier.height(36.dp).alpha(if (enabled) 1f else .4f).clip(CircleShape).border(1.dp, c.borderStrong, CircleShape)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun EditorIcon(icon: NIcon, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).alpha(if (enabled) 1f else .3f).clip(CircleShape).semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { NorthIcon(icon, North.colors.text, 20.dp, modifier = Modifier.size(20.dp)) }
}
