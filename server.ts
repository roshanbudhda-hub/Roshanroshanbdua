import express from 'express';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';
import dotenv from 'dotenv';
import { Readable } from 'stream';
import { GoogleGenAI } from '@google/genai';
import {
  fetchBuildArtifactStream,
  fixBuildErrorsWithGemini,
  generateProjectWithGemini,
  getBuilderStatus,
  getCloudBuildJob,
  isValidBuildId,
  startCloudBuildJob,
  validateProjectFiles,
  type BuilderLanguage,
  type BuilderTargetType,
} from './server/androidBuilderService';

dotenv.config();

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = Number(process.env.PORT || 3000);

const ALLOWED_MODELS = new Set(['gemini-4-hydrogen', 'gemini-3.1-flash-lite']);

function getGeminiClient(): GoogleGenAI {
  const apiKey = process.env.GEMINI_API_KEY;
  if (!apiKey) {
    throw new Error('GEMINI_API_KEY is not configured in the server environment.');
  }
  return new GoogleGenAI({
    apiKey,
    httpOptions: {
      headers: {
        'User-Agent': 'aistudio-build',
      },
    },
  });
}

function buildSystemInstruction(
  language: string,
  userName: string,
  codeLanguage?: string,
  codeMode?: string
): string {
  const cleanName = userName.trim().slice(0, 32) || 'Friend';
  const langRule =
    language === 'ne'
      ? 'Respond clearly in natural Nepali (नेपाली देवनागरी लिपि). Keep programming syntax in standard ASCII and explain concepts in Nepali.'
      : language === 'hi'
        ? 'Respond clearly in natural Hindi (हिन्दी देवनागरी लिपि). Keep programming syntax in standard ASCII and explain concepts in Hindi.'
        : 'Respond warmly, naturally, and concisely in English.';

  let domainRule = `Assist ${cleanName} with education, general knowledge, translations, explanations, planning, everyday tasks, and programming (Java, Kotlin, Python, HTML, CSS, JavaScript). Wrap any code in fenced markdown blocks with the language tag.`;

  if (codeLanguage) {
    const langTag = codeLanguage.toLowerCase();
    if (codeMode === 'android-project') {
      domainRule = `Focus on ${codeLanguage} and Android app architecture. Organize generated code into project files: precede each file with \`// File: app/src/main/...\` followed immediately by a fenced markdown code block (\`\`\`${langTag} ... \`\`\`), and finish with concise Galaxy A07 APK build notes.`;
    } else if (codeMode === 'explain') {
      domainRule = `Explain the ${codeLanguage} code clearly block-by-block, highlighting architecture, edge cases, and practical usage.`;
    } else if (codeMode === 'debug') {
      domainRule = `Focus on debugging ${codeLanguage}. Clearly state the bug cause, explain the fix, and provide the corrected code inside a fenced markdown block (\`\`\`${langTag} ... \`\`\`).`;
    } else {
      domainRule = `Focus on ${codeLanguage} programming. Format code inside fenced markdown blocks (\`\`\`${langTag} ... \`\`\`) and explain clearly step-by-step.`;
    }
  }

  return `You are MAHI AI, a commercial holographic personal voice AI assistant built for Android. Address the user as ${cleanName} naturally when appropriate without repeating their name awkwardly. ${langRule} ${domainRule}`;
}

interface AndroidFileEntry {
  path: string;
  content: string;
  language: string;
  isBinary?: boolean;
}

function isBinaryAsset(filePath: string): boolean {
  return /\.(jpg|jpeg|png|webp|ico)$/i.test(filePath);
}

function detectLanguage(filePath: string): string {
  if (isBinaryAsset(filePath)) return 'image';
  if (filePath.endsWith('.kt') || filePath.endsWith('.kts')) return 'kotlin';
  if (filePath.endsWith('.xml')) return 'xml';
  if (filePath.endsWith('.json') || filePath.endsWith('.template')) return 'json';
  if (filePath.endsWith('.toml')) return 'toml';
  if (filePath.endsWith('.properties') || filePath.endsWith('.pro')) return 'properties';
  if (filePath.endsWith('.md')) return 'markdown';
  return 'text';
}

function walkAndroidFiles(dirPath: string, relativePrefix: string, output: AndroidFileEntry[]): void {
  if (!fs.existsSync(dirPath)) return;
  const entries = fs.readdirSync(dirPath, { withFileTypes: true });
  for (const entry of entries) {
    const fullPath = path.join(dirPath, entry.name);
    const relPath = relativePrefix ? `${relativePrefix}/${entry.name}` : entry.name;
    if (entry.isDirectory()) {
      walkAndroidFiles(fullPath, relPath, output);
    } else if (entry.isFile()) {
      const binary = isBinaryAsset(relPath);
      const content = binary
        ? fs.readFileSync(fullPath).toString('base64')
        : fs.readFileSync(fullPath, 'utf-8');
      output.push({
        path: relPath,
        content,
        language: detectLanguage(relPath),
        isBinary: binary,
      });
    }
  }
}

