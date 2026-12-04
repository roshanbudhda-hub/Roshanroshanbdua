import JSZip from 'jszip';
import {
  AlertTriangle,
  Archive,
  CheckCircle2,
  ClipboardPaste,
  Cloud,
  Copy,
  Download,
  Edit3,
  Eye,
  FilePlus2,
  FolderOpen,
  Hammer,
  History,
  Pencil,
  Play,
  Plus,
  RefreshCw,
  Save,
  Sparkles,
  Trash2,
  Wrench,
  X,
} from 'lucide-react';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { CodeBlock } from './CodeBlock';

export type BuilderLanguageId = 'kotlin' | 'java' | 'html' | 'css' | 'javascript' | 'python';
export type BuilderTarget = 'apk' | 'aab';

export interface BuilderFileEntry {
  path: string;
  content: string;
  language: string;
}

export interface BuilderProjectRecord {
  id: string;
  name: string;
  packageName: string;
  primaryLanguage: BuilderLanguageId;
  summary: string;
  files: BuilderFileEntry[];
  updatedAt: number;
}

export interface BuildHistoryItem {
  id: string;
  projectName: string;
  targetType: BuilderTarget;
  status: 'SUCCEEDED' | 'FAILED' | 'NOT_CONFIGURED';
  summary: string;
  timestamp: number;
}

interface BackendStatusResponse {
  configured: boolean;
  mode: 'remote-worker' | 'local-sdk' | 'unconfigured';
  setupHint: string;
}

interface BuildJobResponse {
  buildId: string;
  projectName: string;
  targetType: BuilderTarget;
  status: 'QUEUED' | 'COMPILING' | 'SUCCEEDED' | 'FAILED' | 'NOT_CONFIGURED';
  progress: number;
  logs: string[];
  errors: string[];
  artifactFileName?: string;
  artifactSizeBytes?: number;
}

interface ErrorFixResponse {
  rootCause: string;
  explanation: string;
  updatedFiles: BuilderFileEntry[];
}

const STORAGE_PROJECTS_KEY = 'mahi_builder_projects_v1';
const STORAGE_HISTORY_KEY = 'mahi_builder_history_v1';

const LANG_OPTIONS: Array<{ id: BuilderLanguageId; label: string }> = [
  { id: 'kotlin', label: 'Kotlin' },
  { id: 'java', label: 'Java' },
  { id: 'html', label: 'HTML' },
  { id: 'css', label: 'CSS' },
  { id: 'javascript', label: 'JavaScript' },
  { id: 'python', label: 'Python' },
];

function inferLangFromPath(filePath: string): string {
  const lower = filePath.toLowerCase();
  if (lower.endsWith('.kt') || lower.endsWith('.kts')) return 'kotlin';
  if (lower.endsWith('.java')) return 'java';
  if (lower.endsWith('.html') || lower.endsWith('.htm')) return 'html';
  if (lower.endsWith('.css')) return 'css';
  if (lower.endsWith('.js') || lower.endsWith('.mjs')) return 'javascript';
  if (lower.endsWith('.py')) return 'python';
  if (lower.endsWith('.xml')) return 'xml';
  return 'text';
}

function makeStarterProject(name = 'MahiStarterApp', lang: BuilderLanguageId = 'kotlin'): BuilderProjectRecord {
  const cleanName = name.trim() || 'MahiStarterApp';
  const slug = cleanName.toLowerCase().replace(/[^a-z0-9]/g, '') || 'starter';
  const pkg = `com.mahiai.${slug}`;
  const pkgDir = pkg.replace(/\./g, '/');

  if (lang === 'html' || lang === 'css' || lang === 'javascript') {
    return {
      id: `proj_${Date.now()}`,
      name: cleanName,
      packageName: `web.mahiai.${slug}`,
      primaryLanguage: lang,
      summary: 'Interactive HTML/CSS/JavaScript web app with live sandboxed preview.',
      updatedAt: Date.now(),
      files: [
        {
          path: 'index.html',
          language: 'html',
          content: `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <link rel="stylesheet" href="styles.css" />
</head>
<body>
  <main class="hud-card">
    <h1>${cleanName}</h1>
    <p id="status">MAHI AI Web App Ready</p>
    <button onclick="pulse()">Trigger Pulse</button>
  </main>
  <script src="app.js"></script>
</body>
</html>`,
        },
        {
          path: 'styles.css',
          language: 'css',
          content: `body { margin: 0; font-family: system-ui, sans-serif; background: #04060d; color: #f8fafc; display: grid; place-items: center; min-height: 100vh; }
.hud-card { padding: 24px; border-radius: 16px; border: 1px solid #39ff14; background: #0a1022; text-align: center; }
button { background: #7c3aed; color: #fff; border: 0; border-radius: 10px; padding: 10px 18px; font-weight: 600; cursor: pointer; }`,
        },
        {
          path: 'app.js',
          language: 'javascript',
          content: `function pulse() {
  const el = document.getElementById('status');
  el.textContent = 'Pulse triggered at ' + new Date().toLocaleTimeString();
}`,
        },
      ],
    };
  }

  return {
    id: `proj_${Date.now()}`,
    name: cleanName,
    packageName: pkg,
    primaryLanguage: lang,
    summary: 'Starter Kotlin Jetpack Compose project configured for Android SDK 35 (Galaxy A07).',
    updatedAt: Date.now(),
    files: [
      {
        path: 'settings.gradle.kts',
        language: 'kotlin',
        content: `pluginManagement {\n    repositories { google(); mavenCentral(); gradlePluginPortal() }\n}\nrootProject.name = "${cleanName}"\ninclude(":app")\n`,
      },
      {
        path: 'app/build.gradle.kts',
        language: 'kotlin',
        content: `plugins {\n    id("com.android.application")\n    id("org.jetbrains.kotlin.android")\n    id("org.jetbrains.kotlin.plugin.compose")\n}\nandroid {\n    namespace = "${pkg}"\n    compileSdk = 35\n    defaultConfig {\n        applicationId = "${pkg}"\n        minSdk = 26\n        targetSdk = 35\n        versionCode = 1\n        versionName = "1.0"\n    }\n    buildFeatures { compose = true }\n}\n`,
      },
      {
        path: `app/src/main/java/${pkgDir}/MainActivity.kt`,
        language: 'kotlin',
        content: `package ${pkg}\n\nimport android.os.Bundle\nimport androidx.activity.ComponentActivity\nimport androidx.activity.compose.setContent\nimport androidx.compose.foundation.layout.*\nimport androidx.compose.material3.*\nimport androidx.compose.ui.Alignment\nimport androidx.compose.ui.Modifier\nimport androidx.compose.ui.graphics.Color\n\nclass MainActivity : ComponentActivity() {\n    override fun onCreate(savedInstanceState: Bundle?) {\n        super.onCreate(savedInstanceState)\n        setContent {\n            Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF05070E)) {\n                Box(contentAlignment = Alignment.Center) {\n                    Text("Hello from ${cleanName}", color = Color(0xFF39FF14))\n                }\n            }\n        }\n    }\n}\n`,
      },
    ],
  };
}

