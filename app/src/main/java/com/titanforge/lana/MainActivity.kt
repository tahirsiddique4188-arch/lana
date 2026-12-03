package com.titanforge.lana

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ObsidianBackground = Color(0xFF07080C)
private val ObsidianSurface = Color(0xFF10131C)
private val ObsidianCardUser = Color(0xFF1A2234)
private val ObsidianCardLana = Color(0xFF121723)
private val ObsidianBorder = Color(0xFF222A3D)
private val ElectricCyan = Color(0xFF38BDF8)
private val VioletPulse = Color(0xFF818CF8)
private val EmeraldActive = Color(0xFF34D399)
private val AmberThinking = Color(0xFFFBBF24)
private val CoralEnd = Color(0xFFF43F5E)
private val TextPrimary = Color(0xFFF3F6FC)
private val TextSecondary = Color(0xFF94A3B8)

private val LanaDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF041018),
    secondary = VioletPulse,
    onSecondary = Color(0xFF0B0E1A),
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianCardLana,
    onSurfaceVariant = TextSecondary,
    outline = ObsidianBorder,
    error = CoralEnd,
    onError = Color.White
)

private enum class VoicePhase {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    MUTED
}

private enum class AssistantLanguage(
    val code: String,
    val label: String,
    val locale: Locale,
    val recognizerTag: String
) {
    ENGLISH("en", "English", Locale.US, "en-US"),
    BENGALI("bn", "বাংলা", Locale("bn", "BD"), "bn-BD")
}

private data class TranscriptEntry(
    val id: String = UUID.randomUUID().toString(),
    val isFromUser: Boolean,
    val text: String,
    val timestamp: String,
    val isPartial: Boolean = false
)

private object LanaPrefs {
    const val PREFS_NAME = "lana_voice_prefs"
    const val KEY_PITCH = "voice_pitch"
    const val KEY_SPEED = "speech_speed"
    const val KEY_LANGUAGE = "assistant_language"
    const val DEFAULT_PITCH = 1.0f
    const val DEFAULT_SPEED = 1.0f
    const val DEFAULT_LANGUAGE = "en"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = LanaDarkColorScheme) {
                LanaLiveVoiceScreen()
            }
        }
    }
}

