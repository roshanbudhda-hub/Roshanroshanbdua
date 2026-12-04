import { BookmarkPlus, Check, Copy } from 'lucide-react';
import { Fragment, useState } from 'react';

interface CodeBlockProps {
  language: string;
  code: string;
  compact?: boolean;
  showLineNumbers?: boolean;
  onSave?: (code: string) => void;
}

const KEYWORDS = new Set([
  'fun',
  'val',
  'var',
  'class',
  'object',
  'interface',
  'data',
  'sealed',
  'enum',
  'override',
  'suspend',
  'return',
  'if',
  'else',
  'elif',
  'when',
  'for',
  'while',
  'import',
  'from',
  'as',
  'def',
  'with',
  'yield',
  'lambda',
  'pass',
  'break',
  'continue',
  'in',
  'is',
  'not',
  'and',
  'or',
  'package',
  'private',
  'public',
  'protected',
  'static',
  'void',
  'new',
  'try',
  'catch',
  'except',
  'finally',
  'throw',
  'raise',
  'function',
  'const',
  'let',
  'async',
  'await',
  'export',
  'default',
  'true',
  'false',
  'True',
  'False',
  'None',
  'null',
  'plugins',
  'android',
  'dependencies',
  'implementation',
]);

function highlightLine(line: string) {
  const tokenRegex =
    /(\/\/.*$|#.*$|\/\*.*?\*\/|<!--.*?-->|"[^"\n]*"|'[^'\n]*'|`[^`\n]*`|<\/?[a-zA-Z0-9-]+>?|\b\d+(?:\.\d+)?\b|\b[A-Za-z_][A-Za-z0-9_]*\b)/g;
  const parts: Array<{ text: string; className: string }> = [];
  let lastIndex = 0;

  let match: RegExpExecArray | null;
  while ((match = tokenRegex.exec(line)) !== null) {
    if (match.index > lastIndex) {
      parts.push({
        text: line.slice(lastIndex, match.index),
        className: 'text-slate-200',
      });
    }
    const token = match[0];
    let className = 'text-slate-200';
    if (
      token.startsWith('//') ||
      token.startsWith('#') ||
      token.startsWith('/*') ||
      token.startsWith('<!--')
    ) {
      className = 'text-slate-500';
    } else if (token.startsWith('"') || token.startsWith("'") || token.startsWith('`')) {
      className = 'text-emerald-400';
    } else if (token.startsWith('<')) {
      className = 'text-cyan-400';
    } else if (/^\d/.test(token)) {
      className = 'text-amber-300';
    } else if (KEYWORDS.has(token)) {
      className = 'text-violet-400 font-medium';
    } else if (/^[A-Z]/.test(token)) {
      className = 'text-sky-300';
    }
    parts.push({ text: token, className });
    lastIndex = tokenRegex.lastIndex;
  }

  if (lastIndex < line.length) {
    parts.push({ text: line.slice(lastIndex), className: 'text-slate-200' });
  }

  return parts.length > 0 ? parts : [{ text: line, className: 'text-slate-200' }];
}

export function CodeBlock({
  language,
  code,
  compact = false,
  showLineNumbers = false,
  onSave,
}: CodeBlockProps) {
  const [copied, setCopied] = useState(false);
  const [saved, setSaved] = useState(false);

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(code);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  };

  const handleSave = () => {
    if (!onSave) return;
    onSave(code);
    setSaved(true);
    setTimeout(() => setSaved(false), 1800);
  };

  const lines = code.split('\n');

  return (
    <div className="rounded-xl overflow-hidden border border-cyan-500/25 bg-[#050811] text-left">
      <div className="flex items-center justify-between px-3 py-2 bg-[#0B1020] border-b border-cyan-500/20">
        <span className="font-mono text-[11px] uppercase tracking-wider text-cyan-300">
          {language || 'code'}
        </span>
        <div className="flex items-center gap-1">
          {onSave && (
            <button
              type="button"
              onClick={handleSave}
              className="inline-flex items-center gap-1 px-2 py-1 rounded-lg text-[11px] font-medium text-sky-300 hover:bg-sky-500/15 transition-colors"
            >
              {saved ? (
                <>
                  <Check className="w-3.5 h-3.5 text-[#39FF14]" />
                  <span className="text-[#39FF14]">Saved</span>
                </>
              ) : (
                <>
                  <BookmarkPlus className="w-3.5 h-3.5" />
                  <span>Save</span>
                </>
              )}
            </button>
          )}
          <button
            type="button"
            onClick={handleCopy}
            className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-xs font-medium text-violet-200 hover:bg-violet-500/20 transition-colors"
          >
            {copied ? (
              <>
                <Check className="w-3.5 h-3.5 text-emerald-400" />
                <span className="text-emerald-400">Copied</span>
              </>
            ) : (
              <>
                <Copy className="w-3.5 h-3.5" />
                <span>Copy</span>
              </>
            )}
          </button>
        </div>
      </div>
      <pre
        className={`overflow-x-auto font-mono ${
          compact ? 'text-xs leading-5 p-3' : 'text-[13px] leading-6 p-4'
        }`}
      >
        <code>
          {lines.map((line, idx) => (
            <div key={idx} className="whitespace-pre flex">
              {showLineNumbers && (
                <span className="select-none w-7 shrink-0 text-right pr-3 text-slate-600">
                  {idx + 1}
                </span>
              )}
              <span>
                {highlightLine(line).map((part, pIdx) => (
                  <Fragment key={pIdx}>
                    <span className={part.className}>{part.text}</span>
                  </Fragment>
                ))}
              </span>
            </div>
          ))}
        </code>
      </pre>
    </div>
  );
}

export type ParsedSegment =
  | { type: 'text'; value: string }
  | { type: 'code'; language: string; value: string };

export function parseMarkdownSegments(raw: string): ParsedSegment[] {
  const regex = /```([a-zA-Z0-9_-]*)\n([\s\S]*?)```/g;
  const segments: ParsedSegment[] = [];
  let cursor = 0;

  let match: RegExpExecArray | null;
  while ((match = regex.exec(raw)) !== null) {
    if (match.index > cursor) {
      const text = raw.slice(cursor, match.index).trim();
      if (text) segments.push({ type: 'text', value: text });
    }
    segments.push({
      type: 'code',
      language: match[1] || 'code',
      value: match[2].replace(/\n$/, ''),
    });
    cursor = regex.lastIndex;
  }

  if (cursor < raw.length) {
    const tail = raw.slice(cursor).trim();
    if (tail) segments.push({ type: 'text', value: tail });
  }

  return segments.length > 0 ? segments : [{ type: 'text', value: raw }];
}
