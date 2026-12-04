import crypto from 'crypto';
import fs from 'fs';
import path from 'path';
import { execFile, spawn } from 'child_process';
import { promisify } from 'util';
import { GoogleGenAI, Type } from '@google/genai';

const execFileAsync = promisify(execFile);

export type BuilderTargetType = 'apk' | 'aab';
export type BuilderLanguage = 'kotlin' | 'java' | 'html' | 'css' | 'javascript' | 'python';

export interface BuilderProjectFile {
  path: string;
  content: string;
  language: string;
}

export interface GeneratedProjectPayload {
  projectName: string;
  packageName: string;
  language: BuilderLanguage;
  summary: string;
  files: BuilderProjectFile[];
}

export interface ErrorFixPayload {
  explanation: string;
  rootCause: string;
  updatedFiles: BuilderProjectFile[];
}

export interface BuilderStatusSummary {
  configured: boolean;
  mode: 'remote-worker' | 'local-sdk' | 'unconfigured';
  workerUrlConfigured: boolean;
  localGradleAvailable: boolean;
  localAndroidSdkAvailable: boolean;
  supportedTargets: BuilderTargetType[];
  setupHint: string;
}

export interface BuildJobRecord {
  buildId: string;
  projectName: string;
  targetType: BuilderTargetType;
  status: 'QUEUED' | 'COMPILING' | 'SUCCEEDED' | 'FAILED';
  progress: number;
  logs: string[];
  errors: string[];
  artifactPath?: string;
  artifactFileName?: string;
  artifactSizeBytes?: number;
  createdAt: number;
  updatedAt: number;
  mode: 'remote-worker' | 'local-sdk';
  remoteBuildId?: string;
}

const MAX_FILES = 80;
const MAX_TOTAL_BYTES = 2 * 1024 * 1024;
const MAX_SINGLE_FILE_BYTES = 256 * 1024;
const BUILD_TIMEOUT_MS = 4 * 60 * 1000;

const ALLOWED_TEXT_EXTENSIONS = new Set([
  '.kt',
  '.kts',
  '.java',
  '.xml',
  '.json',
  '.properties',
  '.pro',
  '.toml',
  '.gradle',
  '.html',
  '.htm',
  '.css',
  '.js',
  '.mjs',
  '.py',
  '.txt',
  '.md',
  '.svg',
]);

const ALLOWED_EXACT_FILENAMES = new Set(['gradlew', 'proguard-rules.pro']);

const localJobs = new Map<string, BuildJobRecord>();

export function sanitizeDownloadFilename(raw: string, fallback: string): string {
  const cleaned = raw.replace(/[^a-zA-Z0-9._-]/g, '_').replace(/_{2,}/g, '_').slice(0, 80);
  return cleaned || fallback;
}

export function isValidBuildId(buildId: string): boolean {
  return /^[a-zA-Z0-9_-]{8,64}$/.test(buildId);
}

export function normalizeProjectFilePath(rawPath: string): { ok: true; value: string } | { ok: false; error: string } {
  if (typeof rawPath !== 'string') {
    return { ok: false, error: 'File path must be a string.' };
  }
  const trimmed = rawPath.trim();
  if (!trimmed || trimmed.length > 180) {
    return { ok: false, error: 'File path must be between 1 and 180 characters.' };
  }
  if (trimmed.includes('\0') || trimmed.includes('\\') || trimmed.startsWith('/')) {
    return { ok: false, error: `Invalid file path "${trimmed}". Must be a clean relative POSIX path.` };
  }
  if (/[\x00-\x1f\x7f]/.test(trimmed)) {
    return { ok: false, error: `Control characters are not allowed in path "${trimmed}".` };
  }
  const segments = trimmed.split('/').filter(Boolean);
  if (segments.length === 0 || segments.some((s) => s === '.' || s === '..')) {
    return { ok: false, error: `Path traversal segment is forbidden in "${trimmed}".` };
  }
  const normalized = segments.join('/');
  const baseName = segments[segments.length - 1];
  const ext = path.posix.extname(baseName).toLowerCase();
  if (!ALLOWED_EXACT_FILENAMES.has(baseName) && !ALLOWED_TEXT_EXTENSIONS.has(ext)) {
    return {
      ok: false,
      error: `Disallowed file extension in "${normalized}". Allowed source/config extensions only.`,
    };
  }
  return { ok: true, value: normalized };
}

