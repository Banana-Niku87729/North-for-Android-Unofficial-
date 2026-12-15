package dev.rec877.north

/**
 * プロフィール装飾の言語「NorthScript」の読み取り。
 * 仕様: https://north.rip/i/profile-decorations/spec
 *
 * 他人が書いたソースを表示するための小さな言語で、できるのは文字・画像・ボタン・集計を並べることと、
 * イベントで文字を差し替える・隠すことだけ。上限（16KiB・要素100個・入れ子8段など）もWeb版に揃える。
 */
class NorthScriptException(val line: Int, reason: String) : Exception("${line}行目: $reason")

sealed interface ScriptNode {
    data class Box(val vertical: Boolean, val children: List<ScriptNode>) : ScriptNode
    data class Text(val text: String, val name: String?, val rgb: Int?, val bold: Boolean) : ScriptNode
    data class Image(val mediaId: String) : ScriptNode
    data class Button(val label: String, val name: String) : ScriptNode
    /** counter は views / visits / votes */
    data class Counter(val counter: String, val label: String) : ScriptNode
}

sealed interface ScriptCommand {
    val target: String
    data class SetText(override val target: String, val text: String) : ScriptCommand
    data class SetVisible(override val target: String, val visible: Boolean) : ScriptCommand
}

data class ScriptTimer(val seconds: Double, val commands: List<ScriptCommand>)

data class ScriptProgram(
    val nodes: List<ScriptNode>,
    val onStart: List<ScriptCommand>,
    val onTap: Map<String, List<ScriptCommand>>,
    val timers: List<ScriptTimer>,
)

/** イベントで変わった文字の状態。null は元のまま */
data class ScriptTextState(val text: String? = null, val visible: Boolean? = null)

fun Map<String, ScriptTextState>.applied(commands: List<ScriptCommand>): Map<String, ScriptTextState> {
    if (commands.isEmpty()) return this
    val next = toMutableMap()
    commands.forEach { cmd ->
        val old = next[cmd.target] ?: ScriptTextState()
        next[cmd.target] = when (cmd) {
            is ScriptCommand.SetText -> old.copy(text = cmd.text)
            is ScriptCommand.SetVisible -> old.copy(visible = cmd.visible)
        }
    }
    return next
}

fun parseNorthScript(source: String): ScriptProgram {
    if (source.toByteArray().size > MAX_SOURCE_BYTES) throw NorthScriptException(1, "ソースが16 KiBを超えています")
    return ScriptParser(tokenize(source)).program()
}

private const val MAX_SOURCE_BYTES = 16 * 1024
private const val MAX_TOKENS = 1_600
private const val MAX_ELEMENTS = 100
private const val MAX_DEPTH = 8
private const val MAX_TIMERS = 4
private const val MAX_COMMANDS = 32
private const val MAX_IMAGES = 4
private const val MAX_STRING = 1_000

private class Token(val text: String, val line: Int)

private val TOKEN = Regex(
    """\r?\n|[^\S\r\n]+|//[^\r\n]*|"(?:\\[^\r\n]|[^"\\\r\n])*"|[A-Za-z][A-Za-z0-9_]*|\d+(?:\.\d+)?|[\s\S]"""
)
private val NAME = Regex("[A-Za-z][A-Za-z0-9_]{0,15}")
private val COLOR = Regex("#[0-9A-Fa-f]{6}")
private val IMAGE_ID = Regex("[0-9]{1,24}")

private fun tokenize(source: String): List<Token> {
    val out = ArrayList<Token>()
    var line = 1
    for (m in TOKEN.findAll(source)) {
        val t = m.value
        when {
            t == "\n" || t == "\r\n" -> line++
            t.isBlank() || t == ";" || t.startsWith("//") -> Unit
            else -> {
                out.add(Token(t, line))
                if (out.size > MAX_TOKENS) throw NorthScriptException(line, "文が多すぎます")
            }
        }
    }
    out.add(Token("", line)) // 終端
    return out
}

private class ScriptParser(private val tokens: List<Token>) {
    private var pos = 0
    private var elements = 0
    private val names = HashMap<String, String>() // 名前 → text / button
    private val images = HashSet<String>()

    private class Reference(val name: String, val kind: String, val line: Int)
    private val references = ArrayList<Reference>()

    private val current get() = tokens[pos]

    private fun fail(reason: String, line: Int = current.line): Nothing = throw NorthScriptException(line, reason)

    private fun next(): String {
        val t = current.text
        if (t.isEmpty()) fail("入力が途中で終わっています")
        pos++
        return t
    }

    private fun accept(text: String): Boolean = (current.text == text).also { if (it) pos++ }

    private fun expect(text: String) { if (!accept(text)) fail("「$text」が必要です") }

    private fun string(): String {
        val raw = current.text
        if (!raw.startsWith("\"") || raw.length < 2) fail("文字列が必要です")
        val value = unescape(raw.substring(1, raw.length - 1))
        if (value.length > MAX_STRING) fail("文字列が長すぎます")
        pos++
        return value
    }

