package com.mahiai.assistant.data.builder

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.BuilderBackendStatus
import com.mahiai.assistant.domain.model.BuilderBuildJob
import com.mahiai.assistant.domain.model.BuilderBuildStatus
import com.mahiai.assistant.domain.model.BuilderErrorFixSuggestion
import com.mahiai.assistant.domain.model.BuilderProject
import com.mahiai.assistant.domain.model.BuilderProjectFile
import com.mahiai.assistant.domain.model.BuilderTargetType
import com.mahiai.assistant.domain.model.CodeLanguage
import com.mahiai.assistant.domain.model.GeminiModelOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Handles multi-file Gemini AI project generation, build-error fixing (via secure backend or
 * Firebase AI Logic fallback), and isolated Cloud Android Build Backend REST API calls.
 */
class BuilderCloudClient {

    private fun cleanBaseUrl(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        val parsed = runCatching { URL(trimmed) }.getOrNull() ?: return null
        if (parsed.protocol != "https" && parsed.protocol != "http") return null
        return trimmed
    }

    suspend fun checkBackendStatus(backendUrl: String): BuilderBackendStatus =
        withContext(Dispatchers.IO) {
            val base = cleanBaseUrl(backendUrl)
            if (base == null) {
                return@withContext BuilderBackendStatus(
                    checked = true,
                    configured = false,
                    mode = "unconfigured",
                    setupHint = "No Cloud Build Backend URL configured. Deploy server.ts + cloud-build-worker and set the URL in Builder Backend Settings."
                )
            }
            runCatching {
                val json = getJson("$base/api/builder/status")
                BuilderBackendStatus(
                    checked = true,
                    configured = json.optBoolean("configured", false),
                    mode = json.optString("mode", "unconfigured"),
                    setupHint = json.optString("setupHint", "Backend reachable.")
                )
            }.getOrElse { err ->
                BuilderBackendStatus(
                    checked = true,
                    configured = false,
                    mode = "unreachable",
                    setupHint = err.localizedMessage ?: "Unable to connect to Cloud Build Backend."
                )
            }
        }