export function validateProjectFiles(
  inputFiles: unknown
): { ok: true; files: BuilderProjectFile[] } | { ok: false; error: string } {
  if (!Array.isArray(inputFiles) || inputFiles.length === 0) {
    return { ok: false, error: 'At least one project file is required.' };
  }
  if (inputFiles.length > MAX_FILES) {
    return { ok: false, error: `Too many files (${inputFiles.length}). Maximum allowed is ${MAX_FILES}.` };
  }

  const seenPaths = new Set<string>();
  let totalBytes = 0;
  const validated: BuilderProjectFile[] = [];

  for (const item of inputFiles) {
    if (!item || typeof item !== 'object') {
      return { ok: false, error: 'Invalid file entry in project payload.' };
    }
    const rawPath = (item as { path?: unknown }).path;
    const rawContent = (item as { content?: unknown }).content;
    const rawLang = (item as { language?: unknown }).language;

    const pathCheck = normalizeProjectFilePath(typeof rawPath === 'string' ? rawPath : '');
    if (!pathCheck.ok) {
      return pathCheck;
    }
    if (seenPaths.has(pathCheck.value)) {
      return { ok: false, error: `Duplicate file path "${pathCheck.value}".` };
    }
    if (typeof rawContent !== 'string') {
      return { ok: false, error: `Content for "${pathCheck.value}" must be a UTF-8 string.` };
    }
    const byteLen = Buffer.byteLength(rawContent, 'utf8');
    if (byteLen > MAX_SINGLE_FILE_BYTES) {
      return {
        ok: false,
        error: `File "${pathCheck.value}" exceeds ${MAX_SINGLE_FILE_BYTES / 1024} KB limit.`,
      };
    }
    totalBytes += byteLen;
    if (totalBytes > MAX_TOTAL_BYTES) {
      return { ok: false, error: `Total project payload exceeds ${MAX_TOTAL_BYTES / 1024} KB limit.` };
    }

    seenPaths.add(pathCheck.value);
    validated.push({
      path: pathCheck.value,
      content: rawContent,
      language: typeof rawLang === 'string' && rawLang.trim() ? rawLang.trim().slice(0, 24) : inferLanguageFromPath(pathCheck.value),
    });
  }

  return { ok: true, files: validated };
}

export function inferLanguageFromPath(filePath: string): string {
  const lower = filePath.toLowerCase();
  if (lower.endsWith('.kt') || lower.endsWith('.kts')) return 'kotlin';
  if (lower.endsWith('.java')) return 'java';
  if (lower.endsWith('.html') || lower.endsWith('.htm')) return 'html';
  if (lower.endsWith('.css')) return 'css';
  if (lower.endsWith('.js') || lower.endsWith('.mjs')) return 'javascript';
  if (lower.endsWith('.py')) return 'python';
  if (lower.endsWith('.xml')) return 'xml';
  if (lower.endsWith('.json')) return 'json';
  if (lower.endsWith('.toml')) return 'toml';
  if (lower.endsWith('.properties')) return 'properties';
  if (lower.endsWith('.md')) return 'markdown';
  return 'text';
}