@Composable
private fun LanaLiveVoiceScreen() {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val prefs: SharedPreferences = remember {
        context.getSharedPreferences(LanaPrefs.PREFS_NAME, Context.MODE_PRIVATE)
    }

    var voicePitch by remember {
        mutableFloatStateOf(
            prefs.getFloat(LanaPrefs.KEY_PITCH, LanaPrefs.DEFAULT_PITCH).coerceIn(0.5f, 2.0f)
        )
    }
    var speechSpeed by remember {
        mutableFloatStateOf(
            prefs.getFloat(LanaPrefs.KEY_SPEED, LanaPrefs.DEFAULT_SPEED).coerceIn(0.5f, 2.0f)
        )
    }
    var selectedLanguage by remember {
        mutableStateOf(
            when (prefs.getString(LanaPrefs.KEY_LANGUAGE, LanaPrefs.DEFAULT_LANGUAGE)) {
                AssistantLanguage.BENGALI.code -> AssistantLanguage.BENGALI
                else -> AssistantLanguage.ENGLISH
            }
        )
    }

    var isCallActive by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isThinking by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var audioLevel by remember { mutableFloatStateOf(0.15f) }
    var statusMessage by remember { mutableStateOf("Tap Start Call to begin hands-free voice") }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var pendingCallStart by remember { mutableStateOf(false) }

    val transcripts = remember {
        mutableStateListOf(
            TranscriptEntry(
                isFromUser = false,
                text = "Hey, I'm Lana. Tap Start Call and speak naturally in English or বাংলা.",
                timestamp = currentTimeFormatted()
            )
        )
    }
    var partialUserId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val isCallActiveRef = remember { mutableStateOf(false) }
    val isMutedRef = remember { mutableStateOf(false) }
    val isSpeakingRef = remember { mutableStateOf(false) }
    val isThinkingRef = remember { mutableStateOf(false) }
    val languageRef = remember { mutableStateOf(selectedLanguage) }
    val pitchRef = remember { mutableFloatStateOf(voicePitch) }
    val speedRef = remember { mutableFloatStateOf(speechSpeed) }

    isCallActiveRef.value = isCallActive
    isMutedRef.value = isMuted
    isSpeakingRef.value = isSpeaking
    isThinkingRef.value = isThinking
    languageRef.value = selectedLanguage
    pitchRef.value = voicePitch
    speedRef.value = speechSpeed

    val activePhase = when {
        !isCallActive -> VoicePhase.IDLE
        isMuted -> VoicePhase.MUTED
        isSpeaking -> VoicePhase.SPEAKING
        isThinking -> VoicePhase.THINKING
        isListening -> VoicePhase.LISTENING
        else -> VoicePhase.LISTENING
    }

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }
    val startListeningFn = remember { mutableStateOf<() -> Unit>({}) }
    val stopListeningFn = remember { mutableStateOf<() -> Unit>({}) }
    val speakReplyFn = remember { mutableStateOf<(String) -> Unit>({}) }

    fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun removePartialTranscript() {
        val currentPartialId = partialUserId
        if (currentPartialId != null) {
            transcripts.removeAll { it.id == currentPartialId }
            partialUserId = null
        }
    }

    fun upsertPartialTranscript(text: String) {
        if (text.isBlank()) return
        val existingIndex = partialUserId?.let { id -> transcripts.indexOfFirst { it.id == id } } ?: -1
        if (existingIndex >= 0) {
            transcripts[existingIndex] = transcripts[existingIndex].copy(
                text = text.trim(),
                timestamp = currentTimeFormatted(),
                isPartial = true
            )
        } else {
            val newId = UUID.randomUUID().toString()
            partialUserId = newId
            transcripts.add(
                TranscriptEntry(
                    id = newId,
                    isFromUser = true,
                    text = text.trim(),
                    timestamp = currentTimeFormatted(),
                    isPartial = true
                )
            )
        }
    }

    fun commitFinalUserTranscript(text: String) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            removePartialTranscript()
            return
        }
        val existingIndex = partialUserId?.let { id -> transcripts.indexOfFirst { it.id == id } } ?: -1
        if (existingIndex >= 0) {
            transcripts[existingIndex] = transcripts[existingIndex].copy(
                text = cleaned,
                timestamp = currentTimeFormatted(),
                isPartial = false
            )
            partialUserId = null
        } else {
            transcripts.add(
                TranscriptEntry(
                    isFromUser = true,
                    text = cleaned,
                    timestamp = currentTimeFormatted(),
                    isPartial = false
                )
            )
        }
    }

    fun activateLiveCallNow() {
        isCallActive = true
        isMuted = false
        isThinking = false
        isSpeaking = false
        statusMessage = "Listening (${languageRef.value.label})..."
        mainHandler.postDelayed({
            if (isCallActiveRef.value && !isMutedRef.value) {
                startListeningFn.value.invoke()
            }
        }, 120L)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingCallStart) {
                pendingCallStart = false
                activateLiveCallNow()
            } else if (isCallActiveRef.value && !isMutedRef.value) {
                startListeningFn.value.invoke()
            }
        } else {
            pendingCallStart = false
            isCallActive = false
            isListening = false
            statusMessage = "Microphone permission is required for live voice"
        }
    }

    fun beginOrResumeCall() {
        if (hasAudioPermission()) {
            activateLiveCallNow()
        } else {
            pendingCallStart = true
            statusMessage = "Requesting microphone permission..."
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun endLiveCall() {
        pendingCallStart = false
        isCallActive = false
        isMuted = false
        isThinking = false
        isSpeaking = false
        isListening = false
        audioLevel = 0.12f
        removePartialTranscript()
        mainHandler.removeCallbacksAndMessages(null)
        stopListeningFn.value.invoke()
        ttsRef.value?.stop()
        statusMessage = "Call ended"
    }

    fun applyTtsVoiceSettings(engine: TextToSpeech?) {
        val target = engine ?: return
        val lang = languageRef.value
        val res = target.setLanguage(lang.locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            target.setLanguage(Locale.US)
        }
        target.setPitch(pitchRef.value.coerceIn(0.5f, 2.0f))
        target.setSpeechRate(speedRef.value.coerceIn(0.5f, 2.0f))
    }

    speakReplyFn.value = { replyText ->
        val engine = ttsRef.value
        if (!isCallActiveRef.value) {
            isSpeaking = false
        } else if (ttsReady && engine != null) {
            applyTtsVoiceSettings(engine)
            isSpeaking = true
            isListening = false
            statusMessage = "Lana is speaking..."
            val utteranceId = "lana_${UUID.randomUUID()}"
            val params = Bundle().apply {
                putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            }
            val speakResult = engine.speak(replyText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (speakResult == TextToSpeech.ERROR) {
                isSpeaking = false
                if (isCallActiveRef.value && !isMutedRef.value) {
                    startListeningFn.value.invoke()
                }
            }
        } else {
            isSpeaking = true
            statusMessage = "Lana is replying..."
            mainHandler.postDelayed({
                isSpeaking = false
                if (isCallActiveRef.value && !isMutedRef.value) {
                    startListeningFn.value.invoke()
                }
            }, 1400L)
        }
    }

    startListeningFn.value = {
        if (!isCallActiveRef.value || isMutedRef.value || isSpeakingRef.value || isThinkingRef.value) {
            return@value
        }
        if (!hasAudioPermission()) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return@value
        }
        val recognizer = speechRecognizer
        if (recognizer == null) {
            statusMessage = "SpeechRecognizer unavailable on this device"
            isListening = false
            return@value
        }
        try {
            recognizer.cancel()
        } catch (_: Exception) {
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageRef.value.recognizerTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        isListening = true
        statusMessage = "Listening (${languageRef.value.label})..."
        try {
            recognizer.startListening(intent)
        } catch (_: Exception) {
            isListening = false
            statusMessage = "Could not start microphone listener"
        }
    }

    stopListeningFn.value = {
        isListening = false
        if (!isSpeakingRef.value) {
            audioLevel = 0.12f
        }
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
        } catch (_: Exception) {
        }
    }

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                applyTtsVoiceSettings(ttsRef.value)
            } else {
                ttsReady = false
            }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post {
                    isSpeaking = true
                    isListening = false
                    statusMessage = "Lana is speaking..."
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    isSpeaking = false
                    audioLevel = 0.12f
                    if (isCallActiveRef.value && !isMutedRef.value && !isThinkingRef.value) {
                        statusMessage = "Listening (${languageRef.value.label})..."
                        startListeningFn.value.invoke()
                    } else if (isCallActiveRef.value && isMutedRef.value) {
                        statusMessage = "Microphone muted"
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    isSpeaking = false
                    audioLevel = 0.12f
                    if (isCallActiveRef.value && !isMutedRef.value && !isThinkingRef.value) {
                        startListeningFn.value.invoke()
                    }
                }
            }
        })
        ttsRef.value = engine

        onDispose {
            mainHandler.removeCallbacksAndMessages(null)
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
            try {
                engine.stop()
                engine.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    DisposableEffect(speechRecognizer) {
        val recognizer = speechRecognizer
        if (recognizer != null) {
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    if (!isMutedRef.value && !isSpeakingRef.value) {
                        statusMessage = "Listening (${languageRef.value.label})..."
                    }
                }

                override fun onBeginningOfSpeech() {
                    audioLevel = 0.55f
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.1f, 1.0f)
                    audioLevel = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    isListening = false
                }

                override fun onError(error: Int) {
                    isListening = false
                    audioLevel = 0.12f
                    removePartialTranscript()
                    if (!isCallActiveRef.value || isMutedRef.value || isSpeakingRef.value || isThinkingRef.value) {
                        return
                    }
                    val retryDelay = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 250L
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 600L
                        else -> 500L
                    }
                    mainHandler.postDelayed({
                        if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                            startListeningFn.value.invoke()
                        }
                    }, retryDelay)
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    audioLevel = 0.15f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spokenText = matches?.firstOrNull()?.trim().orEmpty()
                    if (spokenText.isEmpty()) {
                        removePartialTranscript()
                        if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value) {
                            startListeningFn.value.invoke()
                        }
                        return
                    }
                    commitFinalUserTranscript(spokenText)
                    if (!isCallActiveRef.value) return

                    isThinking = true
                    statusMessage = "Thinking..."
                    coroutineScope.launch {
                        delay(450L)
                        if (!isCallActiveRef.value) {
                            isThinking = false
                            return@launch
                        }
                        val reply = generateAssistantReply(
                            userInput = spokenText,
                            language = languageRef.value
                        )
                        transcripts.add(
                            TranscriptEntry(
                                isFromUser = false,
                                text = reply,
                                timestamp = currentTimeFormatted()
                            )
                        )
                        isThinking = false
                        speakReplyFn.value.invoke(reply)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (!isCallActiveRef.value || isMutedRef.value) return
                    val partialMatches =
                        partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partialText = partialMatches?.firstOrNull()?.trim().orEmpty()
                    if (partialText.isNotEmpty()) {
                        upsertPartialTranscript(partialText)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
        }
        onDispose {
            try {
                recognizer?.setRecognitionListener(null)
            } catch (_: Exception) {
            }
        }
    }

    LaunchedEffect(activePhase) {
        while (activePhase == VoicePhase.SPEAKING) {
            audioLevel = listOf(0.45f, 0.82f, 0.35f, 0.92f, 0.58f, 0.74f).random()
            delay(140L)
        }
        if (activePhase != VoicePhase.LISTENING) {
            audioLevel = 0.14f
        }
    }

    LaunchedEffect(isCallActive) {
        val window = activity?.window ?: return@LaunchedEffect
        if (isCallActive) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && isCallActiveRef.value) {
                stopListeningFn.value.invoke()
                ttsRef.value?.stop()
                isSpeaking = false
                statusMessage = "Paused in background"
            } else if (event == Lifecycle.Event.ON_START && isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                mainHandler.postDelayed({
                    if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                        startListeningFn.value.invoke()
                    }
                }, 250L)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(transcripts.size) {
        if (transcripts.isNotEmpty()) {
            listState.animateScrollToItem(transcripts.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0E17),
                        ObsidianBackground,
                        Color(0xFF050609)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TopHeaderBar(
                selectedLanguage = selectedLanguage,
                isCallActive = isCallActive,
                onSelectLanguage = { lang ->
                    selectedLanguage = lang
                    prefs.edit().putString(LanaPrefs.KEY_LANGUAGE, lang.code).apply()
                    applyTtsVoiceSettings(ttsRef.value)
                    if (isCallActive && !isMuted && !isSpeaking && !isThinking) {
                        startListeningFn.value.invoke()
                    } else if (!isCallActive) {
                        statusMessage = "Language set to ${lang.label}"
                    }
                },
                onOpenSettings = { showSettingsDialog = true }
            )

            Spacer(modifier = Modifier.height(10.dp))

            GlowingVoiceOrb(
                phase = activePhase,
                audioLevel = audioLevel,
                statusMessage = statusMessage,
                modifier = Modifier.padding(vertical = 6.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = ObsidianSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE TRANSCRIPT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.4.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = TextSecondary
                        )
                        Text(
                            text = "${transcripts.size} turns",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        contentPadding = PaddingValues(bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(transcripts, key = { it.id }) { entry ->
                            TranscriptBubble(entry = entry)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            BottomCallControls(
                isCallActive = isCallActive,
                isMuted = isMuted,
                onToggleCall = {
                    if (isCallActive) {
                        endLiveCall()
                    } else {
                        beginOrResumeCall()
                    }
                },
                onToggleMute = {
                    if (!isCallActive) return@BottomCallControls
                    val nextMuted = !isMuted
                    isMuted = nextMuted
                    if (nextMuted) {
                        removePartialTranscript()
                        stopListeningFn.value.invoke()
                        ttsRef.value?.stop()
                        isSpeaking = false
                        statusMessage = "Microphone muted"
                    } else {
                        statusMessage = "Listening (${languageRef.value.label})..."
                        if (!isSpeaking && !isThinking) {
                            startListeningFn.value.invoke()
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (showSettingsDialog) {
            VoiceSettingsDialog(
                initialPitch = voicePitch,
                initialSpeed = speechSpeed,
                onDismiss = { showSettingsDialog = false },
                onSave = { newPitch, newSpeed ->
                    voicePitch = newPitch.coerceIn(0.5f, 2.0f)
                    speechSpeed = newSpeed.coerceIn(0.5f, 2.0f)
                    prefs.edit()
                        .putFloat(LanaPrefs.KEY_PITCH, voicePitch)
                        .putFloat(LanaPrefs.KEY_SPEED, speechSpeed)
                        .apply()
                    applyTtsVoiceSettings(ttsRef.value)
                    showSettingsDialog = false
                }
            )
        }
    }
}

@Composable
private fun TopHeaderBar(
    selectedLanguage: AssistantLanguage,
    isCallActive: Boolean,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isCallActive) EmeraldActive else ElectricCyan)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "LANA LIVE",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = TextPrimary
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            AssistantLanguage.entries.forEach { lang ->
                val selected = lang == selectedLanguage
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLanguage(lang) },
                    label = {
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        null
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ObsidianSurface,
                        labelColor = TextSecondary,
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
                        selectedLabelColor = ElectricCyan,
                        selectedLeadingIconColor = ElectricCyan
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = ObsidianBorder,
                        selectedBorderColor = ElectricCyan.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier.padding(end = 6.dp)
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ObsidianSurface)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Voice Settings",
                    tint = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun GlowingVoiceOrb(
    phase: VoicePhase,
    audioLevel: Float,
    statusMessage: String,
    modifier: Modifier = Modifier
) {
    val targetPrimaryColor = when (phase) {
        VoicePhase.IDLE -> ElectricCyan
        VoicePhase.LISTENING -> EmeraldActive
        VoicePhase.THINKING -> AmberThinking
        VoicePhase.SPEAKING -> VioletPulse
        VoicePhase.MUTED -> CoralEnd
    }
    val targetSecondaryColor = when (phase) {
        VoicePhase.IDLE -> VioletPulse
        VoicePhase.LISTENING -> ElectricCyan
        VoicePhase.THINKING -> ElectricCyan
        VoicePhase.SPEAKING -> ElectricCyan
        VoicePhase.MUTED -> Color(0xFF9F1239)
    }

    val primaryColor by animateColorAsState(
        targetValue = targetPrimaryColor,
        animationSpec = tween(350),
        label = "orbPrimary"
    )
    val secondaryColor by animateColorAsState(
        targetValue = targetSecondaryColor,
        animationSpec = tween(350),
        label = "orbSecondary"
    )

    val animatedLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0.08f, 1.0f),
        animationSpec = tween(140, easing = FastOutSlowInEasing),
        label = "orbAudioLevel"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "orbInfinite")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    VoicePhase.SPEAKING -> 1150
                    VoicePhase.LISTENING -> 1500
                    VoicePhase.THINKING -> 950
                    else -> 2400
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseProgress"
    )
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotationAngle"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(196.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.23f
                val activeBoost = when (phase) {
                    VoicePhase.IDLE -> 0.04f
                    VoicePhase.MUTED -> 0.02f
                    else -> animatedLevel * 0.12f
                }

                // Expanding live pulsing rings
                listOf(0f, 0.5f).forEach { offset ->
                    val progress = (pulseProgress + offset) % 1f
                    val ringRadius = baseRadius * (1.18f + progress * (0.78f + activeBoost * 2.2f))
                    val alpha = ((1f - progress) * when (phase) {
                        VoicePhase.IDLE -> 0.20f
                        VoicePhase.MUTED -> 0.14f
                        else -> 0.44f
                    }).coerceIn(0f, 1f)

                    drawCircle(
                        color = primaryColor.copy(alpha = alpha),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                // Subtle rotating arc accent
                val arcRadius = baseRadius * 1.48f
                val startRad = ((rotationAngle - 45f) * PI / 180.0).toFloat()
                val arcSpan = 100f
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            secondaryColor.copy(alpha = 0.65f),
                            primaryColor.copy(alpha = 0.85f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    startAngle = rotationAngle,
                    sweepAngle = arcSpan,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Outer ambient radial glow
                val glowRadius = baseRadius * (1.35f + activeBoost)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.34f),
                            secondaryColor.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = center
                )

                // Core voice orb
                val coreRadius = baseRadius * (0.95f + activeBoost * 0.65f)
                val gradOffset = Offset(
                    x = center.x + cos(startRad) * (coreRadius * 0.25f),
                    y = center.y + sin(startRad) * (coreRadius * 0.25f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            primaryColor,
                            secondaryColor.copy(alpha = 0.92f)
                        ),
                        center = gradOffset,
                        radius = coreRadius * 1.15f
                    ),
                    radius = coreRadius,
                    center = center
                )
            }

            Icon(
                imageVector = when (phase) {
                    VoicePhase.MUTED -> Icons.Rounded.MicOff
                    VoicePhase.SPEAKING -> Icons.Rounded.VolumeUp
                    VoicePhase.THINKING -> Icons.Rounded.GraphicEq
                    VoicePhase.LISTENING -> Icons.Rounded.Mic
                    VoicePhase.IDLE -> Icons.Rounded.GraphicEq
                },
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = when (phase) {
                VoicePhase.IDLE -> "READY"
                VoicePhase.LISTENING -> "LISTENING"
                VoicePhase.THINKING -> "THINKING"
                VoicePhase.SPEAKING -> "SPEAKING"
                VoicePhase.MUTED -> "MUTED"
            },
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            ),
            color = primaryColor
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = statusMessage,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

@Composable
private fun TranscriptBubble(entry: TranscriptEntry) {
    val isUser = entry.isFromUser
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) ObsidianCardUser else ObsidianCardLana,
            border = BorderStroke(
                1.dp,
                if (isUser) ElectricCyan.copy(alpha = 0.28f) else ObsidianBorder
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isUser) "You" else "Lana",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isUser) ElectricCyan else VioletPulse
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (entry.isPartial) "live • ${entry.timestamp}" else entry.timestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (entry.isPartial) TextPrimary.copy(alpha = 0.8f) else TextPrimary
                )
            }
        }
    }
}

