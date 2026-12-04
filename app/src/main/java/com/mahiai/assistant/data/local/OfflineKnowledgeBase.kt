package com.mahiai.assistant.data.local

import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.CodeLanguage
import com.mahiai.assistant.domain.model.CodeTemplate
import com.mahiai.assistant.domain.model.OfflineFaqItem

object OfflineKnowledgeBase {

    val faqs: List<OfflineFaqItem> = listOf(
        OfflineFaqItem(
            id = "faq_identity",
            category = "Assistant",
            keywords = listOf("who", "mahi", "about", "what", "नेपाली", "हिन्दी", "कौन", "को"),
            questionEn = "What is MAHI AI and how does it work?",
            answerEn = "MAHI AI is your JARVIS-style dual-mode Android voice assistant. Online, it uses Firebase AI Logic with Gemini to answer questions, explain, and debug code. Offline, it remains ready with local FAQs, clock time, saved code snippets, and notes.",
            answerNe = "MAHI AI तपाईंको दोहोरो-मोड Android भ्वाइस सहायक हो। अनलाइन हुँदा यसले Firebase AI Logic मार्फत Gemini प्रयोग गरेर प्रश्न र कोडिङमा मद्दत गर्छ। अफलाइन हुँदा स्थानीय FAQ, समय, नोट्स र कोड उदाहरणहरू उपलब्ध हुन्छन्।",
            answerHi = "MAHI AI आपका डुअल-मोड Android वॉइस असिस्टेंट है। ऑनलाइन रहने पर यह Firebase AI Logic के माध्यम से Gemini से उत्तर व कोडिंग मदद देता है। ऑफ़लाइन मोड में स्थानीय FAQ, समय, नोट्स और कोड टेम्पलेट उपलब्ध रहते हैं।"
        ),
        OfflineFaqItem(
            id = "faq_voice_commands",
            category = "Voice & Control",
            keywords = listOf("command", "voice", "music", "alarm", "timer", "whatsapp", "youtube", "time"),
            questionEn = "Which voice commands work safely on Android?",
            answerEn = "MAHI AI supports opening YouTube, WhatsApp, and installed apps, opening Android Settings, playing music, pausing or resuming media playback, opening Clock & Timers, setting alarms after confirmation, toggling Flashlight, and telling the current time.",
            answerNe = "MAHI AI ले YouTube, WhatsApp र अन्य एप खोल्ने, Settings खोल्ने, संगीत बजाउने/रोक्ने, Clock र Timer खोल्ने, अनुमतिपछि अलार्म सेट गर्ने, टर्च बाल्ने/निभाउने र हालको समय बताउने काम गर्छ।",
            answerHi = "MAHI AI YouTube, WhatsApp और इंस्टॉल किए गए ऐप्स खोल सकता है, Settings खोल सकता है, म्यूज़िक चला/रोक सकता है, Clock व Timer खोल सकता है, पुष्टि के बाद अलार्म सेट कर सकता है, टॉर्च ऑन/ऑफ कर सकता है और समय बता सकता है।"
        ),
        OfflineFaqItem(
            id = "faq_kotlin_coroutines",
            category = "Programming",
            keywords = listOf("kotlin", "coroutine", "suspend", "flow", "async"),
            questionEn = "How do Kotlin Coroutines work in Android?",
            answerEn = "Coroutines provide lightweight asynchronous execution without blocking the main UI thread. Launch UI-bound work in `viewModelScope.launch` and move I/O or network calls to `Dispatchers.IO` using `withContext`.",
            answerNe = "Kotlin Coroutines ले मुख्य UI थ्रेड नरोकी असिन्क्रोनस काम गर्न मद्दत गर्छ। UI का लागि `viewModelScope.launch` प्रयोग गर्नुहोस् र नेटवर्क वा डाटाबेस काम `withContext(Dispatchers.IO)` मा चलाउनुहोस्।",
            answerHi = "Kotlin Coroutines मुख्य UI थ्रेड को ब्लॉक किए बिना असिंक्रोनस कार्य करने की सुविधा देते हैं। UI कार्यों के लिए `viewModelScope.launch` और नेटवर्क या डेटाबेस के लिए `withContext(Dispatchers.IO)` का उपयोग करें।"
        ),
        OfflineFaqItem(
            id = "faq_compose_state",
            category = "Programming",
            keywords = listOf("compose", "state", "remember", "mutablestate", "recomposition"),
            questionEn = "What is State Hoisting in Jetpack Compose?",
            answerEn = "State hoisting moves state out of a composable into its caller (`ViewModel` or parent composable) by passing a `value` and an `onValueChange` callback. This makes UI predictable, testable, and easy to reuse.",
            answerNe = "State hoisting भनेको composable भित्रको state लाई caller वा ViewModel मा सार्नु हो। यसमा `value` र `onValueChange` callback पास गरिन्छ, जसले UI लाई सफा र परीक्षणयोग्य बनाउँछ।",
            answerHi = "State hoisting का अर्थ composable से state को उसके caller या ViewModel में ले जाना है। इसमें `value` और `onValueChange` कॉलबैक पास किए जाते हैं, जिससे UI साफ और टेस्ट करने योग्य बनता है।"
        ),
        OfflineFaqItem(
            id = "faq_offline_mode",
            category = "Connectivity",
            keywords = listOf("offline", "internet", "network", "connection", "gemini", "unavailable"),
            questionEn = "Why is Gemini unavailable in Offline Mode?",
            answerEn = "Gemini runs on Google cloud servers via Firebase AI Logic and requires an active internet connection. When you are offline or enable Offline Mode in Settings, MAHI AI switches safely to local FAQs, saved snippets, notes, and time tools.",
            answerNe = "Gemini क्लाउड सर्भरमा चल्ने भएकाले सक्रिय इन्टरनेट चाहिन्छ। इन्टरनेट नहुँदा वा Settings बाट Offline Mode अन गर्दा MAHI AI सुरक्षित रूपमा स्थानीय FAQ र नोट्समा स्विच हुन्छ।",
            answerHi = "Gemini क्लाउड सर्वर पर चलता है और इसके लिए सक्रिय इंटरनेट आवश्यक है। इंटरनेट न होने पर या Settings से Offline Mode चालू करने पर MAHI AI सुरक्षित रूप से स्थानीय FAQ और नोट्स पर स्विच हो जाता है।"
        ),
        OfflineFaqItem(
            id = "faq_galaxy_a07",
            category = "Device",
            keywords = listOf("samsung", "galaxy", "a07", "battery", "performance", "90hz"),
            questionEn = "How is MAHI AI optimized for Samsung Galaxy A07?",
            answerEn = "MAHI AI targets Android 15 (SDK 35) with ARM64-v8a native support, edge-to-edge One UI inset handling, 90Hz smooth Compose animations, and lightweight Room + DataStore storage to preserve battery and RAM.",
            answerNe = "MAHI AI Samsung Galaxy A07 का लागि Android 15 (SDK 35), ARM64-v8a, 90Hz स्मूथ Compose एनिमेसन र कम RAM खपत हुने Room डाटाबेससहित अनुकूलित गरिएको छ।",
            answerHi = "MAHI AI को Samsung Galaxy A07 के लिए Android 15 (SDK 35), ARM64-v8a, 90Hz स्मूथ Compose एनिमेशन और हल्के Room व DataStore स्टोरेज के साथ ऑप्टिमाइज़ किया गया है।"
        ),
        OfflineFaqItem(
            id = "faq_voice_permissions",
            category = "Voice & Privacy",
            keywords = listOf("voice", "mic", "microphone", "speech", "permission", "privacy"),
            questionEn = "Why does MAHI AI ask for Microphone permission?",
            answerEn = "Microphone permission (`RECORD_AUDIO`) is only requested when you tap the voice button to speak a prompt via Android SpeechRecognizer. MAHI AI does not record audio in the background or collect unnecessary personal data.",
            answerNe = "तपाईंले भ्वाइस बटन थिच्दा मात्र Android SpeechRecognizer का लागि माइक्रोफोन अनुमति (`RECORD_AUDIO`) मागिन्छ। MAHI AI ले पृष्ठभूमिमा अडियो रेकर्ड गर्दैन।",
            answerHi = "जब आप वॉइस बटन दबाते हैं, केवल तभी Android SpeechRecognizer के लिए माइक्रोफोन अनुमति (`RECORD_AUDIO`) मांगी जाती है। MAHI AI बैकग्राउंड में ऑडियो रिकॉर्ड नहीं करता।"
        )
    )