function validateSafeWorkerUrl(rawUrl: string | undefined): string | null {
  if (!rawUrl || !rawUrl.trim()) return null;
  try {
    const parsed = new URL(rawUrl.trim());
    if (parsed.protocol !== 'https:' && parsed.protocol !== 'http:') {
      return null;
    }
    const host = parsed.hostname.toLowerCase();
    // Block cloud metadata IP (SSRF protection)
    if (host === '169.254.169.254' || host.startsWith('169.254.')) {
      return null;
    }
    return parsed.toString().replace(/\/+$/, '');
  } catch {
    return null;
  }
}

async function detectLocalAndroidToolchain(): Promise<{ gradle: boolean; androidSdk: boolean }> {
  const androidHome = process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT || '';
  const hasSdkDir = Boolean(androidHome && fs.existsSync(androidHome));
  let hasGradle = false;
  try {
    await execFileAsync('which', ['gradle'], { timeout: 1500 });
    hasGradle = true;
  } catch {
    hasGradle = false;
  }
  return { gradle: hasGradle, androidSdk: hasSdkDir };
}

export async function getBuilderStatus(): Promise<BuilderStatusSummary> {
  const workerUrl = validateSafeWorkerUrl(process.env.ANDROID_BUILD_WORKER_URL);
  const local = await detectLocalAndroidToolchain();

  if (workerUrl) {
    return {
      configured: true,
      mode: 'remote-worker',
      workerUrlConfigured: true,
      localGradleAvailable: local.gradle,
      localAndroidSdkAvailable: local.androidSdk,
      supportedTargets: ['apk', 'aab'],
      setupHint: `Connected to isolated Cloud Android Build Worker (${new URL(workerUrl).origin}).`,
    };
  }

  if (local.gradle && local.androidSdk) {
    return {
      configured: true,
      mode: 'local-sdk',
      workerUrlConfigured: false,
      localGradleAvailable: true,
      localAndroidSdkAvailable: true,
      supportedTargets: ['apk', 'aab'],
      setupHint: 'Local Gradle + Android SDK toolchain detected on server.',
    };
  }

  return {
    configured: false,
    mode: 'unconfigured',
    workerUrlConfigured: false,
    localGradleAvailable: local.gradle,
    localAndroidSdkAvailable: local.androidSdk,
    supportedTargets: ['apk', 'aab'],
    setupHint:
      'No Cloud Android Build Worker or local Android SDK is configured yet. Deploy cloud-build-worker/Dockerfile on Cloud Run or a Linux VM with Android SDK 35 + Gradle, then set ANDROID_BUILD_WORKER_URL and ANDROID_BUILD_WORKER_SECRET in AI Studio Secrets.',
  };
}

function getBuildBaseFiles(projectName: string, packageName: string): BuilderProjectFile[] {
  const cleanName = projectName.replace(/[^a-zA-Z0-9 ]/g, '').trim() || 'MahiGeneratedApp';
  const cleanPkg = /^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$/.test(packageName)
    ? packageName
    : 'com.mahiai.generatedapp';
  const pkgPath = cleanPkg.replace(/\./g, '/');

  return [
    {
      path: 'settings.gradle.kts',
      language: 'kotlin',
      content: `pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "${cleanName}"
include(":app")
`,
    },
    {
      path: 'build.gradle.kts',
      language: 'kotlin',
      content: `plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
}
`,
    },
    {
      path: 'gradle.properties',
      language: 'properties',
      content: `org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
`,
    },
    {
      path: 'app/build.gradle.kts',
      language: 'kotlin',
      content: `plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "${cleanPkg}"
    compileSdk = 35

    defaultConfig {
        applicationId = "${cleanPkg}"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
}
`,
    },
    {
      path: 'app/src/main/AndroidManifest.xml',
      language: 'xml',
      content: `<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application
        android:label="${cleanName}"
        android:theme="@android:style/Theme.Material.NoActionBar">
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
`,
    },
    {
      path: `app/src/main/java/${pkgPath}/MainActivity.kt`,
      language: 'kotlin',
      content: `package ${cleanPkg}

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF05070E)) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                        Text("${cleanName}", color = Color(0xFF39FF14))
                    }
                }
            }
        }
    }
}
`,
    },
  ];
}

