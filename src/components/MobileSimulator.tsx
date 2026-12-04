import {
  AlarmClock,
  Bell,
  Bookmark,
  Check,
  ChevronDown,
  ChevronRight,
  Clock,
  Code2,
  Copy,
  Database,
  ExternalLink,
  Flashlight,
  History,
  Home,
  Languages,
  Menu,
  MessageSquare,
  Mic,
  MicOff,
  Moon,
  Music,
  Pause,
  Play,
  Plus,
  Send,
  Settings,
  Share2,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Square,
  Sun,
  Trash2,
  User,
  Volume2,
  VolumeX,
  Wifi,
  WifiOff,
  X,
  Zap,
} from 'lucide-react';
import { AnimatePresence, motion } from 'motion/react';
import { useEffect, useMemo, useRef, useState } from 'react';
import mahiAvatar from '../assets/images/mahi_anime_avatar_1796381063139.jpg';
import mahiHudBg from '../assets/images/mahi_anime_hud_bg_1796381062422.jpg';
import {
  APK_BUILD_INSTRUCTIONS,
  CODE_TEMPLATES,
  evaluateOfflineReply,
  LANGUAGE_LABELS,
  OFFLINE_FAQS,
  SIMULATED_ANDROID_APPS,
  VOICE_TONE_OPTIONS,
  type CodeAssistantModeId,
  type CodeLanguageId,
  type LanguageCode,
  type SimAndroidCommand,
  type SimulatedAndroidApp,
  type VoiceToneId,
} from '../data/offlineEngine';
import { ApkBuilderWorkspace } from './ApkBuilderWorkspace';
import { CodeBlock, parseMarkdownSegments } from './CodeBlock';
import { MahiOrb } from './MahiOrb';

const HUD_PARTICLES = [
  { left: '12%', top: '20%', size: 4, delay: 0, duration: 5.2, color: 'bg-[#39FF14]' },
  { left: '86%', top: '18%', size: 5, delay: 0.7, duration: 4.8, color: 'bg-cyan-400' },
  { left: '22%', top: '38%', size: 3, delay: 1.2, duration: 6.1, color: 'bg-violet-400' },
  { left: '78%', top: '34%', size: 4, delay: 0.4, duration: 5.5, color: 'bg-blue-400' },
  { left: '10%', top: '56%', size: 5, delay: 1.5, duration: 5.0, color: 'bg-cyan-300' },
  { left: '90%', top: '52%', size: 4, delay: 0.9, duration: 6.4, color: 'bg-[#39FF14]' },
  { left: '30%', top: '68%', size: 4, delay: 0.2, duration: 5.8, color: 'bg-violet-400' },
  { left: '70%', top: '70%', size: 5, delay: 1.1, duration: 4.9, color: 'bg-blue-400' },
  { left: '16%', top: '80%', size: 3, delay: 1.8, duration: 5.4, color: 'bg-[#39FF14]' },
  { left: '84%', top: '79%', size: 4, delay: 0.6, duration: 5.7, color: 'bg-cyan-400' },
  { left: '48%', top: '24%', size: 3, delay: 1.4, duration: 6.2, color: 'bg-blue-300' },
  { left: '54%', top: '82%', size: 4, delay: 0.3, duration: 5.1, color: 'bg-violet-300' },
] as const;

export interface SimChatMessage {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  language: LanguageCode;
  mode: 'online' | 'offline';
  timestamp: number;
}

export interface SimOfflineNote {
  id: string;
  title: string;
  body: string;
  updatedAt: number;
}

export interface SimSavedSnippet {
  id: string;
  title: string;
  language: string;
  code: string;
  savedAt: number;
}

export interface SimVoiceCommandRecord {
  id: string;
  spokenPhrase: string;
  actionTitle: string;
  outcome: 'EXECUTED' | 'CANCELLED' | 'RESTRICTED';
  timestamp: number;
}

export interface SimNotificationItem {
  id: string;
  title: string;
  detail: string;
  timestamp: number;
}

export type ConnectionTestState =
  | { status: 'idle' }
  | { status: 'testing' }
  | { status: 'success'; latencyMs: number; model: string }
  | { status: 'error'; message: string };

export type SimTab = 'home' | 'chat' | 'voice' | 'triggers' | 'settings';
export type HudVisualMode = 'ai' | 'simple';
export type GeminiModelChoice = 'gemini-4-hydrogen' | 'gemini-3.1-flash-lite' | 'offline-local';

const GEMINI_CHOICE_LABELS: Record<GeminiModelChoice, string> = {
  'gemini-4-hydrogen': 'Gemini Flash',
  'gemini-3.1-flash-lite': 'Gemini Lite',
  'offline-local': 'Offline Brain',
};

const CODE_MODE_LABELS: Array<{ id: CodeAssistantModeId; label: string }> = [
  { id: 'generate', label: 'Generate' },
  { id: 'explain', label: 'Explain' },
  { id: 'debug', label: 'Debug' },
  { id: 'android-project', label: 'Android Project' },
];

const CODE_LANG_OPTIONS: Array<{ id: CodeLanguageId; label: string }> = [
  { id: 'kotlin', label: 'Kotlin' },
  { id: 'java', label: 'Java' },
  { id: 'python', label: 'Python' },
  { id: 'html', label: 'HTML' },
  { id: 'css', label: 'CSS' },
  { id: 'javascript', label: 'JavaScript' },
];

const ONBOARDING_SLIDES = [
  {
    badge: 'HOLOGRAPHIC VOICE AI',
    title: 'Meet MAHI AI',
    body: 'A personal JARVIS-style voice assistant designed for fast, clear assistance in English, Nepali, and Hindi.',
  },
  {
    badge: 'SAFE DEVICE CONTROL',
    title: 'Natural Voice Commands',
    body: 'Open YouTube or WhatsApp, control media playback, set alarms after confirmation, toggle flashlight, and check timers or time.',
  },
  {
    badge: 'MULTI-LANGUAGE CODING',
    title: 'Built-In Coding Studio',
    body: 'Generate, explain, and debug Kotlin, Java, Python, HTML, CSS, and JavaScript, or organize multi-file Android projects and save snippets.',
  },
  {
    badge: 'ONLINE + OFFLINE',
    title: 'Always Ready',
    body: 'Powered online by Gemini via Firebase AI Logic with App Check protection, plus local FAQs, notes, and calculator tools offline.',
  },
];

interface ParsedFileBlock {
  fileName: string;
  language: string;
  content: string;
}

function extractProjectFiles(output: string): ParsedFileBlock[] {
  const regex = /^\/\/\s*File:\s*(.+?)\s*\n```([a-zA-Z0-9_-]*)\n([\s\S]*?)```/gm;
  const results: ParsedFileBlock[] = [];
  let match: RegExpExecArray | null;
  while ((match = regex.exec(output)) !== null) {
    results.push({
      fileName: match[1].trim(),
      language: match[2] || 'kotlin',
      content: match[3].trimEnd(),
    });
  }
  return results;
}

interface MobileSimulatorProps {
  userName: string;
  onChangeUserName: (name: string) => void;
  language: LanguageCode;
  onChangeLanguage: (lang: LanguageCode) => void;
  hudMode: HudVisualMode;
  onChangeHudMode: (mode: HudVisualMode) => void;
  geminiChoice: GeminiModelChoice;
  onChangeGeminiChoice: (choice: GeminiModelChoice) => void;
  offlineForced: boolean;
  onToggleOfflineForced: (forced: boolean) => void;
  browserOnline: boolean;
  ttsAutoSpeak: boolean;
  onToggleTtsAutoSpeak: (enabled: boolean) => void;
  autoWelcomeEnabled: boolean;
  onToggleAutoWelcome: (enabled: boolean) => void;
  conversationMemoryEnabled: boolean;
  onToggleConversationMemory: (enabled: boolean) => void;
  voiceTone: VoiceToneId;
  onChangeVoiceTone: (tone: VoiceToneId) => void;
  speechRate: number;
  onChangeSpeechRate: (rate: number) => void;
  darkTheme: boolean;
  onToggleDarkTheme: (dark: boolean) => void;
  messages: SimChatMessage[];
  onSendMessage: (text: string) => Promise<void>;
  onClearMessages: () => void;
  isGenerating: boolean;
  notes: SimOfflineNote[];
  onSaveNote: (title: string, body: string, existingId?: string) => void;
  onDeleteNote: (id: string) => void;
  savedSnippets: SimSavedSnippet[];
  onSaveSnippet: (title: string, language: string, code: string) => void;
  onDeleteSnippet: (id: string) => void;
  voiceCommands: SimVoiceCommandRecord[];
  onClearVoiceCommands: () => void;
  notifications: SimNotificationItem[];
  onClearNotifications: () => void;
  pendingCommand: SimAndroidCommand | null;
  onConfirmPendingCommand: () => void;
  onDismissPendingCommand: () => void;
  flashlightOn: boolean;
  mediaPlaying: boolean;
  speakingId: string | null;
  onSpeakText: (id: string, text: string) => void;
  onStopSpeaking: () => void;
  showSplash: boolean;
  onFinishSplash: () => void;
  onReplaySplash: () => void;
  hasCompletedOnboarding: boolean;
  onCompleteOnboarding: () => void;
  onReplayOnboarding: () => void;
  connectionTestState: ConnectionTestState;
  onTestGeminiConnection: () => Promise<void>;
  onShareMahiAi: () => void;
}

