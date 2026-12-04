import { onAuthStateChanged, type User } from 'firebase/auth';
import JSZip from 'jszip';
import {
  Cloud,
  Download,
  LogIn,
  LogOut,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Wifi,
  WifiOff,
} from 'lucide-react';
import { useCallback, useEffect, useRef, useState } from 'react';
import {
  AndroidSourceExplorer,
  type AndroidProjectFile,
} from './components/AndroidSourceExplorer';
import { ApkBuilderWorkspace } from './components/ApkBuilderWorkspace';
import { ErrorBoundary } from './components/ErrorBoundary';
import {
  MobileSimulator,
  type ConnectionTestState,
  type GeminiModelChoice,
  type HudVisualMode,
  type SimChatMessage,
  type SimNotificationItem,
  type SimOfflineNote,
  type SimSavedSnippet,
  type SimVoiceCommandRecord,
} from './components/MobileSimulator';
import {
  buildWelcomeSpeech,
  evaluateOfflineReply,
  LANGUAGE_LABELS,
  parseSimVoiceCommand,
  VOICE_TONE_OPTIONS,
  type LanguageCode,
  type SimAndroidCommand,
  type VoiceToneId,
} from './data/offlineEngine';
import {
  auth,
  deleteCloudNote,
  saveCloudMessage,
  saveCloudSettings,
  signInWithGoogle,
  signOutUser,
  subscribeCloudMessages,
  subscribeCloudNotes,
  upsertCloudNote,
} from './firebase';

type WorkspaceSection = 'simulator' | 'builder' | 'source' | 'architecture';

const STORAGE_KEYS = {
  userName: 'mahi_ai_user_name_v2',
  messages: 'mahi_ai_messages_v1',
  notes: 'mahi_ai_notes_v1',
  snippets: 'mahi_ai_saved_snippets_v1',
  voiceCommands: 'mahi_ai_voice_cmds_v2',
  language: 'mahi_ai_language_v1',
  offlineForced: 'mahi_ai_offline_forced_v1',
  ttsAutoSpeak: 'mahi_ai_tts_v1',
  autoWelcome: 'mahi_ai_auto_welcome_v2',
  memoryEnabled: 'mahi_ai_memory_v2',
  voiceTone: 'mahi_ai_voice_tone_v2',
  speechRate: 'mahi_ai_speech_rate_v1',
  darkTheme: 'mahi_ai_dark_theme_v1',
  hudMode: 'mahi_ai_hud_mode_v1',
  geminiChoice: 'mahi_ai_gemini_choice_v1',
  onboardingCompleted: 'mahi_ai_onboarding_done_v1',
};

function makeId(prefix: string): string {
  return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
}

