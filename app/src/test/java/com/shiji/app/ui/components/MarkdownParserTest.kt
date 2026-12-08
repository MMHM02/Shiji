package com.shiji.app.ui.components

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownParserTest {
    @Test
    fun parsesHeadingsListsCodeTablesAndQuotes() {
        val sample = """
            ## 健康建议

            **重点关注** 以下几项：

            - 第一条 *斜体* 和 `146.2 pg/mL`
            - 第二条 ~~旧建议~~
            1. 先复查激素六项
            2. 保持饮水

            > 建议空腹采血复查

            | 指标 | 结果 |
            | --- | --- |
            | E2 | 146.2 pg/mL |

            ---
            ```json
            {"ok": true}
            ```
        """.trimIndent()

        val blocks = parseMarkdownBlocks(sample)
        assertTrue(blocks.any { it == MarkdownBlock.Heading(2, "健康建议") })
        assertTrue(blocks.any { it is MarkdownBlock.BulletItem && it.text.contains("146.2 pg/mL") })
        assertTrue(blocks.any { it == MarkdownBlock.OrderedItem("1.", "先复查激素六项") })
        assertTrue(blocks.any { it == MarkdownBlock.BlockQuote("建议空腹采血复查") })
        assertTrue(blocks.any { it is MarkdownBlock.Table && it.headers == listOf("指标", "结果") && it.rows.size == 1 })
        assertTrue(blocks.contains(MarkdownBlock.Divider))
        assertTrue(blocks.any { it == MarkdownBlock.CodeBlock("json", "{\"ok\": true}") })
    }

    @Test
    fun inlineParserHandlesStreamingUnclosedMarkersWithoutDroppingText() {
        val annotated = buildMarkdownAnnotatedString(
            text = "**正在分析 雌二醇 `146",
            linkColor = Color.Blue,
            codeBackground = Color.LightGray,
            codeForeground = Color.Black
        )
        assertEquals("**正在分析 雌二醇 `146", annotated.text)
    }
}