    suspend fun generateMultiFileProject(
        prompt: String,
        targetLang: CodeLanguage,
        appLanguage: AppLanguage,
        modelOption: GeminiModelOption,
        backendUrl: String
    ): Result<BuilderProject> = withContext(Dispatchers.IO) {
        val base = cleanBaseUrl(backendUrl)
        if (base != null) {
            val remote = runCatching {
                val payload = JSONObject().apply {
                    put("prompt", prompt)
                    put("language", targetLang.fenceKey)
                    put("appLanguage", appLanguage.code)
                }
                val json = postJson("$base/api/builder/generate-project", payload)
                parseGeneratedProject(json, targetLang)
            }
            if (remote.isSuccess) return@withContext remote
        }

        // Direct Firebase AI Logic fallback when no custom backend URL is configured yet
        runCatching {
            val activeModel = if (modelOption.requiresOnline) modelOption.modelId else GeminiModelOption.GEMINI_FLASH.modelId
            val schema = Schema.obj(
                properties = mapOf(
                    "projectName" to Schema.string(),
                    "packageName" to Schema.string(),
                    "summary" to Schema.string(),
                    "files" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "path" to Schema.string(),
                                "language" to Schema.string(),
                                "content" to Schema.string()
                            )
                        )
                    )
                )
            )
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = activeModel,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = schema
                },
                systemInstruction = content {
                    text(
                        "You are MAHI AI APK BUILDER. Generate a complete, compilable multi-file ${targetLang.label} project. " +
                            "For Kotlin/Java Android apps include settings.gradle.kts, build.gradle.kts, app/build.gradle.kts, app/src/main/AndroidManifest.xml, and source files. " +
                            "Use clean relative POSIX paths without '..'."
                    )
                }
            )
            val response = model.generateContent("Build a complete multi-file ${targetLang.label} app for: $prompt")
            val raw = response.text?.trim().orEmpty()
            if (raw.isEmpty()) error("Gemini returned an empty project response.")
            parseGeneratedProject(JSONObject(raw), targetLang)
        }
    }

    suspend fun explainAndFixBuildErrors(
        files: List<BuilderProjectFile>,
        buildLogs: String,
        targetType: BuilderTargetType,
        modelOption: GeminiModelOption,
        backendUrl: String
    ): Result<BuilderErrorFixSuggestion> = withContext(Dispatchers.IO) {
        val base = cleanBaseUrl(backendUrl)
        if (base != null) {
            val remote = runCatching {
                val payload = JSONObject().apply {
                    put("targetType", targetType.wireValue)
                    put("buildLogs", buildLogs)
                    put("files", filesToJsonArray(files))
                }
                val json = postJson("$base/api/builder/fix-errors", payload)
                parseFixSuggestion(json)
            }
            if (remote.isSuccess) return@withContext remote
        }

        runCatching {
            val activeModel = if (modelOption.requiresOnline) modelOption.modelId else GeminiModelOption.GEMINI_FLASH.modelId
            val schema = Schema.obj(
                properties = mapOf(
                    "rootCause" to Schema.string(),
                    "explanation" to Schema.string(),
                    "updatedFiles" to Schema.array(
                        Schema.obj(
                            properties = mapOf(
                                "path" to Schema.string(),
                                "language" to Schema.string(),
                                "content" to Schema.string()
                            )
                        )
                    )
                )
            )
            val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = activeModel,
                generationConfig = generationConfig {
                    responseMimeType = "application/json"
                    responseSchema = schema
                }
            )
            val contextStr = files.take(20).joinToString("\n\n") { f ->
                "=== ${f.path} ===\n${f.content.take(8000)}"
            }
            val resp = model.generateContent(
                "Analyze these Android Gradle build logs (${targetType.label}) and return corrected file contents.\n\nLOGS:\n${buildLogs.take(8000)}\n\nFILES:\n$contextStr"
            )
            val raw = resp.text?.trim().orEmpty()
            if (raw.isEmpty()) error("Empty error analysis from Gemini.")
            parseFixSuggestion(JSONObject(raw))
        }
    }

    suspend fun startCloudBuild(
        project: BuilderProject,
        targetType: BuilderTargetType,
        backendUrl: String
    ): Result<BuilderBuildJob> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBaseUrl(backendUrl)
                ?: error("Cloud Build Backend URL is not set. Configure it in Builder Backend Settings.")
            val payload = JSONObject().apply {
                put("projectName", project.name)
                put("targetType", targetType.wireValue)
                put("files", filesToJsonArray(project.files))
            }
            val conn = (URL("$base/api/builder/build").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = runCatching { JSONObject(body) }.getOrElse { JSONObject() }

            if (code == 503 || json.optString("status") == "NOT_CONFIGURED") {
                return@runCatching BuilderBuildJob(
                    projectName = project.name,
                    targetType = targetType,
                    status = BuilderBuildStatus.NOT_CONFIGURED,
                    progress = 0,
                    logs = listOf(json.optString("error", "Cloud Android Build Worker is not configured on the backend.")),
                    errors = listOf(json.optString("error", "Cloud Build Worker unavailable."))
                )
            }

            if (code !in 200..299) {
                error(json.optString("error", "Build request failed (HTTP $code)."))
            }

            parseJobJson(json.getJSONObject("job"))
        }
    }

    suspend fun pollBuildStatus(
        buildId: String,
        backendUrl: String
    ): Result<BuilderBuildJob> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBaseUrl(backendUrl) ?: error("Cloud Build Backend URL is missing.")
            val json = getJson("$base/api/builder/builds/$buildId")
            parseJobJson(json.getJSONObject("job"))
        }
    }

    suspend fun downloadArtifactBytes(
        buildId: String,
        backendUrl: String
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBaseUrl(backendUrl) ?: error("Cloud Build Backend URL is missing.")
            val conn = (URL("$base/api/builder/builds/$buildId/artifact").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 20_000
                readTimeout = 120_000
            }
            if (conn.responseCode !in 200..299) {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                error("Download failed (${conn.responseCode}): $err")
            }
            conn.inputStream.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }
    }

    private fun getJson(urlStr: String): JSONObject {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 30_000
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) {
            val msg = runCatching { JSONObject(text).optString("error") }.getOrNull()
            error(msg?.takeIf { it.isNotBlank() } ?: "HTTP $code from backend")
        }
        return JSONObject(text)
    }

    private fun postJson(urlStr: String, body: JSONObject): JSONObject {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 90_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (code !in 200..299) {
            val msg = runCatching { JSONObject(text).optString("error") }.getOrNull()
            error(msg?.takeIf { it.isNotBlank() } ?: "HTTP $code from backend")
        }
        return JSONObject(text)
    }

    private fun filesToJsonArray(files: List<BuilderProjectFile>): JSONArray {
        val arr = JSONArray()
        files.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("path", f.path)
                    put("content", f.content)
                    put("language", f.language)
                }
            )
        }
        return arr
    }

    private fun sanitizeRelPath(raw: String): String? {
        val clean = raw.trim()
        if (clean.isEmpty() || clean.startsWith("/") || clean.contains("\\") || clean.contains("\u0000")) {
            return null
        }
        val segs = clean.split("/").filter { it.isNotEmpty() }
        if (segs.isEmpty() || segs.any { it == "." || it == ".." }) return null
        return segs.joinToString("/")
    }

    private fun parseGeneratedProject(json: JSONObject, targetLang: CodeLanguage): BuilderProject {
        val name = json.optString("projectName", "MahiGeneratedApp").ifBlank { "MahiGeneratedApp" }
        val pkg = json.optString("packageName", "com.mahiai.generated").ifBlank { "com.mahiai.generated" }
        val summary = json.optString("summary", "Generated multi-file project.")
        val filesArr = json.optJSONArray("files") ?: JSONArray()
        val list = mutableListOf<BuilderProjectFile>()
        val seen = mutableSetOf<String>()
        for (i in 0 until filesArr.length()) {
            val obj = filesArr.optJSONObject(i) ?: continue
            val path = sanitizeRelPath(obj.optString("path")) ?: continue
            if (seen.add(path)) {
                list += BuilderProjectFile(
                    path = path,
                    content = obj.optString("content"),
                    language = obj.optString("language", targetLang.fenceKey)
                )
            }
        }
        return BuilderProject(
            id = UUID.randomUUID().toString(),
            name = name,
            packageName = pkg,
            primaryLanguage = targetLang,
            summary = summary,
            files = list,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    private fun parseFixSuggestion(json: JSONObject): BuilderErrorFixSuggestion {
        val filesArr = json.optJSONArray("updatedFiles") ?: JSONArray()
        val updated = mutableListOf<BuilderProjectFile>()
        for (i in 0 until filesArr.length()) {
            val obj = filesArr.optJSONObject(i) ?: continue
            val path = sanitizeRelPath(obj.optString("path")) ?: continue
            updated += BuilderProjectFile(
                path = path,
                content = obj.optString("content"),
                language = obj.optString("language", "kotlin")
            )
        }
        return BuilderErrorFixSuggestion(
            rootCause = json.optString("rootCause", "Build error detected."),
            explanation = json.optString("explanation", "Review the updated source files."),
            updatedFiles = updated
        )
    }

    private fun parseJobJson(jobObj: JSONObject): BuilderBuildJob {
        val statusStr = jobObj.optString("status", "QUEUED")
        val status = when (statusStr) {
            "QUEUED" -> BuilderBuildStatus.QUEUED
            "COMPILING" -> BuilderBuildStatus.COMPILING
            "SUCCEEDED" -> BuilderBuildStatus.SUCCEEDED
            "FAILED" -> BuilderBuildStatus.FAILED
            else -> BuilderBuildStatus.QUEUED
        }
        val target = if (jobObj.optString("targetType") == "aab") {
            BuilderTargetType.AAB
        } else {
            BuilderTargetType.APK
        }
        val logsArr = jobObj.optJSONArray("logs") ?: JSONArray()
        val logs = (0 until logsArr.length()).map { logsArr.optString(it) }
        val errorsArr = jobObj.optJSONArray("errors") ?: JSONArray()
        val errors = (0 until errorsArr.length()).map { errorsArr.optString(it) }
        return BuilderBuildJob(
            buildId = jobObj.optString("buildId"),
            projectName = jobObj.optString("projectName"),
            targetType = target,
            status = status,
            progress = jobObj.optInt("progress", 0),
            logs = logs,
            errors = errors,
            artifactFileName = jobObj.optString("artifactFileName").takeIf { it.isNotBlank() },
            artifactSizeBytes = if (jobObj.has("artifactSizeBytes")) jobObj.optLong("artifactSizeBytes") else null
        )
    }
}
