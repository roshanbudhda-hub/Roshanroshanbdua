import { Download, FileCode2, FolderOpen, Search } from 'lucide-react';
import { useMemo, useState } from 'react';
import { CodeBlock } from './CodeBlock';

export interface AndroidProjectFile {
  path: string;
  content: string;
  language: string;
  isBinary?: boolean;
}

interface AndroidSourceExplorerProps {
  files: AndroidProjectFile[];
  isLoading: boolean;
  error: string | null;
  onDownloadZip: () => void;
  isExporting: boolean;
}

export function AndroidSourceExplorer({
  files,
  isLoading,
  error,
  onDownloadZip,
  isExporting,
}: AndroidSourceExplorerProps) {
  const [search, setSearch] = useState('');
  const [selectedPath, setSelectedPath] = useState<string>(
    'app/src/main/java/com/mahiai/assistant/ui/screens/HudHomeScreen.kt'
  );

  const filteredFiles = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return files;
    return files.filter(
      (f) => f.path.toLowerCase().includes(q) || (!f.isBinary && f.content.toLowerCase().includes(q))
    );
  }, [files, search]);

  const activeFile = useMemo(() => {
    return (
      filteredFiles.find((f) => f.path === selectedPath) ||
      files.find((f) => f.path === selectedPath) ||
      filteredFiles[0] ||
      files[0] ||
      null
    );
  }, [filteredFiles, files, selectedPath]);

  if (isLoading) {
    return (
      <div className="rounded-2xl border border-slate-200 dark:border-[#2A234E] bg-white dark:bg-[#110E22] p-8 text-center text-sm text-slate-500 dark:text-slate-400">
        Loading native Android Kotlin &amp; Jetpack Compose project files...
      </div>
    );
  }

  if (error) {
    return (
      <div className="rounded-2xl border border-rose-500/30 bg-rose-500/10 p-6 text-sm text-rose-300">
        Could not load Android source files: {error}
      </div>
    );
  }

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
      {/* File Sidebar */}
      <aside className="lg:col-span-4 rounded-2xl border border-slate-200 dark:border-[#2A234E] bg-white dark:bg-[#110E22] overflow-hidden">
        <div className="p-4 border-b border-slate-200 dark:border-[#2A234E] space-y-3">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <FolderOpen className="w-4 h-4 text-violet-500" />
              <h2 className="text-sm font-semibold text-slate-900 dark:text-white">
                Project Files ({files.length})
              </h2>
            </div>
            <button
              type="button"
              onClick={onDownloadZip}
              disabled={isExporting || files.length === 0}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium bg-violet-600 text-white hover:bg-violet-500 disabled:opacity-50 transition-colors whitespace-nowrap shrink-0"
            >
              <Download className="w-3.5 h-3.5" />
              <span>{isExporting ? 'Packing...' : 'Export ZIP'}</span>
            </button>
          </div>
          <div className="relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search Kotlin, XML, Gradle files..."
              className="w-full pl-9 pr-3 py-2 text-xs rounded-xl border border-slate-200 dark:border-[#2A234E] bg-slate-50 dark:bg-[#090814] text-slate-900 dark:text-slate-100 focus:outline-none focus:border-violet-500"
            />
          </div>
        </div>

        <div className="max-h-[600px] overflow-y-auto divide-y divide-slate-100 dark:divide-[#1F1A3B]">
          {filteredFiles.map((file) => {
            const isSelected = activeFile?.path === file.path;
            return (
              <button
                key={file.path}
                type="button"
                onClick={() => setSelectedPath(file.path)}
                className={`w-full text-left px-4 py-2.5 flex items-center gap-2.5 text-xs transition-colors ${
                  isSelected
                    ? 'bg-violet-600/15 text-violet-700 dark:text-violet-300 font-medium'
                    : 'text-slate-600 dark:text-slate-300 hover:bg-slate-50 dark:hover:bg-[#191532]'
                }`}
              >
                <FileCode2 className="w-3.5 h-3.5 shrink-0 text-blue-500" />
                <span className="truncate font-mono">{file.path}</span>
              </button>
            );
          })}
          {filteredFiles.length === 0 && (
            <div className="p-6 text-center text-xs text-slate-500">
              No files match "{search}".
            </div>
          )}
        </div>
      </aside>

      {/* Code / Image Viewer */}
      <section className="lg:col-span-8 space-y-3">
        {activeFile ? (
          activeFile.isBinary ? (
            <div className="rounded-2xl border border-slate-200 dark:border-[#2A234E] bg-[#090814] p-6 space-y-4">
              <div className="flex items-center justify-between gap-4">
                <p className="font-mono text-xs text-slate-300 truncate">{activeFile.path}</p>
                <span className="text-xs text-emerald-400 shrink-0">Android Drawable Asset</span>
              </div>
              <div className="flex justify-center bg-black/50 rounded-xl p-4">
                <img
                  src={`data:image/jpeg;base64,${activeFile.content}`}
                  alt={activeFile.path}
                  className="max-h-[460px] rounded-xl object-contain border border-emerald-500/30"
                />
              </div>
            </div>
          ) : (
            <>
              <div className="flex items-center justify-between gap-4 px-1">
                <p className="font-mono text-xs text-slate-600 dark:text-slate-300 truncate">
                  {activeFile.path}
                </p>
                <span className="text-xs text-slate-500 dark:text-slate-400 tabular-nums shrink-0">
                  {activeFile.content.split('\n').length} lines
                </span>
              </div>
              <CodeBlock language={activeFile.language} code={activeFile.content} />
            </>
          )
        ) : null}
      </section>
    </div>
  );
}
