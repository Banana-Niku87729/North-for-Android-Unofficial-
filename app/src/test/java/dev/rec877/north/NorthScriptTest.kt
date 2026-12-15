package dev.rec877.north

import org.junit.Assert.*
import org.junit.Test

class NorthScriptTest {
    private fun errorOf(source: String): NorthScriptException =
        assertThrows(NorthScriptException::class.java) { parseNorthScript(source) }

    @Test fun readsElementsAndEvents() {
        val p = parseNorthScript(
            """
            // コメント
            box("vertical") {
              text("やあ\n\"名無し\"", { bold: true, color: color("#cc0000") }) as "hello"
              image("123")
              button("押す", "push"); counter("votes", "投票")
            }
            when start { setVisible("hello", false) }
            when tap("push") { setText("hello", "押した") setVisible("hello", true) }
            when every(1.5) { setText("hello", "時間") }
            """.trimIndent()
        )
        val box = p.nodes.single() as ScriptNode.Box
        assertTrue(box.vertical)
        assertEquals(ScriptNode.Text("やあ\n\"名無し\"", "hello", 0xcc0000, true), box.children[0])
        assertEquals(ScriptNode.Image("123"), box.children[1])
        assertEquals(ScriptNode.Button("押す", "push"), box.children[2])
        assertEquals(ScriptNode.Counter("votes", "投票"), box.children[3])
        assertEquals(1.5, p.timers.single().seconds, 0.0)

        val started = emptyMap<String, ScriptTextState>().applied(p.onStart)
        assertEquals(ScriptTextState(visible = false), started["hello"])
        assertEquals(ScriptTextState("押した", true), started.applied(p.onTap.getValue("push"))["hello"])
    }

    @Test fun reportsTheLineOfAMistake() {
        assertEquals(2, errorOf("text(\"a\")\nvideo(\"b\")").line)
        assertEquals(3, errorOf("text(\"a\")\nwhen start {\nsetText(\"none\", \"b\")\n}").line)
    }

    @Test fun rejectsWhatTheWebRejects() {
        errorOf("box(\"vertical\") {")
        errorOf("text(\"a\") as \"x\" text(\"b\") as \"x\"")
        errorOf("when every(0.1) { }")
        errorOf("text(\"a\", { color: color(\"red\") })")
        errorOf("box(\"vertical\") {".repeat(9) + "}".repeat(9))
        errorOf("text(\"a\")\n".repeat(101))
        errorOf("//" + "a".repeat(16 * 1024))
    }
}
