package com.mahiai.assistant.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.webkit.WebView
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mahiai.assistant.domain.model.BuilderBackendStatus
import com.mahiai.assistant.domain.model.BuilderBuildJob
import com.mahiai.assistant.domain.model.BuilderBuildStatus
import com.mahiai.assistant.domain.model.BuilderErrorFixSuggestion
import com.mahiai.assistant.domain.model.BuilderHistoryEntry
import com.mahiai.assistant.domain.model.BuilderProject
import com.mahiai.assistant.domain.model.BuilderProjectFile
import com.mahiai.assistant.domain.model.BuilderTargetType
import com.mahiai.assistant.domain.model.CodeLanguage
import com.mahiai.assistant.ui.components.SyntaxHighlightedCodeBlock
import com.mahiai.assistant.ui.theme.MahiColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ApkBuilderScreen(
    activeProject: BuilderProject,
    selectedFilePath: String,
    savedProjects: List<BuilderProject>,
    buildHistory: List<BuilderHistoryEntry>,
    backendUrl: String,
    backendStatus: BuilderBackendStatus,
    isGeneratingProject: Boolean,
    buildJob: BuilderBuildJob,
    isDiagnosingErrors: Boolean,
    errorFixSuggestion: BuilderErrorFixSuggestion?,
    statusMessage: String?,
    onClearStatusMessage: () -> Unit,
    onGenerateProject: (prompt: String, language: CodeLanguage) -> Unit,
    onCreateNewProject: (name: String, language: CodeLanguage) -> Unit,
    onSaveProject: () -> Unit,
    onOpenProject: (BuilderProject) -> Unit,
    onDeleteSavedProject: (String) -> Unit,
    onExportZip: () -> Unit,
    onSelectFile: (String) -> Unit,
    onUpdateFileContent: (path: String, content: String) -> Unit,
    onCreateFile: (String) -> Unit,
    onRenameFile: (oldPath: String, newPath: String) -> Unit,
    onDeleteFile: (String) -> Unit,
    onSaveBackendUrl: (String) -> Unit,
    onRefreshBackendStatus: () -> Unit,
    onStartBuild: (BuilderTargetType) -> Unit,
    onDiagnoseErrors: () -> Unit,
    onApplyErrorFix: (rebuild: Boolean) -> Unit,
    onDownloadArtifact: () -> Unit,
    onRequestInstallApk: () -> Unit
) {
    val context = LocalContext.current
    var generatorPrompt by rememberSaveable { mutableStateOf("") }
    var generatorLang by rememberSaveable { mutableStateOf(activeProject.primaryLanguage) }
    var editorModeEditable by rememberSaveable { mutableStateOf(true) }

    // Dialog states
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showOpenProjectsDialog by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showBackendDialog by remember { mutableStateOf(false) }
    var showCreateFileDialog by remember { mutableStateOf(false) }
    var showRenameFileDialog by remember { mutableStateOf(false) }
    var showWebPreviewDialog by remember { mutableStateOf(false) }

    val activeFile: BuilderProjectFile? = remember(activeProject.files, selectedFilePath) {
        activeProject.files.firstOrNull { it.path == selectedFilePath } ?: activeProject.files.firstOrNull()
    }
    val hasWebPreviewFiles = remember(activeProject.files) {
        activeProject.files.any { it.path.endsWith(".html", ignoreCase = true) || it.path.endsWith(".htm", ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header & Project Manager Actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MAHI AI APK BUILDER",
                            style = MaterialTheme.typography.headlineMedium,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${activeProject.name} · ${activeProject.files.size} files · ${activeProject.packageName}",
                            fontSize = 12.sp,
                            color = MahiColors.CyanHolo,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (backendStatus.configured) {
                            MahiColors.NeonGreen.copy(alpha = 0.16f)
                        } else {
                            MahiColors.WarningAmber.copy(alpha = 0.16f)
                        },
                        modifier = Modifier.clickable { showBackendDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudQueue,
                                contentDescription = "Backend Status",
                                tint = if (backendStatus.configured) MahiColors.NeonGreen else MahiColors.WarningAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (backendStatus.configured) "Cloud Ready" else "Setup Backend",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (backendStatus.configured) MahiColors.NeonGreen else MahiColors.WarningAmber
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        ProjectActionChip("New", Icons.Rounded.CreateNewFolder) { showNewProjectDialog = true }
                    }
                    item {
                        ProjectActionChip("Open (${savedProjects.size})", Icons.Rounded.FolderOpen) {
                            showOpenProjectsDialog = true
                        }
                    }
                    item {
                        ProjectActionChip("Save", Icons.Rounded.Save, onSaveProject)
                    }
                    item {
                        ProjectActionChip("Export ZIP", Icons.Rounded.Archive, onExportZip)
                    }
                    item {
                        ProjectActionChip("History (${buildHistory.size})", Icons.Rounded.History) {
                            showHistoryDialog = true
                        }
                    }
                    if (hasWebPreviewFiles) {
                        item {
                            ProjectActionChip("Web Preview", Icons.Rounded.PlayArrow) {
                                showWebPreviewDialog = true
                            }
                        }
                    }
                }

                if (!statusMessage.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MahiColors.CyanHolo.copy(alpha = 0.14f))
                            .border(1.dp, MahiColors.CyanHolo.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusMessage,
                            fontSize = 12.sp,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearStatusMessage) {
                            Text("OK", color = MahiColors.NeonGreen, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 1. AI App & Code Generator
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
                        text = "AI App Generator (Gemini Multi-File)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MahiColors.NeonGreen
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CodeLanguage.entries) { lang ->
                            FilterChip(
                                selected = generatorLang == lang,
                                onClick = { generatorLang = lang },
                                label = { Text(lang.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MahiColors.ElectricViolet.copy(alpha = 0.30f)
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = generatorPrompt,
                        onValueChange = { generatorPrompt = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Describe the ${generatorLang.label} app you want to create") },
                        placeholder = { Text("e.g., Expense tracker app with Jetpack Compose cards & balance summary") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = { onGenerateProject(generatorPrompt, generatorLang) },
                        enabled = generatorPrompt.isNotBlank() && !isGeneratingProject,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MahiColors.RoyalPurple)
                    ) {
                        Text(if (isGeneratingProject) "Generating Multi-File Project..." else "Generate Complete Project")
                    }
                    if (isGeneratingProject) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        // 2. File Explorer & Live Code Editor
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF060914))
                    .border(1.dp, MahiColors.BorderHairline, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "File Explorer & Editor",
                        style = MaterialTheme.typography.titleMedium,
                        color = MahiColors.CyanHolo
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showCreateFileDialog = true }) {
                            Icon(Icons.Rounded.Add, contentDescription = "New File", tint = MahiColors.NeonGreen)
                        }
                        if (activeFile != null) {
                            IconButton(onClick = { showRenameFileDialog = true }) {
                                Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename File", tint = MahiColors.SkyAccent)
                            }
                            IconButton(
                                onClick = { onDeleteFile(activeFile.path) },
                                enabled = activeProject.files.size > 1
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete File",
                                    tint = if (activeProject.files.size > 1) MahiColors.ErrorRose else Color(0xFF475569)
                                )
                            }
                        }
                    }
                }

                // File tabs
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(activeProject.files, key = { it.path }) { file ->
                        val isSelected = activeFile?.path == file.path
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectFile(file.path) },
                            label = {
                                Text(
                                    file.path.substringAfterLast('/'),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                )
                            }
                        )
                    }
                }

                if (activeFile != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeFile.path,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MahiColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { editorModeEditable = !editorModeEditable }) {
                                Icon(
                                    imageVector = if (editorModeEditable) Icons.Rounded.Visibility else Icons.Rounded.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (editorModeEditable) " Highlight" else " Edit",
                                    fontSize = 11.sp
                                )
                            }
                            TextButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText(activeFile.path, activeFile.content))
                                    Toast.makeText(context, "Copied ${activeFile.path}", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text(" Copy", fontSize = 11.sp)
                            }
                            TextButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val pasted = cm.primaryClip?.getItemAt(0)?.text?.toString()
                                    if (!pasted.isNullOrEmpty()) {
                                        onUpdateFileContent(activeFile.path, activeFile.content + pasted)
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp))
                                Text(" Paste", fontSize = 11.sp)
                            }
                        }
                    }

                    if (editorModeEditable) {
                        OutlinedTextField(
                            value = activeFile.content,
                            onValueChange = { onUpdateFileContent(activeFile.path, it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 210.dp, max = 360.dp),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = Color(0xFFE2E8F0)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else {
                        SyntaxHighlightedCodeBlock(
                            language = activeFile.language,
                            code = activeFile.content
                        )
                    }
                }
            }
        }

        // 3. Prominent BUILD APK & BUILD AAB Panel
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF090F1E)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.border(
                    width = 1.dp,
                    color = MahiColors.NeonGreen.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(16.dp)
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cloud Android APK Builder",
                            style = MaterialTheme.typography.titleMedium,
                            color = MahiColors.NeonGreen
                        )
                        TextButton(onClick = { showBackendDialog = true }) {
                            Text("Backend Setup", fontSize = 11.sp, color = MahiColors.CyanHolo)
                        }
                    }

                    Text(
                        text = backendStatus.setupHint,
                        fontSize = 12.sp,
                        color = MahiColors.TextSecondary
                    )

                    val isBuilding = buildJob.status == BuilderBuildStatus.UPLOADING ||
                        buildJob.status == BuilderBuildStatus.QUEUED ||
                        buildJob.status == BuilderBuildStatus.COMPILING

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onStartBuild(BuilderTargetType.APK) },
                            enabled = !isBuilding && activeProject.files.isNotEmpty(),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MahiColors.NeonGreen,
                                contentColor = Color(0xFF041208)
                            )
                        ) {
                            Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isBuilding && buildJob.targetType == BuilderTargetType.APK) {
                                    "BUILDING APK..."
                                } else {
                                    "BUILD APK"
                                },
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        OutlinedButton(
                            onClick = { onStartBuild(BuilderTargetType.AAB) },
                            enabled = !isBuilding && activeProject.files.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Build AAB", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (buildJob.status != BuilderBuildStatus.IDLE) {
                        HorizontalDivider(color = MahiColors.BorderHairline)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Build Status: ${buildJob.status.name}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (buildJob.status) {
                                    BuilderBuildStatus.SUCCEEDED -> MahiColors.NeonGreen
                                    BuilderBuildStatus.FAILED -> MahiColors.ErrorRose
                                    BuilderBuildStatus.NOT_CONFIGURED -> MahiColors.WarningAmber
                                    else -> MahiColors.CyanHolo
                                }
                            )
                            Text("${buildJob.progress}%", fontSize = 11.sp, color = MahiColors.TextSecondary)
                        }

                        LinearProgressIndicator(
                            progress = { (buildJob.progress / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (buildJob.logs.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 90.dp, max = 200.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF03050B))
                                    .border(1.dp, MahiColors.BorderHairline, RoundedCornerShape(10.dp))
                                    .padding(10.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = buildJob.logs.joinToString("\n"),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = Color(0xFFCBD5E1),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                )
                            }
                        }

                        if (buildJob.status == BuilderBuildStatus.FAILED) {
                            Button(
                                onClick = onDiagnoseErrors,
                                enabled = !isDiagnosingErrors,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MahiColors.ElectricViolet)
                            ) {
                                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (isDiagnosingErrors) "Analyzing Errors with Gemini..."
                                    else "Ask Gemini to Explain & Fix Errors"
                                )
                            }
                        }

                        if (buildJob.status == BuilderBuildStatus.SUCCEEDED) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onDownloadArtifact,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = MahiColors.CobaltBlue)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Download ${buildJob.targetType.label}")
                                }

                                if (buildJob.targetType == BuilderTargetType.APK && buildJob.installableApkPath != null) {
                                    Button(
                                        onClick = onRequestInstallApk,
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MahiColors.NeonGreen,
                                            contentColor = Color(0xFF041208)
                                        )
                                    ) {
                                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Install APK", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            if (!buildJob.savedDownloadsPath.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MahiColors.NeonGreen,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Saved to ${buildJob.savedDownloadsPath}",
                                        fontSize = 11.sp,
                                        color = MahiColors.NeonGreen
                                    )
                                }
                            }
                        }
                    }

                    if (errorFixSuggestion != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF14112B))
                                .border(1.dp, MahiColors.ElectricViolet.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Gemini Build Doctor: ${errorFixSuggestion.rootCause}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MahiColors.CyanHolo
                            )
                            Text(
                                text = errorFixSuggestion.explanation,
                                fontSize = 12.sp,
                                color = Color.White
                            )
                            Text(
                                text = "Updated files (${errorFixSuggestion.updatedFiles.size}): ${
                                    errorFixSuggestion.updatedFiles.joinToString { it.path }
                                }",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = MahiColors.NeonGreen
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onApplyErrorFix(false) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Apply Fixes")
                                }
                                Button(
                                    onClick = { onApplyErrorFix(true) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = MahiColors.NeonGreen, contentColor = Color(0xFF041208))
                                ) {
                                    Text("Fix & Rebuild", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewProjectDialog) {
        NewProjectDialog(
            onDismiss = { showNewProjectDialog = false },
            onCreate = { name, lang ->
                onCreateNewProject(name, lang)
                generatorLang = lang
                showNewProjectDialog = false
            }
        )
    }

    if (showOpenProjectsDialog) {
        OpenProjectDialog(
            projects = savedProjects,
            onDismiss = { showOpenProjectsDialog = false },
            onOpen = {
                onOpenProject(it)
                showOpenProjectsDialog = false
            },
            onDelete = onDeleteSavedProject
        )
    }

    if (showHistoryDialog) {
        BuildHistoryDialog(
            history = buildHistory,
            onDismiss = { showHistoryDialog = false }
        )
    }

    if (showBackendDialog) {
        BackendConfigDialog(
            currentUrl = backendUrl,
            backendStatus = backendStatus,
            onDismiss = { showBackendDialog = false },
            onSave = { newUrl ->
                onSaveBackendUrl(newUrl)
            },
            onRefresh = onRefreshBackendStatus
        )
    }

    if (showCreateFileDialog) {
        SingleTextPromptDialog(
            title = "Create New File",
            label = "Relative Path (e.g. app/src/main/java/com/mahiai/Helper.kt)",
            initialValue = "",
            confirmLabel = "Create",
            onDismiss = { showCreateFileDialog = false },
            onConfirm = {
                onCreateFile(it)
                showCreateFileDialog = false
            }
        )
    }

    if (showRenameFileDialog && activeFile != null) {
        SingleTextPromptDialog(
            title = "Rename File",
            label = "New Relative Path",
            initialValue = activeFile.path,
            confirmLabel = "Rename",
            onDismiss = { showRenameFileDialog = false },
            onConfirm = {
                onRenameFile(activeFile.path, it)
                showRenameFileDialog = false
            }
        )
    }

    if (showWebPreviewDialog) {
        WebProjectPreviewDialog(
            files = activeProject.files,
            onDismiss = { showWebPreviewDialog = false }
        )
    }
}

