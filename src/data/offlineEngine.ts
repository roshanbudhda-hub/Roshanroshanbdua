export type LanguageCode = 'en' | 'ne' | 'hi';
export type CodeLanguageId = 'kotlin' | 'java' | 'python' | 'html' | 'css' | 'javascript';
export type CodeAssistantModeId = 'generate' | 'explain' | 'debug' | 'android-project';
export type VoiceToneId = 'balanced' | 'bright' | 'calm';
export type MediaActionId = 'play' | 'pause' | 'resume' | 'next' | 'previous';

export const VOICE_TONE_OPTIONS: Record<VoiceToneId, { label: string; pitch: number }> = {
  balanced: { label: 'Natural', pitch: 1.0 },
  bright: { label: 'Bright', pitch: 1.15 },
  calm: { label: 'Calm', pitch: 0.9 },
};

export interface FaqEntry {
  id: string;
  category: string;
  keywords: string[];
  question: string;
  answers: Record<LanguageCode, string>;
}

export interface CodeTemplateEntry {
  id: string;
  title: string;
  language: CodeLanguageId;
  code: string;
  explanations: Record<LanguageCode, string>;
}

export interface SimulatedAndroidApp {
  packageName: string;
  label: string;
  category: string;
  webFallbackUrl: string;
}

export type SimAndroidCommand =
  | {
      kind: 'launch-app';
      title: string;
      description: string;
      isSensitive: true;
      app: SimulatedAndroidApp;
    }
  | {
      kind: 'open-youtube';
      title: string;
      description: string;
      isSensitive: true;
      searchQuery?: string;
      url: string;
    }
  | {
      kind: 'open-whatsapp';
      title: string;
      description: string;
      isSensitive: true;
    }
  | {
      kind: 'play-music';
      title: string;
      description: string;
      isSensitive: true;
      query?: string;
    }
  | {
      kind: 'control-media';
      title: string;
      description: string;
      isSensitive: false;
      action: MediaActionId;
    }
  | {
      kind: 'open-clock-timer';
      title: string;
      description: string;
      isSensitive: false;
      showTimers: boolean;
      timerSeconds?: number;
    }
  | {
      kind: 'set-alarm';
      title: string;
      description: string;
      isSensitive: true;
      hour24: number;
      minute: number;
      formattedTime: string;
    }
  | {
      kind: 'tell-time';
      title: string;
      description: string;
      isSensitive: false;
    }
  | {
      kind: 'search-web';
      title: string;
      description: string;
      isSensitive: true;
      query: string;
      url: string;
    }
  | {
      kind: 'open-settings';
      title: string;
      description: string;
      isSensitive: false;
      pageLabel: string;
    }
  | {
      kind: 'toggle-flashlight';
      title: string;
      description: string;
      isSensitive: true;
      turnOn: boolean;
    }
  | {
      kind: 'open-feature';
      title: string;
      description: string;
      isSensitive: true;
      featureLabel: string;
    }
  | {
      kind: 'restricted';
      title: string;
      description: string;
      isSensitive: false;
      requestedAction: string;
      fallbackSettingsLabel?: string;
    };

export const LANGUAGE_LABELS: Record<LanguageCode, { name: string; native: string; bcp47: string }> = {
  en: { name: 'English', native: 'English', bcp47: 'en-US' },
  ne: { name: 'Nepali', native: 'नेपाली', bcp47: 'ne-NP' },
  hi: { name: 'Hindi', native: 'हिन्दी', bcp47: 'hi-IN' },
};

export const APK_BUILD_INSTRUCTIONS = [
  '1. Click "Download Android ZIP" and extract the project folder.',
  '2. Open the folder in Android Studio Ladybug+ (JDK 17, Android SDK 35).',
  '3. Place your Firebase google-services.json inside app/ (project: gen-lang-client-0730954535).',
  '4. Enable Firebase AI Logic and Play Integrity App Check in Firebase Console.',
  '5. Run ./gradlew assembleDebug for testing or ./gradlew bundleRelease for Google Play (.aab).',
];

