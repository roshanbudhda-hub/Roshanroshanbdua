package com.mahiai.assistant.domain.model

enum class BuilderTargetType(val wireValue: String, val label: String) {
    APK("apk", "APK"),
    AAB("aab", "AAB")
}

enum class BuilderBuildStatus {
    IDLE,
    UPLOADING,
    QUEUED,
    COMPILING,
    SUCCEEDED,
    FAILED,
    NOT_CONFIGURED
}

data class BuilderProjectFile(
    val path: String,
    val content: String,
    val language: String
)

data class BuilderProject(
    val id: String,
    val name: String,
    val packageName: String,
    val primaryLanguage: CodeLanguage,
    val summary: String,
    val files: List<BuilderProjectFile>,
    val updatedAtMillis: Long
)

data class BuilderBackendStatus(
    val checked: Boolean = false,
    val configured: Boolean = false,
    val mode: String = "unconfigured",
    val setupHint: String = "Configure your Cloud Android Build Backend URL in Builder Backend Settings."
)

data class BuilderBuildJob(
    val buildId: String = "",
    val projectName: String = "",
    val targetType: BuilderTargetType = BuilderTargetType.APK,
    val status: BuilderBuildStatus = BuilderBuildStatus.IDLE,
    val progress: Int = 0,
    val logs: List<String> = emptyList(),
    val errors: List<String> = emptyList(),
    val artifactFileName: String? = null,
    val artifactSizeBytes: Long? = null,
    val savedDownloadsPath: String? = null,
    val installableApkPath: String? = null
)

data class BuilderErrorFixSuggestion(
    val rootCause: String,
    val explanation: String,
    val updatedFiles: List<BuilderProjectFile>
)

data class BuilderHistoryEntry(
    val id: String,
    val projectName: String,
    val targetType: BuilderTargetType,
    val status: BuilderBuildStatus,
    val summary: String,
    val timestampMillis: Long
)