export async function generateProjectWithGemini(
  ai: GoogleGenAI,
  prompt: string,
  language: BuilderLanguage,
  userLanguage: string
): Promise<GeneratedProjectPayload> {
  const langRule =
    userLanguage === 'ne'
      ? 'Write the summary field in Nepali.'
      : userLanguage === 'hi'
        ? 'Write the summary field in Hindi.'
        : 'Write the summary field concisely in English.';

  const targetGuidance =
    language === 'kotlin'
      ? `Generate a complete multi-file Native Android Kotlin + Jetpack Compose project (AGP 8.7.3, Kotlin 2.0.21, compileSdk 35, minSdk 26) ready for Gradle assemblyDebug. MUST include settings.gradle.kts, build.gradle.kts, gradle.properties, app/build.gradle.kts, app/src/main/AndroidManifest.xml, and Kotlin source files under app/src/main/java/...`
      : language === 'java'
        ? `Generate a complete multi-file Android Java project (with settings.gradle.kts, build.gradle.kts, app/build.gradle.kts, app/src/main/AndroidManifest.xml, and Java Activity/helper classes under app/src/main/java/...).`
        : language === 'html' || language === 'css' || language === 'javascript'
          ? `Generate a complete multi-file responsive web application with index.html, styles.css, and app.js (plus any modular JS files needed) that renders cleanly inside a sandboxed WebView or iframe preview.`
          : `Generate a clean, complete multi-file Python application with main.py, modules, requirements.txt, and README.md.`;

  const response = await ai.models.generateContent({
    model: 'gemini-4-hydrogen',
    contents: `Create a complete multi-file ${language.toUpperCase()} project for: "${prompt.slice(0, 2000)}"`,
    config: {
      systemInstruction: `You are MAHI AI APK BUILDER, an expert software architect. ${targetGuidance} ${langRule} Produce valid, compilable, idiomatic code with no placeholders or TODO stubs. Every file path must be a clean relative POSIX path without '..'.`,
      responseMimeType: 'application/json',
      responseSchema: {
        type: Type.OBJECT,
        properties: {
          projectName: { type: Type.STRING },
          packageName: { type: Type.STRING },
          summary: { type: Type.STRING },
          files: {
            type: Type.ARRAY,
            items: {
              type: Type.OBJECT,
              properties: {
                path: { type: Type.STRING },
                language: { type: Type.STRING },
                content: { type: Type.STRING },
              },
              required: ['path', 'language', 'content'],
            },
          },
        },
        required: ['projectName', 'packageName', 'summary', 'files'],
      },
    },
  });

  const rawText = response.text?.trim();
  if (!rawText) {
    throw new Error('Gemini returned an empty project response.');
  }
  const parsed = JSON.parse(rawText) as {
    projectName?: string;
    packageName?: string;
    summary?: string;
    files?: Array<{ path?: string; language?: string; content?: string }>;
  };

  const projectName = (parsed.projectName || 'MahiGeneratedApp').trim().slice(0, 60);
  const packageName = (parsed.packageName || 'com.mahiai.generatedapp').trim().slice(0, 80);
  const summary = (parsed.summary || 'Generated project files.').trim().slice(0, 600);

  const rawFiles = Array.isArray(parsed.files) ? parsed.files : [];
  const validFiles: BuilderProjectFile[] = [];
  const seen = new Set<string>();

  for (const f of rawFiles) {
    const check = normalizeProjectFilePath(f.path || '');
    if (check.ok && typeof f.content === 'string' && !seen.has(check.value)) {
      seen.add(check.value);
      validFiles.push({
        path: check.value,
        language: f.language?.trim() || inferLanguageFromPath(check.value),
        content: f.content,
      });
    }
  }

  if (validFiles.length === 0) {
    if (language === 'kotlin' || language === 'java') {
      return {
        projectName,
        packageName,
        language,
        summary,
        files: getBuildBaseFiles(projectName, packageName),
      };
    }
    throw new Error('Gemini generated zero valid source files.');
  }

  // Ensure Gradle wrapper/manifest essentials exist for Android Kotlin/Java projects
  if (language === 'kotlin' || language === 'java') {
    const scaffold = getBuildBaseFiles(projectName, packageName);
    for (const base of scaffold) {
      if (!seen.has(base.path) && !base.path.endsWith('MainActivity.kt')) {
        validFiles.push(base);
        seen.add(base.path);
      }
    }
  }

  return {
    projectName,
    packageName,
    language,
    summary,
    files: validFiles,
  };
}