export const OFFLINE_FAQS: FaqEntry[] = [
  {
    id: 'faq_identity',
    category: 'Assistant',
    keywords: ['who', 'mahi', 'about', 'what', 'नेपाली', 'हिन्दी', 'कौन', 'को'],
    question: 'What is MAHI AI and how does it work?',
    answers: {
      en: 'MAHI AI is a JARVIS-style dual-mode Android voice assistant. Online, it uses Firebase AI Logic with Gemini to answer questions, explain, and debug code. Offline, it stays ready with local FAQs, current time, saved snippets, and notes.',
      ne: 'MAHI AI तपाईंको दोहोरो-मोड Android भ्वाइस सहायक हो। अनलाइन हुँदा यसले Firebase AI Logic मार्फत Gemini प्रयोग गरेर प्रश्न र कोडिङमा मद्दत गर्छ। अफलाइन हुँदा स्थानीय FAQ, समय र नोट्स उपलब्ध हुन्छन्।',
      hi: 'MAHI AI आपका डुअल-मोड Android वॉइस असिस्टेंट है। ऑनलाइन रहने पर यह Firebase AI Logic के माध्यम से Gemini से उत्तर व कोडिंग मदद देता है। ऑफ़लाइन मोड में स्थानीय FAQ, समय और नोट्स उपलब्ध रहते हैं।',
    },
  },
  {
    id: 'faq_voice_commands',
    category: 'Voice & Control',
    keywords: ['command', 'voice', 'music', 'alarm', 'timer', 'whatsapp', 'youtube', 'time'],
    question: 'Which voice commands work safely on Android?',
    answers: {
      en: 'MAHI AI can open YouTube, WhatsApp, and installed apps, open Settings, play music, pause or resume media, open Clock & Timers, set alarms after confirmation, toggle Flashlight, and tell the current time.',
      ne: 'MAHI AI ले YouTube, WhatsApp र अन्य एप खोल्ने, Settings खोल्ने, संगीत बजाउने/रोक्ने, Clock र Timer खोल्ने, अनुमतिपछि अलार्म सेट गर्ने, टर्च बाल्ने/निभाउने र हालको समय बताउने काम गर्छ।',
      hi: 'MAHI AI YouTube, WhatsApp और इंस्टॉल किए गए ऐप्स खोल सकता है, Settings खोल सकता है, म्यूज़िक चला/रोक सकता है, Clock व Timer खोल सकता है, पुष्टि के बाद अलार्म सेट कर सकता है, टॉर्च ऑन/ऑफ कर सकता है और समय बता सकता है।',
    },
  },
  {
    id: 'faq_kotlin_coroutines',
    category: 'Programming',
    keywords: ['kotlin', 'coroutine', 'suspend', 'flow', 'async'],
    question: 'How do Kotlin Coroutines work in Android?',
    answers: {
      en: 'Coroutines provide lightweight asynchronous execution without blocking the main UI thread. Launch UI-bound work in viewModelScope.launch and move I/O or network calls to Dispatchers.IO using withContext.',
      ne: 'Kotlin Coroutines ले मुख्य UI थ्रेड नरोकी असिन्क्रोनस काम गर्न मद्दत गर्छ। UI का लागि viewModelScope.launch प्रयोग गर्नुहोस् र नेटवर्क वा डाटाबेस काम withContext(Dispatchers.IO) मा चलाउनुहोस्।',
      hi: 'Kotlin Coroutines मुख्य UI थ्रेड को ब्लॉक किए बिना असिंक्रोनस कार्य करने की सुविधा देते हैं। UI कार्यों के लिए viewModelScope.launch और नेटवर्क या डेटाबेस के लिए withContext(Dispatchers.IO) का उपयोग करें।',
    },
  },
  {
    id: 'faq_offline_mode',
    category: 'Connectivity',
    keywords: ['offline', 'internet', 'network', 'connection', 'gemini', 'unavailable'],
    question: 'Why is Gemini unavailable in Offline Mode?',
    answers: {
      en: 'Gemini runs on Google cloud servers and requires an active internet connection. When you are offline or switch on Offline Mode in Settings, MAHI AI switches safely to local FAQs, notes, time tools, and saved snippets.',
      ne: 'Gemini क्लाउड सर्भरमा चल्ने भएकाले सक्रिय इन्टरनेट चाहिन्छ। इन्टरनेट नहुँदा वा Settings बाट Offline Mode अन गर्दा MAHI AI सुरक्षित रूपमा स्थानीय FAQ र नोट्समा स्विच हुन्छ।',
      hi: 'Gemini क्लाउड सर्वर पर चलता है और इसके लिए सक्रिय इंटरनेट आवश्यक है। इंटरनेट न होने पर या Settings से Offline Mode चालू करने पर MAHI AI सुरक्षित रूप से स्थानीय FAQ और नोट्स पर स्विच हो जाता है।',
    },
  },
  {
    id: 'faq_galaxy_a07',
    category: 'Device',
    keywords: ['samsung', 'galaxy', 'a07', 'battery', 'performance', '90hz'],
    question: 'How is MAHI AI optimized for Samsung Galaxy A07?',
    answers: {
      en: 'MAHI AI targets Android 15 (SDK 35) with ARM64-v8a native support, edge-to-edge One UI inset handling, 90Hz smooth Compose animations, and lightweight Room + DataStore storage.',
      ne: 'MAHI AI Samsung Galaxy A07 का लागि Android 15 (SDK 35), ARM64-v8a, 90Hz स्मूथ Compose एनिमेसन र कम RAM खपत हुने Room डाटाबेससहित अनुकूलित गरिएको छ।',
      hi: 'MAHI AI को Samsung Galaxy A07 के लिए Android 15 (SDK 35), ARM64-v8a, 90Hz स्मूथ Compose एनिमेशन और हल्के Room व DataStore स्टोरेज के साथ ऑप्टिमाइज़ किया गया है।',
    },
  },
];