interface ApkBuilderWorkspaceProps {
  compact?: boolean;
  appLanguage: 'en' | 'ne' | 'hi';
  effectiveOnline: boolean;
  onNotify?: (title: string, detail: string) => void;
}

export function ApkBuilderWorkspace({
  compact = false,
  appLanguage,
  effectiveOnline,
  onNotify,
}: ApkBuilderWorkspaceProps) {
  const [savedProjects, setSavedProjects] = useState<BuilderProjectRecord[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_PROJECTS_KEY);
      return raw ? (JSON.parse(raw) as BuilderProjectRecord[]) : [];
    } catch {
      return [];
    }
  });

  const [buildHistory, setBuildHistory] = useState<BuildHistoryItem[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_HISTORY_KEY);
      return raw ? (JSON.parse(raw) as BuildHistoryItem[]) : [];
    } catch {
      return [];
    }
  });

  const [project, setProject] = useState<BuilderProjectRecord>(() => makeStarterProject());
  const [selectedFilePath, setSelectedFilePath] = useState<string>(
    () => project.files[2]?.path || project.files[0]?.path || ''
  );

  const [genPrompt, setGenPrompt] = useState('');
  const [genLang, setGenLang] = useState<BuilderLanguageId>('kotlin');
  const [isGenerating, setIsGenerating] = useState(false);

  const [editMode, setEditMode] = useState(true);
  const [showPreview, setShowPreview] = useState(false);
  const [statusBanner, setStatusBanner] = useState<string | null>(null);
  const [copiedCode, setCopiedCode] = useState(false);

  // Modals
  const [modalKind, setModalKind] = useState<
    null | 'new-project' | 'open-project' | 'history' | 'new-file' | 'rename-file' | 'install-confirm'
  >(null);
  const [draftName, setDraftName] = useState('');
  const [draftLang, setDraftLang] = useState<BuilderLanguageId>('kotlin');
  const [draftPath, setDraftPath] = useState('');

  // Cloud Build state
  const [backendStatus, setBackendStatus] = useState<BackendStatusResponse | null>(null);
  const [buildJob, setBuildJob] = useState<BuildJobResponse | null>(null);
  const [isStartingBuild, setIsStartingBuild] = useState(false);
  const [isFixingErrors, setIsFixingErrors] = useState(false);
  const [errorFix, setErrorFix] = useState<ErrorFixResponse | null>(null);
  const pollTimerRef = useRef<number | null>(null);

  const persistProjects = useCallback((next: BuilderProjectRecord[]) => {
    setSavedProjects(next);
    try {
      localStorage.setItem(STORAGE_PROJECTS_KEY, JSON.stringify(next));
    } catch {
      // ignore storage quota errors
    }
  }, []);

  const appendHistory = useCallback((item: BuildHistoryItem) => {
    setBuildHistory((prev) => {
      const next = [item, ...prev].slice(0, 30);
      try {
        localStorage.setItem(STORAGE_HISTORY_KEY, JSON.stringify(next));
      } catch {
        // ignore
      }
      return next;
    });
  }, []);

  const refreshBackendStatus = useCallback(async () => {
    try {
      const res = await fetch('/api/builder/status');
      const data = (await res.json()) as BackendStatusResponse;
      setBackendStatus(data);
    } catch {
      setBackendStatus({
        configured: false,
        mode: 'unconfigured',
        setupHint: 'Unable to reach builder status endpoint.',
      });
    }
  }, []);

  useEffect(() => {
    void refreshBackendStatus();
    return () => {
      if (pollTimerRef.current) window.clearInterval(pollTimerRef.current);
    };
  }, [refreshBackendStatus]);

  const activeFile = useMemo(
    () => project.files.find((f) => f.path === selectedFilePath) || project.files[0] || null,
    [project.files, selectedFilePath]
  );

  const hasWebFiles = useMemo(
    () => project.files.some((f) => /\.html?$/i.test(f.path)),
    [project.files]
  );

  const sandboxHtml = useMemo(() => {
    if (!hasWebFiles) return '';
    const html =
      project.files.find((f) => /\.html?$/i.test(f.path))?.content ||
      '<html><body><p>No HTML file</p></body></html>';
    const css = project.files
      .filter((f) => /\.css$/i.test(f.path))
      .map((f) => f.content)
      .join('\n');
    const js = project.files
      .filter((f) => /\.m?js$/i.test(f.path))
      .map((f) => f.content)
      .join('\n');
    return html
      .replace(/<\/head>/i, `<style>${css}</style></head>`)
      .replace(/<\/body>/i, `<script>${js}</script></body>`);
  }, [hasWebFiles, project.files]);

  const saveCurrentProject = (targetProj = project) => {
    const updated: BuilderProjectRecord = { ...targetProj, updatedAt: Date.now() };
    setProject(updated);
    const others = savedProjects.filter((p) => p.id !== updated.id);
    persistProjects([updated, ...others]);
    setStatusBanner(`Saved "${updated.name}" (${updated.files.length} files).`);
    onNotify?.('Project Saved', updated.name);
  };

  const handleGenerateProject = async () => {
    if (!genPrompt.trim() || isGenerating) return;
    if (!effectiveOnline) {
      setStatusBanner('Switch to Online Mode to generate multi-file projects with Gemini.');
      return;
    }
    setIsGenerating(true);
    setStatusBanner(null);
    setErrorFix(null);
    try {
      const res = await fetch('/api/builder/generate-project', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          prompt: genPrompt.trim(),
          language: genLang,
          appLanguage,
        }),
      });
      const data = (await res.json()) as {
        projectName?: string;
        packageName?: string;
        language?: BuilderLanguageId;
        summary?: string;
        files?: BuilderFileEntry[];
        error?: string;
      };
      if (!res.ok || !data.files || data.files.length === 0) {
        throw new Error(data.error || 'Gemini failed to generate project files.');
      }
      const generated: BuilderProjectRecord = {
        id: `proj_${Date.now()}`,
        name: data.projectName || 'MahiGeneratedApp',
        packageName: data.packageName || 'com.mahiai.generated',
        primaryLanguage: data.language || genLang,
        summary: data.summary || 'Generated project',
        files: data.files,
        updatedAt: Date.now(),
      };
      setProject(generated);
      setSelectedFilePath(generated.files[0].path);
      setBuildJob(null);
      saveCurrentProject(generated);
      onNotify?.('APK Builder', `Generated ${generated.name} (${generated.files.length} files)`);
    } catch (err) {
      setStatusBanner(err instanceof Error ? err.message : 'Project generation failed.');
    } finally {
      setIsGenerating(false);
    }
  };

  const handleExportZip = async () => {
    const zip = new JSZip();
    for (const file of project.files) {
      zip.file(file.path, file.content);
    }
    const blob = await zip.generateAsync({ type: 'blob' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `${project.name.replace(/[^a-zA-Z0-9._-]/g, '_')}-project.zip`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    setStatusBanner(`Exported ${project.name} ZIP archive.`);
  };

  const handleStartBuild = async (targetType: BuilderTarget) => {
    if (isStartingBuild || project.files.length === 0) return;
    if (pollTimerRef.current) window.clearInterval(pollTimerRef.current);
    setIsStartingBuild(true);
    setErrorFix(null);
    setStatusBanner(null);

    try {
      const res = await fetch('/api/builder/build', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          projectName: project.name,
          targetType,
          files: project.files,
        }),
      });
      const data = (await res.json()) as {
        ok?: boolean;
        configured?: boolean;
        status?: string;
        error?: string;
        job?: BuildJobResponse;
      };

      if (res.status === 503 || data.status === 'NOT_CONFIGURED') {
        const msg =
          data.error ||
          'Cloud Android Build Worker is not configured. Deploy cloud-build-worker/Dockerfile and configure ANDROID_BUILD_WORKER_URL + ANDROID_BUILD_WORKER_SECRET.';
        setBuildJob({
          buildId: '',
          projectName: project.name,
          targetType,
          status: 'NOT_CONFIGURED',
          progress: 0,
          logs: [msg],
          errors: [msg],
        });
        appendHistory({
          id: `hist_${Date.now()}`,
          projectName: project.name,
          targetType,
          status: 'NOT_CONFIGURED',
          summary: 'Build worker not configured',
          timestamp: Date.now(),
        });
        return;
      }

      if (!res.ok || !data.job) {
        throw new Error(data.error || 'Failed to queue Android build.');
      }

      setBuildJob(data.job);
      const id = data.job.buildId;
      pollTimerRef.current = window.setInterval(async () => {
        try {
          const pollRes = await fetch(`/api/builder/builds/${encodeURIComponent(id)}`);
          const pollData = (await pollRes.json()) as { job?: BuildJobResponse };
          if (!pollData.job) return;
          setBuildJob(pollData.job);
          if (pollData.job.status === 'SUCCEEDED' || pollData.job.status === 'FAILED') {
            if (pollTimerRef.current) window.clearInterval(pollTimerRef.current);
            appendHistory({
              id: `hist_${Date.now()}`,
              projectName: project.name,
              targetType,
              status: pollData.job.status,
              summary:
                pollData.job.status === 'SUCCEEDED'
                  ? `Built ${pollData.job.artifactFileName || targetType.toUpperCase()}`
                  : pollData.job.errors[0] || 'Gradle build failed',
              timestamp: Date.now(),
            });
          }
        } catch {
          // keep polling briefly
        }
      }, 2000);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Build submission failed.';
      setBuildJob({
        buildId: '',
        projectName: project.name,
        targetType,
        status: 'FAILED',
        progress: 100,
        logs: [msg],
        errors: [msg],
      });
    } finally {
      setIsStartingBuild(false);
    }
  };

  const handleAskGeminiFix = async () => {
    if (!buildJob || isFixingErrors) return;
    setIsFixingErrors(true);
    try {
      const logs = [...buildJob.errors, ...buildJob.logs].join('\n');
      const res = await fetch('/api/builder/fix-errors', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          files: project.files,
          buildLogs: logs,
          targetType: buildJob.targetType,
        }),
      });
      const data = (await res.json()) as ErrorFixResponse & { error?: string };
      if (!res.ok || !data.explanation) {
        throw new Error(data.error || 'Gemini could not analyze the build logs.');
      }
      setErrorFix(data);
    } catch (err) {
      setStatusBanner(err instanceof Error ? err.message : 'Error diagnosis failed.');
    } finally {
      setIsFixingErrors(false);
    }
  };

  const handleApplyFix = (rebuildAfter: boolean) => {
    if (!errorFix) return;
    const updatedMap = new Map(project.files.map((f) => [f.path, f]));
    for (const fixed of errorFix.updatedFiles) {
      updatedMap.set(fixed.path, fixed);
    }
    const nextProj: BuilderProjectRecord = {
      ...project,
      files: Array.from(updatedMap.values()),
      updatedAt: Date.now(),
    };
    setProject(nextProj);
    setErrorFix(null);
    saveCurrentProject(nextProj);
    if (rebuildAfter && buildJob) {
      void handleStartBuild(buildJob.targetType);
    }
  };

  const handleUpdateCode = (newContent: string) => {
    if (!activeFile) return;
    setProject((prev) => ({
      ...prev,
      updatedAt: Date.now(),
      files: prev.files.map((f) => (f.path === activeFile.path ? { ...f, content: newContent } : f)),
    }));
  };

  const handlePasteClipboard = async () => {
    if (!activeFile || !navigator.clipboard?.readText) return;
    try {
      const clip = await navigator.clipboard.readText();
      if (clip) {
        handleUpdateCode(activeFile.content + clip);
      }
    } catch {
      setStatusBanner('Clipboard read blocked by browser; paste directly into the editor.');
    }
  };

  return (
    <div className="space-y-3">
      {/* Header & Project Toolbar */}
      <div className="p-3 rounded-xl bg-[#090F1E] border border-[#39FF14]/35 space-y-2.5">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <h3 className="font-display text-sm font-bold text-white flex items-center gap-1.5">
              <Hammer className="w-4 h-4 text-[#39FF14]" />
              <span>MAHI AI APK BUILDER</span>
            </h3>
            <p className="text-[11px] text-cyan-300 truncate">
              {project.name} · {project.files.length} files · {project.packageName}
            </p>
          </div>
          <button
            type="button"
            onClick={() => void refreshBackendStatus()}
            className={`inline-flex items-center gap-1 px-2 py-1 rounded-lg text-[10px] font-bold shrink-0 ${
              backendStatus?.configured
                ? 'bg-[#39FF14]/15 text-[#39FF14]'
                : 'bg-amber-500/15 text-amber-300'
            }`}
          >
            <Cloud className="w-3 h-3" />
            <span>{backendStatus?.configured ? 'Worker Ready' : 'Setup Worker'}</span>
          </button>
        </div>

        <div className="flex flex-wrap gap-1.5">
          <button
            type="button"
            onClick={() => {
              setDraftName('MyMahiApp');
              setDraftLang('kotlin');
              setModalKind('new-project');
            }}
            className="inline-flex items-center gap-1 px-2 py-1 rounded-lg bg-[#050811] border border-slate-700 text-[10px] font-semibold text-white hover:border-cyan-400"
          >
            <Plus className="w-3 h-3 text-cyan-300" />
            <span>New</span>
          </button>
          <button
            type="button"
            onClick={() => setModalKind('open-project')}
            className="inline-flex items-center gap-1 px-2 py-1 rounded-lg bg-[#050811] border border-slate-700 text-[10px] font-semibold text-white hover:border-cyan-400"
          >
            <FolderOpen className="w-3 h-3 text-cyan-300" />
            <span>Open ({savedProjects.length})</span>
          </button>
          <button
            type="button"
            onClick={() => saveCurrentProject()}
            className="inline-flex items-center gap-1 px-2 py-1 rounded-lg bg-[#050811] border border-slate-700 text-[10px] font-semibold text-white hover:border-cyan-400"
          >
            <Save className="w-3 h-3 text-[#39FF14]" />
            <span>Save</span>
          </button>
          <button
            type="button"
            onClick={() => void handleExportZip()}
            className="inline-flex items-center gap-1 px-2 py-1 rounded-lg bg-[#050811] border border-slate-700 text-[10px] font-semibold text-white hover:border-cyan-400"
          >
            <Archive className="w-3 h-3 text-violet-300" />
            <span>Export ZIP</span>
          </button>
          <button
            type="button"
            onClick={() => setModalKind('history')}
            className="inline-flex items-center gap-1 px-2 py-1 rounded-lg bg-[#050811] border border-slate-700 text-[10px] font-semibold text-white hover:border-cyan-400"
          >
            <History className="w-3 h-3 text-slate-300" />
            <span>History</span>
          </button>
          {hasWebFiles && (
            <button
              type="button"
              onClick={() => setShowPreview((v) => !v)}
              className="inline-flex items-center gap-1 px-2 py-1 rounded-lg bg-cyan-500/20 border border-cyan-400 text-[10px] font-semibold text-cyan-200"
            >
              <Play className="w-3 h-3" />
              <span>{showPreview ? 'Hide Preview' : 'Web Preview'}</span>
            </button>
          )}
        </div>

        {statusBanner && (
          <div className="px-2.5 py-1.5 rounded-lg bg-cyan-500/15 border border-cyan-500/35 text-[11px] text-cyan-100 flex items-center justify-between gap-2">
            <span>{statusBanner}</span>
            <button
              type="button"
              onClick={() => setStatusBanner(null)}
              className="text-[10px] font-bold text-[#39FF14]"
            >
              OK
            </button>
          </div>
        )}
      </div>

      {/* Sandboxed Live Web Preview (HTML/CSS/JS projects only) */}
      {showPreview && hasWebFiles && (
        <div className="p-2.5 rounded-xl bg-[#090F1E] border border-cyan-400/50 space-y-2">
          <div className="flex items-center justify-between text-[11px]">
            <span className="font-bold text-cyan-300">Sandboxed Live Web Preview</span>
            <button
              type="button"
              onClick={() => setShowPreview(false)}
              className="text-slate-400 hover:text-white"
            >
              Close
            </button>
          </div>
          <iframe
            title="MAHI AI Web App Preview"
            sandbox="allow-scripts"
            srcDoc={sandboxHtml}
            className="w-full h-56 rounded-lg bg-black border border-slate-800"
          />
        </div>
      )}

      {/* AI Code Generator */}
      <div className="p-3 rounded-xl bg-[#090F1E] border border-violet-500/35 space-y-2.5">
        <div className="flex items-center gap-1.5 text-xs font-bold text-[#39FF14]">
          <Sparkles className="w-3.5 h-3.5" />
          <span>AI App Generator (Multi-File Gemini)</span>
        </div>
        <div className="flex flex-wrap gap-1">
          {LANG_OPTIONS.map((opt) => (
            <button
              key={opt.id}
              type="button"
              onClick={() => setGenLang(opt.id)}
              className={`px-2 py-1 rounded-lg text-[10px] font-semibold border ${
                genLang === opt.id
                  ? 'bg-violet-600/35 border-violet-400 text-white'
                  : 'bg-[#050811] border-slate-800 text-slate-400'
              }`}
            >
              {opt.label}
            </button>
          ))}
        </div>
        <textarea
          rows={compact ? 2 : 3}
          value={genPrompt}
          onChange={(e) => setGenPrompt(e.target.value)}
          placeholder={`Describe your ${genLang.toUpperCase()} app (e.g., Unit converter with dark neon cards)...`}
          className="w-full p-2.5 rounded-xl bg-[#050811] border border-slate-700 text-xs text-white placeholder:text-slate-500 focus:outline-none focus:border-cyan-400"
        />
        <button
          type="button"
          onClick={() => void handleGenerateProject()}
          disabled={!genPrompt.trim() || isGenerating}
          className="w-full py-2 rounded-xl text-xs font-bold bg-gradient-to-r from-violet-600 via-blue-600 to-cyan-500 text-white disabled:opacity-45"
        >
          {isGenerating ? 'Generating Complete Project...' : `Generate ${genLang.toUpperCase()} Project`}
        </button>
      </div>

      {/* File Explorer + Code Editor */}
      <div className="p-3 rounded-xl bg-[#050811] border border-slate-800 space-y-2.5">
        <div className="flex items-center justify-between gap-2">
          <span className="text-[11px] font-bold text-cyan-300">File Explorer &amp; Editor</span>
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={() => {
                setDraftPath('');
                setModalKind('new-file');
              }}
              aria-label="New file"
              className="p-1 rounded-lg bg-[#090F1E] border border-slate-700 text-[#39FF14]"
            >
              <FilePlus2 className="w-3.5 h-3.5" />
            </button>
            {activeFile && (
              <>
                <button
                  type="button"
                  onClick={() => {
                    setDraftPath(activeFile.path);
                    setModalKind('rename-file');
                  }}
                  aria-label="Rename file"
                  className="p-1 rounded-lg bg-[#090F1E] border border-slate-700 text-cyan-300"
                >
                  <Pencil className="w-3.5 h-3.5" />
                </button>
                <button
                  type="button"
                  disabled={project.files.length <= 1}
                  onClick={() => {
                    const remaining = project.files.filter((f) => f.path !== activeFile.path);
                    setProject((prev) => ({ ...prev, files: remaining }));
                    setSelectedFilePath(remaining[0]?.path || '');
                  }}
                  aria-label="Delete file"
                  className="p-1 rounded-lg bg-[#090F1E] border border-slate-700 text-rose-400 disabled:opacity-35"
                >
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              </>
            )}
          </div>
        </div>

        <div className="flex gap-1.5 overflow-x-auto pb-1">
          {project.files.map((f) => (
            <button
              key={f.path}
              type="button"
              onClick={() => setSelectedFilePath(f.path)}
              className={`px-2 py-1 rounded-md text-[10px] font-mono whitespace-nowrap border ${
                activeFile?.path === f.path
                  ? 'bg-violet-600/35 border-violet-400 text-white'
                  : 'bg-[#090F1E] border-slate-800 text-slate-400'
              }`}
            >
              {f.path.split('/').pop()}
            </button>
          ))}
        </div>

        {activeFile && (
          <div className="space-y-2">
            <div className="flex items-center justify-between gap-2 text-[10px]">
              <span className="font-mono text-slate-400 truncate">{activeFile.path}</span>
              <div className="flex items-center gap-2 shrink-0">
                <button
                  type="button"
                  onClick={() => setEditMode((v) => !v)}
                  className="inline-flex items-center gap-1 text-cyan-300 hover:underline"
                >
                  {editMode ? <Eye className="w-3 h-3" /> : <Edit3 className="w-3 h-3" />}
                  <span>{editMode ? 'Highlight' : 'Edit'}</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    void navigator.clipboard.writeText(activeFile.content);
                    setCopiedCode(true);
                    setTimeout(() => setCopiedCode(false), 1500);
                  }}
                  className="inline-flex items-center gap-1 text-cyan-300 hover:underline"
                >
                  <Copy className="w-3 h-3" />
                  <span>{copiedCode ? 'Copied' : 'Copy'}</span>
                </button>
                <button
                  type="button"
                  onClick={() => void handlePasteClipboard()}
                  className="inline-flex items-center gap-1 text-slate-300 hover:underline"
                >
                  <ClipboardPaste className="w-3 h-3" />
                  <span>Paste</span>
                </button>
              </div>
            </div>

            {editMode ? (
              <textarea
                rows={compact ? 8 : 12}
                value={activeFile.content}
                onChange={(e) => handleUpdateCode(e.target.value)}
                spellCheck={false}
                className="w-full p-2.5 rounded-xl bg-[#03050B] border border-cyan-500/25 font-mono text-[11px] leading-relaxed text-slate-100 focus:outline-none focus:border-[#39FF14]"
              />
            ) : (
              <CodeBlock
                language={activeFile.language}
                code={activeFile.content}
                compact
                showLineNumbers
              />
            )}
          </div>
        )}
      </div>

      {/* Prominent BUILD APK & Build AAB Card */}
      <div className="p-3 rounded-xl bg-[#090F1E] border border-[#39FF14]/45 space-y-2.5">
        <div className="flex items-center justify-between gap-2">
          <p className="text-xs font-bold text-[#39FF14]">Cloud Android Build Pipeline</p>
          <button
            type="button"
            onClick={() => void refreshBackendStatus()}
            className="text-[10px] text-cyan-300 inline-flex items-center gap-1"
          >
            <RefreshCw className="w-3 h-3" />
            <span>Check</span>
          </button>
        </div>

        <p className="text-[11px] text-slate-300 leading-relaxed">
          {backendStatus?.setupHint || 'Checking cloud build backend configuration...'}
        </p>

        <div className="grid grid-cols-5 gap-2">
          <button
            type="button"
            onClick={() => void handleStartBuild('apk')}
            disabled={isStartingBuild || buildJob?.status === 'COMPILING'}
            className="col-span-3 py-2.5 px-3 rounded-xl text-xs font-extrabold bg-[#39FF14] text-[#041208] hover:opacity-95 disabled:opacity-45 inline-flex items-center justify-center gap-1.5"
          >
            <Hammer className="w-4 h-4" />
            <span>{buildJob?.status === 'COMPILING' ? 'BUILDING...' : 'BUILD APK'}</span>
          </button>
          <button
            type="button"
            onClick={() => void handleStartBuild('aab')}
            disabled={isStartingBuild || buildJob?.status === 'COMPILING'}
            className="col-span-2 py-2.5 px-3 rounded-xl text-xs font-bold bg-[#050811] border border-cyan-400/50 text-cyan-200 disabled:opacity-45"
          >
            Build AAB
          </button>
        </div>

        {buildJob && (
          <div className="space-y-2 pt-2 border-t border-slate-800">
            <div className="flex items-center justify-between text-[11px]">
              <span
                className={`font-bold ${
                  buildJob.status === 'SUCCEEDED'
                    ? 'text-[#39FF14]'
                    : buildJob.status === 'FAILED'
                      ? 'text-rose-400'
                      : buildJob.status === 'NOT_CONFIGURED'
                        ? 'text-amber-300'
                        : 'text-cyan-300'
                }`}
              >
                Status: {buildJob.status}
              </span>
              <span className="text-slate-400">{buildJob.progress}%</span>
            </div>

            <div className="w-full h-1.5 rounded-full bg-slate-800 overflow-hidden">
              <div
                className={`h-full transition-all ${
                  buildJob.status === 'FAILED'
                    ? 'bg-rose-500'
                    : buildJob.status === 'NOT_CONFIGURED'
                      ? 'bg-amber-400'
                      : 'bg-[#39FF14]'
                }`}
                style={{ width: `${buildJob.progress}%` }}
              />
            </div>

            <div className="p-2.5 rounded-lg bg-[#03050B] border border-slate-800 max-h-36 overflow-y-auto font-mono text-[10px] text-slate-300 space-y-0.5">
              {buildJob.logs.map((line, idx) => (
                <p key={idx} className="whitespace-pre-wrap break-words">
                  {line}
                </p>
              ))}
            </div>

            {buildJob.status === 'FAILED' && (
              <button
                type="button"
                onClick={() => void handleAskGeminiFix()}
                disabled={isFixingErrors}
                className="w-full py-2 rounded-xl text-xs font-bold bg-violet-600 text-white inline-flex items-center justify-center gap-1.5"
              >
                <Wrench className="w-3.5 h-3.5" />
                <span>
                  {isFixingErrors ? 'Analyzing Errors with Gemini...' : 'Ask Gemini to Explain & Fix Errors'}
                </span>
              </button>
            )}

            {buildJob.status === 'SUCCEEDED' && buildJob.buildId && (
              <div className="grid grid-cols-2 gap-2">
                <a
                  href={`/api/builder/builds/${encodeURIComponent(buildJob.buildId)}/artifact`}
                  download={buildJob.artifactFileName || `app.${buildJob.targetType}`}
                  className="py-2 rounded-xl text-xs font-bold bg-blue-600 text-white inline-flex items-center justify-center gap-1.5"
                >
                  <Download className="w-3.5 h-3.5" />
                  <span>Download {buildJob.targetType.toUpperCase()}</span>
                </a>
                {buildJob.targetType === 'apk' && (
                  <button
                    type="button"
                    onClick={() => setModalKind('install-confirm')}
                    className="py-2 rounded-xl text-xs font-bold bg-[#39FF14] text-[#041208] inline-flex items-center justify-center gap-1.5"
                  >
                    <CheckCircle2 className="w-3.5 h-3.5" />
                    <span>Install Flow</span>
                  </button>
                )}
              </div>
            )}
          </div>
        )}

        {errorFix && (
          <div className="p-3 rounded-xl bg-violet-950/40 border border-violet-400/50 space-y-2 text-xs">
            <p className="font-bold text-cyan-300 flex items-center gap-1.5">
              <AlertTriangle className="w-4 h-4 text-amber-300" />
              <span>{errorFix.rootCause}</span>
            </p>
            <p className="text-[11px] text-slate-200">{errorFix.explanation}</p>
            <div className="grid grid-cols-2 gap-2 pt-1">
              <button
                type="button"
                onClick={() => handleApplyFix(false)}
                className="py-1.5 rounded-lg border border-cyan-400 text-cyan-200 text-[11px] font-semibold"
              >
                Apply Fixes
              </button>
              <button
                type="button"
                onClick={() => handleApplyFix(true)}
                className="py-1.5 rounded-lg bg-[#39FF14] text-[#041208] text-[11px] font-bold"
              >
                Apply &amp; Rebuild
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Modals */}
      {modalKind && (
        <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="w-full max-w-sm rounded-2xl bg-[#090D18] border border-cyan-400/45 p-4 space-y-3 text-xs">
            <div className="flex items-center justify-between">
              <h4 className="font-display text-sm font-bold text-white">
                {modalKind === 'new-project' && 'New Builder Project'}
                {modalKind === 'open-project' && 'Saved Projects'}
                {modalKind === 'history' && 'Build History'}
                {modalKind === 'new-file' && 'Create Project File'}
                {modalKind === 'rename-file' && 'Rename Project File'}
                {modalKind === 'install-confirm' && 'Android APK Install Flow'}
              </h4>
              <button type="button" onClick={() => setModalKind(null)} className="text-slate-400">
                <X className="w-4 h-4" />
              </button>
            </div>

            {modalKind === 'new-project' && (
              <div className="space-y-2.5">
                <input
                  type="text"
                  value={draftName}
                  onChange={(e) => setDraftName(e.target.value)}
                  placeholder="Project Name"
                  className="w-full px-3 py-2 rounded-xl bg-[#050811] border border-slate-700 text-white"
                />
                <div className="flex flex-wrap gap-1.5">
                  {LANG_OPTIONS.map((opt) => (
                    <button
                      key={opt.id}
                      type="button"
                      onClick={() => setDraftLang(opt.id)}
                      className={`px-2 py-1 rounded-lg text-[10px] font-semibold ${
                        draftLang === opt.id
                          ? 'bg-violet-600 text-white'
                          : 'bg-[#050811] text-slate-400 border border-slate-700'
                      }`}
                    >
                      {opt.label}
                    </button>
                  ))}
                </div>
                <button
                  type="button"
                  onClick={() => {
                    const next = makeStarterProject(draftName, draftLang);
                    setProject(next);
                    setSelectedFilePath(next.files[0]?.path || '');
                    setBuildJob(null);
                    setModalKind(null);
                  }}
                  className="w-full py-2 rounded-xl font-bold bg-[#39FF14] text-[#041208]"
                >
                  Create Project
                </button>
              </div>
            )}

            {modalKind === 'open-project' && (
              <div className="space-y-2 max-h-64 overflow-y-auto">
                {savedProjects.length === 0 ? (
                  <p className="text-slate-400">No saved projects yet.</p>
                ) : (
                  savedProjects.map((p) => (
                    <div
                      key={p.id}
                      className="p-2.5 rounded-xl bg-[#050811] border border-slate-800 flex items-center justify-between gap-2"
                    >
                      <button
                        type="button"
                        onClick={() => {
                          setProject(p);
                          setSelectedFilePath(p.files[0]?.path || '');
                          setBuildJob(null);
                          setModalKind(null);
                        }}
                        className="text-left flex-1 min-w-0"
                      >
                        <p className="font-semibold text-white truncate">{p.name}</p>
                        <p className="text-[10px] text-slate-400">
                          {p.primaryLanguage.toUpperCase()} · {p.files.length} files
                        </p>
                      </button>
                      <button
                        type="button"
                        onClick={() => persistProjects(savedProjects.filter((x) => x.id !== p.id))}
                        className="text-rose-400 p-1"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  ))
                )}
              </div>
            )}

            {modalKind === 'history' && (
              <div className="space-y-2 max-h-64 overflow-y-auto">
                {buildHistory.length === 0 ? (
                  <p className="text-slate-400">No build jobs logged yet.</p>
                ) : (
                  buildHistory.map((h) => (
                    <div
                      key={h.id}
                      className="p-2.5 rounded-xl bg-[#050811] border border-slate-800 space-y-0.5"
                    >
                      <div className="flex items-center justify-between">
                        <span className="font-semibold text-white">
                          {h.projectName} ({h.targetType.toUpperCase()})
                        </span>
                        <span className="text-[10px] font-bold text-cyan-300">{h.status}</span>
                      </div>
                      <p className="text-[10px] text-slate-400">{h.summary}</p>
                    </div>
                  ))
                )}
              </div>
            )}

            {modalKind === 'new-file' && (
              <div className="space-y-2.5">
                <input
                  type="text"
                  value={draftPath}
                  onChange={(e) => setDraftPath(e.target.value)}
                  placeholder="app/src/main/java/com/mahiai/Helper.kt"
                  className="w-full px-3 py-2 rounded-xl bg-[#050811] border border-slate-700 font-mono text-white"
                />
                <button
                  type="button"
                  onClick={() => {
                    const clean = draftPath.trim().replace(/^\/+/, '').replace(/\.\./g, '');
                    if (!clean) return;
                    if (!project.files.some((f) => f.path === clean)) {
                      setProject((prev) => ({
                        ...prev,
                        files: [
                          ...prev.files,
                          { path: clean, content: '', language: inferLangFromPath(clean) },
                        ],
                      }));
                    }
                    setSelectedFilePath(clean);
                    setModalKind(null);
                  }}
                  className="w-full py-2 rounded-xl font-bold bg-[#39FF14] text-[#041208]"
                >
                  Create File
                </button>
              </div>
            )}

            {modalKind === 'rename-file' && activeFile && (
              <div className="space-y-2.5">
                <input
                  type="text"
                  value={draftPath}
                  onChange={(e) => setDraftPath(e.target.value)}
                  className="w-full px-3 py-2 rounded-xl bg-[#050811] border border-slate-700 font-mono text-white"
                />
                <button
                  type="button"
                  onClick={() => {
                    const clean = draftPath.trim().replace(/^\/+/, '').replace(/\.\./g, '');
                    if (!clean || clean === activeFile.path) return;
                    setProject((prev) => ({
                      ...prev,
                      files: prev.files.map((f) =>
                        f.path === activeFile.path
                          ? { ...f, path: clean, language: inferLangFromPath(clean) }
                          : f
                      ),
                    }));
                    setSelectedFilePath(clean);
                    setModalKind(null);
                  }}
                  className="w-full py-2 rounded-xl font-bold bg-cyan-400 text-[#031018]"
                >
                  Rename File
                </button>
              </div>
            )}

            {modalKind === 'install-confirm' && buildJob?.buildId && (
              <div className="space-y-3">
                <p className="text-slate-300 leading-relaxed">
                  On Android, MAHI AI saves the built APK to <span className="font-mono">Downloads/MAHI-AI/</span> and opens Android&apos;s official <span className="font-mono">FileProvider</span> package installer after your explicit confirmation. Download the APK below to install it on your Galaxy A07.
                </p>
                <a
                  href={`/api/builder/builds/${encodeURIComponent(buildJob.buildId)}/artifact`}
                  download={buildJob.artifactFileName || 'app-debug.apk'}
                  onClick={() => setModalKind(null)}
                  className="block w-full py-2 rounded-xl text-center font-bold bg-[#39FF14] text-[#041208]"
                >
                  Download &amp; Confirm on Device
                </a>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