@Composable
private fun BottomCallControls(
    isCallActive: Boolean,
    isMuted: Boolean,
    onToggleCall: () -> Unit,
    onToggleMute: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isCallActive) {
            Surface(
                onClick = onToggleMute,
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                color = if (isMuted) CoralEnd.copy(alpha = 0.20f) else ObsidianSurface,
                border = BorderStroke(
                    1.dp,
                    if (isMuted) CoralEnd else ObsidianBorder
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (isMuted) "Unmute Microphone" else "Mute Microphone",
                        tint = if (isMuted) CoralEnd else TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(20.dp))
        }

        Button(
            onClick = onToggleCall,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isCallActive) CoralEnd else EmeraldActive,
                contentColor = if (isCallActive) Color.White else Color(0xFF04160E)
            ),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 16.dp),
            modifier = Modifier.height(58.dp)
        ) {
            Icon(
                imageVector = if (isCallActive) Icons.Rounded.CallEnd else Icons.Rounded.Call,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (isCallActive) "End Call" else "Start Call",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun VoiceSettingsDialog(
    initialPitch: Float,
    initialSpeed: Float,
    onDismiss: () -> Unit,
    onSave: (Float, Float) -> Unit
) {
    var draftPitch by remember(initialPitch) { mutableFloatStateOf(initialPitch) }
    var draftSpeed by remember(initialSpeed) { mutableFloatStateOf(initialSpeed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = "Voice Settings",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Voice Pitch",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = String.format(Locale.US, "%.2fx", draftPitch),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ElectricCyan
                        )
                    }
                    Slider(
                        value = draftPitch,
                        onValueChange = { draftPitch = (it * 20f).toInt() / 20f },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = ElectricCyan,
                            activeTrackColor = ElectricCyan,
                            inactiveTrackColor = ObsidianBorder
                        )
                    )
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Speech Speed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = String.format(Locale.US, "%.2fx", draftSpeed),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = VioletPulse
                        )
                    }
                    Slider(
                        value = draftSpeed,
                        onValueChange = { draftSpeed = (it * 20f).toInt() / 20f },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = VioletPulse,
                            activeTrackColor = VioletPulse,
                            inactiveTrackColor = ObsidianBorder
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draftPitch, draftSpeed) }) {
                Text(
                    text = "Save",
                    color = ElectricCyan,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    color = TextSecondary
                )
            }
        }
    )
}

private fun generateAssistantReply(userInput: String, language: AssistantLanguage): String {
    val lower = userInput.lowercase(Locale.ROOT)
    return if (language == AssistantLanguage.BENGALI) {
        when {
            lower.contains("hello") || lower.contains("hi") || userInput.contains("হ্যালো") || userInput.contains("নমস্কার") ->
                "নমস্কার! আমি লানা। বলুন, আজ আপনাকে কীভাবে সাহায্য করতে পারি?"
            lower.contains("time") || userInput.contains("সময়") ->
                "এখন সময় ${currentTimeFormatted()}।"
            else ->
                "আপনি বলেছেন: \"$userInput\"। আমি শুনছি—আরও কিছু জানতে চাইলে নির্দ্বিধায় বলুন।"
        }
    } else {
        when {
            lower.contains("hello") || lower.contains("hi") || lower.contains("hey") ->
                "Hey there! I'm Lana. What's on your mind today?"
            lower.contains("time") ->
                "It's currently ${currentTimeFormatted()}."
            else ->
                "I heard: \"$userInput\". Keep going—what would you like to explore next?"
        }
    }
}

private fun currentTimeFormatted(): String {
    return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
}
