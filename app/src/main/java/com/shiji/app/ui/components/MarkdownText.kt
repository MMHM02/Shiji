package com.shiji.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class BulletItem(val indent: Int, val text: String) : MarkdownBlock
    data class OrderedItem(val marker: String, val text: String) : MarkdownBlock
    data class BlockQuote(val text: String) : MarkdownBlock
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
    data object Divider : MarkdownBlock
}

private val headingPattern = Regex("""^(#{1,6})\s*(.+)$""")
private val dividerPattern = Regex("""^\s*(?:[-*_]\s*){3,}$""")
private val bulletPattern = Regex("""^(\s*)[-*+•]\s+(.+)$""")
private val orderedPattern = Regex("""^\s*(\d{1,3}[.、])\s+(.+)$""")
private val quotePattern = Regex("""^\s*>\s?(.*)$""")
private val tableSeparatorPattern = Regex("""^\s*\|?(?:\s*:?-{2,}:?\s*\|)+\s*:?-{0,}:?\s*\|?\s*$""")
private val inlineLinkPattern = Regex("""\[([^\]\n]+)\]\(([^)\s]+)\)""")

internal fun parseMarkdownBlocks(source: String): List<MarkdownBlock> {
    if (source.isBlank()) return emptyList()
    val lines = source.replace("\r\n", "\n").replace('\r', '\n').split('\n')
    val blocks = mutableListOf<MarkdownBlock>()
    val paragraph = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraph.isNotEmpty()) {
            blocks += MarkdownBlock.Paragraph(paragraph.joinToString("\n"))
            paragraph.clear()
        }
    }

    var index = 0
    while (index < lines.size) {
        val raw = lines[index]
        val trimmed = raw.trim()

        if (trimmed.isEmpty()) {
            flushParagraph()
            index++
            continue
        }

        if (trimmed.startsWith("```")) {
            flushParagraph()
            val language = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            index++
            while (index < lines.size && !lines[index].trim().startsWith("```")) {
                codeLines += lines[index]
                index++
            }
            if (index < lines.size && lines[index].trim().startsWith("```")) index++
            blocks += MarkdownBlock.CodeBlock(language, codeLines.joinToString("\n"))
            continue
        }

        if (trimmed.contains('|') && index + 1 < lines.size && tableSeparatorPattern.matches(lines[index + 1])) {
            flushParagraph()
            val headers = splitTableRow(raw)
            index += 2
            val tableRows = mutableListOf<List<String>>()
            while (index < lines.size && lines[index].trim().contains('|') && lines[index].isNotBlank()) {
                tableRows += splitTableRow(lines[index])
                index++
            }
            if (headers.isNotEmpty()) {
                blocks += MarkdownBlock.Table(headers, tableRows)
                continue
            }
        }

        if (dividerPattern.matches(trimmed)) {
            flushParagraph()
            blocks += MarkdownBlock.Divider
            index++
            continue
        }

        val headingMatch = headingPattern.matchEntire(trimmed)
        if (headingMatch != null) {
            val hashes = headingMatch.groupValues[1]
            val body = headingMatch.groupValues[2].trim().trimEnd('#').trim()
            // Avoid turning single-hash numeric labels like "#1" into headings unless followed by space.
            val isHeading = hashes.length >= 2 || trimmed.startsWith("# ")
            if (isHeading && body.isNotEmpty()) {
                flushParagraph()
                blocks += MarkdownBlock.Heading(hashes.length, body)
                index++
                continue
            }
        }

        if (quotePattern.matches(raw)) {
            flushParagraph()
            val quoteLines = mutableListOf<String>()
            while (index < lines.size) {
                val match = quotePattern.matchEntire(lines[index]) ?: break
                quoteLines += match.groupValues[1]
                index++
            }
            blocks += MarkdownBlock.BlockQuote(quoteLines.joinToString("\n").trim())
            continue
        }

        val bulletMatch = bulletPattern.matchEntire(raw)
        if (bulletMatch != null) {
            flushParagraph()
            val indent = (bulletMatch.groupValues[1].length / 2).coerceAtMost(3)
            blocks += MarkdownBlock.BulletItem(indent, bulletMatch.groupValues[2].trim())
            index++
            continue
        }

        val orderedMatch = orderedPattern.matchEntire(raw)
        if (orderedMatch != null) {
            flushParagraph()
            blocks += MarkdownBlock.OrderedItem(orderedMatch.groupValues[1], orderedMatch.groupValues[2].trim())
            index++
            continue
        }

        paragraph += raw.trimEnd()
        index++
    }
    flushParagraph()
    return blocks
}

