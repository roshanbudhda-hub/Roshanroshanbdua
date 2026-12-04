package com.mahiai.assistant.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

sealed class MessageSegment {
    data class PlainText(val text: String) : MessageSegment()
    data class CodeBlock(val language: String, val code: String) : MessageSegment()
}

fun parseMessageSegments(raw: String): List<MessageSegment> {
    val regex = Regex("""```([a-zA-Z0-9_-]*)\n([\s\S]*?)```""")
    val segments = mutableListOf<MessageSegment>()
    var cursor = 0

    for (match in regex.findAll(raw)) {
        if (match.range.first > cursor) {
            val before = raw.substring(cursor, match.range.first).trim()
            if (before.isNotEmpty()) segments += MessageSegment.PlainText(before)
        }
        val lang = match.groupValues[1].ifBlank { "code" }
        val code = match.groupValues[2].trimEnd()
        segments += MessageSegment.CodeBlock(lang, code)
        cursor = match.range.last + 1
    }

    if (cursor < raw.length) {
        val tail = raw.substring(cursor).trim()
        if (tail.isNotEmpty()) segments += MessageSegment.PlainText(tail)
    }

    if (segments.isEmpty() && raw.isNotBlank()) {
        segments += MessageSegment.PlainText(raw)
    }
    return segments
}

private val codeKeywords = setOf(
    "fun", "val", "var", "class", "object", "interface", "data", "sealed", "enum", "override",
    "suspend", "return", "if", "else", "elif", "when", "for", "while", "import", "from", "as",
    "def", "with", "yield", "lambda", "pass", "break", "continue", "in", "is", "not", "and", "or",
    "package", "private", "public", "protected", "static", "void", "new", "try", "catch", "except",
    "finally", "throw", "throws", "raise", "function", "const", "let", "async", "await", "export",
    "default", "true", "false", "True", "False", "None", "null"
)

fun highlightSyntax(code: String): AnnotatedString {
    return buildAnnotatedString {
        append(code)
        val defaultColor = Color(0xFFE2E8F0)
        addStyle(SpanStyle(color = defaultColor), 0, code.length)

        // Numbers
        Regex("""\b\d+(?:\.\d+)?\b""").findAll(code).forEach {
            addStyle(SpanStyle(color = Color(0xFFFBBF24)), it.range.first, it.range.last + 1)
        }

        // Keywords & PascalCase types
        Regex("""\b[a-zA-Z_][a-zA-Z0-9_]*\b""").findAll(code).forEach { match ->
            if (match.value in codeKeywords) {
                addStyle(
                    SpanStyle(color = Color(0xFFC084FC), fontWeight = FontWeight.SemiBold),
                    match.range.first,
                    match.range.last + 1
                )
            } else if (match.value.firstOrNull()?.isUpperCase() == true) {
                addStyle(SpanStyle(color = Color(0xFF38BDF8)), match.range.first, match.range.last + 1)
            }
        }

        // HTML/XML tags
        Regex("""</?[a-zA-Z0-9-]+>?""").findAll(code).forEach {
            addStyle(SpanStyle(color = Color(0xFF22D3EE)), it.range.first, it.range.last + 1)
        }

        // Strings
        Regex(""""[^"\n]*"|'[^'\n]*'|`[^`\n]*`""").findAll(code).forEach {
            addStyle(SpanStyle(color = Color(0xFF4ADE80)), it.range.first, it.range.last + 1)
        }

        // Comments (//, /* */, <!-- -->, # for Python)
        Regex("""//[^\n]*|#[^\n]*|/\*[\s\S]*?\*/|<!--[\s\S]*?-->""").findAll(code).forEach {
            addStyle(SpanStyle(color = Color(0xFF64748B)), it.range.first, it.range.last + 1)
        }
    }
}

@Composable
fun SyntaxHighlightedCodeBlock(
    language: String,
    code: String,
    modifier: Modifier = Modifier,
    showLineNumbers: Boolean = true,
    onSaveSnippet: ((String) -> Unit)? = null
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }
    LaunchedEffect(saved) {
        if (saved) {
            delay(1800)
            saved = false
        }
    }

    val highlighted = remember(code) { highlightSyntax(code) }
    val lineCount = remember(code) { code.lines().size.coerceAtLeast(1) }
    val lineNumbersText = remember(lineCount) {
        (1..lineCount).joinToString("\n")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF060913))
            .border(1.dp, Color(0xFF263356), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0D1326))
                .padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = language.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF22D3EE),
                fontFamily = FontFamily.Monospace
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onSaveSnippet != null) {
                    TextButton(
                        onClick = {
                            onSaveSnippet(code)
                            saved = true
                        }
                    ) {
                        Icon(
                            imageVector = if (saved) Icons.Rounded.Check else Icons.Rounded.BookmarkAdd,
                            contentDescription = "Save code snippet",
                            modifier = Modifier.size(16.dp),
                            tint = if (saved) Color(0xFF39FF14) else Color(0xFF60A5FA)
                        )
                        Text(
                            text = if (saved) " Saved" else " Save",
                            color = if (saved) Color(0xFF39FF14) else Color(0xFF60A5FA),
                            fontSize = 12.sp
                        )
                    }
                }
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(code))
                        copied = true
                    }
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = "Copy code",
                        modifier = Modifier.size(16.dp),
                        tint = if (copied) Color(0xFF4ADE80) else Color(0xFFC4B5FD)
                    )
                    Text(
                        text = if (copied) " Copied" else " Copy",
                        color = if (copied) Color(0xFF4ADE80) else Color(0xFFC4B5FD),
                        fontSize = 12.sp
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            if (showLineNumbers) {
                Text(
                    text = lineNumbersText,
                    modifier = Modifier
                        .width(28.dp)
                        .padding(end = 8.dp),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    color = Color(0xFF475569)
                )
            }
            Text(
                text = highlighted,
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.5.sp,
                lineHeight = 19.sp
            )
        }
    }
}