@Composable
private fun ProjectActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MahiColors.SurfaceElevated,
        modifier = Modifier
            .border(1.dp, MahiColors.BorderHairline, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = MahiColors.CyanHolo, modifier = Modifier.size(15.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
    }
}

@Composable
private fun NewProjectDialog(
    onDismiss: () -> Unit,
    onCreate: (String, CodeLanguage) -> Unit
) {
    var name by remember { mutableStateOf("MyMahiApp") }
    var lang by remember { mutableStateOf(CodeLanguage.KOTLIN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Project", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Primary Language", fontSize = 12.sp, color = MahiColors.CyanHolo)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CodeLanguage.entries) { opt ->
                        FilterChip(
                            selected = opt == lang,
                            onClick = { lang = opt },
                            label = { Text(opt.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, lang) },
                colors = ButtonDefaults.buttonColors(containerColor = MahiColors.RoyalPurple)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun OpenProjectDialog(
    projects: List<BuilderProject>,
    onDismiss: () -> Unit,
    onOpen: (BuilderProject) -> Unit,
    onDelete: (String) -> Unit
) {
    val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saved Projects (${projects.size})") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (projects.isEmpty()) {
                    Text("No saved projects yet. Tap Save or Generate a project first.")
                } else {
                    projects.forEach { proj ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MahiColors.SurfaceElevated)
                                .clickable { onOpen(proj) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(
                                    "${proj.primaryLanguage.label} · ${proj.files.size} files · ${fmt.format(Date(proj.updatedAtMillis))}",
                                    fontSize = 11.sp,
                                    color = MahiColors.TextSecondary
                                )
                            }
                            IconButton(onClick = { onDelete(proj.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MahiColors.ErrorRose)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun BuildHistoryDialog(
    history: List<BuilderHistoryEntry>,
    onDismiss: () -> Unit
) {
    val fmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Build History") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (history.isEmpty()) {
                    Text("No builds recorded yet.")
                } else {
                    history.forEach { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MahiColors.SurfaceElevated)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${entry.projectName} (${entry.targetType.label})", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                Text(
                                    entry.status.name,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (entry.status) {
                                        BuilderBuildStatus.SUCCEEDED -> MahiColors.NeonGreen
                                        BuilderBuildStatus.FAILED -> MahiColors.ErrorRose
                                        else -> MahiColors.WarningAmber
                                    }
                                )
                            }
                            Text(entry.summary, fontSize = 11.sp, color = MahiColors.TextSecondary)
                            Text(fmt.format(Date(entry.timestampMillis)), fontSize = 10.sp, color = MahiColors.CyanHolo)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun BackendConfigDialog(
    currentUrl: String,
    backendStatus: BuilderBackendStatus,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onRefresh: () -> Unit
) {
    var draftUrl by remember(currentUrl) { mutableStateOf(currentUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cloud Android Build Backend") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the HTTPS URL of your MAHI AI Express server connected to the isolated Android SDK + Gradle Cloud Build Worker (no secrets stored inside the APK).",
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = draftUrl,
                    onValueChange = { draftUrl = it },
                    label = { Text("Backend Base URL") },
                    placeholder = { Text("https://your-mahi-builder.example.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Status: ${if (backendStatus.configured) "Configured (${backendStatus.mode})" else "Not Configured"}\n${backendStatus.setupHint}",
                    fontSize = 11.sp,
                    color = if (backendStatus.configured) MahiColors.NeonGreen else MahiColors.WarningAmber
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(draftUrl)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MahiColors.RoyalPurple)
            ) {
                Text("Save & Check")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onRefresh) { Text("Recheck") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@Composable
private fun SingleTextPromptDialog(
    title: String,
    label: String,
    initialValue: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { if (value.isNotBlank()) onConfirm(value) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebProjectPreviewDialog(
    files: List<BuilderProjectFile>,
    onDismiss: () -> Unit
) {
    val assembledHtml = remember(files) {
        val html = files.firstOrNull { it.path.endsWith(".html", ignoreCase = true) }?.content
            ?: "<html><body><p>No index.html found</p></body></html>"
        val css = files.filter { it.path.endsWith(".css", ignoreCase = true) }
            .joinToString("\n") { it.content }
        val js = files.filter { it.path.endsWith(".js", ignoreCase = true) }
            .joinToString("\n") { it.content }
        html
            .replace("</head>", "<style>$css</style></head>", ignoreCase = true)
            .replace("</body>", "<script>$js</script></body>", ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sandboxed Web Preview") },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, MahiColors.CyanHolo.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            @Suppress("DEPRECATION")
                            settings.allowFileAccessFromFileURLs = false
                            @Suppress("DEPRECATION")
                            settings.allowUniversalAccessFromFileURLs = false
                            loadDataWithBaseURL(null, assembledHtml, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL(null, assembledHtml, "text/html", "UTF-8", null)
                    }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