export const CODE_TEMPLATES: CodeTemplateEntry[] = [
  {
    id: 'tpl_kotlin',
    title: 'Jetpack Compose StateFlow Card',
    language: 'kotlin',
    code: `@Composable
fun GreetingCard(
    userName: String,
    onAction: () -> Unit
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Namaste, $userName",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onAction) {
                Text("Continue")
            }
        }
    }
}`,
    explanations: {
      en: 'Stateless Material 3 composable that accepts immutable parameters and hoists events via onAction.',
      ne: 'Material 3 को ElevatedCard प्रयोग गरी stateless props र event callback देखाइएको छ।',
      hi: 'Material 3 के ElevatedCard और stateless props के साथ साफ Compose UI उदाहरण।',
    },
  },
  {
    id: 'tpl_java',
    title: 'Java Streams Filter & Sort',
    language: 'java',
    code: `import java.util.List;
import java.util.stream.Collectors;

public class TaskFilter {
    public static List<String> activeTitles(List<String> items) {
        return items.stream()
            .filter(item -> item != null && !item.isBlank())
            .map(String::trim)
            .sorted()
            .collect(Collectors.toList());
    }
}`,
    explanations: {
      en: 'Filters blank strings, trims whitespace, and returns a sorted list without mutating the input collection.',
      ne: 'Java Stream API प्रयोग गरी खाली शब्द हटाएर क्रमबद्ध सूची फर्काउँछ।',
      hi: 'Java Stream API से खाली स्ट्रिंग हटाकर सॉर्ट की गई सूची बिना मूल डेटा बदले लौटाता है।',
    },
  },
  {
    id: 'tpl_python',
    title: 'Python Dataclass & Async Pipeline',
    language: 'python',
    code: `import asyncio
from dataclasses import dataclass

@dataclass(frozen=True)
class VoiceTask:
    name: str
    delay_sec: float = 0.4

async def run_task(task: VoiceTask) -> str:
    await asyncio.sleep(task.delay_sec)
    return f"Completed: {task.name}"

async def main() -> None:
    results = await asyncio.gather(
        run_task(VoiceTask("Sync Notes")),
        run_task(VoiceTask("Index FAQs", 0.2)),
    )
    for line in results:
        print(line)

if __name__ == "__main__":
    asyncio.run(main())`,
    explanations: {
      en: 'Uses an immutable dataclass with asyncio.gather for clean concurrent Python execution.',
      ne: 'dataclass र asyncio.gather प्रयोग गरी समानान्तर Python कार्य देखाइएको छ।',
      hi: 'साफ और समवर्ती Python निष्पादन के लिए dataclass और asyncio.gather का उपयोग किया गया है।',
    },
  },
  {
    id: 'tpl_html',
    title: 'Semantic HTML5 Card',
    language: 'html',
    code: `<article class="profile-card" aria-label="Assistant summary">
  <header>
    <h2>MAHI AI Assistant</h2>
    <p class="subtitle">Multilingual Companion</p>
  </header>
  <p>Supports English, Nepali, and Hindi workflows.</p>
  <button type="button" id="launchBtn">Start Chat</button>
</article>`,
    explanations: {
      en: 'Uses semantic article/header tags with an explicit button type and accessible aria-label.',
      ne: 'पहुँचयोग्यता र सफा संरचनाका लागि semantic HTML5 ट्यागहरू प्रयोग गरिएको छ।',
      hi: 'एक्सेसिबिलिटी और साफ संरचना के लिए semantic HTML5 टैग उपयोग किए गए हैं।',
    },
  },
  {
    id: 'tpl_css',
    title: 'Holographic Dark Glass Surface',
    language: 'css',
    code: `.mahi-surface {
  background: linear-gradient(145deg, #0D1022 0%, #060913 100%);
  border: 1px solid rgba(34, 211, 238, 0.30);
  backdrop-filter: blur(16px);
  border-radius: 20px;
  padding: 20px;
  color: #F8FAFC;
}`,
    explanations: {
      en: 'Combines a deep obsidian-to-indigo gradient with cyan glassmorphism and backdrop blur.',
      ne: 'गाढा पृष्ठभूमिमा सियान ग्लासमर्फिज्म प्रयोग गरिएको छ।',
      hi: 'गहरे बैकग्राउंड पर सियान ग्लासमॉर्फिज़्म के साथ आधुनिक कार्ड स्टाइल।',
    },
  },
  {
    id: 'tpl_js',
    title: 'Async Fetch with Timeout Guard',
    language: 'javascript',
    code: `async function fetchReply(endpoint, prompt) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 10000);
  try {
    const res = await fetch(endpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ prompt }),
      signal: controller.signal
    });
    if (!res.ok) throw new Error(\`HTTP \${res.status}\`);
    return await res.json();
  } finally {
    clearTimeout(timer);
  }
}`,
    explanations: {
      en: 'Enforces a 10-second AbortController timeout and clears the timer reliably in finally.',
      ne: 'AbortController मार्फत १० सेकेन्डको टाइमआउट राखेर सुरक्षित API कल देखाइएको छ।',
      hi: 'AbortController के साथ 10 सेकंड का टाइमआउट लगाकर सुरक्षित fetch कॉल किया गया है।',
    },
  },
];