    val codeTemplates: List<CodeTemplate> = listOf(
        CodeTemplate(
            id = "tpl_kotlin_state",
            title = "Jetpack Compose StateFlow Card",
            language = CodeLanguage.KOTLIN,
            summary = "Reactive UI state collection with lifecycle awareness",
            code = """@Composable
fun GreetingCard(
    userName: String,
    onAction: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Namaste, ${'$'}userName",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onAction) {
                Text("Continue")
            }
        }
    }
}""",
            explanationEn = "Uses Material 3 `ElevatedCard` with stateless props (`userName`, `onAction`) so Compose skips unnecessary recompositions.",
            explanationNe = "यसमा Material 3 को `ElevatedCard` र stateless props प्रयोग गरिएको छ जसले अनावश्यक recomposition घटाउँछ।",
            explanationHi = "इसमें Material 3 का `ElevatedCard` और stateless props उपयोग किए गए हैं जिससे अनावश्यक recomposition नहीं होता।"
        ),
        CodeTemplate(
            id = "tpl_java_stream",
            title = "Java Streams Filter & Map",
            language = CodeLanguage.JAVA,
            summary = "Clean immutable collection transformation in Java",
            code = """import java.util.List;
import java.util.stream.Collectors;

public class TaskFilter {
    public static List<String> activeTitles(List<String> items) {
        return items.stream()
            .filter(item -> item != null && !item.isBlank())
            .map(String::trim)
            .sorted()
            .collect(Collectors.toList());
    }
}""",
            explanationEn = "Filters out blank strings, trims whitespace, and returns a sorted list using Java Stream API without mutating the source list.",
            explanationNe = "Java Stream API प्रयोग गरी खाली शब्दहरू हटाएर, ट्रिम गरेर र क्रमबद्ध सूची फर्काउँछ।",
            explanationHi = "Java Stream API का उपयोग करके खाली स्ट्रिंग हटाता है, ट्रिम करता है और बिना मूल सूची बदले सॉर्ट की गई सूची लौटाता है।"
        ),
        CodeTemplate(
            id = "tpl_python_async",
            title = "Python Dataclass & Async Pipeline",
            language = CodeLanguage.PYTHON,
            summary = "Typed dataclass task runner with asyncio",
            code = """import asyncio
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
    asyncio.run(main())""",
            explanationEn = "Uses an immutable `@dataclass(frozen=True)` with `asyncio.gather` for clean concurrent Python execution.",
            explanationNe = "`@dataclass(frozen=True)` र `asyncio.gather` प्रयोग गरी समानान्तर Python कार्य देखाइएको छ।",
            explanationHi = "साफ और समवर्ती Python निष्पादन के लिए `@dataclass(frozen=True)` और `asyncio.gather` का उपयोग किया गया है।"
        ),
        CodeTemplate(
            id = "tpl_html_card",
            title = "Semantic HTML5 Profile Card",
            language = CodeLanguage.HTML,
            summary = "Accessible article structure with semantic tags",
            code = """<article class="profile-card" aria-label="Assistant summary">
  <header>
    <h2>MAHI AI Assistant</h2>
    <p class="subtitle">Multilingual Companion</p>
  </header>
  <p>Supports English, Nepali, and Hindi workflows.</p>
  <button type="button" id="launchBtn">Start Chat</button>
</article>""",
            explanationEn = "Uses `<article>`, `<header>`, and explicit `type=\"button\"` with `aria-label` for screen-reader accessibility.",
            explanationNe = "पहुँचयोग्यता (accessibility) का लागि `<article>`, `<header>` र `aria-label` प्रयोग गरिएको छ।",
            explanationHi = "एक्सेसिबिलिटी के लिए `<article>`, `<header>` और `aria-label` के साथ साफ HTML5 संरचना दी गई है।"
        ),
        CodeTemplate(
            id = "tpl_css_gradient",
            title = "Holographic Dark Glass Surface",
            language = CodeLanguage.CSS,
            summary = "Modern CSS backdrop blur and subtle gradient border",
            code = """.mahi-surface {
  background: linear-gradient(145deg, #0D1022 0%, #060913 100%);
  border: 1px solid rgba(34, 211, 238, 0.30);
  backdrop-filter: blur(16px);
  border-radius: 20px;
  padding: 20px;
  color: #F8FAFC;
}""",
            explanationEn = "Combines a deep obsidian-to-indigo gradient with cyan glassmorphism and `backdrop-filter: blur(16px)`.",
            explanationNe = "गाढा पृष्ठभूमिमा सियान ग्लासमर्फिज्म र `backdrop-filter: blur(16px)` प्रयोग गरिएको छ।",
            explanationHi = "गहरे बैकग्राउंड पर सियान ग्लासमॉर्फिज़्म और `backdrop-filter: blur(16px)` के साथ आधुनिक कार्ड तैयार किया गया है।"
        ),
        CodeTemplate(
            id = "tpl_js_fetch",
            title = "Async Fetch with Safe Error Handling",
            language = CodeLanguage.JAVASCRIPT,
            summary = "Robust AbortController timeout and JSON guard",
            code = """async function fetchAssistantReply(endpoint, prompt) {
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 10000);

  try {
    const res = await fetch(endpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ prompt }),
      signal: controller.signal
    });
    if (!res.ok) throw new Error(`HTTP ${'$'}{res.status}`);
    return await res.json();
  } finally {
    clearTimeout(timeout);
  }
}""",
            explanationEn = "Uses `AbortController` to enforce a 10-second timeout, verifies `res.ok`, and guarantees cleanup inside `finally`.",
            explanationNe = "`AbortController` प्रयोग गरी १० सेकेन्डको टाइमआउट राखिएको छ र `res.ok` जाँच गरेर त्रुटि सुरक्षित गरिएको छ।",
            explanationHi = "`AbortController` के साथ 10 सेकंड का टाइमआउट लगाया गया है और `finally` में टाइमर साफ किया गया है।"
        )
    )