export async function fixBuildErrorsWithGemini(
  ai: GoogleGenAI,
  files: BuilderProjectFile[],
  buildLogs: string,
  targetType: BuilderTargetType
): Promise<ErrorFixPayload> {
  const fileContext = files
    .slice(0, 25)
    .map((f) => `=== FILE: ${f.path} ===\n${f.content.slice(0, 12000)}`)
    .join('\n\n');

  const response = await ai.models.generateContent({
    model: 'gemini-4-hydrogen',
    contents: `Analyze these Gradle/compiler build logs for target ${targetType.toUpperCase()} and return the exact fixed files.\n\nBUILD LOGS:\n${buildLogs.slice(0, 12000)}\n\nPROJECT FILES:\n${fileContext}`,
    config: {
      systemInstruction:
        'You are MAHI AI Build Doctor. Identify the exact compilation or Gradle configuration error, explain it clearly, and provide complete corrected contents ONLY for the files that need changes. Keep paths identical to the existing project.',
      responseMimeType: 'application/json',
      responseSchema: {
        type: Type.OBJECT,
        properties: {
          rootCause: { type: Type.STRING },
          explanation: { type: Type.STRING },
          updatedFiles: {
            type: Type.ARRAY,
            items: {
              type: Type.OBJECT,
              properties: {
                path: { type: Type.STRING },
                language: { type: Type.STRING },
                content: { type: Type.STRING },
              },
              required: ['path', 'language', 'content'],
            },
          },
        },
        required: ['rootCause', 'explanation', 'updatedFiles'],
      },
    },
  });

  const rawText = response.text?.trim();
  if (!rawText) {
    throw new Error('Gemini returned an empty fix analysis.');
  }
  const parsed = JSON.parse(rawText) as {
    rootCause?: string;
    explanation?: string;
    updatedFiles?: Array<{ path?: string; language?: string; content?: string }>;
  };

  const safeUpdated: BuilderProjectFile[] = [];
  for (const uf of parsed.updatedFiles || []) {
    const check = normalizeProjectFilePath(uf.path || '');
    if (check.ok && typeof uf.content === 'string') {
      safeUpdated.push({
        path: check.value,
        language: uf.language?.trim() || inferLanguageFromPath(check.value),
        content: uf.content,
      });
    }
  }

  return {
    rootCause: (parsed.rootCause || 'Build error analyzed.').trim(),
    explanation: (parsed.explanation || 'Review the suggested file patches below.').trim(),
    updatedFiles: safeUpdated,
  };
}

function workerAuthHeaders(): Record<string, string> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
  };
  const secret = process.env.ANDROID_BUILD_WORKER_SECRET?.trim();
  if (secret) {
    headers['Authorization'] = `Bearer ${secret}`;
  }
  return headers;
}