export const SIMULATED_ANDROID_APPS: SimulatedAndroidApp[] = [
  {
    packageName: 'com.sec.android.app.camera',
    label: 'Samsung Camera',
    category: 'System',
    webFallbackUrl: 'https://www.samsung.com',
  },
  {
    packageName: 'com.google.android.apps.maps',
    label: 'Google Maps',
    category: 'Navigation',
    webFallbackUrl: 'https://maps.google.com',
  },
  {
    packageName: 'com.whatsapp',
    label: 'WhatsApp',
    category: 'Messaging',
    webFallbackUrl: 'https://web.whatsapp.com',
  },
  {
    packageName: 'com.google.android.youtube',
    label: 'YouTube',
    category: 'Media',
    webFallbackUrl: 'https://www.youtube.com',
  },
  {
    packageName: 'com.spotify.music',
    label: 'Spotify Music',
    category: 'Audio',
    webFallbackUrl: 'https://open.spotify.com',
  },
  {
    packageName: 'com.sec.android.app.clockpackage',
    label: 'Clock & Timers',
    category: 'Utilities',
    webFallbackUrl: 'https://www.google.com/search?q=timer',
  },
  {
    packageName: 'com.sec.android.app.popupcalculator',
    label: 'Calculator',
    category: 'Utilities',
    webFallbackUrl: 'https://www.google.com/search?q=calculator',
  },
];