    fun answerOffline(query: String, language: AppLanguage): String {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            return offlineNotice(language)
        }

        val lower = trimmed.lowercase()

        // Simple offline arithmetic evaluation (e.g. "25 + 17", "12 * 8")
        val mathMatch = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*([+\-*/])\s*(-?\d+(?:\.\d+)?)\s*$""").find(trimmed)
        if (mathMatch != null) {
            val a = mathMatch.groupValues[1].toDoubleOrNull()
            val op = mathMatch.groupValues[2]
            val b = mathMatch.groupValues[3].toDoubleOrNull()
            if (a != null && b != null) {
                val resultText = when (op) {
                    "+" -> formatNumber(a + b)
                    "-" -> formatNumber(a - b)
                    "*" -> formatNumber(a * b)
                    "/" -> if (b == 0.0) "Cannot divide by zero" else formatNumber(a / b)
                    else -> ""
                }
                return when (language) {
                    AppLanguage.ENGLISH -> "[Offline Calculator] $trimmed = $resultText"
                    AppLanguage.NEPALI -> "[अफलाइन क्याल्कुलेटर] $trimmed = $resultText"
                    AppLanguage.HINDI -> "[ऑफ़लाइन कैलकुलेटर] $trimmed = $resultText"
                }
            }
        }

        // Greeting check
        if (lower in listOf("hi", "hello", "hey", "namaste", "नमस्ते", "नमस्कार")) {
            return when (language) {
                AppLanguage.ENGLISH -> "Namaste! I am MAHI AI running in Offline Mode. Gemini cloud AI is currently unavailable, but you can ask local FAQs, check device time, browse Kotlin/Java/Python/HTML/CSS/JS examples, or manage your offline notes."
                AppLanguage.NEPALI -> "नमस्ते! म MAHI AI हुँ र हाल Offline Mode मा छु। अहिले Gemini क्लाउड AI उपलब्ध छैन, तर तपाईं स्थानीय FAQ सोध्न, समय जान्न, कोडिङ उदाहरण हेर्न र अफलाइन नोट्स सुरक्षित गर्न सक्नुहुन्छ।"
                AppLanguage.HINDI -> "नमस्ते! मैं MAHI AI हूँ और अभी Offline Mode में हूँ। फिलहाल Gemini क्लाउड AI उपलब्ध नहीं है, लेकिन आप स्थानीय FAQ पूछ सकते हैं, समय देख सकते हैं, कोडिंग उदाहरण देख सकते हैं और ऑफ़लाइन नोट्स सहेज सकते हैं।"
            }
        }

        // Keyword scoring over local FAQs
        val bestFaq = faqs
            .map { faq ->
                val score = faq.keywords.count { kw -> lower.contains(kw.lowercase()) } +
                    if (lower.contains(faq.category.lowercase())) 1 else 0
                faq to score
            }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }
            ?.first

        if (bestFaq != null) {
            val header = when (language) {
                AppLanguage.ENGLISH -> "[Offline FAQ · ${bestFaq.category}]"
                AppLanguage.NEPALI -> "[अफलाइन FAQ · ${bestFaq.category}]"
                AppLanguage.HINDI -> "[ऑफ़लाइन FAQ · ${bestFaq.category}]"
            }
            return "$header\n${bestFaq.localizedAnswer(language)}"
        }

        // Check code templates by language keyword
        val matchedTemplate = codeTemplates.firstOrNull { tpl ->
            lower.contains(tpl.language.fenceKey) || lower.contains(tpl.language.label.lowercase())
        }
        if (matchedTemplate != null) {
            return buildString {
                appendLine(
                    when (language) {
                        AppLanguage.ENGLISH -> "[Offline Code Example · ${matchedTemplate.title}]"
                        AppLanguage.NEPALI -> "[अफलाइन कोड उदाहरण · ${matchedTemplate.title}]"
                        AppLanguage.HINDI -> "[ऑफ़लाइन कोड उदाहरण · ${matchedTemplate.title}]"
                    }
                )
                appendLine("```${matchedTemplate.language.fenceKey}")
                appendLine(matchedTemplate.code)
                appendLine("```")
                append(matchedTemplate.localizedExplanation(language))
            }
        }

        return offlineNotice(language)
    }

    private fun offlineNotice(language: AppLanguage): String = when (language) {
        AppLanguage.ENGLISH -> "Gemini is unavailable while offline. Try asking about Kotlin, Python, Compose, Galaxy A07, voice commands, simple math (e.g. 24 * 7), or open Voice -> Offline Hub for FAQs and saved notes."
        AppLanguage.NEPALI -> "अफलाइन हुँदा Gemini उपलब्ध हुँदैन। तपाईं Kotlin, Python, Compose, Galaxy A07, भ्वाइस कमान्ड वा साधारण गणित (जस्तै 24 * 7) बारे सोध्न सक्नुहुन्छ।"
        AppLanguage.HINDI -> "ऑफ़लाइन रहते समय Gemini उपलब्ध नहीं है। आप Kotlin, Python, Compose, Galaxy A07, वॉइस कमांड या सरल गणित (जैसे 24 * 7) के बारे में पूछ सकते हैं।"
    }

    private fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else "%.4f".format(value).trimEnd('0').trimEnd('.')
}