export async function startCloudBuildJob(
  projectName: string,
  targetType: BuilderTargetType,
  files: BuilderProjectFile[]
): Promise<BuildJobRecord> {
  const status = await getBuilderStatus();
  if (!status.configured) {
    throw new Error(status.setupHint);
  }

  const buildId = `mahi_${crypto.randomBytes(8).toString('hex')}`;
  const now = Date.now();

  if (status.mode === 'remote-worker') {
    const workerUrl = validateSafeWorkerUrl(process.env.ANDROID_BUILD_WORKER_URL)!;
    const response = await fetch(`${workerUrl}/builds`, {
      method: 'POST',
      headers: workerAuthHeaders(),
      body: JSON.stringify({
        projectName: sanitizeDownloadFilename(projectName, 'MahiApp'),
        targetType,
        files,
      }),
    });
    const data = (await response.json()) as {
      buildId?: string;
      status?: BuildJobRecord['status'];
      progress?: number;
      logs?: string[];
      errors?: string[];
      error?: string;
    };
    if (!response.ok || !data.buildId) {
      throw new Error(data.error || `Cloud build worker rejected job (${response.status}).`);
    }

    const job: BuildJobRecord = {
      buildId,
      remoteBuildId: data.buildId,
      projectName,
      targetType,
      status: data.status || 'QUEUED',
      progress: data.progress ?? 15,
      logs: data.logs || [`[${new Date(now).toISOString()}] Uploaded ${files.length} files to isolated Cloud Build Worker.`],
      errors: data.errors || [],
      createdAt: now,
      updatedAt: now,
      mode: 'remote-worker',
    };
    localJobs.set(buildId, job);
    return job;
  }

  // Local isolated Gradle workspace mode (only active when JDK/Gradle/Android SDK actually exist on server)
  const workspaceRoot = path.resolve('/tmp', 'mahi_gradle_builds');
  fs.mkdirSync(workspaceRoot, { recursive: true });
  const jobDir = path.resolve(workspaceRoot, buildId);
  fs.mkdirSync(jobDir, { recursive: true });

  for (const file of files) {
    const dest = path.resolve(jobDir, file.path);
    if (!dest.startsWith(jobDir + path.sep)) {
      throw new Error(`Containment violation for "${file.path}".`);
    }
    fs.mkdirSync(path.dirname(dest), { recursive: true });
    fs.writeFileSync(dest, file.content, 'utf8');
  }

  const job: BuildJobRecord = {
    buildId,
    projectName,
    targetType,
    status: 'COMPILING',
    progress: 25,
    logs: [
      `[${new Date(now).toISOString()}] Workspace isolated at ${jobDir}`,
      `Running gradle ${targetType === 'aab' ? 'bundleRelease' : 'assembleDebug'} --no-daemon...`,
    ],
    errors: [],
    createdAt: now,
    updatedAt: now,
    mode: 'local-sdk',
  };
  localJobs.set(buildId, job);

  const task = targetType === 'aab' ? 'bundleRelease' : 'assembleDebug';
  const child = spawn('gradle', [task, '--no-daemon', '--console=plain'], {
    cwd: jobDir,
    shell: false,
    env: {
      ...process.env,
      GRADLE_USER_HOME: path.resolve(jobDir, '.gradle-home'),
    },
  });

  const timeoutHandle = setTimeout(() => {
    child.kill('SIGKILL');
    job.status = 'FAILED';
    job.errors.push('Gradle build exceeded 4-minute isolation timeout.');
    job.updatedAt = Date.now();
  }, BUILD_TIMEOUT_MS);

  child.stdout.on('data', (chunk: Buffer) => {
    const lines = chunk.toString('utf8').split(/\r?\n/).filter(Boolean);
    job.logs.push(...lines);
    if (job.logs.length > 400) job.logs = job.logs.slice(-400);
    job.progress = Math.min(90, job.progress + 5);
    job.updatedAt = Date.now();
  });

  child.stderr.on('data', (chunk: Buffer) => {
    const lines = chunk.toString('utf8').split(/\r?\n/).filter(Boolean);
    job.logs.push(...lines);
    for (const line of lines) {
      if (/\berror\b|FAILURE:|Exception:/i.test(line)) {
        job.errors.push(line);
      }
    }
    job.updatedAt = Date.now();
  });

  child.on('close', (code) => {
    clearTimeout(timeoutHandle);
    job.updatedAt = Date.now();
    if (code === 0) {
      const candidatePath =
        targetType === 'aab'
          ? path.resolve(jobDir, 'app/build/outputs/bundle/release/app-release.aab')
          : path.resolve(jobDir, 'app/build/outputs/apk/debug/app-debug.apk');
      if (fs.existsSync(candidatePath)) {
        const stat = fs.statSync(candidatePath);
        job.status = 'SUCCEEDED';
        job.progress = 100;
        job.artifactPath = candidatePath;
        job.artifactSizeBytes = stat.size;
        job.artifactFileName = sanitizeDownloadFilename(
          `${projectName}-${targetType === 'aab' ? 'release.aab' : 'debug.apk'}`,
          `app.${targetType}`
        );
        job.logs.push(`BUILD SUCCEEDED (${stat.size} bytes)`);
      } else {
        job.status = 'FAILED';
        job.errors.push(`Gradle exited 0 but expected ${targetType.toUpperCase()} artifact was not found.`);
      }
    } else {
      job.status = 'FAILED';
      job.progress = 100;
      if (job.errors.length === 0) {
        job.errors.push(`Gradle failed with exit code ${code ?? -1}. Inspect build logs above.`);
      }
    }
  });

  return job;
}

