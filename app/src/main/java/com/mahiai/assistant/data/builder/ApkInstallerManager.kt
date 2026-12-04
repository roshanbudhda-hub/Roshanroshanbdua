package com.mahiai.assistant.data.builder

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import com.mahiai.assistant.domain.model.BuilderProject
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class SavedArtifactPaths(
    val downloadsDisplayPath: String,
    val privateFilePath: String
)

/**
 * Handles saving built APK/AAB/ZIP files to public Downloads and invoking Android's official
 * FileProvider + ACTION_VIEW package installer flow with REQUEST_INSTALL_PACKAGES checks.
 */
class ApkInstallerManager(private val context: Context) {

    fun sanitizeFileName(raw: String, fallback: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
        return cleaned.ifBlank { fallback }
    }

    fun saveArtifactToDownloadsAndCache(
        bytes: ByteArray,
        fileName: String,
        mimeType: String
    ): Result<SavedArtifactPaths> = runCatching {
        val safeName = sanitizeFileName(fileName, "mahi-app-debug.apk")
        val privateDir = File(context.filesDir, "builder_apks").apply { mkdirs() }
        val privateFile = File(privateDir, safeName)
        FileOutputStream(privateFile).use { it.write(bytes) }

        val displayPath = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MAHI-AI")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create Downloads entry via MediaStore.")
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            } ?: error("Unable to write to Downloads folder.")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Downloads/MAHI-AI/$safeName"
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "MAHI-AI"
            ).apply { mkdirs() }
            val publicFile = File(downloadsDir, safeName)
            FileOutputStream(publicFile).use { it.write(bytes) }
            publicFile.absolutePath
        }

        SavedArtifactPaths(
            downloadsDisplayPath = displayPath,
            privateFilePath = privateFile.absolutePath
        )
    }

    fun exportProjectAsZip(project: BuilderProject): Result<SavedArtifactPaths> = runCatching {
        val zipName = sanitizeFileName("${project.name}-source.zip", "mahi-project.zip")
        val zipDir = File(context.filesDir, "builder_zips").apply { mkdirs() }
        val zipFile = File(zipDir, zipName)

        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            project.files.forEach { file ->
                val cleanEntry = file.path.trimStart('/').replace("..", "")
                if (cleanEntry.isNotEmpty()) {
                    zos.putNextEntry(ZipEntry(cleanEntry))
                    zos.write(file.content.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            }
        }

        val bytes = zipFile.readBytes()
        saveArtifactToDownloadsAndCache(
            bytes = bytes,
            fileName = zipName,
            mimeType = "application/zip"
        ).getOrThrow()
    }

    fun canRequestPackageInstalls(): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun createInstallUnknownAppsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun launchOfficialPackageInstaller(apkFilePath: String): Result<Unit> = runCatching {
        val file = File(apkFilePath)
        require(file.exists() && file.length() > 0) { "Downloaded APK file is missing." }

        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }
}