function collectAndroidProjectFiles(): AndroidFileEntry[] {
  const rootFiles = [
    'settings.gradle.kts',
    'build.gradle.kts',
    'gradle.properties',
    'ANDROID_README.md',
    'BUILD_BACKEND_SETUP.md',
  ];
  const collected: AndroidFileEntry[] = [];

  for (const fileName of rootFiles) {
    const fullPath = path.join(__dirname, fileName);
    if (fs.existsSync(fullPath)) {
      collected.push({
        path: fileName,
        content: fs.readFileSync(fullPath, 'utf-8'),
        language: detectLanguage(fileName),
      });
    }
  }

  walkAndroidFiles(path.join(__dirname, 'gradle'), 'gradle', collected);
  walkAndroidFiles(path.join(__dirname, 'app'), 'app', collected);
  walkAndroidFiles(path.join(__dirname, 'cloud-build-worker'), 'cloud-build-worker', collected);

  return collected.sort((a, b) => a.path.localeCompare(b.path));
}

async function startServer() {
  const app = express();
  app.use(express.json({ limit: '3mb' }));

  app.get('/api/health', (_req, res) => {
    res.json({ status: 'ok' });
  });

  app.get('/api/android-files', (_req, res) => {
    try {
      const files = collectAndroidProjectFiles();
      res.json({ files });
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Unable to read Android project files.';
      res.status(500).json({ error: msg });
    }
  });

  app.post('/api/gemini-test', async (req, res) => {
    const startedAt = Date.now();
    try {
      const { model } = req.body ?? {};
      const selectedModel =
        typeof model === 'string' && ALLOWED_MODELS.has(model) ? model : 'gemini-4-hydrogen';
      const ai = getGeminiClient();
      const response = await ai.models.generateContent({
        model: selectedModel,
        contents: 'Reply with OK.',
      });
      const text = response.text?.trim();
      if (!text) {
        res.status(502).json({ ok: false, error: 'Gemini returned an empty health check response.' });
        return;
      }
      res.json({
        ok: true,
        model: selectedModel,
        latencyMs: Math.max(1, Date.now() - startedAt),
      });
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Gemini connection check failed.';
      res.status(500).json({ ok: false, error: message });
    }
  });

  app.post('/api/chat', async (req, res) => {
    try {
      const { prompt, history, language, codeLanguage, codeMode, userName, memoryEnabled, model } =
        req.body ?? {};
      if (typeof prompt !== 'string' || !prompt.trim()) {
        res.status(400).json({ error: 'Prompt must be a non-empty string.' });
        return;
      }

      const langCode = language === 'ne' || language === 'hi' ? language : 'en';
      const safeName = typeof userName === 'string' ? userName : 'Friend';
      const safeCodeMode =
        codeMode === 'debug' || codeMode === 'android-project' || codeMode === 'explain'
          ? codeMode
          : 'generate';
      const selectedModel =
        typeof model === 'string' && ALLOWED_MODELS.has(model) ? model : 'gemini-4-hydrogen';

      const systemInstruction = buildSystemInstruction(
        langCode,
        safeName,
        typeof codeLanguage === 'string' ? codeLanguage : undefined,
        typeof codeLanguage === 'string' ? safeCodeMode : undefined
      );

      const useMemory = memoryEnabled !== false;
      const safeHistory =
        useMemory && Array.isArray(history)
          ? history
              .filter(
                (item): item is { role: 'user' | 'assistant'; content: string } =>
                  item &&
                  (item.role === 'user' || item.role === 'assistant') &&
                  typeof item.content === 'string' &&
                  item.content.trim().length > 0
              )
              .slice(-10)
          : [];

      const contents = [
        ...safeHistory.map((m) => ({
          role: m.role === 'user' ? 'user' : 'model',
          parts: [{ text: m.content.slice(0, 4000) }],
        })),
        {
          role: 'user',
          parts: [{ text: prompt.trim().slice(0, 4000) }],
        },
      ];

      const ai = getGeminiClient();
      const response = await ai.models.generateContent({
        model: selectedModel,
        contents,
        config: {
          systemInstruction,
        },
      });

      const reply = response.text?.trim();
      if (!reply) {
        res.status(502).json({ error: 'Gemini returned an empty response.' });
        return;
      }

      res.json({
        reply,
        model: selectedModel,
      });
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Gemini request failed.';
      const status = message.includes('GEMINI_API_KEY')
        ? 500
        : message.includes('PERMISSION_DENIED') || message.includes('403')
          ? 403
          : message.includes('RESOURCE_EXHAUSTED') || message.includes('429')
            ? 429
            : 500;
      res.status(status).json({ error: message });
    }
  });

  app.get('/api/builder/status', async (_req, res) => {
    try {
      const status = await getBuilderStatus();
      res.json(status);
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Unable to check builder status.';
      res.status(500).json({ configured: false, error: message });
    }
  });

  app.post('/api/builder/generate-project', async (req, res) => {
    try {
      const { prompt, language, appLanguage } = req.body ?? {};
      if (typeof prompt !== 'string' || !prompt.trim()) {
        res.status(400).json({ error: 'App description prompt is required.' });
        return;
      }
      const allowedLangs = new Set<BuilderLanguage>([
        'kotlin',
        'java',
        'html',
        'css',
        'javascript',
        'python',
      ]);
      const targetLang: BuilderLanguage =
        typeof language === 'string' && allowedLangs.has(language as BuilderLanguage)
          ? (language as BuilderLanguage)
          : 'kotlin';
      const userLang = appLanguage === 'ne' || appLanguage === 'hi' ? appLanguage : 'en';

      const ai = getGeminiClient();
      const generated = await generateProjectWithGemini(ai, prompt.trim(), targetLang, userLang);
      res.json(generated);
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Project generation failed.';
      res.status(500).json({ error: message });
    }
  });

  app.post('/api/builder/fix-errors', async (req, res) => {
    try {
      const { files, buildLogs, targetType } = req.body ?? {};
      const validated = validateProjectFiles(files);
      if (!validated.ok) {
        res.status(400).json({ error: validated.error });
        return;
      }
      if (typeof buildLogs !== 'string' || !buildLogs.trim()) {
        res.status(400).json({ error: 'Build logs are required to diagnose errors.' });
        return;
      }
      const target: BuilderTargetType = targetType === 'aab' ? 'aab' : 'apk';
      const ai = getGeminiClient();
      const fix = await fixBuildErrorsWithGemini(ai, validated.files, buildLogs, target);
      res.json(fix);
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Error analysis failed.';
      res.status(500).json({ error: message });
    }
  });

  app.post('/api/builder/build', async (req, res) => {
    try {
      const { projectName, targetType, files } = req.body ?? {};
      const validated = validateProjectFiles(files);
      if (!validated.ok) {
        res.status(400).json({ ok: false, error: validated.error });
        return;
      }

      const status = await getBuilderStatus();
      if (!status.configured) {
        res.status(503).json({
          ok: false,
          configured: false,
          status: 'NOT_CONFIGURED',
          error: status.setupHint,
        });
        return;
      }

      const target: BuilderTargetType = targetType === 'aab' ? 'aab' : 'apk';
      const cleanName =
        typeof projectName === 'string' && projectName.trim()
          ? projectName.trim().slice(0, 60)
          : 'MahiGeneratedApp';
      const job = await startCloudBuildJob(cleanName, target, validated.files);
      res.status(202).json({ ok: true, configured: true, job });
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Unable to start Android build.';
      res.status(500).json({ ok: false, error: message });
    }
  });

  app.get('/api/builder/builds/:buildId', async (req, res) => {
    try {
      const buildId = req.params.buildId;
      if (!isValidBuildId(buildId)) {
        res.status(400).json({ error: 'Invalid buildId.' });
        return;
      }
      const job = await getCloudBuildJob(buildId);
      if (!job) {
        res.status(404).json({ error: 'Build job not found.' });
        return;
      }
      res.json({ job });
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Unable to fetch build status.';
      res.status(500).json({ error: message });
    }
  });

  app.get('/api/builder/builds/:buildId/artifact', async (req, res) => {
    try {
      const buildId = req.params.buildId;
      if (!isValidBuildId(buildId)) {
        res.status(400).json({ error: 'Invalid buildId.' });
        return;
      }
      const artifact = await fetchBuildArtifactStream(buildId);
      if (!artifact) {
        res.status(404).json({ error: 'Build artifact is not available yet.' });
        return;
      }

      res.setHeader('Content-Disposition', `attachment; filename="${artifact.fileName}"`);
      if (artifact.kind === 'file') {
        res.sendFile(artifact.filePath);
        return;
      }

      res.setHeader(
        'Content-Type',
        artifact.response.headers.get('content-type') || 'application/vnd.android.package-archive'
      );
      if (artifact.response.body) {
        Readable.fromWeb(artifact.response.body as never).pipe(res);
      } else {
        const buf = Buffer.from(await artifact.response.arrayBuffer());
        res.send(buf);
      }
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Failed to stream artifact.';
      res.status(500).json({ error: message });
    }
  });

  if (process.env.NODE_ENV !== 'production') {
    const { createServer: createViteServer } = await import('vite');
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.join(__dirname, 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`MAHI AI server running on http://0.0.0.0:${PORT}`);
  });
}

startServer();