private fun splitTableRow(line: String): List<String> =
    line.trim().removePrefix("|").removeSuffix("|").split('|').map { it.trim() }

internal fun buildMarkdownAnnotatedString(
    text: String,
    linkColor: Color,
    codeBackground: Color,
    codeForeground: Color
): AnnotatedString = buildAnnotatedString {
    appendInlineMarkdown(text, linkColor, codeBackground, codeForeground)
}

private fun AnnotatedString.Builder.appendInlineMarkdown(
    text: String,
    linkColor: Color,
    codeBackground: Color,
    codeForeground: Color
) {
    var i = 0
    while (i < text.length) {
        when {
            text[i] == '\\' && i + 1 < text.length -> {
                append(text[i + 1])
                i += 2
            }

            text[i] == '`' -> {
                val close = text.indexOf('`', i + 1)
                if (close > i) {
                    val start = length
                    append(text.substring(i + 1, close))
                    addStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = codeBackground,
                            color = codeForeground
                        ),
                        start,
                        length
                    )
                    i = close + 1
                } else {
                    append('`')
                    i++
                }
            }

            text.startsWith("***", i) || text.startsWith("___", i) -> {
                val marker = text.substring(i, i + 3)
                val close = text.indexOf(marker, i + 3)
                if (close > i + 3) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic))
                    appendInlineMarkdown(text.substring(i + 3, close), linkColor, codeBackground, codeForeground)
                    pop()
                    i = close + 3
                } else {
                    append(marker)
                    i += 3
                }
            }

            text.startsWith("**", i) || text.startsWith("__", i) -> {
                val marker = text.substring(i, i + 2)
                val close = text.indexOf(marker, i + 2)
                if (close > i + 2) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    appendInlineMarkdown(text.substring(i + 2, close), linkColor, codeBackground, codeForeground)
                    pop()
                    i = close + 2
                } else {
                    append(marker)
                    i += 2
                }
            }

            text.startsWith("~~", i) -> {
                val close = text.indexOf("~~", i + 2)
                if (close > i + 2) {
                    pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
                    appendInlineMarkdown(text.substring(i + 2, close), linkColor, codeBackground, codeForeground)
                    pop()
                    i = close + 2
                } else {
                    append("~~")
                    i += 2
                }
            }

            text[i] == '*' && i + 1 < text.length && !text[i + 1].isWhitespace() -> {
                val close = text.indexOf('*', i + 1)
                if (close > i + 1 && !text[close - 1].isWhitespace()) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    appendInlineMarkdown(text.substring(i + 1, close), linkColor, codeBackground, codeForeground)
                    pop()
                    i = close + 1
                } else {
                    append('*')
                    i++
                }
            }

            text[i] == '[' -> {
                val match = inlineLinkPattern.matchAt(text, i)
                if (match != null) {
                    pushStyle(SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
                    append(match.groupValues[1])
                    pop()
                    i = match.range.last + 1
                } else {
                    append('[')
                    i++
                }
            }

            else -> {
                append(text[i])
                i++
            }
        }
    }
}

