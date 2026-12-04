import crypto from 'crypto';
import fs from 'fs';
import path from 'path';
import { spawn } from 'child_process';
import express from 'express';

const PORT = Number(process.env.PORT || 8080);
const WORKER_SECRET = process.env.ANDROID_BUILD_WORKER_SECRET || '';
const WORK_ROOT = '/tmp/mahi_cloud_builds';
const MAX_FILES = 80;
const BUILD_TIMEOUT_MS = 5 * 60 * 1000;

const ALLOWED_EXT = new Set([
  '.kt', '.kts', '.java', '.xml', '.json', '.properties', '.pro', '.toml', '.gradle', '.txt', '.md', '.svg',
]);

const jobs = new Map();

function sanitizeRelPath(raw) {
  if (typeof raw !== 'string') return null;
  const clean = raw.trim();
  if (!clean || clean.startsWith('/') || clean.includes('\\') || clean.includes('\0')) return null;
  const parts = clean.split('/').filter(Boolean);
  if (parts.length === 0 || parts.some((p) => p === '.' || p === '..')) return null;
  const ext = path.posix.extname(parts[parts.length - 1]).toLowerCase();
  if (!ALLOWED_EXT.has(ext) && parts[parts.length - 1] !== 'proguard-rules.pro') return null;
  return parts.join('/');
}

function timingSafeAuth(req, res, next) {
  if (!WORKER_SECRET) {
    return res.status(503).json({ error: 'Worker ANDROID_BUILD_WORKER_SECRET is not configured.' });
  }
  const auth = req.headers.authorization || '';
  const token = auth.startsWith('Bearer ') ? auth.slice(7) : '';
  const a = Buffer.from(token);
  const b = Buffer.from(WORKER_SECRET);
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) {
    return res.status(401).json({ error: 'Unauthorized build worker caller.' });
  }
  return next();
}

const app = express();
app.use(express.json({ limit: '3mb' }));

app.get('/health', (_req, res) => {
  res.json({ ok: true, sdk: process.env.ANDROID_SDK_ROOT || null });
});

app.post('/builds', timingSafeAuth, (req, res) => {
  const { projectName, targetType, files } = req.body || {};
  const target = targetType === 'aab' ? 'aab' : 'apk';
  if (!Array.isArray(files) || files.length === 0 || files.length > MAX_FILES) {
    return res.status(400).json({ error: 'Invalid files payload.' });
  }

  const buildId = `wrk_${crypto.randomBytes(8).toString('hex')}`;
  const jobDir = path.resolve(WORK_ROOT, buildId);
  fs.mkdirSync(jobDir, { recursive: true });

  for (const f of files) {
    const safeRel = sanitizeRelPath(f?.path);
    if (!safeRel || typeof f?.content !== 'string') {
      return res.status(400).json({ error: `Invalid file path or content: ${f?.path}` });
    }
    const dest = path.resolve(jobDir, safeRel);
    if (!dest.startsWith(jobDir + path.sep)) {
      return res.status(400).json({ error: 'Path containment error.' });
    }
    fs.mkdirSync(path.dirname(dest), { recursive: true });
    fs.writeFileSync(dest, f.content, 'utf8');
  }

  const safeProjectName = String(projectName || 'MahiApp').replace(/[^a-zA-Z0-9._-]/g, '_');
  const job = {
    buildId,
    projectName: safeProjectName,
    targetType: target,
    status: 'COMPILING',
    progress: 20,
    logs: [`Isolated workspace prepared (${files.length} files).`, `Starting gradle ${target === 'aab' ? 'bundleRelease' : 'assembleDebug'}...`],
    errors: [],
    artifactPath: null,
    artifactFileName: `${safeProjectName}-${target === 'aab' ? 'release.aab' : 'debug.apk'}`,
    artifactSizeBytes: 0,
  };
  jobs.set(buildId, job);

  const gradleTask = target === 'aab' ? 'bundleRelease' : 'assembleDebug';
  const proc = spawn('gradle', [gradleTask, '--no-daemon', '--console=plain'], {
    cwd: jobDir,
    shell: false,
    env: {
      ...process.env,
      GRADLE_USER_HOME: path.resolve('/tmp', 'gradle-cache'),
    },
  });

  const killer = setTimeout(() => {
    proc.kill('SIGKILL');
    job.status = 'FAILED';
    job.errors.push('Build timed out after 5 minutes.');
  }, BUILD_TIMEOUT_MS);

  proc.stdout.on('data', (d) => {
    const lines = d.toString('utf8').split(/\r?\n/).filter(Boolean);
    job.logs.push(...lines);
    if (job.logs.length > 500) job.logs = job.logs.slice(-500);
    job.progress = Math.min(92, job.progress + 6);
  });

  proc.stderr.on('data', (d) => {
    const lines = d.toString('utf8').split(/\r?\n/).filter(Boolean);
    job.logs.push(...lines);
    for (const l of lines) {
      if (/\berror\b|FAILURE:|Exception:/i.test(l)) job.errors.push(l);
    }
  });

  proc.on('close', (code) => {
    clearTimeout(killer);
    if (code === 0) {
      const outPath =
        target === 'aab'
          ? path.resolve(jobDir, 'app/build/outputs/bundle/release/app-release.aab')
          : path.resolve(jobDir, 'app/build/outputs/apk/debug/app-debug.apk');
      if (fs.existsSync(outPath)) {
        const st = fs.statSync(outPath);
        job.status = 'SUCCEEDED';
        job.progress = 100;
        job.artifactPath = outPath;
        job.artifactSizeBytes = st.size;
        job.logs.push(`BUILD SUCCEEDED (${st.size} bytes)`);
      } else {
        job.status = 'FAILED';
        job.errors.push('Gradle succeeded but APK/AAB output file was missing.');
      }
    } else {
      job.status = 'FAILED';
      job.progress = 100;
      if (job.errors.length === 0) job.errors.push(`Gradle exited with status ${code}`);
    }
  });

  return res.status(202).json({
    buildId: job.buildId,
    status: job.status,
    progress: job.progress,
    logs: job.logs,
    errors: job.errors,
  });
});

app.get('/builds/:id', timingSafeAuth, (req, res) => {
  const job = jobs.get(req.params.id);
  if (!job) return res.status(404).json({ error: 'Build job not found.' });
  return res.json({
    buildId: job.buildId,
    status: job.status,
    progress: job.progress,
    logs: job.logs,
    errors: job.errors,
    artifactFileName: job.artifactFileName,
    artifactSizeBytes: job.artifactSizeBytes,
  });
});

app.get('/builds/:id/artifact', timingSafeAuth, (req, res) => {
  const job = jobs.get(req.params.id);
  if (!job || job.status !== 'SUCCEEDED' || !job.artifactPath || !fs.existsSync(job.artifactPath)) {
    return res.status(404).json({ error: 'Artifact unavailable.' });
  }
  return res.download(job.artifactPath, job.artifactFileName);
});

app.listen(PORT, '0.0.0.0', () => {
  console.log(`MAHI AI Android Build Worker listening on :${PORT}`);
});