export async function getCloudBuildJob(buildId: string): Promise<BuildJobRecord | null> {
  if (!isValidBuildId(buildId)) return null;
  const job = localJobs.get(buildId);
  if (!job) return null;

  if (job.mode === 'remote-worker' && job.remoteBuildId) {
    const workerUrl = validateSafeWorkerUrl(process.env.ANDROID_BUILD_WORKER_URL);
    if (workerUrl) {
      const res = await fetch(`${workerUrl}/builds/${encodeURIComponent(job.remoteBuildId)}`, {
        headers: workerAuthHeaders(),
      });
      if (res.ok) {
        const remote = (await res.json()) as {
          status: BuildJobRecord['status'];
          progress: number;
          logs: string[];
          errors: string[];
          artifactFileName?: string;
          artifactSizeBytes?: number;
        };
        job.status = remote.status;
        job.progress = remote.progress;
        job.logs = remote.logs || job.logs;
        job.errors = remote.errors || [];
        job.artifactFileName = remote.artifactFileName || job.artifactFileName;
        job.artifactSizeBytes = remote.artifactSizeBytes;
        job.updatedAt = Date.now();
      }
    }
  }
  return job;
}

export async function fetchBuildArtifactStream(
  buildId: string
): Promise<
  | { kind: 'file'; filePath: string; fileName: string }
  | { kind: 'remote'; response: Response; fileName: string }
  | null
> {
  const job = await getCloudBuildJob(buildId);
  if (!job || job.status !== 'SUCCEEDED') return null;

  const fallbackName = sanitizeDownloadFilename(
    `${job.projectName}-${job.targetType === 'aab' ? 'release.aab' : 'debug.apk'}`,
    `mahi-app.${job.targetType}`
  );
  const fileName = sanitizeDownloadFilename(job.artifactFileName || fallbackName, fallbackName);

  if (job.mode === 'local-sdk' && job.artifactPath && fs.existsSync(job.artifactPath)) {
    return { kind: 'file', filePath: job.artifactPath, fileName };
  }

  if (job.mode === 'remote-worker' && job.remoteBuildId) {
    const workerUrl = validateSafeWorkerUrl(process.env.ANDROID_BUILD_WORKER_URL);
    if (!workerUrl) return null;
    const response = await fetch(
      `${workerUrl}/builds/${encodeURIComponent(job.remoteBuildId)}/artifact`,
      { headers: workerAuthHeaders() }
    );
    if (!response.ok) return null;
    return { kind: 'remote', response, fileName };
  }

  return null;
}