function parseAlarmTime(lower: string): { hour24: number; minute: number; formattedTime: string } | null {
  const match = /\b(\d{1,2})(?::(\d{2}))?\s*(am|pm|a\.m\.|p\.m\.)?\b/.exec(lower);
  if (!match) return null;
  const rawHour = Number(match[1]);
  const minute = Math.min(59, Math.max(0, Number(match[2] ?? '0')));
  const meridiem = (match[3] ?? '').replace(/\./g, '');
  let hour24 = rawHour;
  if (meridiem === 'pm' && rawHour >= 1 && rawHour <= 11) {
    hour24 = rawHour + 12;
  } else if (meridiem === 'am' && rawHour === 12) {
    hour24 = 0;
  } else if (meridiem === 'pm' && rawHour === 12) {
    hour24 = 12;
  } else {
    hour24 = Math.min(23, Math.max(0, rawHour));
  }
  const suffix = hour24 >= 12 ? 'PM' : 'AM';
  const hour12 = hour24 === 0 ? 12 : hour24 > 12 ? hour24 - 12 : hour24;
  return {
    hour24,
    minute,
    formattedTime: `${hour12}:${String(minute).padStart(2, '0')} ${suffix}`,
  };
}

export function parseSimVoiceCommand(input: string): SimAndroidCommand | null {
  const trimmed = input.trim();
  if (!trimmed) return null;
  const lower = trimmed.toLowerCase().replace(/\s+/g, ' ');

  if (
    /\b(turn on|turn off|enable|disable|switch on|switch off)\s+(wi-?fi|wifi)\b/.test(lower) ||
    lower === 'wifi on' ||
    lower === 'wifi off'
  ) {
    return {
      kind: 'restricted',
      title: 'Action Restricted by Android',
      requestedAction: 'Toggle Wi-Fi',
      description:
        'Android 10+ prevents assistant apps from changing Wi-Fi directly for your security. MAHI AI can open Wi-Fi Settings so you can toggle it in one tap.',
      isSensitive: false,
      fallbackSettingsLabel: 'Open Wi-Fi Settings',
    };
  }

  if (/\b(turn on|turn off|enable|disable)\s+(mobile data|cellular data|data)\b/.test(lower)) {
    return {
      kind: 'restricted',
      title: 'Action Restricted by Android',
      requestedAction: 'Toggle Mobile Data',
      description:
        'Android blocks third-party apps from changing Mobile Data directly. MAHI AI can open Network Settings for you.',
      isSensitive: false,
      fallbackSettingsLabel: 'Open Network Settings',
    };
  }

  if (/\b(turn on|turn off|enable|disable|open|toggle)\s+(airplane|flight)\s*mode\b/.test(lower)) {
    return {
      kind: 'restricted',
      title: 'Action Restricted by Android',
      requestedAction: 'Airplane Mode',
      description:
        'Android reserves Airplane Mode toggling for system settings. MAHI AI can open Airplane Settings instead.',
      isSensitive: false,
      fallbackSettingsLabel: 'Open Airplane Settings',
    };
  }

  if (
    /\b(what time is it|what is the time|tell( me)?( the)?( current)? time|current time|time now)\b/.test(
      lower
    ) ||
    lower === 'time' ||
    lower.includes('कति बज्यो') ||
    lower.includes('कितना बजा')
  ) {
    return {
      kind: 'tell-time',
      title: 'Current Time',
      description: 'Read local device time.',
      isSensitive: false,
    };
  }

  if (
    /\b(turn on|switch on|enable)\s+(the\s+)?(flashlight|torch)\b/.test(lower) ||
    lower === 'flashlight on'
  ) {
    return {
      kind: 'toggle-flashlight',
      title: 'Turn On Flashlight',
      description: 'Turn on the rear camera flashlight LED.',
      isSensitive: true,
      turnOn: true,
    };
  }

  if (
    /\b(turn off|switch off|disable)\s+(the\s+)?(flashlight|torch)\b/.test(lower) ||
    lower === 'flashlight off'
  ) {
    return {
      kind: 'toggle-flashlight',
      title: 'Turn Off Flashlight',
      description: 'Turn off the rear camera flashlight LED.',
      isSensitive: true,
      turnOn: false,
    };
  }

  if (
    /\b(pause|stop)\s+(the\s+)?(music|media|song|track|audio|playback|video)\b/.test(lower) ||
    lower === 'pause' ||
    lower === 'pause playback'
  ) {
    return {
      kind: 'control-media',
      title: 'Pause Media',
      description: 'Pause active media playback using Android media controls.',
      isSensitive: false,
      action: 'pause',
    };
  }

  if (
    /\b(resume|continue|unpause)\s+(the\s+)?(music|media|song|track|audio|playback|video)\b/.test(lower) ||
    lower === 'resume' ||
    lower === 'resume playback'
  ) {
    return {
      kind: 'control-media',
      title: 'Resume Media',
      description: 'Resume active media playback using Android media controls.',
      isSensitive: false,
      action: 'resume',
    };
  }

  if (/\b(next|skip)\s+(the\s+)?(music|song|track)\b/.test(lower)) {
    return {
      kind: 'control-media',
      title: 'Next Track',
      description: 'Skip to the next media track.',
      isSensitive: false,
      action: 'next',
    };
  }

  if (/\b(previous|prev|back)\s+(the\s+)?(music|song|track)\b/.test(lower)) {
    return {
      kind: 'control-media',
      title: 'Previous Track',
      description: 'Return to the previous media track.',
      isSensitive: false,
      action: 'previous',
    };
  }

  if (
    lower.includes('alarm') &&
    (lower.includes('set') || lower.includes('wake') || lower.includes('create') || lower.includes('add'))
  ) {
    const parsed = parseAlarmTime(lower) ?? { hour24: 7, minute: 0, formattedTime: '7:00 AM' };
    return {
      kind: 'set-alarm',
      title: `Set Alarm for ${parsed.formattedTime}`,
      description: `Confirm setting an alarm for ${parsed.formattedTime} in your Clock app.`,
      isSensitive: true,
      hour24: parsed.hour24,
      minute: parsed.minute,
      formattedTime: parsed.formattedTime,
    };
  }

  const timerMatch = /(?:set|start)\s+(?:a\s+)?timer\s+(?:for\s+)?(\d+)\s*(seconds?|secs?|s|minutes?|mins?|m|hours?|hrs?|h)\b/.exec(
    lower
  );
  if (timerMatch) {
    const amount = Math.max(1, Number(timerMatch[1]));
    const unit = timerMatch[2];
    const seconds = unit.startsWith('h')
      ? amount * 3600
      : unit.startsWith('m')
        ? amount * 60
        : amount;
    return {
      kind: 'open-clock-timer',
      title: 'Set Timer',
      description: `Open Clock to start a ${amount} ${unit} timer.`,
      isSensitive: false,
      showTimers: true,
      timerSeconds: seconds,
    };
  }

  if (/\b(open|show|start)\s+(the\s+)?(timer|timers|stopwatch)\b/.test(lower)) {
    return {
      kind: 'open-clock-timer',
      title: 'Open Timers',
      description: 'Open Clock timers.',
      isSensitive: false,
      showTimers: true,
    };
  }

  if (/\b(open|show)\s+(the\s+)?(alarm|alarms|clock)\b/.test(lower)) {
    return {
      kind: 'open-clock-timer',
      title: 'Open Clock & Alarms',
      description: 'Open your Clock and Alarms app.',
      isSensitive: false,
      showTimers: false,
    };
  }

  if (lower.includes('youtube')) {
    const queryMatch = /(?:search\s+youtube\s+(?:for\s+)?|play\s+)(.+?)(?:\s+on\s+youtube)?$/i.exec(trimmed);
    const searchQuery =
      queryMatch && !lower.startsWith('open youtube') && !lower.startsWith('launch youtube')
        ? queryMatch[1].trim()
        : undefined;
    return {
      kind: 'open-youtube',
      title: searchQuery ? 'Search YouTube' : 'Open YouTube',
      description: searchQuery ? `Search YouTube for "${searchQuery}".` : 'Open YouTube on your device.',
      isSensitive: true,
      searchQuery,
      url: searchQuery
        ? `https://www.youtube.com/results?search_query=${encodeURIComponent(searchQuery)}`
        : 'https://www.youtube.com',
    };
  }

  if (/^play\s+.+/.test(lower) || lower === 'open music') {
    const rawQuery = lower
      .replace(/^play\s+/, '')
      .replace(/\b(in|on)\s+(spotify|youtube music|music|music app)\b/g, '')
      .trim();
    const cleanedQuery =
      rawQuery && rawQuery !== 'music' && rawQuery !== 'some music' && rawQuery !== 'songs'
        ? rawQuery
        : undefined;
    return {
      kind: 'play-music',
      title: cleanedQuery ? `Play "${cleanedQuery}"` : 'Play Music',
      description: cleanedQuery
        ? `Play "${cleanedQuery}" in your supported music app.`
        : 'Open your supported music app to start playback.',
      isSensitive: true,
      query: cleanedQuery,
    };
  }

  if (/\b(open|launch|start)\s+whatsapp\b/.test(lower) || lower === 'whatsapp') {
    return {
      kind: 'open-whatsapp',
      title: 'Open WhatsApp',
      description: 'Launch WhatsApp messenger on your device.',
      isSensitive: true,
    };
  }

  const googlePrefixes = [
    'search google for ',
    'search the web for ',
    'search web for ',
    'google search for ',
    'google search ',
    'search for ',
    'google ',
  ];
  for (const prefix of googlePrefixes) {
    if (lower.startsWith(prefix)) {
      const q = trimmed.slice(prefix.length).trim();
      if (q) {
        return {
          kind: 'search-web',
          title: 'Search Web',
          description: `Search the web for "${q}".`,
          isSensitive: true,
          query: q,
          url: `https://www.google.com/search?q=${encodeURIComponent(q)}`,
        };
      }
    }
  }

  if (lower.includes('settings') || lower.includes('सेटिङ') || lower.includes('सेटिंग')) {
    if (lower.includes('wifi') || lower.includes('wi-fi')) {
      return {
        kind: 'open-settings',
        title: 'Open Wi-Fi Settings',
        description: 'Open your device Wi-Fi Settings screen.',
        isSensitive: false,
        pageLabel: 'Wi-Fi Settings',
      };
    }
    if (lower.includes('bluetooth')) {
      return {
        kind: 'open-settings',
        title: 'Open Bluetooth Settings',
        description: 'Open your device Bluetooth Settings screen.',
        isSensitive: false,
        pageLabel: 'Bluetooth Settings',
      };
    }
    if (lower.includes('open') || lower.includes('launch') || lower === 'settings') {
      return {
        kind: 'open-settings',
        title: 'Open Phone Settings',
        description: 'Open your Android Settings screen.',
        isSensitive: false,
        pageLabel: 'Phone Settings',
      };
    }
  }

  if (/\b(open|launch|start)\s+(the\s+)?(dialer|phone app|phone)\b/.test(lower)) {
    return {
      kind: 'open-feature',
      title: 'Open Phone Dialer',
      description: 'Open the Phone Dialer app on your device.',
      isSensitive: true,
      featureLabel: 'Phone Dialer',
    };
  }

  for (const verb of ['open ', 'launch ', 'start ']) {
    if (lower.startsWith(verb)) {
      const target = lower.slice(verb.length).trim();
      if (target.length >= 2) {
        const matched = SIMULATED_ANDROID_APPS.find(
          (a) => a.label.toLowerCase() === target || a.label.toLowerCase().includes(target)
        );
        if (matched) {
          return {
            kind: 'launch-app',
            title: `Open ${matched.label}`,
            description: `Launch ${matched.label} on your device.`,
            isSensitive: true,
            app: matched,
          };
        }
      }
    }
  }

  return null;
}