function MahiWorkspace() {
  const [section, setSection] = useState<WorkspaceSection>('simulator');
  const [user, setUser] = useState<User | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);

  const [browserOnline, setBrowserOnline] = useState<boolean>(
    typeof navigator !== 'undefined' ? navigator.onLine : true
  );
  const [userName, setUserName] = useState<string>(() => {
    try {
      return localStorage.getItem(STORAGE_KEYS.userName)?.trim() || 'Roshan';
    } catch {
      return 'Roshan';
    }
  });
  const [offlineForced, setOfflineForced] = useState<boolean>(() => {
    try {
      return localStorage.getItem(STORAGE_KEYS.offlineForced) === 'true';
    } catch {
      return false;
    }
  });
  const [language, setLanguage] = useState<LanguageCode>(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEYS.language);
      return saved === 'ne' || saved === 'hi' ? saved : 'en';
    } catch {
      return 'en';
    }
  });
  const [hudMode, setHudMode] = useState<HudVisualMode>(() => {
    try {
      return localStorage.getItem(STORAGE_KEYS.hudMode) === 'simple' ? 'simple' : 'ai';
    } catch {
      return 'ai';
    }
  });
  const [geminiChoice, setGeminiChoice] = useState<GeminiModelChoice>(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEYS.geminiChoice);
      return saved === 'gemini-3.1-flash-lite' || saved === 'offline-local'
        ? saved
        : 'gemini-4-hydrogen';
    } catch {
      return 'gemini-4-hydrogen';
    }
  });
  const [ttsAutoSpeak, setTtsAutoSpeak] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEYS.ttsAutoSpeak);
      return saved === null ? true : saved === 'true';
    } catch {
      return true;
    }
  });
  const [autoWelcomeEnabled, setAutoWelcomeEnabled] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEYS.autoWelcome);
      return saved === null ? true : saved === 'true';
    } catch {
      return true;
    }
  });
  const [conversationMemoryEnabled, setConversationMemoryEnabled] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEYS.memoryEnabled);
      return saved === null ? true : saved === 'true';
    } catch {
      return true;
    }
  });
  const [voiceTone, setVoiceTone] = useState<VoiceToneId>(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEYS.voiceTone);
      return saved === 'bright' || saved === 'calm' ? saved : 'balanced';
    } catch {
      return 'balanced';
    }
  });
  const [speechRate, setSpeechRate] = useState<number>(() => {
    try {
      const n = Number(localStorage.getItem(STORAGE_KEYS.speechRate) || '1');
      return Number.isFinite(n) && n >= 0.6 && n <= 1.6 ? n : 1.0;
    } catch {
      return 1.0;
    }
  });
  const [darkTheme, setDarkTheme] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEYS.darkTheme);
      return saved === null ? true : saved === 'true';
    } catch {
      return true;
    }
  });

  const [localMessages, setLocalMessages] = useState<SimChatMessage[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEYS.messages);
      return raw ? (JSON.parse(raw) as SimChatMessage[]) : [];
    } catch {
      return [];
    }
  });
  const [cloudMessages, setCloudMessages] = useState<SimChatMessage[] | null>(null);

  const [localNotes, setLocalNotes] = useState<SimOfflineNote[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEYS.notes);
      return raw
        ? (JSON.parse(raw) as SimOfflineNote[])
        : [
            {
              id: 'note_sample_1',
              title: 'Galaxy A07 Build Checklist',
              body: 'Download google-services.json into app/ before running ./gradlew assembleDebug.',
              updatedAt: Date.now(),
            },
          ];
    } catch {
      return [];
    }
  });
  const [cloudNotes, setCloudNotes] = useState<SimOfflineNote[] | null>(null);

  const [savedSnippets, setSavedSnippets] = useState<SimSavedSnippet[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEYS.snippets);
      return raw ? (JSON.parse(raw) as SimSavedSnippet[]) : [];
    } catch {
      return [];
    }
  });
  const [hasCompletedOnboarding, setHasCompletedOnboarding] = useState<boolean>(() => {
    try {
      return localStorage.getItem(STORAGE_KEYS.onboardingCompleted) === 'true';
    } catch {
      return false;
    }
  });
  const [connectionTestState, setConnectionTestState] = useState<ConnectionTestState>({
    status: 'idle',
  });

  const [voiceCommands, setVoiceCommands] = useState<SimVoiceCommandRecord[]>(() => {
    try {
      const raw = localStorage.getItem(STORAGE_KEYS.voiceCommands);
      return raw ? (JSON.parse(raw) as SimVoiceCommandRecord[]) : [];
    } catch {
      return [];
    }
  });
  const [notifications, setNotifications] = useState<SimNotificationItem[]>([
    {
      id: 'init_1',
      title: 'MAHI AI Ready',
      detail: 'Personal voice assistant, phone controls & Gemini AI initialized.',
      timestamp: Date.now(),
    },
  ]);

  const [pendingCommand, setPendingCommand] = useState<SimAndroidCommand | null>(null);
  const pendingPhraseRef = useRef<string>('');
  const [flashlightOn, setFlashlightOn] = useState(false);
  const [mediaPlaying, setMediaPlaying] = useState(false);

  const [speakingId, setSpeakingId] = useState<string | null>(null);
  const [isGenerating, setIsGenerating] = useState(false);
  const [showSplash, setShowSplash] = useState(true);
  const welcomeSpokenRef = useRef(false);

  const [androidFiles, setAndroidFiles] = useState<AndroidProjectFile[]>([]);
  const [filesLoading, setFilesLoading] = useState(true);
  const [filesError, setFilesError] = useState<string | null>(null);
  const [isExportingZip, setIsExportingZip] = useState(false);

  const pushNotification = useCallback((title: string, detail: string) => {
    setNotifications((prev) =>
      [{ id: makeId('notif'), title, detail, timestamp: Date.now() }, ...prev].slice(0, 15)
    );
  }, []);

  const stopSpeaking = useCallback(() => {
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      window.speechSynthesis.cancel();
    }
    setSpeakingId(null);
  }, []);

  const speakText = useCallback(
    (id: string, text: string) => {
      if (typeof window === 'undefined' || !('speechSynthesis' in window)) return;
      if (speakingId === id) {
        window.speechSynthesis.cancel();
        setSpeakingId(null);
        return;
      }
      window.speechSynthesis.cancel();
      const cleaned = text.replace(/```[\s\S]*?```/g, ' Code snippet ready on screen. ').trim();
      if (!cleaned) return;
      const utterance = new SpeechSynthesisUtterance(cleaned);
      utterance.lang = LANGUAGE_LABELS[language].bcp47;
      utterance.rate = speechRate;
      utterance.pitch = VOICE_TONE_OPTIONS[voiceTone].pitch;
      utterance.onend = () => setSpeakingId(null);
      utterance.onerror = () => setSpeakingId(null);
      setSpeakingId(id);
      window.speechSynthesis.speak(utterance);
    },
    [language, speakingId, speechRate, voiceTone]
  );

  // Automatic welcome voice after splash exits (when onboarding is completed)
  const handleFinishSplash = useCallback(() => {
    setShowSplash(false);
    if (hasCompletedOnboarding && !welcomeSpokenRef.current && autoWelcomeEnabled && ttsAutoSpeak) {
      welcomeSpokenRef.current = true;
      const welcome = buildWelcomeSpeech(userName, language);
      speakText('welcome_greeting', welcome);
    }
  }, [autoWelcomeEnabled, hasCompletedOnboarding, language, speakText, ttsAutoSpeak, userName]);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', darkTheme);
    try {
      localStorage.setItem(STORAGE_KEYS.darkTheme, String(darkTheme));
    } catch {
      // ignore
    }
  }, [darkTheme]);

  useEffect(() => {
    const onOnline = () => setBrowserOnline(true);
    const onOffline = () => setBrowserOnline(false);
    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);
    return () => {
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
    };
  }, []);

  useEffect(() => {
    let active = true;
    fetch('/api/android-files')
      .then(async (res) => {
        const data = (await res.json()) as {
          files?: AndroidProjectFile[];
          error?: string;
        };
        if (!res.ok || !data.files) {
          throw new Error(data.error || 'Failed to load Android files.');
        }
        if (active) {
          setAndroidFiles(data.files);
          setFilesError(null);
        }
      })
      .catch((err) => {
        if (active) {
          setFilesError(err instanceof Error ? err.message : 'Unable to fetch files.');
        }
      })
      .finally(() => {
        if (active) setFilesLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    const unsub = onAuthStateChanged(auth, (currentUser) => {
      setUser(currentUser);
      setAuthReady(true);
      if (!currentUser) {
        setCloudMessages(null);
        setCloudNotes(null);
      }
    });
    return () => unsub();
  }, []);

  useEffect(() => {
    if (!authReady || !user) return;
    const unsubMsgs = subscribeCloudMessages(
      user.uid,
      (records) => {
        setCloudMessages(
          records.map((r) => ({
            id: r.id,
            role: r.role,
            content: r.content,
            language: r.language,
            mode: r.mode,
            timestamp: Date.now(),
          }))
        );
      },
      (err) => {
        setAuthError(err.message);
      }
    );

    const unsubNotes = subscribeCloudNotes(
      user.uid,
      (records) => {
        setCloudNotes(
          records.map((n) => ({
            id: n.id,
            title: n.title,
            body: n.body,
            updatedAt: Date.now(),
          }))
        );
      },
      (err) => {
        setAuthError(err.message);
      }
    );

    return () => {
      unsubMsgs();
      unsubNotes();
    };
  }, [authReady, user]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEYS.userName, userName);
      localStorage.setItem(STORAGE_KEYS.language, language);
      localStorage.setItem(STORAGE_KEYS.offlineForced, String(offlineForced));
      localStorage.setItem(STORAGE_KEYS.ttsAutoSpeak, String(ttsAutoSpeak));
      localStorage.setItem(STORAGE_KEYS.autoWelcome, String(autoWelcomeEnabled));
      localStorage.setItem(STORAGE_KEYS.memoryEnabled, String(conversationMemoryEnabled));
      localStorage.setItem(STORAGE_KEYS.voiceTone, voiceTone);
      localStorage.setItem(STORAGE_KEYS.speechRate, String(speechRate));
      localStorage.setItem(STORAGE_KEYS.hudMode, hudMode);
      localStorage.setItem(STORAGE_KEYS.geminiChoice, geminiChoice);
    } catch {
      // ignore
    }
    if (user) {
      void saveCloudSettings(user.uid, {
        preferredLanguage: language,
        offlineModeEnabled: offlineForced,
        ttsEnabled: ttsAutoSpeak,
        darkThemeEnabled: darkTheme,
      }).catch(() => {
        // non-blocking
      });
    }
  }, [
    userName,
    language,
    offlineForced,
    ttsAutoSpeak,
    autoWelcomeEnabled,
    conversationMemoryEnabled,
    voiceTone,
    speechRate,
    darkTheme,
    hudMode,
    geminiChoice,
    user,
  ]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEYS.messages, JSON.stringify(localMessages));
    } catch {
      // ignore
    }
  }, [localMessages]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEYS.notes, JSON.stringify(localNotes));
    } catch {
      // ignore
    }
  }, [localNotes]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEYS.voiceCommands, JSON.stringify(voiceCommands));
    } catch {
      // ignore
    }
  }, [voiceCommands]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEYS.snippets, JSON.stringify(savedSnippets));
    } catch {
      // ignore
    }
  }, [savedSnippets]);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEYS.onboardingCompleted, String(hasCompletedOnboarding));
    } catch {
      // ignore
    }
  }, [hasCompletedOnboarding]);

  const activeMessages = user && cloudMessages ? cloudMessages : localMessages;
  const activeNotes = user && cloudNotes ? cloudNotes : localNotes;
  const effectiveOnline = browserOnline && !offlineForced && geminiChoice !== 'offline-local';

  const appendMessage = async (msg: SimChatMessage) => {
    if (!user) {
      setLocalMessages((prev) => [...prev, msg]);
    } else {
      await saveCloudMessage(user.uid, msg);
    }
  };

  const executeSimCommand = async (phrase: string, cmd: SimAndroidCommand) => {
    const mode: 'online' | 'offline' = effectiveOnline ? 'online' : 'offline';
    let reply = '';
    if (cmd.kind === 'toggle-flashlight') {
      setFlashlightOn(cmd.turnOn);
      reply = cmd.turnOn ? 'Flashlight turned ON.' : 'Flashlight turned OFF.';
    } else if (cmd.kind === 'launch-app') {
      reply = `Opening ${cmd.app.label}.`;
    } else if (cmd.kind === 'open-youtube') {
      reply = cmd.searchQuery
        ? `Searching YouTube for "${cmd.searchQuery}".`
        : 'Opening YouTube.';
    } else if (cmd.kind === 'open-whatsapp') {
      reply = 'Opening WhatsApp.';
    } else if (cmd.kind === 'play-music') {
      setMediaPlaying(true);
      reply = cmd.query
        ? `Opening your music app to play "${cmd.query}".`
        : 'Opening your music app to play music.';
    } else if (cmd.kind === 'control-media') {
      if (cmd.action === 'pause') {
        setMediaPlaying(false);
        reply = 'Paused active media playback.';
      } else if (cmd.action === 'resume' || cmd.action === 'play') {
        setMediaPlaying(true);
        reply = 'Resumed media playback.';
      } else if (cmd.action === 'next') {
        setMediaPlaying(true);
        reply = 'Skipped to the next track.';
      } else {
        setMediaPlaying(true);
        reply = 'Returned to the previous track.';
      }
    } else if (cmd.kind === 'open-clock-timer') {
      reply = cmd.timerSeconds
        ? `Opening Clock to start a ${cmd.timerSeconds}-second timer.`
        : cmd.showTimers
          ? 'Opening Clock timers.'
          : 'Opening Clock and Alarms.';
    } else if (cmd.kind === 'set-alarm') {
      reply = `Alarm set for ${cmd.formattedTime} in your Clock app.`;
    } else if (cmd.kind === 'tell-time') {
      const now = new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
      reply = `The current time is ${now}.`;
    } else if (cmd.kind === 'search-web') {
      reply = `Searching the web for "${cmd.query}".`;
    } else if (cmd.kind === 'open-settings') {
      reply = `Opening ${cmd.pageLabel}.`;
    } else if (cmd.kind === 'open-feature') {
      reply = `Opening ${cmd.featureLabel}.`;
    } else {
      reply = cmd.description;
    }

    const record: SimVoiceCommandRecord = {
      id: makeId('cmd'),
      spokenPhrase: phrase,
      actionTitle: cmd.title,
      outcome: cmd.kind === 'restricted' ? 'RESTRICTED' : 'EXECUTED',
      timestamp: Date.now(),
    };
    setVoiceCommands((prev) => [record, ...prev].slice(0, 50));
    pushNotification(cmd.title, reply);

    const assistantMsg: SimChatMessage = {
      id: makeId('msg'),
      role: 'assistant',
      content: reply,
      language,
      mode,
      timestamp: Date.now(),
    };
    await appendMessage(assistantMsg);
    if (ttsAutoSpeak) {
      speakText(assistantMsg.id, reply);
    }
  };

  const handleConfirmPendingCommand = async () => {
    const cmd = pendingCommand;
    const phrase = pendingPhraseRef.current || cmd?.title || '';
    setPendingCommand(null);
    pendingPhraseRef.current = '';
    if (!cmd) return;

    if (cmd.kind === 'restricted' && cmd.fallbackSettingsLabel) {
      const msg = `Opened ${cmd.fallbackSettingsLabel} so you can change this setting safely.`;
      pushNotification(cmd.fallbackSettingsLabel, msg);
      const replyMsg: SimChatMessage = {
        id: makeId('msg'),
        role: 'assistant',
        content: msg,
        language,
        mode: effectiveOnline ? 'online' : 'offline',
        timestamp: Date.now(),
      };
      await appendMessage(replyMsg);
      return;
    }

    await executeSimCommand(phrase, cmd);
  };

  const handleDismissPendingCommand = async () => {
    const cmd = pendingCommand;
    const phrase = pendingPhraseRef.current || cmd?.title || '';
    setPendingCommand(null);
    pendingPhraseRef.current = '';
    if (!cmd || cmd.kind === 'restricted') return;

    const record: SimVoiceCommandRecord = {
      id: makeId('cmd'),
      spokenPhrase: phrase,
      actionTitle: cmd.title,
      outcome: 'CANCELLED',
      timestamp: Date.now(),
    };
    setVoiceCommands((prev) => [record, ...prev].slice(0, 50));
    await appendMessage({
      id: makeId('msg'),
      role: 'assistant',
      content: `Cancelled "${cmd.title}" as requested.`,
      language,
      mode: effectiveOnline ? 'online' : 'offline',
      timestamp: Date.now(),
    });
  };

  const handleSendMessage = async (text: string) => {
    const trimmed = text.trim();
    if (!trimmed || isGenerating) return;

    const mode: 'online' | 'offline' = effectiveOnline ? 'online' : 'offline';
    const userMsg: SimChatMessage = {
      id: makeId('msg'),
      role: 'user',
      content: trimmed,
      language,
      mode,
      timestamp: Date.now(),
    };
    await appendMessage(userMsg);

    // Voice/Phone Command Parsing
    const parsedCmd = parseSimVoiceCommand(trimmed);
    if (parsedCmd) {
      if (parsedCmd.kind === 'restricted') {
        setVoiceCommands((prev) =>
          [
            {
              id: makeId('cmd'),
              spokenPhrase: trimmed,
              actionTitle: parsedCmd.requestedAction,
              outcome: 'RESTRICTED' as const,
              timestamp: Date.now(),
            },
            ...prev,
          ].slice(0, 50)
        );
        pushNotification('Android Security Notice', parsedCmd.description);
        pendingPhraseRef.current = trimmed;
        setPendingCommand(parsedCmd);
        const explanationMsg: SimChatMessage = {
          id: makeId('msg'),
          role: 'assistant',
          content: parsedCmd.description,
          language,
          mode,
          timestamp: Date.now(),
        };
        await appendMessage(explanationMsg);
        if (ttsAutoSpeak) speakText(explanationMsg.id, parsedCmd.description);
        return;
      }

      if (parsedCmd.isSensitive) {
        pendingPhraseRef.current = trimmed;
        setPendingCommand(parsedCmd);
        if (ttsAutoSpeak) {
          speakText(`confirm_${Date.now()}`, `Please confirm: ${parsedCmd.title}.`);
        }
        return;
      }

      await executeSimCommand(trimmed, parsedCmd);
      return;
    }

    setIsGenerating(true);
    let replyContent = '';
    let replyMode: 'online' | 'offline' = mode;

    if (effectiveOnline) {
      try {
        const res = await fetch('/api/chat', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            prompt: trimmed,
            history: conversationMemoryEnabled
              ? activeMessages.slice(-10).map((m) => ({
                  role: m.role,
                  content: m.content,
                }))
              : [],
            language,
            userName,
            memoryEnabled: conversationMemoryEnabled,
            model: geminiChoice,
          }),
        });
        const data = (await res.json()) as { reply?: string; error?: string };
        if (!res.ok || !data.reply) {
          replyMode = 'offline';
          replyContent = `Gemini error: ${data.error || 'Unavailable.'}\n\n${evaluateOfflineReply(
            trimmed,
            language
          )}`;
          pushNotification('AI Brain Alert', data.error || 'Switched to Offline fallback.');
        } else {
          replyContent = data.reply;
        }
      } catch {
        replyMode = 'offline';
        replyContent = `Network interrupted. Switched safely to Offline Mode.\n\n${evaluateOfflineReply(
          trimmed,
          language
        )}`;
      }
    } else {
      replyContent = evaluateOfflineReply(trimmed, language);
    }

    const assistantMsg: SimChatMessage = {
      id: makeId('msg'),
      role: 'assistant',
      content: replyContent,
      language,
      mode: replyMode,
      timestamp: Date.now(),
    };

    await appendMessage(assistantMsg);
    setIsGenerating(false);

    if (ttsAutoSpeak) {
      speakText(assistantMsg.id, replyContent);
    }
  };

  const handleSaveNote = async (title: string, body: string, existingId?: string) => {
    const cleanTitle = title.trim();
    const cleanBody = body.trim();
    if (!cleanTitle || !cleanBody) return;

    if (user) {
      await upsertCloudNote(user.uid, {
        id: existingId || makeId('note'),
        title: cleanTitle,
        body: cleanBody,
        isNew: !existingId,
      });
      pushNotification('Offline Note Saved', cleanTitle);
      return;
    }

    setLocalNotes((prev) => {
      if (existingId) {
        return prev.map((n) =>
          n.id === existingId
            ? { ...n, title: cleanTitle, body: cleanBody, updatedAt: Date.now() }
            : n
        );
      }
      return [
        {
          id: makeId('note'),
          title: cleanTitle,
          body: cleanBody,
          updatedAt: Date.now(),
        },
        ...prev,
      ];
    });
    pushNotification('Offline Note Saved', cleanTitle);
  };

  const handleDeleteNote = async (id: string) => {
    if (user) {
      await deleteCloudNote(user.uid, id);
      return;
    }
    setLocalNotes((prev) => prev.filter((n) => n.id !== id));
  };

  const handleSaveSnippet = (title: string, snipLanguage: string, code: string) => {
    const cleanCode = code.trim();
    if (!cleanCode) return;
    setSavedSnippets((prev) => [
      {
        id: makeId('snip'),
        title: title.trim() || `${snipLanguage.toUpperCase()} Snippet`,
        language: snipLanguage || 'code',
        code: cleanCode,
        savedAt: Date.now(),
      },
      ...prev,
    ]);
    pushNotification('Snippet Saved', `${title} (${snipLanguage}) saved locally.`);
  };

  const handleDeleteSnippet = (id: string) => {
    setSavedSnippets((prev) => prev.filter((s) => s.id !== id));
  };

  const handleTestGeminiConnection = async () => {
    if (!browserOnline) {
      setConnectionTestState({
        status: 'error',
        message: 'Device is offline. Connect to the internet to test Gemini.',
      });
      return;
    }
    setConnectionTestState({ status: 'testing' });
    try {
      const modelToTest =
        geminiChoice === 'offline-local' ? 'gemini-4-hydrogen' : geminiChoice;
      const res = await fetch('/api/gemini-test', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ model: modelToTest }),
      });
      const data = (await res.json()) as {
        ok?: boolean;
        latencyMs?: number;
        model?: string;
        error?: string;
      };
      if (!res.ok || !data.ok) {
        setConnectionTestState({
          status: 'error',
          message: data.error || 'Gemini connection test failed.',
        });
      } else {
        setConnectionTestState({
          status: 'success',
          latencyMs: data.latencyMs ?? 120,
          model: data.model ?? modelToTest,
        });
      }
    } catch (err) {
      setConnectionTestState({
        status: 'error',
        message: err instanceof Error ? err.message : 'Unable to reach Gemini endpoint.',
      });
    }
  };

  const handleShareMahiAi = () => {
    const shareTitle = 'MAHI AI — Personal Voice AI Assistant';
    const shareText =
      'Try MAHI AI: a holographic Android voice assistant with Gemini AI, Coding Studio, safe phone controls, and offline English/Nepali/Hindi tools.';
    if (typeof navigator !== 'undefined' && typeof navigator.share === 'function') {
      void navigator
        .share({
          title: shareTitle,
          text: shareText,
          url: window.location.href,
        })
        .catch(() => {
          // user dismissed share sheet
        });
    } else if (typeof navigator !== 'undefined' && navigator.clipboard) {
      void navigator.clipboard.writeText(`${shareTitle}\n${shareText}`);
      pushNotification('Share Ready', 'MAHI AI description copied to clipboard.');
    }
  };

  const handleDownloadAndroidZip = async () => {
    if (androidFiles.length === 0 || isExportingZip) return;
    setIsExportingZip(true);
    try {
      const zip = new JSZip();
      for (const f of androidFiles) {
        if (f.isBinary) {
          zip.file(f.path, f.content, { base64: true });
        } else {
          zip.file(f.path, f.content);
        }
      }
      const blob = await zip.generateAsync({ type: 'blob' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'MAHI-AI-Android-Kotlin-Compose.zip';
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
    } finally {
      setIsExportingZip(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 dark:bg-[#05070C] dark:text-slate-100 transition-colors">
      {/* Three-Zone Top Bar Contract */}
      <header className="sticky top-0 z-30 border-b border-slate-200 dark:border-violet-500/25 bg-white/90 dark:bg-[#05070C]/90 backdrop-blur-md">
        <div className="max-w-7xl mx-auto px-6 h-16 flex items-center justify-between gap-8">
          <a
            href="#top"
            onClick={(e) => {
              e.preventDefault();
              setSection('simulator');
            }}
            className="font-display text-xl font-bold tracking-tight text-slate-900 dark:text-white whitespace-nowrap shrink-0"
          >
            MAHI AI
          </a>

          <nav className="flex items-center gap-6 text-sm font-medium">
            {(
              [
                { id: 'simulator', label: 'Interactive App' },
                { id: 'builder', label: 'APK Builder' },
                { id: 'source', label: 'Android Source' },
                { id: 'architecture', label: 'Device & Security' },
              ] as const
            ).map((nav) => (
              <button
                key={nav.id}
                type="button"
                onClick={() => setSection(nav.id)}
                className={`py-1 border-b-2 transition-colors whitespace-nowrap shrink-0 ${
                  section === nav.id
                    ? 'border-[#39FF14] text-slate-900 dark:text-white'
                    : 'border-transparent text-slate-500 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
                }`}
              >
                {nav.label}
              </button>
            ))}
          </nav>

          <button
            type="button"
            onClick={handleDownloadAndroidZip}
            disabled={isExportingZip || androidFiles.length === 0}
            className="inline-flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-bold bg-[#39FF14] text-[#041208] hover:opacity-95 disabled:opacity-50 transition-opacity whitespace-nowrap shrink-0"
          >
            <Download className="w-4 h-4" />
            <span>{isExportingZip ? 'Exporting...' : 'Download Android ZIP'}</span>
          </button>
        </div>
      </header>

      <main className="max-w-7xl mx-auto px-6 py-8">
        {section === 'simulator' && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-10 items-start">
            <div className="lg:col-span-6 flex justify-center">
              <MobileSimulator
                userName={userName}
                onChangeUserName={(name) => {
                  const clean = name.trim() || 'Roshan';
                  setUserName(clean);
                  pushNotification('Profile Updated', `MAHI AI now greets you as ${clean}.`);
                }}
                language={language}
                onChangeLanguage={setLanguage}
                hudMode={hudMode}
                onChangeHudMode={setHudMode}
                geminiChoice={geminiChoice}
                onChangeGeminiChoice={setGeminiChoice}
                offlineForced={offlineForced}
                onToggleOfflineForced={setOfflineForced}
                browserOnline={browserOnline}
                ttsAutoSpeak={ttsAutoSpeak}
                onToggleTtsAutoSpeak={setTtsAutoSpeak}
                autoWelcomeEnabled={autoWelcomeEnabled}
                onToggleAutoWelcome={setAutoWelcomeEnabled}
                conversationMemoryEnabled={conversationMemoryEnabled}
                onToggleConversationMemory={setConversationMemoryEnabled}
                voiceTone={voiceTone}
                onChangeVoiceTone={setVoiceTone}
                speechRate={speechRate}
                onChangeSpeechRate={setSpeechRate}
                darkTheme={darkTheme}
                onToggleDarkTheme={setDarkTheme}
                messages={activeMessages}
                onSendMessage={handleSendMessage}
                onClearMessages={() => {
                  stopSpeaking();
                  setLocalMessages([]);
                  pushNotification('History Cleared', 'Chat messages were cleared.');
                }}
                isGenerating={isGenerating}
                notes={activeNotes}
                onSaveNote={handleSaveNote}
                onDeleteNote={handleDeleteNote}
                savedSnippets={savedSnippets}
                onSaveSnippet={handleSaveSnippet}
                onDeleteSnippet={handleDeleteSnippet}
                voiceCommands={voiceCommands}
                onClearVoiceCommands={() => {
                  setVoiceCommands([]);
                  pushNotification('Voice Log Cleared', 'Voice command history was cleared.');
                }}
                notifications={notifications}
                onClearNotifications={() => setNotifications([])}
                pendingCommand={pendingCommand}
                onConfirmPendingCommand={() => void handleConfirmPendingCommand()}
                onDismissPendingCommand={() => void handleDismissPendingCommand()}
                flashlightOn={flashlightOn}
                mediaPlaying={mediaPlaying}
                speakingId={speakingId}
                onSpeakText={speakText}
                onStopSpeaking={stopSpeaking}
                showSplash={showSplash}
                onFinishSplash={handleFinishSplash}
                onReplaySplash={() => {
                  welcomeSpokenRef.current = false;
                  setShowSplash(true);
                }}
                hasCompletedOnboarding={hasCompletedOnboarding}
                onCompleteOnboarding={() => {
                  setHasCompletedOnboarding(true);
                  if (!welcomeSpokenRef.current && autoWelcomeEnabled && ttsAutoSpeak) {
                    welcomeSpokenRef.current = true;
                    speakText('welcome_greeting', buildWelcomeSpeech(userName, language));
                  }
                }}
                onReplayOnboarding={() => setHasCompletedOnboarding(false)}
                connectionTestState={connectionTestState}
                onTestGeminiConnection={handleTestGeminiConnection}
                onShareMahiAi={handleShareMahiAi}
              />
            </div>

            <div className="lg:col-span-6 space-y-6">
              <div className="space-y-3">
                <p className="text-xs font-medium text-[#39FF14]">
                  Futuristic Female AI HUD · Kotlin &amp; Jetpack Compose · Samsung Galaxy A07
                </p>
                <h1
                  className="font-display text-3xl lg:text-4xl font-bold tracking-tight text-slate-900 dark:text-white"
                  style={{ textWrap: 'balance' }}
                >
                  Original anime holographic voice assistant &amp; safe Android control
                </h1>
                <p className="text-sm leading-relaxed text-slate-600 dark:text-slate-300 max-w-xl">
                  Built around original anime-style female AI artwork with glowing blue eyes, a
                  neon green outer phone border, purple and blue holographic lighting, particle
                  animations, and a large red-and-purple voice orb. Navigate cleanly across Home,
                  Chat, Voice, Triggers (Coding Studio, App Launcher, Offline Hub), and Settings.
                </p>
              </div>

              <div className="rounded-2xl border border-slate-200 dark:border-violet-500/25 bg-white dark:bg-[#0B101E] p-5 space-y-4">
                <h2 className="font-display text-base font-semibold">
                  HUD Mode &amp; Assistant Controls
                </h2>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <button
                    type="button"
                    onClick={() => {
                      setOfflineForced(false);
                      if (geminiChoice === 'offline-local') {
                        setGeminiChoice('gemini-4-hydrogen');
                      }
                    }}
                    className={`p-3.5 rounded-xl border text-left transition-colors ${
                      effectiveOnline
                        ? 'border-[#39FF14] bg-[#39FF14]/10'
                        : 'border-slate-200 dark:border-slate-800'
                    }`}
                  >
                    <div className="flex items-center gap-2 text-sm font-semibold">
                      <Wifi className="w-4 h-4 text-[#39FF14]" />
                      <span>Online Gemini Brain</span>
                    </div>
                    <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
                      Live Gemini responses in English, Nepali, or Hindi
                    </p>
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      setOfflineForced(true);
                      setGeminiChoice('offline-local');
                    }}
                    className={`p-3.5 rounded-xl border text-left transition-colors ${
                      !effectiveOnline
                        ? 'border-amber-500 bg-amber-500/10'
                        : 'border-slate-200 dark:border-slate-800'
                    }`}
                  >
                    <div className="flex items-center gap-2 text-sm font-semibold">
                      <WifiOff className="w-4 h-4 text-amber-400" />
                      <span>Offline Mode</span>
                    </div>
                    <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
                      Local FAQ engine, calculator, templates &amp; notes
                    </p>
                  </button>
                </div>

                <div className="flex flex-wrap items-center justify-between gap-3 pt-2 border-t border-slate-100 dark:border-slate-800">
                  <span className="text-xs font-medium text-slate-500 dark:text-slate-400">
                    Response Language
                  </span>
                  <div className="flex items-center gap-1.5">
                    {(['en', 'ne', 'hi'] as LanguageCode[]).map((code) => (
                      <button
                        key={code}
                        type="button"
                        onClick={() => setLanguage(code)}
                        className={`px-3 py-1.5 rounded-lg text-xs font-medium transition-colors ${
                          language === code
                            ? 'bg-[#39FF14] text-[#041208] font-semibold'
                            : 'bg-slate-100 dark:bg-[#111927] text-slate-600 dark:text-slate-300'
                        }`}
                      >
                        {LANGUAGE_LABELS[code].name} ({LANGUAGE_LABELS[code].native})
                      </button>
                    ))}
                  </div>
                </div>
              </div>

              <div className="rounded-2xl border border-slate-200 dark:border-violet-500/25 bg-white dark:bg-[#0B101E] p-5 space-y-3">
                <div className="flex items-center justify-between gap-4">
                  <div className="flex items-center gap-2.5">
                    <Cloud className="w-5 h-5 text-[#39FF14]" />
                    <div>
                      <h2 className="font-display text-base font-semibold">
                        Firebase Sync (Optional)
                      </h2>
                      <p className="text-xs text-slate-500 dark:text-slate-400">
                        {user
                          ? 'Signed in · Chat history & offline notes sync securely to Firestore'
                          : 'Sign in with Google to sync notes and chat history, or stay local'}
                      </p>
                    </div>
                  </div>
                  {user ? (
                    <button
                      type="button"
                      onClick={() => void signOutUser()}
                      className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl text-xs font-medium border border-slate-200 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800 shrink-0"
                    >
                      <LogOut className="w-3.5 h-3.5" />
                      <span>Sign Out</span>
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={() => {
                        setAuthError(null);
                        void signInWithGoogle().catch((err) => {
                          setAuthError(
                            err instanceof Error ? err.message : 'Google sign-in cancelled.'
                          );
                        });
                      }}
                      className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-xs font-semibold bg-violet-600 text-white hover:bg-violet-500 shrink-0"
                    >
                      <LogIn className="w-3.5 h-3.5" />
                      <span>Sign In</span>
                    </button>
                  )}
                </div>
                {authError && <p className="text-xs text-rose-400 break-words">{authError}</p>}
              </div>

              <div className="rounded-2xl border border-slate-200 dark:border-violet-500/25 bg-white dark:bg-[#0B101E] p-5 flex items-center justify-between gap-4">
                <div>
                  <h2 className="font-display text-base font-semibold">
                    Inspect All {androidFiles.length} Native Kotlin &amp; Gradle Files
                  </h2>
                  <p className="text-xs text-slate-500 dark:text-slate-400 mt-0.5">
                    Includes <span className="font-mono">HudHomeScreen.kt</span>,{' '}
                    <span className="font-mono">MahiAnimatedOrb.kt</span>,{' '}
                    <span className="font-mono">VoiceWorkspaceScreen.kt</span>, and{' '}
                    <span className="font-mono">SettingsScreen.kt</span>.
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setSection('source')}
                  className="px-4 py-2 rounded-xl text-xs font-semibold border border-[#39FF14]/45 text-emerald-700 dark:text-[#39FF14] hover:bg-[#39FF14]/10 whitespace-nowrap shrink-0"
                >
                  Browse Source
                </button>
              </div>
            </div>
          </div>
        )}

        {section === 'builder' && (
          <div className="space-y-6 max-w-5xl mx-auto">
            <div>
              <h1 className="font-display text-2xl font-bold">
                MAHI AI APK BUILDER
              </h1>
              <p className="text-sm text-slate-500 dark:text-slate-400 mt-1">
                Generate multi-file Kotlin, Java, HTML/CSS/JS, or Python projects with Gemini, edit
                source files, preview web apps, export ZIP archives, and compile APKs/AABs via an
                isolated Cloud Android Build Worker.
              </p>
            </div>
            <ApkBuilderWorkspace
              appLanguage={language}
              effectiveOnline={effectiveOnline}
              onNotify={pushNotification}
            />
          </div>
        )}

        {section === 'source' && (
          <div className="space-y-6">
            <div>
              <h1 className="font-display text-2xl font-bold">
                Native Android Kotlin &amp; Jetpack Compose Source
              </h1>
              <p className="text-sm text-slate-500 dark:text-slate-400 mt-1">
                Open directly in Android Studio Ladybug/Meerkat to compile the debug or release APK
                for Samsung Galaxy A07.
              </p>
            </div>

            <AndroidSourceExplorer
              files={androidFiles}
              isLoading={filesLoading}
              error={filesError}
              onDownloadZip={handleDownloadAndroidZip}
              isExporting={isExportingZip}
            />
          </div>
        )}

        {section === 'architecture' && (
          <div className="space-y-8">
            <div>
              <h1 className="font-display text-2xl font-bold">
                Samsung Galaxy A07 Compatibility &amp; Security Architecture
              </h1>
              <p className="text-sm text-slate-500 dark:text-slate-400 mt-1">
                Technical design details for safe voice control, Firebase AI Logic, and Android APK
                deployment.
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
              <div className="rounded-2xl border border-slate-200 dark:border-violet-500/25 bg-white dark:bg-[#0B101E] p-6 space-y-3">
                <Smartphone className="w-5 h-5 text-[#39FF14]" />
                <h2 className="font-display text-lg font-semibold">Samsung Galaxy A07 Tuning</h2>
                <p className="text-sm text-slate-600 dark:text-slate-300 leading-relaxed">
                  Targets Android 15 (compileSdk 35, minSdk 26) with ARM64-v8a and armeabi-v7a ABI
                  support, One UI edge-to-edge handling, <span className="font-mono">CameraManager.setTorchMode</span>,
                  and <span className="font-mono">SpeechRecognizer</span> Intent fallback.
                </p>
              </div>

              <div className="rounded-2xl border border-slate-200 dark:border-violet-500/25 bg-white dark:bg-[#0B101E] p-6 space-y-3">
                <ShieldCheck className="w-5 h-5 text-violet-400" />
                <h2 className="font-display text-lg font-semibold">Permissions &amp; Confirmation</h2>
                <p className="text-sm text-slate-600 dark:text-slate-300 leading-relaxed">
                  Zero hardcoded API keys via <span className="font-mono">firebase-ai</span> + App
                  Check. Asks confirmation before sensitive phone actions and opens official Settings
                  panels when Android restricts direct toggles (e.g., Wi-Fi or Mobile Data).
                </p>
              </div>

              <div className="rounded-2xl border border-slate-200 dark:border-violet-500/25 bg-white dark:bg-[#0B101E] p-6 space-y-3">
                <Sparkles className="w-5 h-5 text-blue-400" />
                <h2 className="font-display text-lg font-semibold">Google Play &amp; APK Release</h2>
                <p className="text-sm text-slate-600 dark:text-slate-300 leading-relaxed">
                  Download the ZIP, open in Android Studio, add{' '}
                  <span className="font-mono">google-services.json</span> from Firebase project{' '}
                  <span className="font-mono">gen-lang-client-0730954535</span>, and run{' '}
                  <span className="font-mono">./gradlew assembleDebug</span> or{' '}
                  <span className="font-mono">./gradlew bundleRelease</span> with R8 enabled.
                </p>
              </div>
            </div>
          </div>
        )}
      </main>
    </div>
  );
}

export default function App() {
  return (
    <ErrorBoundary>
      <MahiWorkspace />
    </ErrorBoundary>
  );
}
