@file:OptIn(ExperimentalLayoutApi::class)

package dev.rec877.north.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil3.ImageLoader
import coil3.compose.AsyncImage
import dev.rec877.north.Config
import dev.rec877.north.ProfileDecoration
import dev.rec877.north.ScriptNode
import dev.rec877.north.ScriptTextState
import dev.rec877.north.applied
import dev.rec877.north.parseNorthScript
import dev.rec877.north.ui.theme.North
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** プロフィールに置かれた装飾（NorthScript）。画面に出ている間だけタイマーを動かす。 */
@Composable
internal fun ProfileDecorationCard(
    decoration: ProfileDecoration,
    loader: ImageLoader,
    hidden: Boolean,
    onHiddenChange: (Boolean) -> Unit,
    onVote: () -> Unit,
) {
    val c = North.colors
    if (hidden) {
        DecorationButton("装飾を表示", Modifier.padding(top = 12.dp)) { onHiddenChange(false) }
        return
    }
    val parsed = remember(decoration.source) { runCatching { parseNorthScript(decoration.source) } }
    val program = parsed.getOrNull()
    var state by remember(program) { mutableStateOf(emptyMap<String, ScriptTextState>().applied(program?.onStart.orEmpty())) }

    val owner = LocalLifecycleOwner.current
    LaunchedEffect(program, owner) {
        val timers = program?.timers.orEmpty()
        if (timers.isEmpty()) return@LaunchedEffect
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            timers.forEach { timer ->
                launch {
                    while (true) {
                        delay((timer.seconds * 1000).toLong())
                        state = state.applied(timer.commands)
                    }
                }
            }
        }
    }

    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp).clip(shape).border(1.dp, c.border, shape).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (program == null) {
            Text("装飾を表示できませんでした（${parsed.exceptionOrNull()?.message}）", color = c.textMuted, fontSize = 13.sp)
        } else {
            program.nodes.forEach { node ->
                DecorationNode(node, state, decoration, loader, onVote) { name -> state = state.applied(program.onTap[name].orEmpty()) }
            }
        }
        Text(
            "この装飾を非表示", color = c.textMuted, fontSize = 12.sp,
            modifier = Modifier.align(Alignment.End).clickable(role = Role.Button) { onHiddenChange(true) }.padding(4.dp),
        )
    }
}

@Composable
private fun DecorationNode(
    node: ScriptNode,
    state: Map<String, ScriptTextState>,
    decoration: ProfileDecoration,
    loader: ImageLoader,
    onVote: () -> Unit,
    onTap: (String) -> Unit,
) {
    val c = North.colors
    when (node) {
        is ScriptNode.Box -> {
            val children = @Composable { node.children.forEach { DecorationNode(it, state, decoration, loader, onVote, onTap) } }
            if (node.vertical) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { children() }
            else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { children() }
        }
        is ScriptNode.Text -> {
            val changed = node.name?.let { state[it] }
            if (changed?.visible != false) Text(
                changed?.text ?: node.text,
                color = node.rgb?.let { Color(0xFF000000L or it.toLong()) } ?: c.text,
                fontWeight = if (node.bold) FontWeight.Bold else FontWeight.Normal,
                fontSize = 15.sp, lineHeight = 21.sp,
            )
        }
        is ScriptNode.Image -> decoration.media[node.mediaId]?.let { media ->
            AsyncImage(
                model = Config.absUrl(media.url),
                imageLoader = loader,
                contentDescription = media.alt,
                contentScale = ContentScale.Fit,
                modifier = Modifier.heightIn(max = 256.dp),
            )
        }
        is ScriptNode.Button -> DecorationButton(node.label) { onTap(node.name) }
        is ScriptNode.Counter -> {
            val label = "${node.label} ${decoration.counts[node.counter] ?: 0}"
            if (node.counter == "votes") DecorationButton(label, onClick = onVote)
            else Text(label, color = c.text, fontSize = 15.sp)
        }
    }
}

@Composable
private fun DecorationButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = North.colors
    Box(
        modifier.clip(CircleShape).border(1.dp, c.borderStrong, CircleShape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
}
