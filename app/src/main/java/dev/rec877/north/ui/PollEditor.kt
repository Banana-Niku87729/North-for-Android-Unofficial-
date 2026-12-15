package dev.rec877.north.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rec877.north.PollInput
import dev.rec877.north.ui.theme.North

/** 投稿に付けるアンケートの入力内容。ホームの投稿欄と全画面の投稿画面で共用する。 */
@Stable
class PollDraft {
    var active by mutableStateOf(false); private set
    var options by mutableStateOf(EMPTY); private set
    var days by mutableStateOf("1")
    var hours by mutableStateOf("0")
    var minutes by mutableStateOf("0")

    val filled: List<String> get() = options.map { it.trim() }.filter { it.isNotEmpty() }

    /** 未入力の欄は0として扱う */
    val durationMinutes: Int
        get() = (days.toIntOrNull() ?: 0) * 1440 + (hours.toIntOrNull() ?: 0) * 60 + (minutes.toIntOrNull() ?: 0)

    /** 選択肢2〜4個（各25文字以内）、期間は5分〜7日 */
    val complete: Boolean get() = filled.size in 2..4 && durationMinutes in 5..10_080

    /** 付けていないか、付けていて送信できる状態か */
    val valid: Boolean get() = !active || complete

    fun setOption(index: Int, value: String) {
        options = options.mapIndexed { i, old -> if (i == index) value.take(25) else old }
    }

    fun attach() { active = true }

    fun clear() {
        active = false; options = EMPTY; days = "1"; hours = "0"; minutes = "0"
    }

    fun toInput(): PollInput? = if (active) PollInput(filled, durationMinutes) else null

    private companion object { val EMPTY = List(4) { "" } }
}

/** 投稿欄の下に並ぶ、アイコンだけのボタン */
@Composable
internal fun ComposerTool(icon: NIcon, label: String, enabled: Boolean, size: Dp, onClick: () -> Unit) {
    val iconSize = if (size > 40.dp) 25.dp else 22.dp
    Box(
        Modifier.size(size).clip(CircleShape).alpha(if (enabled) 1f else .4f)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { NorthIcon(icon, North.colors.accent, iconSize, modifier = Modifier.size(iconSize)) }
}

/** 付けたアンケートの確認表示。押すと編集、×で外す。 */
@Composable
internal fun PollSummary(poll: PollDraft, enabled: Boolean, onEdit: () -> Unit) {
    val c = North.colors
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(12.dp)).background(c.elev2)
            .clickable(enabled = enabled, onClick = onEdit).padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        NorthIcon(NIcons.Poll, c.accent, 20.dp, modifier = Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            poll.filled.forEach { Text(it, color = c.text, fontSize = 14.sp) }
            if (!poll.complete) Text("選択肢と期間を確認してください", color = c.danger, fontSize = 13.sp)
        }
        Box(
            Modifier.size(36.dp).clip(CircleShape).semantics { contentDescription = "アンケートを外す" }
                .clickable(enabled = enabled, role = Role.Button) { poll.clear() },
            contentAlignment = Alignment.Center,
        ) { NorthIcon(NIcons.Close, c.textMuted, 16.dp, modifier = Modifier.size(16.dp)) }
    }
}

@Composable
internal fun PollEditorDialog(poll: PollDraft, onClose: () -> Unit) {
    val c = North.colors
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = c.elev1,
        title = { Text("アンケートを作成", color = c.text, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("選択肢は2〜4個、各25文字以内です。未入力の選択肢は投稿時に除かれます。", color = c.textMuted, fontSize = 13.sp)
                poll.options.forEachIndexed { index, option ->
                    BasicTextField(
                        value = option,
                        onValueChange = { poll.setOption(index, it) },
                        singleLine = true,
                        textStyle = TextStyle(color = c.text, fontSize = 16.sp),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.fillMaxWidth().background(c.elev2, RoundedCornerShape(10.dp)).padding(12.dp),
                        decorationBox = { inner -> Box { if (option.isEmpty()) Text("選択肢 ${index + 1}", color = c.textMuted); inner() } },
                    )
                }
                HorizontalDivider(color = c.border)
                Text("アンケート期間", color = c.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PollDurationField("日", poll.days) { poll.days = it }
                    PollDurationField("時間", poll.hours) { poll.hours = it }
                    PollDurationField("分", poll.minutes) { poll.minutes = it }
                }
                if (poll.active && !poll.complete) {
                    Text("選択肢を2〜4個入力し、期間は5分〜7日の範囲にしてください。", color = c.danger, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = poll.complete, onClick = { poll.attach(); onClose() }) {
                Text("完了", color = if (poll.complete) c.accent else c.textMuted)
            }
        },
        dismissButton = {
            if (poll.active) TextButton(onClick = { poll.clear(); onClose() }) { Text("外す", color = c.danger) }
            else TextButton(onClick = onClose) { Text("閉じる", color = c.textMuted) }
        },
    )
}

@Composable
private fun RowScope.PollDurationField(label: String, value: String, onValueChange: (String) -> Unit) {
    val c = North.colors
    Column(Modifier.weight(1f)) {
        Text(label, color = c.textMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
        BasicTextField(
            value = value,
            onValueChange = { onValueChange(it.filter(Char::isDigit).take(2)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = TextStyle(color = c.text, fontSize = 16.sp),
            cursorBrush = SolidColor(c.accent),
            modifier = Modifier.fillMaxWidth().background(c.elev2, RoundedCornerShape(8.dp)).padding(10.dp),
        )
    }
}
