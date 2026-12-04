package com.mahiai.assistant.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahiai.assistant.data.ai.CodeAssistantMode
import com.mahiai.assistant.data.local.OfflineKnowledgeBase
import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.AssistantMode
import com.mahiai.assistant.domain.model.CodeLanguage
import com.mahiai.assistant.domain.model.SavedCodeSnippet
import com.mahiai.assistant.ui.components.MessageSegment
import com.mahiai.assistant.ui.components.SyntaxHighlightedCodeBlock
import com.mahiai.assistant.ui.components.parseMessageSegments
import com.mahiai.assistant.ui.theme.MahiColors

private data class ParsedProjectFile(
    val fileName: String,
    val language: String,
    val content: String
)

private fun extractProjectFiles(output: String): List<ParsedProjectFile> {
    val pattern = Regex("(?m)^//\\s*File:\\s*(.+?)\\s*\\n```([a-zA-Z0-9_-]*)\\n([\\s\\S]*?)```")
    return pattern.findAll(output).map { match ->
        ParsedProjectFile(
            fileName = match.groupValues[1].trim(),
            language = match.groupValues[2].ifBlank { "kotlin" },
            content = match.groupValues[3].trimEnd()
        )
    }.toList()
}

@Composable
fun CodeAssistantScreen(
    selectedAppLanguage: AppLanguage,
    effectiveMode: AssistantMode,
    generatedOutput: String,
    isGenerating: Boolean,
    savedSnippets: List<SavedCodeSnippet>,
    onGenerateCode: (CodeLanguage, String, CodeAssistantMode) -> Unit,
    onSaveSnippet: (title: String, language: CodeLanguage, code: String) -> Unit,
    onDeleteSnippet: (String) -> Unit
) {
    var selectedCodeLang by rememberSaveable { mutableStateOf(CodeLanguage.KOTLIN) }
    var selectedCodeMode by rememberSaveable { mutableStateOf(CodeAssistantMode.GENERATE) }
    var prompt by rememberSaveable { mutableStateOf("") }
    var showApkGuide by rememberSaveable { mutableStateOf(false) }
    var selectedFileTab by remember(generatedOutput) { mutableIntStateOf(0) }

    val context = LocalContext.current
    val templates = OfflineKnowledgeBase.codeTemplates.filter { it.language == selectedCodeLang }
    val projectFiles = remember(generatedOutput) { extractProjectFiles(generatedOutput) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Coding AI Studio",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (effectiveMode == AssistantMode.ONLINE) {
                        "Generate, explain, debug, and build multi-file projects in Java, Kotlin, Python, HTML, CSS, and JavaScript."
                    } else {
                        "Offline Mode: Browse local code templates, saved snippets, and Galaxy A07 build steps."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Code Mode Chips: Generate / Explain / Debug / Android Project
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CodeAssistantMode.entries) { mode ->
                    FilterChip(
                        selected = mode == selectedCodeMode,
                        onClick = { selectedCodeMode = mode },
                        label = { Text(mode.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MahiColors.ElectricViolet.copy(alpha = 0.30f)
                        )
                    )
                }
            }
        }

        // Language Chips: Kotlin, Java, Python, HTML, CSS, JS
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CodeLanguage.entries) { lang ->
                    FilterChip(
                        selected = lang == selectedCodeLang,
                        onClick = { selectedCodeLang = lang },
                        label = { Text(lang.label) }
                    )
                }
            }
        }

        // Code Editor Input Box + Action CTA
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF070A16))
                    .border(1.dp, MahiColors.CyanHolo.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedCodeLang.label.uppercase()} · ${selectedCodeMode.label.uppercase()}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MahiColors.CyanHolo
                    )
                }

                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text(
                            when (selectedCodeMode) {
                                CodeAssistantMode.GENERATE -> "Describe the ${selectedCodeLang.label} code to generate"
                                CodeAssistantMode.EXPLAIN -> "Paste ${selectedCodeLang.label} code to explain"
                                CodeAssistantMode.DEBUG -> "Paste ${selectedCodeLang.label} error or buggy code"
                                CodeAssistantMode.ANDROID_PROJECT -> "Describe the multi-file Android feature"
                            }
                        )
                    },
                    placeholder = {
                        Text(
                            when (selectedCodeMode) {
                                CodeAssistantMode.GENERATE -> "e.g., Async API repository or Jetpack Compose screen"
                                CodeAssistantMode.EXPLAIN -> "Paste code snippet or function here..."
                                CodeAssistantMode.DEBUG -> "e.g., NullPointerException in ViewModel state collector..."
                                CodeAssistantMode.ANDROID_PROJECT -> "e.g., Voice Notes app with Room DAO & Compose UI"
                            }
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    minLines = 3,
                    maxLines = 7
                )

                Button(
                    onClick = { onGenerateCode(selectedCodeLang, prompt, selectedCodeMode) },
                    enabled = prompt.isNotBlank() && !isGenerating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MahiColors.RoyalPurple)
                ) {
                    Text(
                        if (isGenerating) "Processing..."
                        else "${selectedCodeMode.label} (${selectedCodeLang.label})"
                    )
                }

                if (isGenerating) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Structured Multi-File Tabs when Gemini returns `// File: ...` blocks
        if (projectFiles.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Multi-File Project (${projectFiles.size} files)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MahiColors.NeonGreen
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(projectFiles) { index, file ->
                                FilterChip(
                                    selected = selectedFileTab == index,
                                    onClick = { selectedFileTab = index },
                                    label = { Text(file.fileName.substringAfterLast('/')) }
                                )
                            }
                        }
                        val activeFile = projectFiles.getOrElse(selectedFileTab) { projectFiles.first() }
                        Text(
                            text = activeFile.fileName,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MahiColors.CyanHolo
                        )
                        SyntaxHighlightedCodeBlock(
                            language = activeFile.language,
                            code = activeFile.content,
                            onSaveSnippet = { codeToSave ->
                                onSaveSnippet(activeFile.fileName.substringAfterLast('/'), selectedCodeLang, codeToSave)
                                Toast.makeText(context, "Saved ${activeFile.fileName.substringAfterLast('/')}", Toast.LENGTH_SHORT).show()
                            }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText(activeFile.fileName, activeFile.content))
                                    Toast.makeText(context, "Copied ${activeFile.fileName}", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Text("Copy File")
                            }
                            OutlinedButton(
                                onClick = {
                                    onSaveSnippet(activeFile.fileName.substringAfterLast('/'), selectedCodeLang, activeFile.content)
                                    Toast.makeText(context, "Saved to Snippets", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                                Text(" Save File")
                            }
                        }
                    }
                }
            }
        } else if (generatedOutput.isNotBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Coding Output",
                            style = MaterialTheme.typography.titleMedium,
                            color = MahiColors.CyanHolo
                        )
                        parseMessageSegments(generatedOutput).forEach { seg ->
                            when (seg) {
                                is MessageSegment.PlainText -> Text(
                                    text = seg.text,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                is MessageSegment.CodeBlock -> SyntaxHighlightedCodeBlock(
                                    language = seg.language,
                                    code = seg.code,
                                    onSaveSnippet = { codeToSave ->
                                        val title = prompt.take(36).ifBlank { "${selectedCodeLang.label} Snippet" }
                                        onSaveSnippet(title, selectedCodeLang, codeToSave)
                                        Toast.makeText(context, "Saved code snippet", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Saved Code Snippets Section
        if (savedSnippets.isNotEmpty()) {
            item {
                Text(
                    text = "Saved Code Snippets (${savedSnippets.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MahiColors.NeonGreen
                )
            }
            items(savedSnippets, key = { it.id }) { snippet ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(snippet.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    snippet.language.label,
                                    fontSize = 11.sp,
                                    color = MahiColors.CyanHolo
                                )
                            }
                            IconButton(onClick = { onDeleteSnippet(snippet.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete saved snippet",
                                    tint = MahiColors.ErrorRose
                                )
                            }
                        }
                        SyntaxHighlightedCodeBlock(
                            language = snippet.language.fenceKey,
                            code = snippet.code
                        )
                    }
                }
            }
        }

        // Collapsible APK Build Instructions Card for Samsung Galaxy A07
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showApkGuide = !showApkGuide }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Android APK Build Guide (Galaxy A07)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MahiColors.NeonGreen
                        )
                        Text(
                            text = if (showApkGuide) "Hide" else "View",
                            fontSize = 12.sp,
                            color = MahiColors.CyanHolo
                        )
                    }
                    if (showApkGuide) {
                        Text(
                            text = "1. Open the exported project folder in Android Studio Ladybug+ (JDK 17).\n" +
                                "2. Add your Firebase Android app (com.mahiai.assistant) and place google-services.json in app/.\n" +
                                "3. Enable Firebase AI Logic & Play Integrity App Check in Firebase Console.\n" +
                                "4. Run `./gradlew assembleDebug` or Build -> Build Bundle(s) / APK(s).\n" +
                                "5. Install on your Samsung Galaxy A07 (ARM64-v8a / Android 15).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Built-in ${selectedCodeLang.label} Reference",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(templates, key = { it.id }) { tpl ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = tpl.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = tpl.localizedExplanation(selectedAppLanguage),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SyntaxHighlightedCodeBlock(
                        language = tpl.language.fenceKey,
                        code = tpl.code,
                        onSaveSnippet = { codeToSave ->
                            onSaveSnippet(tpl.title, tpl.language, codeToSave)
                            Toast.makeText(context, "Saved ${tpl.title}", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}