export function MobileSimulator({
  userName,
  onChangeUserName,
  language,
  onChangeLanguage,
  hudMode,
  onChangeHudMode,
  geminiChoice,
  onChangeGeminiChoice,
  offlineForced,
  onToggleOfflineForced,
  browserOnline,
  ttsAutoSpeak,
  onToggleTtsAutoSpeak,
  autoWelcomeEnabled,
  onToggleAutoWelcome,
  conversationMemoryEnabled,
  onToggleConversationMemory,
  voiceTone,
  onChangeVoiceTone,
  speechRate,
  onChangeSpeechRate,
  darkTheme,
  onToggleDarkTheme,
  messages,
  onSendMessage,
  onClearMessages,
  isGenerating,
  notes,
  onSaveNote,
  onDeleteNote,
  savedSnippets,
  onSaveSnippet,
  onDeleteSnippet,
  voiceCommands,
  onClearVoiceCommands,
  notifications,
  onClearNotifications,
  pendingCommand,
  onConfirmPendingCommand,
  onDismissPendingCommand,
  flashlightOn,
  mediaPlaying,
  speakingId,
  onSpeakText,
  onStopSpeaking,
  showSplash,
  onFinishSplash,
  onReplaySplash,
  hasCompletedOnboarding,
  onCompleteOnboarding,
  onReplayOnboarding,
  connectionTestState,
  onTestGeminiConnection,
  onShareMahiAi,
}: MobileSimulatorProps) {
  const [activeTab, setActiveTab] = useState<SimTab>('home');
  const [triggersSubTab, setTriggersSubTab] = useState<
    'builder' | 'coding' | 'apps' | 'offline' | 'log'
  >('builder');
  const [onboardingStep, setOnboardingStep] = useState(0);
  const [bgImageFailed, setBgImageFailed] = useState(false);
  const [avatarImageFailed, setAvatarImageFailed] = useState(false);
  const [micPermStatus, setMicPermStatus] = useState<'unknown' | 'granted' | 'denied' | 'prompt'>(
    'unknown'
  );

  const [inputText, setInputText] = useState('');
  const [isListening, setIsListening] = useState(false);
  const [voiceFeedback, setVoiceFeedback] = useState<string | null>(null);
  const [nameDraft, setNameDraft] = useState(userName);

  // HUD Drawers & Modals
  const [menuOpen, setMenuOpen] = useState(false);
  const [alertsOpen, setAlertsOpen] = useState(false);
  const [geminiDropdownOpen, setGeminiDropdownOpen] = useState(false);

  // Coding Studio state
  const [selectedCodeLang, setSelectedCodeLang] = useState<CodeLanguageId>('kotlin');
  const [selectedCodeMode, setSelectedCodeMode] = useState<CodeAssistantModeId>('generate');
  const [codePrompt, setCodePrompt] = useState('');
  const [codeOutput, setCodeOutput] = useState('');
  const [isCodeLoading, setIsCodeLoading] = useState(false);
  const [selectedFileTab, setSelectedFileTab] = useState(0);
  const [showApkGuide, setShowApkGuide] = useState(false);
  const [showSavedSnippets, setShowSavedSnippets] = useState(false);
  const [copiedFile, setCopiedFile] = useState(false);

  // Offline Hub state
  const [offlineSubTab, setOfflineSubTab] = useState<'faq' | 'notes'>('faq');
  const [faqQuery, setFaqQuery] = useState('');
  const [noteModalOpen, setNoteModalOpen] = useState(false);
  const [editingNote, setEditingNote] = useState<SimOfflineNote | null>(null);
  const [noteTitle, setNoteTitle] = useState('');
  const [noteBody, setNoteBody] = useState('');

  // App Launcher state
  const [appSearch, setAppSearch] = useState('');
  const [pendingApp, setPendingApp] = useState<SimulatedAndroidApp | null>(null);
  const [launchNotice, setLaunchNotice] = useState<string | null>(null);

  const chatEndRef = useRef<HTMLDivElement | null>(null);
  const recognitionRef = useRef<{ stop: () => void } | null>(null);

  const effectiveOnline = browserOnline && !offlineForced && geminiChoice !== 'offline-local';
  const isSpeaking = speakingId !== null;
  const projectFiles = useMemo(() => extractProjectFiles(codeOutput), [codeOutput]);

  useEffect(() => {
    setNameDraft(userName);
  }, [userName]);

  useEffect(() => {
    if (typeof navigator !== 'undefined' && navigator.permissions?.query) {
      void navigator.permissions
        .query({ name: 'microphone' as PermissionName })
        .then((res) => {
          setMicPermStatus(res.state);
          res.onchange = () => setMicPermStatus(res.state);
        })
        .catch(() => {
          setMicPermStatus('unknown');
        });
    }
  }, []);

  const handleCheckMicPermission = async () => {
    if (typeof navigator === 'undefined' || !navigator.mediaDevices?.getUserMedia) {
      setVoiceFeedback('Microphone permission API is unavailable in this browser view.');
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      stream.getTracks().forEach((track) => track.stop());
      setMicPermStatus('granted');
    } catch {
      setMicPermStatus('denied');
    }
  };

  useEffect(() => {
    setSelectedFileTab(0);
  }, [codeOutput]);

  useEffect(() => {
    if (showSplash) {
      const timer = setTimeout(onFinishSplash, 1400);
      return () => clearTimeout(timer);
    }
  }, [showSplash, onFinishSplash]);

  useEffect(() => {
    if (!hasCompletedOnboarding) {
      setOnboardingStep(0);
    }
  }, [hasCompletedOnboarding]);

  useEffect(() => {
    chatEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages.length, isGenerating]);

  const handleToggleSpeaker = () => {
    const next = !ttsAutoSpeak;
    onToggleTtsAutoSpeak(next);
    if (!next) {
      onStopSpeaking();
    }
  };

  const toggleVoiceInput = () => {
    setVoiceFeedback(null);
    if (isSpeaking) {
      onStopSpeaking();
      return;
    }
    if (isListening) {
      recognitionRef.current?.stop();
      setIsListening(false);
      return;
    }

    const win = window as unknown as {
      SpeechRecognition?: new () => {
        lang: string;
        interimResults: boolean;
        maxAlternatives: number;
        onresult: (event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void;
        onerror: (event: { error: string }) => void;
        onend: () => void;
        start: () => void;
        stop: () => void;
      };
      webkitSpeechRecognition?: new () => {
        lang: string;
        interimResults: boolean;
        maxAlternatives: number;
        onresult: (event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void;
        onerror: (event: { error: string }) => void;
        onend: () => void;
        start: () => void;
        stop: () => void;
      };
    };

    const SpeechRecognitionCtor = win.SpeechRecognition || win.webkitSpeechRecognition;
    if (!SpeechRecognitionCtor) {
      setVoiceFeedback(
        'Microphone voice recognition is unavailable in this browser view. Type a command below or tap a preset in Voice.'
      );
      return;
    }

    try {
      const recognition = new SpeechRecognitionCtor();
      recognition.lang = LANGUAGE_LABELS[language].bcp47;
      recognition.interimResults = false;
      recognition.maxAlternatives = 1;
      recognition.onresult = (event) => {
        const transcript = event.results?.[0]?.[0]?.transcript?.trim();
        if (transcript) {
          setInputText(transcript);
          void onSendMessage(transcript);
        }
        setIsListening(false);
      };
      recognition.onerror = (event) => {
        setVoiceFeedback(
          event.error === 'not-allowed'
            ? 'Microphone permission denied. Allow microphone access to use voice.'
            : `Voice input paused (${event.error}).`
        );
        setIsListening(false);
      };
      recognition.onend = () => setIsListening(false);
      recognitionRef.current = recognition;
      setIsListening(true);
      recognition.start();
    } catch {
      setVoiceFeedback('Could not start voice input.');
      setIsListening(false);
    }
  };

  const handlePromptSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = inputText.trim();
    if (!trimmed || isGenerating) return;
    setInputText('');
    await onSendMessage(trimmed);
  };

  const handleGenerateCode = async () => {
    const trimmed = codePrompt.trim();
    if (!trimmed || isCodeLoading) return;
    setIsCodeLoading(true);

    if (!effectiveOnline) {
      setCodeOutput(evaluateOfflineReply(`${selectedCodeLang} ${trimmed}`, language));
      setIsCodeLoading(false);
      return;
    }

    const structuredPrompt =
      selectedCodeMode === 'explain'
        ? `Explain this ${selectedCodeLang} code or concept clearly step-by-step, highlighting edge cases and best practices:\n${trimmed}`
        : selectedCodeMode === 'debug'
          ? `Debug this ${selectedCodeLang} issue or code, explain the root cause, and provide the corrected implementation:\n${trimmed}`
          : selectedCodeMode === 'android-project'
            ? `Organize a complete ${selectedCodeLang} Android feature into project files (starting each file with "// File: ...") with Galaxy A07 APK build notes: ${trimmed}`
            : `Write a clean, working ${selectedCodeLang} example for: ${trimmed}. Explain how it works.`;

    try {
      const res = await fetch('/api/chat', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          prompt: structuredPrompt,
          language,
          userName,
          codeLanguage: selectedCodeLang,
          codeMode: selectedCodeMode,
          model: geminiChoice,
        }),
      });
      const data = (await res.json()) as { reply?: string; error?: string };
      if (!res.ok || !data.reply) {
        setCodeOutput(
          `Gemini error: ${data.error || 'Request failed.'}\n\n${evaluateOfflineReply(
            selectedCodeLang,
            language
          )}`
        );
      } else {
        setCodeOutput(data.reply);
      }
    } catch {
      setCodeOutput(evaluateOfflineReply(selectedCodeLang, language));
    } finally {
      setIsCodeLoading(false);
    }
  };

  const filteredFaqs = OFFLINE_FAQS.filter((faq) => {
    const q = faqQuery.trim().toLowerCase();
    if (!q) return true;
    return (
      faq.question.toLowerCase().includes(q) ||
      faq.category.toLowerCase().includes(q) ||
      faq.keywords.some((k) => k.toLowerCase().includes(q))
    );
  });

  const filteredApps = SIMULATED_ANDROID_APPS.filter((a) => {
    const q = appSearch.trim().toLowerCase();
    if (!q) return true;
    return a.label.toLowerCase().includes(q) || a.category.toLowerCase().includes(q);
  });

  const openNoteModal = (existing?: SimOfflineNote) => {
    if (existing) {
      setEditingNote(existing);
      setNoteTitle(existing.title);
      setNoteBody(existing.body);
    } else {
      setEditingNote(null);
      setNoteTitle('');
      setNoteBody('');
    }
    setNoteModalOpen(true);
  };

  const isSimple = hudMode === 'simple';
  const hudActive = isListening || isGenerating || isSpeaking;
  const displayName = userName?.trim() || 'Roshan';
  const homeSubtitle = isSpeaking
    ? 'MAHI AI is speaking...'
    : isListening
      ? 'Listening...'
      : language === 'ne'
        ? 'आज म तपाईंलाई कसरी सहयोग गर्न सक्छु?'
        : language === 'hi'
          ? 'आज मैं आपकी क्या मदद कर सकती हूँ?'
          : 'How can I assist you today?';

  const renderCenterOrb = (compact = false) => (
    <div className="flex flex-col items-center justify-center">
      <div
        className={`relative flex items-center justify-center ${
          compact ? 'w-44 h-44' : 'w-56 h-56'
        }`}
      >
        {!isSimple && (
          <>
            {/* Outer Neon Green & Cyan Orbital Ring */}
            <motion.svg
              viewBox="0 0 220 220"
              className="absolute inset-0 w-full h-full"
              animate={{ rotate: 360 }}
              transition={{
                duration: hudActive ? 3.0 : 11,
                repeat: Infinity,
                ease: 'linear',
              }}
            >
              <circle
                cx="110"
                cy="110"
                r="100"
                fill="none"
                stroke="#39FF14"
                strokeWidth="2.2"
                strokeDasharray="104 54 68 38"
                strokeLinecap="round"
                opacity="0.88"
              />
              <circle
                cx="110"
                cy="110"
                r="92"
                fill="none"
                stroke="#22D3EE"
                strokeWidth="1.6"
                strokeDasharray="78 60"
                strokeLinecap="round"
                opacity="0.72"
              />
            </motion.svg>

            {/* Middle Crimson Red & Purple Holographic Ring */}
            <motion.svg
              viewBox="0 0 220 220"
              className="absolute inset-0 w-full h-full"
              animate={{ rotate: -360 }}
              transition={{
                duration: hudActive ? 2.2 : 7.5,
                repeat: Infinity,
                ease: 'linear',
              }}
            >
              <ellipse
                cx="110"
                cy="110"
                rx="82"
                ry="68"
                fill="none"
                stroke={isListening ? '#39FF14' : isSpeaking ? '#8B5CF6' : '#FF2E4C'}
                strokeWidth="2.4"
                strokeDasharray="148 44"
                strokeLinecap="round"
              />
              <circle
                cx="110"
                cy="110"
                r="63"
                fill="none"
                stroke="#8B5CF6"
                strokeWidth="1.8"
                strokeDasharray="8 8"
                opacity="0.85"
              />
            </motion.svg>
          </>
        )}

        {/* Voice Listening Expanding Ripple */}
        {isListening && (
          <motion.div
            animate={{ scale: [0.7, 1.35], opacity: [0.85, 0] }}
            transition={{ duration: 1.15, repeat: Infinity, ease: 'easeOut' }}
            className="absolute w-32 h-32 rounded-full border-2 border-[#39FF14] pointer-events-none"
          />
        )}

        {/* Red & Purple Holographic Aura Core */}
        <motion.div
          animate={
            hudActive
              ? { scale: [0.95, 1.14, 0.95], opacity: [0.65, 0.95, 0.65] }
              : { scale: [0.97, 1.05, 0.97], opacity: [0.48, 0.72, 0.48] }
          }
          transition={{ duration: hudActive ? 1.3 : 3.0, repeat: Infinity }}
          className={`absolute w-36 h-36 rounded-full blur-xl pointer-events-none ${
            isListening
              ? 'bg-gradient-to-tr from-[#39FF14]/45 via-cyan-400/35 to-violet-600/35'
              : 'bg-gradient-to-tr from-[#FF2E4C]/55 via-violet-600/45 to-blue-500/35'
          }`}
        />

        {/* Large Red & Purple Holographic Microphone Orb */}
        <motion.button
          type="button"
          onClick={toggleVoiceInput}
          aria-label="Central voice microphone"
          animate={hudActive ? { scale: [1, 1.07, 1] } : { scale: 1 }}
          transition={{ duration: 0.85, repeat: hudActive ? Infinity : 0 }}
          className={`relative z-10 w-24 h-24 rounded-full flex items-center justify-center border-2 transition-colors ${
            isListening
              ? 'bg-gradient-to-br from-emerald-500 via-emerald-800 to-indigo-950 border-[#39FF14] shadow-[0_0_32px_rgba(57,255,20,0.7)]'
              : isSpeaking
                ? 'bg-gradient-to-br from-violet-600 via-purple-900 to-rose-900 border-violet-400 shadow-[0_0_32px_rgba(139,92,246,0.75)]'
                : 'bg-gradient-to-br from-[#FF2E4C] via-[#8B1D5C] to-[#4C1D95] border-[#FF2E4C] shadow-[0_0_34px_rgba(255,46,76,0.65),0_0_24px_rgba(139,92,246,0.55)]'
          }`}
        >
          {isListening ? (
            <Square className="w-9 h-9 text-white" />
          ) : isSpeaking ? (
            <Volume2 className="w-9 h-9 text-white" />
          ) : (
            <Mic className="w-9 h-9 text-white" />
          )}
        </motion.button>
      </div>

      {/* Audio Waveform Visualizer (Zero Text Below) */}
      {!isSimple && (
        <div className="flex items-center justify-center gap-1.5 h-4 mt-2">
          {Array.from({ length: 20 }).map((_, idx) => (
            <motion.span
              key={idx}
              animate={
                hudActive
                  ? { height: ['4px', `${6 + ((idx * 5) % 11)}px`, '4px'] }
                  : { height: '4px' }
              }
              transition={{
                duration: 0.58,
                repeat: hudActive ? Infinity : 0,
                delay: idx * 0.04,
              }}
              className={`w-1 rounded-full ${
                isListening
                  ? idx % 2 === 0
                    ? 'bg-[#39FF14]'
                    : 'bg-cyan-400'
                  : isSpeaking
                    ? idx % 2 === 0
                      ? 'bg-violet-400'
                      : 'bg-[#FF2E4C]'
                    : idx % 4 === 0
                      ? 'bg-[#FF2E4C]'
                      : idx % 4 === 1
                        ? 'bg-violet-400'
                        : idx % 4 === 2
                          ? 'bg-[#39FF14]/90'
                          : 'bg-cyan-400/90'
              }`}
            />
          ))}
        </div>
      )}
    </div>
  );

  return (
    <div
      className={`relative mx-auto w-full max-w-[400px] h-[790px] rounded-[34px] border-[2.5px] border-[#39FF14] shadow-[0_0_28px_rgba(57,255,20,0.34),0_0_52px_rgba(139,92,246,0.22)] overflow-hidden flex flex-col transition-colors ${
        darkTheme ? 'bg-[#020307] text-slate-100' : 'bg-slate-50 text-slate-900'
      }`}
    >
      {/* Full-Screen Original Anime Female AI Assistant Character on Home HUD */}
      {activeTab === 'home' && !bgImageFailed && (
        <motion.img
          src={mahiHudBg}
          alt="MAHI AI futuristic anime assistant character"
          referrerPolicy="no-referrer"
          onError={() => setBgImageFailed(true)}
          animate={{ scale: hudActive ? [1, 1.03, 1] : [1, 1.015, 1] }}
          transition={{ duration: hudActive ? 3.2 : 8, repeat: Infinity, ease: 'easeInOut' }}
          className={`absolute inset-0 w-full h-full object-cover object-top pointer-events-none ${
            isSimple ? 'opacity-25' : 'opacity-90'
          }`}
        />
      )}

      {/* Holographic Purple & Blue Lighting Scrim */}
      <div
        className={`absolute inset-0 pointer-events-none ${
          darkTheme
            ? activeTab === 'home'
              ? 'bg-gradient-to-b from-[#03040A]/88 via-[#0B0622]/38 to-[#03040A]/92'
              : 'bg-[radial-gradient(circle_at_50%_38%,rgba(139,92,246,0.12),rgba(59,130,246,0.10)_38%,rgba(2,3,7,0.98)_76%)]'
            : 'bg-gradient-to-b from-slate-100 to-white'
        }`}
      />

      {/* Smooth Floating Holographic Particle Animations */}
      {activeTab === 'home' && !isSimple && (
        <div className="absolute inset-0 pointer-events-none overflow-hidden">
          {HUD_PARTICLES.map((p, idx) => (
            <motion.span
              key={idx}
              style={{
                left: p.left,
                top: p.top,
                width: `${p.size}px`,
                height: `${p.size}px`,
              }}
              animate={{
                y: [0, -18, 0],
                opacity: hudActive ? [0.25, 0.95, 0.25] : [0.18, 0.72, 0.18],
                scale: [0.9, 1.25, 0.9],
              }}
              transition={{
                duration: p.duration,
                repeat: Infinity,
                delay: p.delay,
                ease: 'easeInOut',
              }}
              className={`absolute rounded-full ${p.color} shadow-[0_0_8px_currentColor]`}
            />
          ))}
        </div>
      )}

      {/* Main Screen Content */}
      <div className="relative z-10 flex-1 overflow-y-auto flex flex-col">
        {activeTab === 'home' && (
          <div className="flex-1 flex flex-col justify-between p-3.5 gap-2">
            {/* Top HUD Header Row */}
            <div className="space-y-2.5">
              <div className="flex items-center justify-between gap-2">
                <button
                  type="button"
                  onClick={() => setMenuOpen(true)}
                  aria-label="Open HUD menu"
                  className="w-10 h-10 rounded-full bg-[#090D18]/85 border border-cyan-400/45 flex items-center justify-center text-white hover:border-[#39FF14] transition-colors shrink-0"
                >
                  <Menu className="w-4 h-4" />
                </button>

                <div className="flex items-center gap-2 flex-1 min-w-0 px-0.5">
                  <div className="relative w-10 h-10 rounded-full p-0.5 bg-gradient-to-tr from-[#39FF14] via-cyan-400 to-violet-500 flex items-center justify-center shrink-0">
                    {!avatarImageFailed ? (
                      <img
                        src={mahiAvatar}
                        alt="MAHI AI Avatar"
                        referrerPolicy="no-referrer"
                        onError={() => setAvatarImageFailed(true)}
                        className="w-full h-full rounded-full object-cover"
                      />
                    ) : (
                      <MahiOrb size={34} active={hudActive} />
                    )}
                  </div>
                  <div className="min-w-0">
                    <div className="flex items-center gap-1.5">
                      <span className="text-[10px] font-bold tracking-[0.16em] text-[#39FF14] uppercase">
                        MAHI AI
                      </span>
                      {flashlightOn && (
                        <Flashlight className="w-3 h-3 text-amber-300 shrink-0" />
                      )}
                      {mediaPlaying && (
                        <Music className="w-3 h-3 text-[#39FF14] shrink-0" />
                      )}
                    </div>
                    <p className="font-display text-sm font-bold tracking-tight text-white leading-tight truncate">
                      Hello, {displayName}.
                    </p>
                    <p className="text-[10px] text-slate-300 leading-tight truncate">
                      {homeSubtitle}
                    </p>
                  </div>
                </div>

                {/* Microphone ON / OFF Status Indicator */}
                <button
                  type="button"
                  onClick={toggleVoiceInput}
                  aria-label={isListening ? 'Turn microphone off' : 'Turn microphone on'}
                  className={`px-2 py-1.5 rounded-full border text-[10px] font-bold flex items-center gap-1 transition-colors shrink-0 ${
                    isListening
                      ? 'bg-[#39FF14]/20 border-[#39FF14] text-[#39FF14]'
                      : 'bg-[#090D18]/85 border-slate-700 text-slate-300 hover:border-[#39FF14]/60'
                  }`}
                >
                  {isListening ? (
                    <>
                      <Mic className="w-3 h-3" />
                      <span>ON</span>
                    </>
                  ) : (
                    <>
                      <MicOff className="w-3 h-3 text-slate-400" />
                      <span>OFF</span>
                    </>
                  )}
                </button>

                <button
                  type="button"
                  onClick={() => setAlertsOpen(true)}
                  aria-label="Notifications and HUD status"
                  className="relative w-10 h-10 rounded-full bg-[#090D18]/85 border border-violet-400/50 flex items-center justify-center text-cyan-300 hover:border-[#39FF14] transition-colors shrink-0"
                >
                  <Bell className="w-4 h-4" />
                  {notifications.length > 0 && (
                    <span className="absolute -top-0.5 -right-0.5 w-4 h-4 rounded-full bg-[#FF2E4C] text-[9px] font-bold text-white flex items-center justify-center">
                      {Math.min(9, notifications.length)}
                    </span>
                  )}
                </button>
              </div>

              {/* AI Mode / Simple + Gemini Selector + Speaker ON/OFF */}
              <div className="grid grid-cols-12 gap-1.5 items-center">
                <div className="col-span-5 grid grid-cols-2 p-0.5 rounded-xl bg-[#090D18]/85 border border-cyan-500/30">
                  <button
                    type="button"
                    onClick={() => onChangeHudMode('ai')}
                    className={`py-1.5 rounded-lg text-[10px] font-semibold transition-colors ${
                      hudMode === 'ai'
                        ? 'bg-violet-600/35 text-cyan-200'
                        : 'text-slate-400 hover:text-white'
                    }`}
                  >
                    AI Mode
                  </button>
                  <button
                    type="button"
                    onClick={() => onChangeHudMode('simple')}
                    className={`py-1.5 rounded-lg text-[10px] font-semibold transition-colors ${
                      hudMode === 'simple'
                        ? 'bg-violet-600/35 text-cyan-200'
                        : 'text-slate-400 hover:text-white'
                    }`}
                  >
                    Simple
                  </button>
                </div>

                <div className="col-span-4 relative">
                  <button
                    type="button"
                    onClick={() => setGeminiDropdownOpen((v) => !v)}
                    className="w-full py-1.5 px-2 rounded-xl bg-[#090D18]/85 border border-violet-400/40 text-[10px] font-semibold text-white flex items-center justify-between gap-1"
                  >
                    <span className="truncate">{GEMINI_CHOICE_LABELS[geminiChoice]}</span>
                    <ChevronDown className="w-3 h-3 text-cyan-300 shrink-0" />
                  </button>
                  {geminiDropdownOpen && (
                    <div className="absolute right-0 mt-1 w-36 rounded-xl bg-[#0B101D] border border-violet-400/45 shadow-xl z-30 py-1">
                      {(Object.keys(GEMINI_CHOICE_LABELS) as GeminiModelChoice[]).map((choice) => (
                        <button
                          key={choice}
                          type="button"
                          onClick={() => {
                            setGeminiDropdownOpen(false);
                            onChangeGeminiChoice(choice);
                            onToggleOfflineForced(choice === 'offline-local');
                          }}
                          className={`w-full text-left px-3 py-1.5 text-[11px] hover:bg-violet-500/20 ${
                            geminiChoice === choice ? 'text-[#39FF14] font-semibold' : 'text-slate-200'
                          }`}
                        >
                          {GEMINI_CHOICE_LABELS[choice]}
                        </button>
                      ))}
                    </div>
                  )}
                </div>

                <button
                  type="button"
                  onClick={handleToggleSpeaker}
                  className={`col-span-3 py-1.5 px-2 rounded-xl border text-[10px] font-bold flex items-center justify-center gap-1 transition-colors ${
                    ttsAutoSpeak
                      ? 'bg-[#39FF14]/20 border-[#39FF14] text-[#39FF14]'
                      : 'bg-[#090D18]/85 border-slate-700 text-slate-300'
                  }`}
                >
                  {ttsAutoSpeak ? (
                    <>
                      <Volume2 className="w-3.5 h-3.5" />
                      <span>ON</span>
                    </>
                  ) : (
                    <>
                      <VolumeX className="w-3.5 h-3.5" />
                      <span>OFF</span>
                    </>
                  )}
                </button>
              </div>

              {/* Multilingual Switcher */}
              <div className="flex items-center gap-1.5">
                {(['en', 'ne', 'hi'] as LanguageCode[]).map((code) => (
                  <button
                    key={code}
                    type="button"
                    onClick={() => onChangeLanguage(code)}
                    className={`px-2.5 py-1 rounded-lg text-[10px] font-medium border transition-colors ${
                      language === code
                        ? 'bg-gradient-to-r from-violet-600/55 to-blue-500/45 border-violet-400 text-white'
                        : 'bg-[#090D18]/80 border-slate-800 text-slate-300'
                    }`}
                  >
                    {LANGUAGE_LABELS[code].native}
                  </button>
                ))}
              </div>

              {!effectiveOnline && (
                <div className="px-2.5 py-1.5 rounded-xl bg-amber-500/15 border border-amber-500/35 flex items-center gap-2 text-[10px] text-amber-300">
                  <WifiOff className="w-3.5 h-3.5 shrink-0" />
                  <span>
                    {!browserOnline
                      ? 'No internet connection. Gemini unavailable; Offline Mode active.'
                      : 'Offline Brain selected. Local FAQ & Notes active.'}
                  </span>
                </div>
              )}

              {voiceFeedback && (
                <div className="px-2.5 py-1.5 rounded-xl bg-rose-500/15 border border-rose-500/35 flex items-center justify-between gap-2 text-[10px] text-rose-200">
                  <span>{voiceFeedback}</span>
                  <button
                    type="button"
                    onClick={() => setVoiceFeedback(null)}
                    className="underline shrink-0"
                  >
                    OK
                  </button>
                </div>
              )}
            </div>

            {/* Center Red & Purple Holographic AI Orb + Animated Rings + Microphone (ZERO Text Below) */}
            <div className="flex-1 flex flex-col items-center justify-center">
              {renderCenterOrb(false)}
            </div>

            {/* Clean Bottom Voice Command & Prompt Input Only */}
            <form onSubmit={handlePromptSubmit} className="flex items-center gap-2 pt-1">
              <input
                type="text"
                value={inputText}
                onChange={(e) => setInputText(e.target.value)}
                placeholder={
                  language === 'ne'
                    ? 'आदेश वा प्रश्न लेख्नुहोस्...'
                    : language === 'hi'
                      ? 'कमांड या सवाल लिखें...'
                      : 'Ask MAHI AI or speak a command...'
                }
                className="flex-1 min-w-0 px-3.5 py-2.5 text-xs rounded-full bg-[#090D18]/90 border border-violet-500/45 text-white placeholder:text-slate-400 focus:outline-none focus:border-[#39FF14]"
              />
              <button
                type="submit"
                disabled={!inputText.trim() || isGenerating}
                aria-label="Send prompt"
                className="w-10 h-10 rounded-full bg-gradient-to-r from-[#FF2E4C] to-violet-600 text-white flex items-center justify-center disabled:opacity-40 shrink-0"
              >
                <Send className="w-4 h-4" />
              </button>
            </form>
          </div>
        )}

        {activeTab === 'chat' && (
          <div className="flex flex-col h-full">
            <div className="px-3.5 py-2.5 border-b border-cyan-500/25 flex items-center justify-between gap-2 bg-[#050811]/85">
              <div className="flex items-center gap-2.5 min-w-0">
                <div className="w-9 h-9 rounded-full bg-[#080C18] border border-cyan-400/50 flex items-center justify-center shrink-0">
                  <MahiOrb size={32} active={isGenerating} />
                </div>
                <div className="min-w-0">
                  <p className="font-display text-sm font-bold truncate">MAHI AI · {userName}</p>
                  <p className="text-[10px] text-cyan-300 truncate">
                    {effectiveOnline ? GEMINI_CHOICE_LABELS[geminiChoice] : 'Offline Mode'} ·{' '}
                    {LANGUAGE_LABELS[language].native}
                    {conversationMemoryEnabled ? '' : ' · No Memory'}
                  </p>
                </div>
              </div>
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={handleToggleSpeaker}
                  className={`px-2 py-1 rounded-lg text-[10px] font-bold border ${
                    ttsAutoSpeak
                      ? 'border-[#39FF14] text-[#39FF14] bg-[#39FF14]/15'
                      : 'border-slate-700 text-slate-400'
                  }`}
                >
                  {ttsAutoSpeak ? 'Speaker ON' : 'Speaker OFF'}
                </button>
                {messages.length > 0 && (
                  <button
                    type="button"
                    onClick={onClearMessages}
                    aria-label="Clear chat history"
                    className="p-1.5 text-slate-400 hover:text-rose-400"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                )}
              </div>
            </div>

            <div className="flex-1 overflow-y-auto px-3 py-2.5 space-y-3">
              {messages.length === 0 ? (
                <div className="h-full flex flex-col items-center justify-center text-center px-4 space-y-3">
                  <MahiOrb size={64} active={false} />
                  <p className="text-xs text-slate-300">
                    Hello {userName}. Ask questions, run voice commands, or request code in
                    English, नेपाली, or हिन्दी.
                  </p>
                </div>
              ) : (
                messages.map((msg) => {
                  const isUser = msg.role === 'user';
                  const segments = parseMarkdownSegments(msg.content);
                  return (
                    <div
                      key={msg.id}
                      className={`flex ${isUser ? 'justify-end' : 'justify-start'}`}
                    >
                      <div
                        className={`max-w-[88%] rounded-2xl px-3.5 py-2.5 text-xs leading-relaxed space-y-2 ${
                          isUser
                            ? 'bg-gradient-to-br from-violet-600 to-blue-600 text-white rounded-br-sm'
                            : darkTheme
                              ? 'bg-[#090F1E]/95 border border-cyan-500/30 text-slate-100 rounded-bl-sm'
                              : 'bg-white border border-slate-200 text-slate-800 rounded-bl-sm'
                        }`}
                      >
                        {segments.map((seg, i) =>
                          seg.type === 'text' ? (
                            <p key={i} className="whitespace-pre-wrap break-words">
                              {seg.value}
                            </p>
                          ) : (
                            <CodeBlock
                              key={i}
                              language={seg.language}
                              code={seg.value}
                              compact
                              onSave={(code) =>
                                onSaveSnippet(
                                  `${seg.language.toUpperCase()} Chat Snippet`,
                                  seg.language,
                                  code
                                )
                              }
                            />
                          )
                        )}
                        {!isUser && (
                          <div className="flex items-center justify-between pt-1 text-[10px] text-slate-400">
                            <span>{msg.mode === 'online' ? 'Gemini' : 'Offline'}</span>
                            <button
                              type="button"
                              onClick={() => onSpeakText(msg.id, msg.content)}
                              className="inline-flex items-center gap-1 text-slate-300 hover:text-[#39FF14]"
                            >
                              {speakingId === msg.id ? (
                                <>
                                  <Square className="w-3 h-3 text-violet-400" />
                                  <span className="text-violet-300">Stop</span>
                                </>
                              ) : (
                                <>
                                  <Volume2 className="w-3.5 h-3.5" />
                                  <span>Speak</span>
                                </>
                              )}
                            </button>
                          </div>
                        )}
                      </div>
                    </div>
                  );
                })
              )}
              {isGenerating && (
                <div className="flex justify-start">
                  <div className="rounded-2xl px-3.5 py-2 bg-[#090F1E] border border-cyan-400/40 text-xs text-cyan-300">
                    MAHI AI is thinking...
                  </div>
                </div>
              )}
              <div ref={chatEndRef} />
            </div>

            <form
              onSubmit={handlePromptSubmit}
              className="p-2.5 border-t border-cyan-500/25 flex items-center gap-2 bg-[#050811]/85"
            >
              <button
                type="button"
                onClick={toggleVoiceInput}
                aria-label="Voice input"
                className={`w-10 h-10 rounded-full flex items-center justify-center shrink-0 ${
                  isListening
                    ? 'bg-[#39FF14] text-[#03100A]'
                    : 'bg-[#0F172A] text-cyan-200 border border-cyan-500/35'
                }`}
              >
                {isListening ? <MicOff className="w-4 h-4" /> : <Mic className="w-4 h-4" />}
              </button>
              <input
                type="text"
                value={inputText}
                onChange={(e) => setInputText(e.target.value)}
                placeholder="Ask MAHI AI or give a command..."
                className="flex-1 min-w-0 px-3.5 py-2 text-xs rounded-full bg-[#090D18] border border-cyan-500/35 text-white focus:outline-none focus:border-[#39FF14]"
              />
              <button
                type="submit"
                disabled={!inputText.trim() || isGenerating}
                className="w-10 h-10 rounded-full bg-[#39FF14] text-[#03100A] flex items-center justify-center disabled:opacity-40 shrink-0"
              >
                <Send className="w-4 h-4" />
              </button>
            </form>
          </div>
        )}

        {activeTab === 'voice' && (
          <div className="p-3.5 space-y-3">
            <div className="flex items-center justify-between gap-2">
              <div>
                <h2 className="font-display text-base font-bold">Voice Assistant Deck</h2>
                <p className="text-[11px] text-slate-400">
                  Real speech commands with confirmation before sensitive phone actions
                </p>
              </div>
              <span
                className={`px-2 py-0.5 rounded-full text-[10px] font-bold border ${
                  isListening
                    ? 'border-[#39FF14] text-[#39FF14] bg-[#39FF14]/15'
                    : 'border-slate-700 text-slate-400'
                }`}
              >
                {isListening ? 'Mic ON' : 'Mic OFF'}
              </span>
            </div>

            <div className="p-3 rounded-2xl bg-[#090F1E]/90 border border-[#39FF14]/35 flex flex-col items-center">
              {renderCenterOrb(true)}
            </div>

            {voiceFeedback && (
              <div className="px-3 py-2 rounded-xl bg-rose-500/15 border border-rose-500/35 text-[11px] text-rose-200 flex items-center justify-between gap-2">
                <span>{voiceFeedback}</span>
                <button
                  type="button"
                  onClick={() => setVoiceFeedback(null)}
                  className="underline shrink-0"
                >
                  OK
                </button>
              </div>
            )}

            <div className="grid grid-cols-2 gap-2">
              {(
                [
                  { label: 'Open YouTube', cmd: 'Open YouTube', icon: Play },
                  { label: 'Open WhatsApp', cmd: 'Open WhatsApp', icon: MessageSquare },
                  { label: 'Play Music', cmd: 'Play music', icon: Music },
                  {
                    label: mediaPlaying ? 'Pause Media' : 'Resume Media',
                    cmd: mediaPlaying ? 'Pause media' : 'Resume media',
                    icon: mediaPlaying ? Pause : Play,
                  },
                  { label: 'Clock & Timers', cmd: 'Open timer', icon: Clock },
                  { label: 'Set Alarm 7:00 AM', cmd: 'Set alarm for 7:00 AM', icon: AlarmClock },
                  {
                    label: flashlightOn ? 'Flashlight Off' : 'Flashlight On',
                    cmd: flashlightOn ? 'Turn off flashlight' : 'Turn on flashlight',
                    icon: Flashlight,
                  },
                  { label: 'Current Time', cmd: 'What time is it?', icon: Clock },
                  { label: 'Phone Settings', cmd: 'Open Settings', icon: Settings },
                  { label: 'Wi-Fi Restriction Demo', cmd: 'Turn on Wi-Fi', icon: ShieldCheck },
                ] as const
              ).map((preset) => {
                const Icon = preset.icon;
                return (
                  <button
                    key={preset.label}
                    type="button"
                    onClick={() => void onSendMessage(preset.cmd)}
                    className="p-2.5 rounded-xl bg-[#090F1E] border border-slate-800 hover:border-[#39FF14]/60 flex items-center gap-2 text-left transition-colors"
                  >
                    <Icon className="w-4 h-4 text-cyan-300 shrink-0" />
                    <span className="text-[11px] font-medium text-white truncate">
                      {preset.label}
                    </span>
                  </button>
                );
              })}
            </div>
          </div>
        )}

        {activeTab === 'triggers' && (
          <div className="p-3.5 space-y-3">
            <div className="flex items-center justify-between gap-2">
              <div>
                <h2 className="font-display text-base font-bold">Triggers &amp; Workspace</h2>
                <p className="text-[11px] text-slate-400">
                  APK Builder, Coding Studio, App Launcher, Offline Hub &amp; Voice Log
                </p>
              </div>
              <button
                type="button"
                onClick={() => {
                  setTriggersSubTab('coding');
                  setShowSavedSnippets((v) => !v);
                }}
                className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-[#090F1E] border border-cyan-500/35 text-[10px] font-semibold text-cyan-200"
              >
                <Bookmark className="w-3 h-3" />
                <span>Saved ({savedSnippets.length})</span>
              </button>
            </div>

            <div className="grid grid-cols-5 p-1 rounded-xl bg-[#090F1E] border border-cyan-500/25 gap-1">
              {(
                [
                  { id: 'builder', label: 'Builder' },
                  { id: 'coding', label: 'Coding' },
                  { id: 'apps', label: 'Apps' },
                  { id: 'offline', label: 'Offline' },
                  { id: 'log', label: 'Log' },
                ] as const
              ).map((t) => (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setTriggersSubTab(t.id)}
                  className={`py-1.5 rounded-lg text-[10px] font-semibold transition-colors ${
                    triggersSubTab === t.id
                      ? 'bg-violet-600/35 text-cyan-200'
                      : 'text-slate-400 hover:text-white'
                  }`}
                >
                  {t.label}
                </button>
              ))}
            </div>

            {triggersSubTab === 'builder' && (
              <ApkBuilderWorkspace
                compact
                appLanguage={language}
                effectiveOnline={effectiveOnline}
              />
            )}

            {triggersSubTab === 'apps' && (
              <div className="space-y-2.5">
                <input
                  type="text"
                  value={appSearch}
                  onChange={(e) => setAppSearch(e.target.value)}
                  placeholder="Filter installed apps..."
                  className="w-full px-3 py-2 text-xs rounded-xl bg-[#090F1E] border border-slate-700 text-white focus:outline-none focus:border-cyan-400"
                />
                {launchNotice && (
                  <div className="px-3 py-2 rounded-xl bg-[#39FF14]/15 border border-[#39FF14]/35 text-[11px] text-[#39FF14] flex justify-between">
                    <span>{launchNotice}</span>
                    <button type="button" onClick={() => setLaunchNotice(null)} className="underline">
                      OK
                    </button>
                  </div>
                )}
                {filteredApps.map((app) => (
                  <button
                    key={app.packageName}
                    type="button"
                    onClick={() => setPendingApp(app)}
                    className="w-full text-left p-3 rounded-xl bg-[#090F1E] border border-slate-800 hover:border-cyan-400/60 flex items-center justify-between gap-2"
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      <Smartphone className="w-4 h-4 text-cyan-300 shrink-0" />
                      <div className="min-w-0">
                        <p className="text-xs font-semibold truncate">{app.label}</p>
                        <p className="text-[10px] text-slate-400 truncate">{app.category}</p>
                      </div>
                    </div>
                    <ExternalLink className="w-4 h-4 text-slate-400 shrink-0" />
                  </button>
                ))}
              </div>
            )}

            {triggersSubTab === 'offline' && (
              <div className="space-y-2.5">
                <div className="flex items-center justify-between">
                  <div className="flex gap-2">
                    <button
                      type="button"
                      onClick={() => setOfflineSubTab('faq')}
                      className={`px-3 py-1 rounded-lg text-xs font-medium ${
                        offlineSubTab === 'faq'
                          ? 'bg-blue-600 text-white'
                          : 'bg-[#090F1E] text-slate-400'
                      }`}
                    >
                      FAQs ({OFFLINE_FAQS.length})
                    </button>
                    <button
                      type="button"
                      onClick={() => setOfflineSubTab('notes')}
                      className={`px-3 py-1 rounded-lg text-xs font-medium ${
                        offlineSubTab === 'notes'
                          ? 'bg-blue-600 text-white'
                          : 'bg-[#090F1E] text-slate-400'
                      }`}
                    >
                      Notes ({notes.length})
                    </button>
                  </div>
                  {offlineSubTab === 'notes' && (
                    <button
                      type="button"
                      onClick={() => openNoteModal()}
                      className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-xs font-semibold bg-[#39FF14] text-[#03100A]"
                    >
                      <Plus className="w-3.5 h-3.5" />
                      <span>Add</span>
                    </button>
                  )}
                </div>

                {offlineSubTab === 'faq' ? (
                  <div className="space-y-2">
                    <input
                      type="text"
                      value={faqQuery}
                      onChange={(e) => setFaqQuery(e.target.value)}
                      placeholder="Search local FAQs..."
                      className="w-full px-3 py-2 text-xs rounded-xl bg-[#090F1E] border border-slate-700 text-white"
                    />
                    {filteredFaqs.map((faq) => (
                      <div
                        key={faq.id}
                        className="p-3 rounded-xl bg-[#090F1E] border border-slate-800 space-y-1"
                      >
                        <p className="text-[10px] text-cyan-300">{faq.category}</p>
                        <p className="text-xs font-semibold">{faq.question}</p>
                        <p className="text-[11px] text-slate-400">{faq.answers[language]}</p>
                      </div>
                    ))}
                  </div>
                ) : (
                  <div className="space-y-2">
                    {notes.map((n) => (
                      <div
                        key={n.id}
                        className="p-3 rounded-xl bg-[#090F1E] border border-slate-800 flex items-start justify-between gap-2"
                      >
                        <button
                          type="button"
                          onClick={() => openNoteModal(n)}
                          className="text-left flex-1 min-w-0"
                        >
                          <p className="text-xs font-semibold truncate">{n.title}</p>
                          <p className="text-[11px] text-slate-400 line-clamp-2">{n.body}</p>
                        </button>
                        <button
                          type="button"
                          onClick={() => onDeleteNote(n.id)}
                          aria-label="Delete note"
                          className="p-1 text-slate-400 hover:text-rose-400"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {triggersSubTab === 'log' && (
              <div className="space-y-2.5">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-1.5 text-xs font-semibold">
                    <History className="w-4 h-4 text-violet-400" />
                    <span>Voice Command History</span>
                  </div>
                  {voiceCommands.length > 0 && (
                    <button
                      type="button"
                      onClick={onClearVoiceCommands}
                      className="text-[11px] text-rose-400 hover:underline"
                    >
                      Clear Log
                    </button>
                  )}
                </div>

                {voiceCommands.length === 0 ? (
                  <div className="p-3.5 rounded-xl bg-[#090F1E] border border-slate-800 space-y-1.5 text-xs">
                    <p className="font-semibold text-white">No voice commands recorded yet</p>
                    <p className="text-[11px] text-slate-400">
                      Try commands like &ldquo;Open YouTube&rdquo;, &ldquo;Play music&rdquo;,
                      &ldquo;Set alarm for 7:00 AM&rdquo;, or &ldquo;What time is it?&rdquo;.
                    </p>
                  </div>
                ) : (
                  <div className="space-y-2">
                    {voiceCommands.map((rec) => (
                      <div
                        key={rec.id}
                        className="p-3 rounded-xl bg-[#090F1E] border border-slate-800 space-y-1"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="text-xs font-semibold text-white truncate">
                            {rec.actionTitle}
                          </span>
                          <span
                            className={`px-1.5 py-0.5 rounded text-[9px] font-bold ${
                              rec.outcome === 'EXECUTED'
                                ? 'bg-[#39FF14]/15 text-[#39FF14]'
                                : rec.outcome === 'RESTRICTED'
                                  ? 'bg-amber-500/15 text-amber-300'
                                  : 'bg-slate-700 text-slate-300'
                            }`}
                          >
                            {rec.outcome}
                          </span>
                        </div>
                        <p className="text-[11px] text-slate-300">&ldquo;{rec.spokenPhrase}&rdquo;</p>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {triggersSubTab === 'coding' && (
              <div className="space-y-3">

            {showSavedSnippets && (
              <div className="p-3 rounded-xl bg-[#090F1E] border border-cyan-500/30 space-y-2">
                <div className="flex items-center justify-between">
                  <span className="text-xs font-semibold text-cyan-300">Saved Code Snippets</span>
                  <button
                    type="button"
                    onClick={() => setShowSavedSnippets(false)}
                    className="text-[10px] text-slate-400 hover:text-white"
                  >
                    Hide
                  </button>
                </div>
                {savedSnippets.length === 0 ? (
                  <p className="text-[11px] text-slate-400">
                    Tap Save on any generated or template code block to store it locally.
                  </p>
                ) : (
                  <div className="space-y-2">
                    {savedSnippets.map((snip) => (
                      <div
                        key={snip.id}
                        className="p-2.5 rounded-lg bg-[#050811] border border-slate-800 space-y-1.5"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <div className="min-w-0">
                            <p className="text-[11px] font-semibold text-white truncate">
                              {snip.title}
                            </p>
                            <p className="text-[10px] font-mono text-cyan-300 uppercase">
                              {snip.language}
                            </p>
                          </div>
                          <button
                            type="button"
                            onClick={() => onDeleteSnippet(snip.id)}
                            aria-label="Delete saved snippet"
                            className="p-1 text-slate-400 hover:text-rose-400"
                          >
                            <Trash2 className="w-3.5 h-3.5" />
                          </button>
                        </div>
                        <CodeBlock language={snip.language} code={snip.code} compact showLineNumbers />
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {/* Mode selector: Generate / Explain / Debug / Android Project */}
            <div className="grid grid-cols-4 gap-1">
              {CODE_MODE_LABELS.map((mode) => (
                <button
                  key={mode.id}
                  type="button"
                  onClick={() => setSelectedCodeMode(mode.id)}
                  className={`py-1.5 px-1 rounded-lg text-[10px] font-semibold border transition-colors ${
                    selectedCodeMode === mode.id
                      ? 'bg-violet-600/35 border-violet-400 text-violet-100'
                      : 'bg-[#090F1E] border-slate-800 text-slate-400'
                  }`}
                >
                  {mode.label}
                </button>
              ))}
            </div>

            <div className="flex flex-wrap gap-1.5">
              {CODE_LANG_OPTIONS.map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => setSelectedCodeLang(opt.id)}
                  className={`px-2.5 py-1 rounded-lg text-[11px] font-medium ${
                    selectedCodeLang === opt.id
                      ? 'bg-cyan-500/20 border border-cyan-400 text-cyan-200'
                      : 'bg-[#090F1E] text-slate-300 border border-slate-800'
                  }`}
                >
                  {opt.label}
                </button>
              ))}
            </div>

            {/* Editor-style Prompt Box */}
            <div className="rounded-xl overflow-hidden border border-cyan-500/30 bg-[#050811]">
              <div className="px-3 py-1.5 bg-[#0B1020] border-b border-cyan-500/20 flex items-center justify-between text-[10px] font-mono text-cyan-300">
                <span>
                  {selectedCodeMode.toUpperCase()} · {selectedCodeLang.toUpperCase()}
                </span>
                <span>{effectiveOnline ? 'GEMINI ONLINE' : 'OFFLINE TEMPLATES'}</span>
              </div>
              <textarea
                rows={4}
                value={codePrompt}
                onChange={(e) => setCodePrompt(e.target.value)}
                placeholder={
                  selectedCodeMode === 'explain'
                    ? `Paste ${selectedCodeLang} code here to get a clear explanation...`
                    : selectedCodeMode === 'debug'
                      ? `Paste ${selectedCodeLang} bug or stack trace to fix...`
                      : selectedCodeMode === 'android-project'
                        ? `Describe multi-file ${selectedCodeLang} Android module...`
                        : `Describe the ${selectedCodeLang} code you want...`
                }
                className="w-full p-3 font-mono text-xs bg-transparent text-slate-100 placeholder:text-slate-500 focus:outline-none"
              />
            </div>

            <button
              type="button"
              onClick={handleGenerateCode}
              disabled={!codePrompt.trim() || isCodeLoading}
              className="w-full py-2.5 rounded-xl text-xs font-bold bg-gradient-to-r from-violet-600 via-blue-600 to-cyan-500 text-white disabled:opacity-40"
            >
              {isCodeLoading
                ? 'Processing...'
                : `${
                    CODE_MODE_LABELS.find((m) => m.id === selectedCodeMode)?.label
                  } (${selectedCodeLang.toUpperCase()})`}
            </button>

            {projectFiles.length > 0 ? (
              <div className="p-3 rounded-xl bg-[#090F1E] border border-cyan-500/35 space-y-2.5">
                <div className="flex items-center justify-between">
                  <span className="text-[11px] font-bold text-[#39FF14]">
                    Project Files ({projectFiles.length})
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      const target = projectFiles[selectedFileTab] || projectFiles[0];
                      void navigator.clipboard.writeText(target.content);
                      setCopiedFile(true);
                      setTimeout(() => setCopiedFile(false), 1500);
                    }}
                    className="inline-flex items-center gap-1 text-[10px] text-cyan-300 hover:underline"
                  >
                    <Copy className="w-3 h-3" />
                    <span>{copiedFile ? 'Copied' : 'Copy File'}</span>
                  </button>
                </div>
                <div className="flex gap-1.5 overflow-x-auto pb-1">
                  {projectFiles.map((file, idx) => (
                    <button
                      key={`${file.fileName}-${idx}`}
                      type="button"
                      onClick={() => setSelectedFileTab(idx)}
                      className={`px-2 py-1 rounded-md text-[10px] font-mono whitespace-nowrap ${
                        selectedFileTab === idx
                          ? 'bg-violet-600/40 text-white border border-violet-400'
                          : 'bg-slate-900 text-slate-400'
                      }`}
                    >
                      {file.fileName.split('/').pop()}
                    </button>
                  ))}
                </div>
                <p className="text-[10px] font-mono text-cyan-300 truncate">
                  {(projectFiles[selectedFileTab] || projectFiles[0]).fileName}
                </p>
                <CodeBlock
                  language={(projectFiles[selectedFileTab] || projectFiles[0]).language}
                  code={(projectFiles[selectedFileTab] || projectFiles[0]).content}
                  compact
                  showLineNumbers
                  onSave={(code) => {
                    const target = projectFiles[selectedFileTab] || projectFiles[0];
                    onSaveSnippet(
                      target.fileName.split('/').pop() || 'Project File',
                      target.language,
                      code
                    );
                  }}
                />
              </div>
            ) : (
              codeOutput && (
                <div className="p-3 rounded-xl bg-[#090F1E] border border-cyan-500/30 space-y-2">
                  {parseMarkdownSegments(codeOutput).map((seg, idx) =>
                    seg.type === 'text' ? (
                      <p key={idx} className="text-xs whitespace-pre-wrap">
                        {seg.value}
                      </p>
                    ) : (
                      <CodeBlock
                        key={idx}
                        language={seg.language}
                        code={seg.value}
                        compact
                        showLineNumbers
                        onSave={(code) =>
                          onSaveSnippet(
                            `${selectedCodeLang.toUpperCase()} Generated Snippet`,
                            seg.language || selectedCodeLang,
                            code
                          )
                        }
                      />
                    )
                  )}
                </div>
              )
            )}

            {/* Collapsible Galaxy A07 APK Build Guide */}
            <div className="rounded-xl bg-[#090F1E] border border-slate-800 p-3 space-y-2">
              <button
                type="button"
                onClick={() => setShowApkGuide((v) => !v)}
                className="w-full flex items-center justify-between text-left"
              >
                <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#39FF14]">
                  <Code2 className="w-3.5 h-3.5" />
                  <span>APK &amp; Play Bundle Guide (Galaxy A07)</span>
                </span>
                <span className="text-[10px] text-cyan-300">
                  {showApkGuide ? 'Hide' : 'View'}
                </span>
              </button>
              {showApkGuide && (
                <div className="space-y-1 text-[11px] text-slate-300 pt-1">
                  {APK_BUILD_INSTRUCTIONS.map((step) => (
                    <p key={step}>{step}</p>
                  ))}
                </div>
              )}
            </div>

            {CODE_TEMPLATES.filter((t) => t.language === selectedCodeLang).map((tpl) => (
              <div
                key={tpl.id}
                className="p-3 rounded-xl bg-[#090F1E] border border-slate-800 space-y-2"
              >
                <p className="text-xs font-semibold">{tpl.title}</p>
                <p className="text-[11px] text-slate-400">{tpl.explanations[language]}</p>
                <CodeBlock
                  language={tpl.language}
                  code={tpl.code}
                  compact
                  showLineNumbers
                  onSave={(code) => onSaveSnippet(tpl.title, tpl.language, code)}
                />
              </div>
            ))}
              </div>
            )}
          </div>
        )}

        {activeTab === 'settings' && (
          <div className="p-3.5 space-y-3">
            <h2 className="font-display text-base font-bold">Settings &amp; Gemini Setup</h2>

            {/* TOP CARD: Gemini & API Configuration (Zero Hardcoded / UI Raw Keys) */}
            <div className="p-3.5 rounded-xl bg-[#090F1E] border border-cyan-500/40 space-y-2.5">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Sparkles className="w-4 h-4 text-cyan-300" />
                  <p className="text-xs font-bold text-white">Gemini &amp; API Configuration</p>
                </div>
                <span
                  className={`px-2 py-0.5 rounded-full text-[9px] font-bold ${
                    effectiveOnline
                      ? 'bg-[#39FF14]/15 text-[#39FF14]'
                      : 'bg-amber-500/15 text-amber-300'
                  }`}
                >
                  {effectiveOnline ? 'Online' : 'Offline'}
                </span>
              </div>

              <p className="text-[11px] text-slate-300 leading-relaxed">
                Uses server-side Gemini proxy in preview and Firebase AI Logic + App Check on
                Android. No raw API key is stored in the app UI.
              </p>

              {/* Model Selector */}
              <div className="space-y-1">
                <p className="text-[10px] text-slate-400">Active AI Model</p>
                <div className="grid grid-cols-3 gap-1.5">
                  {(Object.keys(GEMINI_CHOICE_LABELS) as GeminiModelChoice[]).map((choice) => (
                    <button
                      key={choice}
                      type="button"
                      onClick={() => {
                        onChangeGeminiChoice(choice);
                        onToggleOfflineForced(choice === 'offline-local');
                      }}
                      className={`py-1.5 px-1 rounded-lg text-[10px] font-semibold ${
                        geminiChoice === choice
                          ? 'bg-cyan-500/25 border border-cyan-400 text-cyan-100'
                          : 'bg-[#050811] border border-slate-800 text-slate-400'
                      }`}
                    >
                      {GEMINI_CHOICE_LABELS[choice]}
                    </button>
                  ))}
                </div>
              </div>

              {/* Online vs Offline Toggle */}
              <div className="flex items-center justify-between pt-1">
                <div className="flex items-center gap-2">
                  {offlineForced ? (
                    <WifiOff className="w-3.5 h-3.5 text-amber-300" />
                  ) : (
                    <Wifi className="w-3.5 h-3.5 text-[#39FF14]" />
                  )}
                  <span className="text-xs font-medium">Offline Mode Override</span>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    const next = !offlineForced;
                    onToggleOfflineForced(next);
                    if (next) {
                      onChangeGeminiChoice('offline-local');
                    } else if (geminiChoice === 'offline-local') {
                      onChangeGeminiChoice('gemini-4-hydrogen');
                    }
                  }}
                  className={`px-2.5 py-1 rounded-lg text-[10px] font-bold ${
                    offlineForced ? 'bg-amber-400 text-[#120A02]' : 'bg-slate-800 text-slate-300'
                  }`}
                >
                  {offlineForced ? 'Offline ON' : 'Auto Online'}
                </button>
              </div>

              {/* Test Gemini Connection Button */}
              <button
                type="button"
                onClick={() => void onTestGeminiConnection()}
                disabled={connectionTestState.status === 'testing'}
                className="w-full py-2 rounded-xl text-xs font-bold bg-gradient-to-r from-cyan-500 to-blue-600 text-[#031018] disabled:opacity-50"
              >
                {connectionTestState.status === 'testing'
                  ? 'Testing Gemini Connection...'
                  : 'Test Gemini Connection'}
              </button>

              {connectionTestState.status === 'success' && (
                <p className="text-[11px] text-[#39FF14]">
                  Connected to {connectionTestState.model} ({connectionTestState.latencyMs} ms).
                </p>
              )}
              {connectionTestState.status === 'error' && (
                <p className="text-[11px] text-rose-300 break-words">
                  {connectionTestState.message}
                </p>
              )}
            </div>

            {/* App Permissions (Microphone, Flashlight, Alarms & Installed Apps) */}
            <div className="p-3.5 rounded-xl bg-[#090F1E] border border-[#39FF14]/35 space-y-2.5">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <ShieldCheck className="w-4 h-4 text-[#39FF14]" />
                  <p className="text-xs font-bold text-white">App Permissions</p>
                </div>
                <span
                  className={`px-2 py-0.5 rounded-full text-[9px] font-bold ${
                    micPermStatus === 'granted'
                      ? 'bg-[#39FF14]/15 text-[#39FF14]'
                      : micPermStatus === 'denied'
                        ? 'bg-rose-500/15 text-rose-300'
                        : 'bg-slate-800 text-slate-300'
                  }`}
                >
                  Mic: {micPermStatus === 'granted' ? 'Granted' : micPermStatus === 'denied' ? 'Denied' : 'Prompt'}
                </span>
              </div>
              <p className="text-[11px] text-slate-300 leading-relaxed">
                Android requests Microphone (`RECORD_AUDIO`) only when using voice input, and asks
                confirmation before toggling Flashlight, setting Alarms, or opening apps.
              </p>
              <button
                type="button"
                onClick={() => void handleCheckMicPermission()}
                className="w-full py-2 rounded-xl text-xs font-semibold bg-slate-800 hover:bg-slate-700 text-[#39FF14] border border-[#39FF14]/35"
              >
                Check Microphone Permission
              </button>
            </div>

            {/* Preferred Name + Auto-Welcome + Memory */}
            <div className="p-3 rounded-xl bg-[#090F1E] border border-slate-800 space-y-2.5">
              <div className="flex items-center gap-2">
                <User className="w-4 h-4 text-violet-400" />
                <p className="text-xs font-semibold">Profile &amp; Privacy</p>
              </div>
              <div className="flex items-center gap-1.5">
                <input
                  type="text"
                  value={nameDraft}
                  onChange={(e) => setNameDraft(e.target.value)}
                  placeholder="Your preferred name"
                  className="flex-1 min-w-0 px-3 py-1.5 text-xs rounded-lg bg-[#05070C] border border-slate-700 text-white"
                />
                <button
                  type="button"
                  onClick={() => onChangeUserName(nameDraft.trim() || 'Roshan')}
                  className="px-3 py-1.5 rounded-lg text-xs font-semibold bg-violet-600 text-white"
                >
                  Save
                </button>
              </div>

              <div className="flex items-center justify-between pt-1">
                <div>
                  <p className="text-xs font-medium">Auto-Welcome Voice</p>
                  <p className="text-[10px] text-slate-400">Greet by name when app opens</p>
                </div>
                <button
                  type="button"
                  onClick={() => onToggleAutoWelcome(!autoWelcomeEnabled)}
                  className={`px-2.5 py-1 rounded-lg text-[10px] font-bold ${
                    autoWelcomeEnabled ? 'bg-[#39FF14] text-[#041208]' : 'bg-slate-700 text-slate-200'
                  }`}
                >
                  {autoWelcomeEnabled ? 'ON' : 'OFF'}
                </button>
              </div>

              <div className="flex items-center justify-between pt-1">
                <div>
                  <p className="text-xs font-medium">Conversation Memory</p>
                  <p className="text-[10px] text-slate-400">Send recent turns as AI context</p>
                </div>
                <button
                  type="button"
                  onClick={() => onToggleConversationMemory(!conversationMemoryEnabled)}
                  className={`px-2.5 py-1 rounded-lg text-[10px] font-bold ${
                    conversationMemoryEnabled
                      ? 'bg-violet-500 text-white'
                      : 'bg-slate-700 text-slate-200'
                  }`}
                >
                  {conversationMemoryEnabled ? 'ON' : 'OFF'}
                </button>
              </div>
            </div>

            <div className="p-3 rounded-xl bg-[#090F1E] border border-slate-800 space-y-2">
              <div className="flex items-center justify-between">
                <div>
                  <p className="text-xs font-semibold">Speaker ON/OFF</p>
                  <p className="text-[11px] text-slate-400">Auto-speak assistant replies</p>
                </div>
                <button
                  type="button"
                  onClick={handleToggleSpeaker}
                  className={`px-3 py-1.5 rounded-lg text-xs font-bold ${
                    ttsAutoSpeak ? 'bg-[#39FF14] text-[#041208]' : 'bg-slate-700 text-slate-200'
                  }`}
                >
                  {ttsAutoSpeak ? 'ON' : 'OFF'}
                </button>
              </div>

              <div className="space-y-1">
                <p className="text-[11px] text-slate-300">Assistant Voice Tone</p>
                <div className="grid grid-cols-3 gap-1.5">
                  {(Object.keys(VOICE_TONE_OPTIONS) as VoiceToneId[]).map((toneId) => (
                    <button
                      key={toneId}
                      type="button"
                      onClick={() => onChangeVoiceTone(toneId)}
                      className={`py-1.5 rounded-lg text-[11px] font-medium ${
                        voiceTone === toneId
                          ? 'bg-violet-600 text-white'
                          : 'bg-slate-800 text-slate-300'
                      }`}
                    >
                      {VOICE_TONE_OPTIONS[toneId].label}
                    </button>
                  ))}
                </div>
              </div>

              <div className="space-y-1 pt-1">
                <div className="flex justify-between text-xs">
                  <span>Speech Speed</span>
                  <span className="font-mono tabular-nums">{speechRate.toFixed(1)}x</span>
                </div>
                <input
                  type="range"
                  min={0.6}
                  max={1.6}
                  step={0.1}
                  value={speechRate}
                  onChange={(e) => onChangeSpeechRate(Number(e.target.value))}
                  className="w-full accent-[#39FF14]"
                />
              </div>
            </div>

            <div className="p-3 rounded-xl bg-[#090F1E] border border-slate-800 space-y-2">
              <div className="flex items-center gap-2">
                <Languages className="w-4 h-4 text-cyan-300" />
                <p className="text-xs font-semibold">Language</p>
              </div>
              <div className="grid grid-cols-3 gap-1.5">
                {(['en', 'ne', 'hi'] as LanguageCode[]).map((code) => (
                  <button
                    key={code}
                    type="button"
                    onClick={() => onChangeLanguage(code)}
                    className={`py-2 rounded-lg text-xs font-medium ${
                      language === code ? 'bg-blue-600 text-white' : 'bg-slate-800 text-slate-300'
                    }`}
                  >
                    {LANGUAGE_LABELS[code].native}
                  </button>
                ))}
              </div>
            </div>

            <div className="p-3 rounded-xl bg-[#090F1E] border border-slate-800 space-y-2">
              <p className="text-xs font-semibold">HUD Interface Mode</p>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => onChangeHudMode('ai')}
                  className={`py-2 rounded-lg text-xs font-semibold ${
                    hudMode === 'ai'
                      ? 'bg-cyan-500/20 text-cyan-200 border border-cyan-400'
                      : 'bg-slate-800 text-slate-300'
                  }`}
                >
                  AI Mode
                </button>
                <button
                  type="button"
                  onClick={() => onChangeHudMode('simple')}
                  className={`py-2 rounded-lg text-xs font-semibold ${
                    hudMode === 'simple'
                      ? 'bg-cyan-500/20 text-cyan-200 border border-cyan-400'
                      : 'bg-slate-800 text-slate-300'
                  }`}
                >
                  Simple Mode
                </button>
              </div>
            </div>

            <div className="p-3 rounded-xl bg-[#090F1E] border border-slate-800 flex items-center justify-between">
              <div className="flex items-center gap-2">
                {darkTheme ? (
                  <Moon className="w-4 h-4 text-[#39FF14]" />
                ) : (
                  <Sun className="w-4 h-4 text-amber-400" />
                )}
                <span className="text-xs font-semibold">Dark Holographic Theme</span>
              </div>
              <button
                type="button"
                onClick={() => onToggleDarkTheme(!darkTheme)}
                className={`px-3 py-1.5 rounded-lg text-xs font-semibold ${
                  darkTheme ? 'bg-[#39FF14] text-[#041208]' : 'bg-slate-700 text-white'
                }`}
              >
                {darkTheme ? 'Dark' : 'Light'}
              </button>
            </div>

            <div className="p-3 rounded-xl bg-[#090F1E] border border-slate-800 space-y-2">
              <div className="flex items-center gap-2">
                <Database className="w-4 h-4 text-blue-400" />
                <p className="text-xs font-semibold">Data &amp; History Controls</p>
              </div>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={onClearMessages}
                  className="py-2 rounded-lg text-xs font-medium bg-slate-800 text-slate-200 hover:bg-rose-950/60"
                >
                  Clear Chat
                </button>
                <button
                  type="button"
                  onClick={onClearVoiceCommands}
                  className="py-2 rounded-lg text-xs font-medium bg-slate-800 text-slate-200 hover:bg-rose-950/60"
                >
                  Clear Voice Log
                </button>
              </div>
            </div>

            {/* Commercial Share + Tour + About */}
            <div className="p-3 rounded-xl bg-[#090F1E] border border-slate-800 space-y-2.5">
              <div className="flex items-center justify-between">
                <p className="text-xs font-semibold text-cyan-300">About MAHI AI · v2.0.0</p>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={onReplayOnboarding}
                    className="text-[11px] text-cyan-300 hover:underline"
                  >
                    Feature Tour
                  </button>
                  <button
                    type="button"
                    onClick={onReplaySplash}
                    className="text-[11px] text-violet-300 hover:underline"
                  >
                    Splash
                  </button>
                </div>
              </div>
              <p className="text-[11px] text-slate-400">
                Commercial Android Voice Assistant built with Kotlin &amp; Jetpack Compose for
                Samsung Galaxy A07, powered by Gemini AI with transparent permissions.
              </p>
              <button
                type="button"
                onClick={onShareMahiAi}
                className="w-full py-2 rounded-xl text-xs font-semibold bg-slate-800 hover:bg-slate-700 text-white inline-flex items-center justify-center gap-1.5"
              >
                <Share2 className="w-3.5 h-3.5 text-[#39FF14]" />
                <span>Share MAHI AI</span>
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Exact 5-Tab Bottom Navigation: Home | Chat | Voice | Triggers | Settings */}
      <nav
        aria-label="MAHI AI navigation"
        className="relative z-20 grid grid-cols-5 items-center h-16 px-1.5 border-t border-[#39FF14]/30 bg-[#040710]/95 shrink-0"
      >
        {(
          [
            { id: 'home', label: 'Home', icon: Home },
            { id: 'chat', label: 'Chat', icon: MessageSquare },
            { id: 'voice', label: 'Voice', icon: Mic },
            { id: 'triggers', label: 'Triggers', icon: Zap },
            { id: 'settings', label: 'Settings', icon: Settings },
          ] as const
        ).map((item) => {
          const Icon = item.icon;
          const selected = activeTab === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => setActiveTab(item.id)}
              className={`flex flex-col items-center justify-center gap-0.5 min-h-[46px] rounded-xl transition-colors ${
                selected ? 'text-[#39FF14] bg-[#39FF14]/10' : 'text-slate-400 hover:text-white'
              }`}
            >
              <Icon className="w-4 h-4" />
              <span className="text-[10px] font-medium">{item.label}</span>
            </button>
          );
        })}
      </nav>

      {/* Quick HUD Drawer Menu */}
      {menuOpen && (
        <div className="absolute inset-0 z-30 bg-black/75 backdrop-blur-sm flex items-end">
          <div className="w-full rounded-t-3xl bg-[#090D18] border-t border-[#39FF14]/45 p-5 space-y-2">
            <div className="flex items-center justify-between pb-2">
              <p className="font-display text-sm font-bold text-[#39FF14]">MAHI AI Navigation</p>
              <button type="button" onClick={() => setMenuOpen(false)} className="text-slate-400">
                <X className="w-4 h-4" />
              </button>
            </div>
            {(
              [
                { label: 'Home Holographic HUD', action: () => setActiveTab('home') },
                { label: 'AI Chat & History', action: () => setActiveTab('chat') },
                {
                  label: 'Voice Assistant Deck',
                  action: () => setActiveTab('voice'),
                },
                {
                  label: 'MAHI AI APK Builder',
                  action: () => {
                    setTriggersSubTab('builder');
                    setActiveTab('triggers');
                  },
                },
                {
                  label: 'Coding Studio',
                  action: () => {
                    setTriggersSubTab('coding');
                    setActiveTab('triggers');
                  },
                },
                {
                  label: 'Installed App Launcher',
                  action: () => {
                    setTriggersSubTab('apps');
                    setActiveTab('triggers');
                  },
                },
                {
                  label: 'Offline FAQs & Notes',
                  action: () => {
                    setTriggersSubTab('offline');
                    setActiveTab('triggers');
                  },
                },
                {
                  label: 'Feature Tour',
                  action: () => onReplayOnboarding(),
                },
                { label: 'Settings & Permissions', action: () => setActiveTab('settings') },
              ] as const
            ).map((item) => (
              <button
                key={item.label}
                type="button"
                onClick={() => {
                  item.action();
                  setMenuOpen(false);
                }}
                className="w-full text-left px-3.5 py-2.5 rounded-xl text-xs font-medium text-white hover:bg-cyan-500/15"
              >
                {item.label}
              </button>
            ))}
          </div>
        </div>
      )}

      {/* Alerts / Notifications & System Status Modal */}
      {alertsOpen && (
        <div className="absolute inset-0 z-30 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="w-full max-h-[82%] flex flex-col rounded-2xl bg-[#090D18] border border-cyan-400/45 p-4 space-y-3 text-xs">
            <div className="flex items-center justify-between">
              <h3 className="font-display text-base font-bold text-cyan-300">
                Notifications &amp; Status
              </h3>
              {notifications.length > 0 && (
                <button
                  type="button"
                  onClick={onClearNotifications}
                  className="text-[11px] text-rose-400 hover:underline"
                >
                  Clear Alerts
                </button>
              )}
            </div>
            <div className="p-2.5 rounded-xl bg-[#050811] border border-slate-800 space-y-0.5 text-[11px] text-slate-300">
              <p>
                User: <span className="text-white font-semibold">{userName}</span> ·{' '}
                {hudMode === 'ai' ? 'AI Mode' : 'Simple Mode'}
              </p>
              <p>
                Brain: {GEMINI_CHOICE_LABELS[geminiChoice]} (
                {effectiveOnline ? 'Online' : 'Offline'})
              </p>
              <p>
                Speaker: {ttsAutoSpeak ? `ON (${VOICE_TONE_OPTIONS[voiceTone].label})` : 'OFF'} ·
                Memory: {conversationMemoryEnabled ? 'ON' : 'OFF'}
              </p>
            </div>
            <div className="flex-1 overflow-y-auto space-y-2 pr-1">
              {notifications.length === 0 ? (
                <p className="text-slate-400 text-center py-4">No notifications.</p>
              ) : (
                notifications.map((n) => (
                  <div
                    key={n.id}
                    className="p-2.5 rounded-xl bg-[#050811] border border-slate-800 space-y-0.5"
                  >
                    <p className="font-semibold text-white">{n.title}</p>
                    <p className="text-[11px] text-slate-400">{n.detail}</p>
                  </div>
                ))
              )}
            </div>
            <div className="flex justify-end">
              <button
                type="button"
                onClick={() => setAlertsOpen(false)}
                className="px-4 py-1.5 rounded-xl bg-cyan-400 text-[#031018] font-semibold"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Voice/Phone Command Confirmation OR Android OS Restriction Explanation Modal */}
      {pendingCommand && (
        <div className="absolute inset-0 z-30 bg-black/75 backdrop-blur-sm flex items-center justify-center p-5">
          <div className="w-full rounded-2xl border border-cyan-400/50 bg-[#090D18] p-5 space-y-4">
            <div className="space-y-1.5">
              <h3 className="font-display text-base font-bold text-white">
                {pendingCommand.title}
              </h3>
              <p className="text-xs text-slate-300 leading-relaxed">{pendingCommand.description}</p>
            </div>
            <div className="flex justify-end gap-2">
              {pendingCommand.kind === 'restricted' ? (
                <>
                  <button
                    type="button"
                    onClick={onDismissPendingCommand}
                    className="px-3.5 py-2 rounded-xl text-xs text-slate-400"
                  >
                    Close
                  </button>
                  {pendingCommand.fallbackSettingsLabel && (
                    <button
                      type="button"
                      onClick={onConfirmPendingCommand}
                      className="px-4 py-2 rounded-xl text-xs font-bold bg-violet-600 text-white"
                    >
                      {pendingCommand.fallbackSettingsLabel}
                    </button>
                  )}
                </>
              ) : (
                <>
                  <button
                    type="button"
                    onClick={onDismissPendingCommand}
                    className="px-3.5 py-2 rounded-xl text-xs text-slate-400"
                  >
                    Cancel
                  </button>
                  <button
                    type="button"
                    onClick={onConfirmPendingCommand}
                    className="px-4 py-2 rounded-xl text-xs font-bold bg-[#39FF14] text-[#03100A]"
                  >
                    Confirm
                  </button>
                </>
              )}
            </div>
          </div>
        </div>
      )}

      {/* App Launch Confirmation Dialog (No Technical Intent/Package Jargon) */}
      {pendingApp && (
        <div className="absolute inset-0 z-30 bg-black/75 backdrop-blur-sm flex items-center justify-center p-5">
          <div className="w-full rounded-2xl border border-cyan-400/45 bg-[#090D18] p-5 space-y-4">
            <div className="space-y-1.5">
              <h3 className="font-display text-base font-bold text-white">
                Open {pendingApp.label}?
              </h3>
              <p className="text-xs text-slate-300">
                MAHI AI is asking your permission before opening {pendingApp.label}.
              </p>
            </div>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setPendingApp(null)}
                className="px-3.5 py-2 rounded-xl text-xs text-slate-400"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  const target = pendingApp;
                  setPendingApp(null);
                  setLaunchNotice(`Opened ${target.label}.`);
                }}
                className="px-4 py-2 rounded-xl text-xs font-bold bg-[#39FF14] text-[#03100A]"
              >
                Open App
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Offline Note Editor Modal */}
      {noteModalOpen && (
        <div className="absolute inset-0 z-30 bg-black/75 backdrop-blur-sm flex items-center justify-center p-5">
          <div className="w-full rounded-2xl border border-cyan-400/40 bg-[#090D18] p-5 space-y-3">
            <h3 className="font-display text-base font-bold text-white">
              {editingNote ? 'Edit Offline Note' : 'New Offline Note'}
            </h3>
            <input
              type="text"
              value={noteTitle}
              onChange={(e) => setNoteTitle(e.target.value)}
              placeholder="Note title"
              className="w-full px-3 py-2 text-xs rounded-xl bg-[#05070A] border border-slate-700 text-white"
            />
            <textarea
              rows={4}
              value={noteBody}
              onChange={(e) => setNoteBody(e.target.value)}
              placeholder="Write your note..."
              className="w-full px-3 py-2 text-xs rounded-xl bg-[#05070A] border border-slate-700 text-white"
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setNoteModalOpen(false)}
                className="px-3.5 py-2 rounded-xl text-xs text-slate-400"
              >
                Cancel
              </button>
              <button
                type="button"
                disabled={!noteTitle.trim() || !noteBody.trim()}
                onClick={() => {
                  onSaveNote(noteTitle, noteBody, editingNote?.id);
                  setNoteModalOpen(false);
                }}
                className="inline-flex items-center gap-1 px-4 py-2 rounded-xl text-xs font-bold bg-[#39FF14] text-[#03100A] disabled:opacity-40"
              >
                <Check className="w-3.5 h-3.5" />
                <span>Save</span>
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Commercial 4-Slide Onboarding & Feature Tour Overlay */}
      {!showSplash && !hasCompletedOnboarding && (
        <div className="absolute inset-0 z-30 bg-[#020307]/96 backdrop-blur-md p-6 flex flex-col justify-between">
          <div className="flex items-center justify-between">
            <span className="text-[10px] font-bold tracking-[0.18em] text-cyan-300">
              FEATURE TOUR
            </span>
            <button
              type="button"
              onClick={onCompleteOnboarding}
              className="text-xs text-slate-400 hover:text-white"
            >
              Skip
            </button>
          </div>

          <div className="flex flex-col items-center text-center space-y-5 my-auto">
            <MahiOrb size={108} active />
            <div className="space-y-2 max-w-[290px]">
              <p className="text-[10px] font-bold tracking-[0.18em] text-[#39FF14]">
                {ONBOARDING_SLIDES[onboardingStep].badge}
              </p>
              <h3 className="font-display text-2xl font-bold text-white">
                {ONBOARDING_SLIDES[onboardingStep].title}
              </h3>
              <p className="text-xs leading-relaxed text-slate-300">
                {ONBOARDING_SLIDES[onboardingStep].body}
              </p>
            </div>

            <div className="flex items-center gap-2 pt-2">
              {ONBOARDING_SLIDES.map((_, idx) => (
                <button
                  key={idx}
                  type="button"
                  aria-label={`Slide ${idx + 1}`}
                  onClick={() => setOnboardingStep(idx)}
                  className={`h-1.5 rounded-full transition-all ${
                    onboardingStep === idx ? 'w-6 bg-cyan-400' : 'w-2 bg-slate-700'
                  }`}
                />
              ))}
            </div>
          </div>

          <div className="flex items-center justify-between gap-3">
            {onboardingStep > 0 ? (
              <button
                type="button"
                onClick={() => setOnboardingStep((s) => Math.max(0, s - 1))}
                className="px-4 py-2.5 rounded-xl text-xs font-medium border border-slate-700 text-slate-200"
              >
                Back
              </button>
            ) : (
              <span />
            )}
            {onboardingStep < ONBOARDING_SLIDES.length - 1 ? (
              <button
                type="button"
                onClick={() =>
                  setOnboardingStep((s) => Math.min(ONBOARDING_SLIDES.length - 1, s + 1))
                }
                className="inline-flex items-center gap-1 px-5 py-2.5 rounded-xl text-xs font-bold bg-gradient-to-r from-cyan-400 to-blue-500 text-[#031018]"
              >
                <span>Continue</span>
                <ChevronRight className="w-4 h-4" />
              </button>
            ) : (
              <button
                type="button"
                onClick={onCompleteOnboarding}
                className="px-5 py-2.5 rounded-xl text-xs font-bold bg-[#39FF14] text-[#03100A]"
              >
                Start MAHI AI
              </button>
            )}
          </div>
        </div>
      )}

      {/* Animated Holographic Splash Screen */}
      <AnimatePresence>
        {showSplash && (
          <motion.div
            initial={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.35 }}
            className="absolute inset-0 z-40 flex flex-col items-center justify-center bg-[#020307] text-white overflow-hidden"
          >
            {!bgImageFailed && (
              <img
                src={mahiHudBg}
                alt=""
                referrerPolicy="no-referrer"
                onError={() => setBgImageFailed(true)}
                className="absolute inset-0 w-full h-full object-cover object-top opacity-25 pointer-events-none"
              />
            )}
            <div className="absolute inset-0 bg-[radial-gradient(circle_at_50%_45%,rgba(139,92,246,0.22),rgba(59,130,246,0.14)_40%,rgba(2,3,7,0.95)_78%)]" />
            <motion.div
              initial={{ scale: 0.85, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              transition={{ duration: 0.45 }}
              className="relative z-10 flex flex-col items-center text-center px-6 space-y-4"
            >
              <div className="w-28 h-28 rounded-full p-1 bg-gradient-to-tr from-[#39FF14] via-cyan-400 to-violet-500 shadow-[0_0_32px_rgba(57,255,20,0.45)] flex items-center justify-center">
                {!avatarImageFailed ? (
                  <img
                    src={mahiAvatar}
                    alt="MAHI AI"
                    referrerPolicy="no-referrer"
                    onError={() => setAvatarImageFailed(true)}
                    className="w-full h-full rounded-full object-cover"
                  />
                ) : (
                  <MahiOrb size={100} active />
                )}
              </div>
              <div>
                <h2 className="font-display text-2xl font-bold tracking-[0.22em]">MAHI AI</h2>
                <p className="text-xs text-cyan-300 mt-1">English · नेपाली · हिन्दी</p>
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
}