export function buildWelcomeSpeech(userName: string, lang: LanguageCode): string {
  const clean = userName.trim() || 'Friend';
  if (lang === 'ne') {
    return `नमस्ते ${clean}। म MAHI AI हुँ, तपाईंलाई सहयोग गर्न तयार छु।`;
  }
  if (lang === 'hi') {
    return `नमस्ते ${clean}। मैं MAHI AI हूँ, आपकी मदद के लिए तैयार हूँ।`;
  }
  return `Hello ${clean}. MAHI AI is ready to assist you.`;
}

export function evaluateOfflineReply(query: string, lang: LanguageCode): string {
  const trimmed = query.trim();
  if (!trimmed) {
    return offlineFallbackNotice(lang);
  }
  const lower = trimmed.toLowerCase();

  const mathMatch = /^\s*(-?\d+(?:\.\d+)?)\s*([+\-*/])\s*(-?\d+(?:\.\d+)?)\s*$/.exec(trimmed);
  if (mathMatch) {
    const a = Number(mathMatch[1]);
    const op = mathMatch[2];
    const b = Number(mathMatch[3]);
    let res = '';
    if (op === '+') res = String(a + b);
    if (op === '-') res = String(a - b);
    if (op === '*') res = String(a * b);
    if (op === '/') res = b === 0 ? 'Cannot divide by zero' : String(Number((a / b).toFixed(4)));
    return lang === 'ne'
      ? `[अफलाइन क्याल्कुलेटर] ${trimmed} = ${res}`
      : lang === 'hi'
        ? `[ऑफ़लाइन कैलकुलेटर] ${trimmed} = ${res}`
        : `[Offline Calculator] ${trimmed} = ${res}`;
  }

  if (['hi', 'hello', 'hey', 'namaste', 'नमस्ते', 'नमस्कार'].includes(lower)) {
    return lang === 'ne'
      ? 'नमस्ते! म MAHI AI हुँ र हाल Offline Mode मा छु। अहिले Gemini क्लाउड AI उपलब्ध छैन, तर तपाईं स्थानीय FAQ सोध्न, समय जान्न, कोडिङ उदाहरण हेर्न र अफलाइन नोट्स सुरक्षित गर्न सक्नुहुन्छ।'
      : lang === 'hi'
        ? 'नमस्ते! मैं MAHI AI हूँ और अभी Offline Mode में हूँ। फिलहाल Gemini क्लाउड AI उपलब्ध नहीं है, लेकिन आप स्थानीय FAQ पूछ सकते हैं, समय देख सकते हैं, कोडिंग उदाहरण देख सकते हैं और ऑफ़लाइन नोट्स सहेज सकते हैं।'
        : 'Namaste! I am MAHI AI running in Offline Mode. Gemini cloud AI is currently unavailable, but you can ask local FAQs, check the time, browse Kotlin/Java/Python/HTML/CSS/JS examples, or manage your offline notes.';
  }

  let bestFaq: FaqEntry | null = null;
  let bestScore = 0;
  for (const faq of OFFLINE_FAQS) {
    const score =
      faq.keywords.filter((k) => lower.includes(k.toLowerCase())).length +
      (lower.includes(faq.category.toLowerCase()) ? 1 : 0);
    if (score > bestScore) {
      bestScore = score;
      bestFaq = faq;
    }
  }
  if (bestFaq) {
    const header =
      lang === 'ne'
        ? `[अफलाइन FAQ · ${bestFaq.category}]`
        : lang === 'hi'
          ? `[ऑफ़लाइन FAQ · ${bestFaq.category}]`
          : `[Offline FAQ · ${bestFaq.category}]`;
    return `${header}\n${bestFaq.answers[lang]}`;
  }

  const matchedTpl = CODE_TEMPLATES.find((t) => lower.includes(t.language));
  if (matchedTpl) {
    const header =
      lang === 'ne'
        ? `[अफलाइन कोड उदाहरण · ${matchedTpl.title}]`
        : lang === 'hi'
          ? `[ऑफ़लाइन कोड उदाहरण · ${matchedTpl.title}]`
          : `[Offline Code Example · ${matchedTpl.title}]`;
    return `${header}\n\`\`\`${matchedTpl.language}\n${matchedTpl.code}\n\`\`\`\n${matchedTpl.explanations[lang]}`;
  }

  return offlineFallbackNotice(lang);
}

function offlineFallbackNotice(lang: LanguageCode): string {
  if (lang === 'ne') {
    return 'अफलाइन हुँदा Gemini उपलब्ध हुँदैन। तपाईं Kotlin, Python, Compose, Galaxy A07, भ्वाइस कमान्ड वा साधारण गणित (जस्तै 24 * 7) बारे सोध्न सक्नुहुन्छ।';
  }
  if (lang === 'hi') {
    return 'ऑफ़लाइन रहते समय Gemini उपलब्ध नहीं है। आप Kotlin, Python, Compose, Galaxy A07, वॉइस कमांड या सरल गणित (जैसे 24 * 7) के बारे में पूछ सकते हैं।';
  }
  return 'Gemini is unavailable while offline. Try asking about Kotlin, Python, Compose, Galaxy A07, voice commands, or simple math (e.g. 24 * 7).';
}