    /** JSONの文字列と同じエスケープだけを受け付ける */
    private fun unescape(body: String): String = buildString {
        var i = 0
        while (i < body.length) {
            val ch = body[i++]
            if (ch < ' ') fail("文字列の書き方が正しくありません")
            if (ch != '\\') { append(ch); continue }
            when (val e = body.getOrNull(i++)) {
                '"', '\\', '/' -> append(e)
                'n' -> append('\n')
                't' -> append('\t')
                'r' -> append('\r')
                'b' -> append('\b')
                'f' -> append('\u000C')
                'u' -> {
                    val hex = body.substring(i, minOf(i + 4, body.length))
                    if (hex.length != 4 || !hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) fail("文字列の書き方が正しくありません")
                    append(hex.toInt(16).toChar())
                    i += 4
                }
                else -> fail("文字列の書き方が正しくありません")
            }
        }
    }

    private fun name(): String = string().also { if (!NAME.matches(it)) fail("名前は英字で始まる英数字・_で16字までです") }

    private fun boolean(): Boolean = if (accept("true")) true else { expect("false"); false }

    private fun declare(name: String, kind: String) {
        if (names.putIfAbsent(name, kind) != null) fail("名前が重複しています")
    }

    fun program(): ScriptProgram {
        val nodes = ArrayList<ScriptNode>()
        var start: List<ScriptCommand>? = null
        val taps = LinkedHashMap<String, List<ScriptCommand>>()
        val timers = ArrayList<ScriptTimer>()
        while (current.text.isNotEmpty()) {
            if (!accept("when")) { nodes.add(element(1)); continue }
            val line = current.line
            when (next()) {
                "start" -> {
                    if (start != null) fail("when start は1つまでです")
                    start = commands()
                }
                "tap" -> {
                    expect("("); val target = name(); expect(")")
                    if (target in taps) fail("同じボタンのイベントが重複しています")
                    references.add(Reference(target, "button", line))
                    taps[target] = commands()
                }
                "every" -> {
                    if (timers.size >= MAX_TIMERS) fail("タイマーは4つまでです")
                    expect("(")
                    val seconds = next().toDoubleOrNull()
                    if (seconds == null || seconds !in 1.0..3600.0) fail("タイマーは1〜3600秒で指定してください")
                    expect(")")
                    timers.add(ScriptTimer(seconds, commands()))
                }
                else -> fail("利用できるイベントは start、tap、every です")
            }
        }
        references.firstOrNull { names[it.name] != it.kind }?.let { fail("「${it.name}」が見つかりません", it.line) }
        return ScriptProgram(nodes, start.orEmpty(), taps, timers)
    }

    private fun element(depth: Int): ScriptNode {
        if (depth > MAX_DEPTH || ++elements > MAX_ELEMENTS) fail("要素数・入れ子の上限を超えました")
        val kind = next()
        expect("(")
        return when (kind) {
            "box" -> {
                val direction = string()
                if (direction != "vertical" && direction != "horizontal") fail("箱の方向には vertical または horizontal を指定してください")
                expect(")"); expect("{")
                val children = ArrayList<ScriptNode>()
                while (!accept("}")) children.add(element(depth + 1))
                ScriptNode.Box(direction == "vertical", children)
            }
            "text" -> text()
            "image" -> {
                val id = string()
                if (!IMAGE_ID.matches(id)) fail("Northの画像IDが必要です")
                expect(")")
                images.add(id)
                if (images.size > MAX_IMAGES) fail("画像は4種までです")
                ScriptNode.Image(id)
            }
            "button" -> {
                val label = string(); expect(","); val name = name(); expect(")")
                declare(name, "button")
                ScriptNode.Button(label, name)
            }
            "counter" -> {
                val counter = string()
                if (counter !in setOf("views", "visits", "votes")) fail("集計は views、visits、votes のいずれかです")
                expect(","); val label = string(); expect(")")
                ScriptNode.Counter(counter, label)
            }
            else -> fail("未対応の命令「$kind」です")
        }
    }

    private fun text(): ScriptNode.Text {
        val value = string()
        var bold = false
        var rgb: Int? = null
        if (accept(",")) {
            expect("{")
            while (current.text != "}") {
                val option = next()
                expect(":")
                when (option) {
                    "bold" -> bold = boolean()
                    "color" -> {
                        expect("color"); expect("(")
                        val hex = string()
                        if (!COLOR.matches(hex)) fail("色は # と6桁の16進数で指定してください")
                        expect(")")
                        rgb = hex.drop(1).toInt(16)
                    }
                    else -> fail("未対応の表示設定です")
                }
                if (!accept(",")) break
            }
            expect("}")
        }
        expect(")")
        val name = if (accept("as")) name().also { declare(it, "text") } else null
        return ScriptNode.Text(value, name, rgb, bold)
    }

    private fun commands(): List<ScriptCommand> {
        expect("{")
        val out = ArrayList<ScriptCommand>()
        while (!accept("}")) {
            if (out.size >= MAX_COMMANDS) fail("イベント内の命令は32件までです")
            val line = current.line
            val command = next()
            expect("(")
            val target = name()
            expect(",")
            out.add(
                when (command) {
                    "setText" -> ScriptCommand.SetText(target, string())
                    "setVisible" -> ScriptCommand.SetVisible(target, boolean())
                    else -> fail("このイベントでは setText と setVisible が使えます")
                }
            )
            expect(")")
            references.add(Reference(target, "text", line))
        }
        return out
    }
}