@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: TextStyle = MaterialTheme.typography.bodyMedium
) {
    val palette = MaterialTheme.colorScheme
    val linkColor = palette.primary
    val codeBackground = palette.surfaceContainerHighest.copy(alpha = 0.72f)
    val codeForeground = palette.onSurface
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Heading -> {
                    val headingStyle = when (block.level) {
                        1 -> MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        2 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        3 -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        else -> style.copy(fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = remember(block.text, linkColor, codeBackground, codeForeground) {
                            buildMarkdownAnnotatedString(block.text, linkColor, codeBackground, codeForeground)
                        },
                        style = headingStyle,
                        color = color,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = remember(block.text, linkColor, codeBackground, codeForeground) {
                            buildMarkdownAnnotatedString(block.text, linkColor, codeBackground, codeForeground)
                        },
                        style = style,
                        color = color
                    )
                }

                is MarkdownBlock.BulletItem -> {
                    Row(
                        modifier = Modifier.padding(start = (block.indent * 12).dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (block.indent == 0) "•" else "◦",
                            style = style.copy(fontWeight = FontWeight.Bold),
                            color = palette.primary
                        )
                        Text(
                            text = remember(block.text, linkColor, codeBackground, codeForeground) {
                                buildMarkdownAnnotatedString(block.text, linkColor, codeBackground, codeForeground)
                            },
                            style = style,
                            color = color,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }

                is MarkdownBlock.OrderedItem -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = block.marker,
                            style = style.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.primary
                        )
                        Text(
                            text = remember(block.text, linkColor, codeBackground, codeForeground) {
                                buildMarkdownAnnotatedString(block.text, linkColor, codeBackground, codeForeground)
                            },
                            style = style,
                            color = color,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }

                is MarkdownBlock.BlockQuote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.surfaceContainerHigh.copy(alpha = 0.65f))
                            .padding(vertical = 6.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .heightIn(min = 18.dp)
                                .background(palette.primary.copy(alpha = 0.75f), RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = remember(block.text, linkColor, codeBackground, codeForeground) {
                                buildMarkdownAnnotatedString(block.text, linkColor, codeBackground, codeForeground)
                            },
                            style = style,
                            color = color.copy(alpha = 0.88f)
                        )
                    }
                }

                is MarkdownBlock.CodeBlock -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surfaceContainerHighest.copy(alpha = 0.8f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (block.language.isNotBlank()) {
                            Text(
                                text = block.language,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurfaceVariant
                            )
                        }
                        Text(
                            text = block.code,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = palette.onSurface,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        )
                    }
                }

                is MarkdownBlock.Table -> {
                    val colCount = maxOf(block.headers.size, block.rows.maxOfOrNull { it.size } ?: 0)
                    if (colCount > 0) {
                        val border = palette.outlineVariant.copy(alpha = 0.6f)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .border(1.dp, border, RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                        ) {
                            Row(Modifier.background(palette.surfaceContainerHigh)) {
                                for (c in 0 until colCount) {
                                    Text(
                                        text = remember(block.headers.getOrNull(c).orEmpty(), linkColor, codeBackground, codeForeground) {
                                            buildMarkdownAnnotatedString(
                                                block.headers.getOrNull(c).orEmpty(),
                                                linkColor,
                                                codeBackground,
                                                codeForeground
                                            )
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = color,
                                        modifier = Modifier
                                            .widthIn(min = 72.dp, max = 180.dp)
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            block.rows.forEach { row ->
                                HorizontalDivider(color = border)
                                Row {
                                    for (c in 0 until colCount) {
                                        Text(
                                            text = remember(row.getOrNull(c).orEmpty(), linkColor, codeBackground, codeForeground) {
                                                buildMarkdownAnnotatedString(
                                                    row.getOrNull(c).orEmpty(),
                                                    linkColor,
                                                    codeBackground,
                                                    codeForeground
                                                )
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = color,
                                            modifier = Modifier
                                                .widthIn(min = 72.dp, max = 180.dp)
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 2.dp),
                        color = palette.outlineVariant.copy(alpha = 0.65f)
                    )
                }
            }
        }
    }
}
