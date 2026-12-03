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

    val speechRecognizerRef = remember { mutableStateOf<SpeechRecognizer?>(null) }
    val ttsRef = remember { mutableStateOf<TextToSpeech?>(null) }
    val startListeningRef = remember { mutableStateOf<() -> Unit>({}) }
    val handleUserUtteranceRef = remember { mutableStateOf<(String) -> Unit>({}) }

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun updateOrAddTranscript(isFromUser: Boolean, text: String, isPartial: Boolean) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        if (isFromUser && isPartial) {
            val existingId = partialUserId
            if (existingId != null) {
                val idx = transcripts.indexOfFirst { it.id == existingId }
                if (idx >= 0) {
                    transcripts[idx] = transcripts[idx].copy(
                        text = cleaned,
                        timestamp = currentTimeFormatted(),
                        isPartial = true
                    )
                    return
                }
            }
            val newEntry = TranscriptEntry(
                isFromUser = true,
                text = cleaned,
                timestamp = currentTimeFormatted(),
                isPartial = true
            )
            partialUserId = newEntry.id
            transcripts.add(newEntry)
        } else if (isFromUser) {
            val existingId = partialUserId
            partialUserId = null
            if (existingId != null) {
                val idx = transcripts.indexOfFirst { it.id == existingId }
                if (idx >= 0) {
                    transcripts[idx] = transcripts[idx].copy(
                        text = cleaned,
                        timestamp = currentTimeFormatted(),
                        isPartial = false
                    )
                    return
                }
            }
            transcripts.add(
                TranscriptEntry(
                    isFromUser = true,
                    text = cleaned,
                    timestamp = currentTimeFormatted(),
                    isPartial = false
                )
            )
        } else {
            transcripts.add(
                TranscriptEntry(
                    isFromUser = false,
                    text = cleaned,
                    timestamp = currentTimeFormatted(),
                    isPartial = false
                )
            )
        }
    }

    fun stopRecognizerSafely() {
        mainHandler.removeCallbacksAndMessages(null)
        isListening = false
        audioLevel = 0.15f
        try {
            speechRecognizerRef.value?.stopListening()
            speechRecognizerRef.value?.cancel()
        } catch (_: Exception) {
        }
    }

    fun buildRecognizerIntent(lang: AssistantLanguage): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.recognizerTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang.recognizerTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

    fun ensureRecognizer(): SpeechRecognizer? {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            statusMessage = "Speech recognition unavailable on this device"
            return null
        }
        val existing = speechRecognizerRef.value
        if (existing != null) return existing

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value) {
                    isListening = true
                    statusMessage = "Listening (${languageRef.value.label})..."
                }
            }

            override fun onBeginningOfSpeech() {
                isListening = true
                audioLevel = 0.65f
                statusMessage = "Hearing you..."
            }

            override fun onRmsChanged(rmsdB: Float) {
                val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.12f, 1.0f)
                audioLevel = normalized
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                isListening = false
                audioLevel = 0.25f
            }

            override fun onError(error: Int) {
                isListening = false
                audioLevel = 0.15f
                if (!isCallActiveRef.value || isMutedRef.value) return

                val recoverable = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                    error == SpeechRecognizer.ERROR_CLIENT

                if (recoverable) {
                    mainHandler.postDelayed({
                        if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                            startListeningRef.value.invoke()
                        }
                    }, 350L)
                } else {
                    statusMessage = "Mic paused (code $error) — retrying..."
                    mainHandler.postDelayed({
                        if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                            startListeningRef.value.invoke()
                        }
                    }, 900L)
                }
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                audioLevel = 0.15f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val topUtterance = matches?.firstOrNull()?.trim().orEmpty()
                if (topUtterance.isNotEmpty() && isCallActiveRef.value) {
                    updateOrAddTranscript(isFromUser = true, text = topUtterance, isPartial = false)
                    handleUserUtteranceRef.value.invoke(topUtterance)
                } else if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                    mainHandler.postDelayed({ startListeningRef.value.invoke() }, 300L)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (!isCallActiveRef.value || isMutedRef.value) return
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partial = matches?.firstOrNull()?.trim().orEmpty()
                if (partial.isNotEmpty()) {
                    updateOrAddTranscript(isFromUser = true, text = partial, isPartial = true)
                    audioLevel = (audioLevel + 0.25f).coerceIn(0.35f, 0.95f)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        speechRecognizerRef.value = recognizer
        return recognizer
    }

    startListeningRef.value = {
        if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
            if (!hasAudioPermission()) {
                statusMessage = "Microphone permission required"
            } else {
                val recognizer = ensureRecognizer()
                if (recognizer != null) {
                    try {
                        recognizer.cancel()
                        recognizer.startListening(buildRecognizerIntent(languageRef.value))
                        isListening = true
                        statusMessage = "Listening (${languageRef.value.label})..."
                    } catch (_: Exception) {
                        isListening = false
                        statusMessage = "Unable to start microphone"
                    }
                }
            }
        }
    }

    fun speakReply(replyText: String) {
        stopRecognizerSafely()
        updateOrAddTranscript(isFromUser = false, text = replyText, isPartial = false)
        val engine = ttsRef.value
        if (engine == null || !ttsReady) {
            isSpeaking = false
            if (isCallActiveRef.value && !isMutedRef.value) {
                startListeningRef.value.invoke()
            } else {
                statusMessage = if (isMutedRef.value) "Muted" else "Ready"
            }
            return
        }

        val lang = languageRef.value
        val result = engine.setLanguage(lang.locale)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.getDefault())
        }
        engine.setPitch(pitchRef.value)
        engine.setSpeechRate(speedRef.value)

        isSpeaking = true
        statusMessage = "Lana is speaking..."
        val utteranceId = "lana_${UUID.randomUUID()}"
        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        val speakStatus = engine.speak(replyText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        if (speakStatus == TextToSpeech.ERROR) {
            isSpeaking = false
            if (isCallActiveRef.value && !isMutedRef.value) {
                startListeningRef.value.invoke()
            }
        }
    }

    handleUserUtteranceRef.value = { userText ->
        if (isCallActiveRef.value) {
            isThinking = true
            isListening = false
            statusMessage = "Thinking..."
            coroutineScope.launch {
                delay(550L)
                if (!isCallActiveRef.value) {
                    isThinking = false
                    return@launch
                }
                val reply = generateLanaReply(userText, languageRef.value)
                isThinking = false
                speakReply(reply)
            }
        }
    }

    fun startLiveCall() {
        isCallActive = true
        isMuted = false
        isThinking = false
        isSpeaking = false
        statusMessage = "Connecting live call..."
        speakReply(
            if (selectedLanguage == AssistantLanguage.BENGALI) {
                "হ্যালো, আমি লানা। বলুন, আমি কীভাবে সাহায্য করতে পারি?"
            } else {
                "Live call connected. I'm listening."
            }
        )
    }

    fun stopLiveCall() {
        isCallActive = false
        isMuted = false
        isThinking = false
        isSpeaking = false
        isListening = false
        audioLevel = 0.15f
        partialUserId = null
        stopRecognizerSafely()
        try {
            ttsRef.value?.stop()
        } catch (_: Exception) {
        }
        statusMessage = "Call ended • Tap Start Call anytime"
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val shouldStart = pendingCallStart
        pendingCallStart = false
        if (granted) {
            if (shouldStart) {
                startLiveCall()
            } else if (isCallActive && !isMuted) {
                startListeningRef.value.invoke()
            }
        } else {
            isCallActive = false
            statusMessage = "Microphone permission denied"
        }
    }

    fun requestStartCallWithPermission() {
        if (hasAudioPermission()) {
            startLiveCall()
        } else {
            pendingCallStart = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(Unit) {
        if (!hasAudioPermission()) {
            pendingCallStart = false
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(context) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post {
                    isSpeaking = true
                    statusMessage = "Lana is speaking..."
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    isSpeaking = false
                    if (isCallActiveRef.value && !isMutedRef.value && !isThinkingRef.value) {
                        startListeningRef.value.invoke()
                    } else if (isCallActiveRef.value && isMutedRef.value) {
                        statusMessage = "Microphone muted"
                    } else {
                        statusMessage = "Ready"
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post {
                    isSpeaking = false
                    if (isCallActiveRef.value && !isMutedRef.value && !isThinkingRef.value) {
                        startListeningRef.value.invoke()
                    }
                }
            }
        })
        ttsRef.value = tts

        onDispose {
            stopRecognizerSafely()
            try {
                speechRecognizerRef.value?.destroy()
            } catch (_: Exception) {
            }
            speechRecognizerRef.value = null
            try {
                tts.stop()
                tts.shutdown()
            } catch (_: Exception) {
            }
            ttsRef.value = null
        }
    }

    DisposableEffect(lifecycleOwner, activity, isCallActive) {
        val window = activity?.window
        if (isCallActive) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    stopRecognizerSafely()
                    try {
                        ttsRef.value?.stop()
                    } catch (_: Exception) {
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                        mainHandler.postDelayed({ startListeningRef.value.invoke() }, 250L)
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(transcripts.size, transcripts.lastOrNull()?.text) {
        if (transcripts.isNotEmpty()) {
            listState.animateScrollToItem(transcripts.lastIndex)
        }
    }

    val currentPhase = when {
        !isCallActive -> VoicePhase.IDLE
        isMuted -> VoicePhase.MUTED
        isSpeaking -> VoicePhase.SPEAKING
        isThinking -> VoicePhase.THINKING
        else -> VoicePhase.LISTENING
    }

    val accentColor by animateColorAsState(
        targetValue = when (currentPhase) {
            VoicePhase.IDLE -> ElectricCyan
            VoicePhase.LISTENING -> EmeraldActive
            VoicePhase.THINKING -> AmberThinking
            VoicePhase.SPEAKING -> VioletPulse
            VoicePhase.MUTED -> TextSecondary
        },
        animationSpec = tween(durationMillis = 320),
        label = "accentColor"
    )

    val animatedLevel by animateFloatAsState(
        targetValue = when (currentPhase) {
            VoicePhase.IDLE -> 0.14f
            VoicePhase.MUTED -> 0.08f
            VoicePhase.THINKING -> 0.35f
            VoicePhase.SPEAKING -> 0.68f
            VoicePhase.LISTENING -> audioLevel
        },
        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
        label = "audioLevel"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "orbTransition")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (currentPhase) {
                    VoicePhase.LISTENING -> 1300
                    VoicePhase.SPEAKING -> 950
                    VoicePhase.THINKING -> 1600
                    else -> 2600
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulsePhase"
    )
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotationAngle"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0D16),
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
            TopBarSection(
                selectedLanguage = selectedLanguage,
                isCallActive = isCallActive,
                onSelectLanguage = { newLang ->
                    selectedLanguage = newLang
                    prefs.edit().putString(LanaPrefs.KEY_LANGUAGE, newLang.code).apply()
                    if (isCallActive && !isMuted && !isSpeaking && !isThinking) {
                        stopRecognizerSafely()
                        startListeningRef.value.invoke()
                    }
                },
                onOpenSettings = { showSettingsDialog = true }
            )

            Spacer(modifier = Modifier.height(10.dp))

            LiveVoiceOrb(
                phase = currentPhase,
                accentColor = accentColor,
                audioLevel = animatedLevel,
                pulsePhase = pulsePhase,
                rotationAngle = rotationAngle,
                statusMessage = statusMessage
            )

            Spacer(modifier = Modifier.height(12.dp))

            TranscriptSection(
                transcripts = transcripts,
                listState = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            CallControlsBar(
                isCallActive = isCallActive,
                isMuted = isMuted,
                accentColor = accentColor,
                onToggleCall = {
                    if (isCallActive) {
                        stopLiveCall()
                    } else {
                        requestStartCallWithPermission()
                    }
                },
                onToggleMute = {
                    val nextMuted = !isMuted
                    isMuted = nextMuted
                    if (nextMuted) {
                        stopRecognizerSafely()
                        try {
                            ttsRef.value?.stop()
                        } catch (_: Exception) {
                        }
                        isSpeaking = false
                        statusMessage = "Microphone muted"
                    } else if (isCallActive) {
                        statusMessage = "Unmuted — listening..."
                        startListeningRef.value.invoke()
                    }
                }
            )

            Spacer(modifier = Modifier.height(18.dp))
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
                    ttsRef.value?.setPitch(voicePitch)
                    ttsRef.value?.setSpeechRate(speechSpeed)
                    showSettingsDialog = false
                }
            )
        }
    }
}

@Composable
private fun TopBarSection(
    selectedLanguage: AssistantLanguage,
    isCallActive: Boolean,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isCallActive) EmeraldActive else ElectricCyan)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = "LANA LIVE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = TextPrimary
                )
                Text(
                    text = if (isCallActive) "Voice Session Active" else "Standby",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AssistantLanguage.entries.forEach { lang ->
                val active = lang == selectedLanguage
                FilterChip(
                    selected = active,
                    onClick = { onSelectLanguage(lang) },
                    label = {
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    leadingIcon = if (active) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = ObsidianSurface,
                        labelColor = TextSecondary,
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
                        selectedLabelColor = ElectricCyan,
                        selectedLeadingIconColor = ElectricCyan
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = ObsidianBorder,
                        selectedBorderColor = ElectricCyan.copy(alpha = 0.6f)
                    )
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
private fun LiveVoiceOrb(
    phase: VoicePhase,
    accentColor: Color,
    audioLevel: Float,
    pulsePhase: Float,
    rotationAngle: Float,
    statusMessage: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(210.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.25f * (1f + audioLevel * 0.22f)

                val ringCount = if (phase == VoicePhase.IDLE || phase == VoicePhase.MUTED) 2 else 3
                for (i in 0 until ringCount) {
                    val progress = (pulsePhase + i / ringCount.toFloat()) % 1f
                    val maxExpand = size.minDimension * (0.16f + audioLevel * 0.14f)
                    val radius = baseRadius + progress * maxExpand
                    val alpha = ((1f - progress) * (if (phase == VoicePhase.IDLE) 0.18f else 0.42f)).coerceIn(0f, 1f)
                    drawCircle(
                        color = accentColor.copy(alpha = alpha),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                val arcRadius = baseRadius + 12.dp.toPx()
                val rad = (rotationAngle * PI / 180.0).toFloat()
                val startX = center.x + cos(rad) * arcRadius
                val startY = center.y + sin(rad) * arcRadius
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.45f),
                            VioletPulse.copy(alpha = 0.15f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseRadius * 1.9f
                    ),
                    radius = baseRadius * 1.9f,
                    center = center
                )

                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            ElectricCyan,
                            VioletPulse,
                            accentColor,
                            ElectricCyan
                        ),
                        center = center
                    ),
                    radius = baseRadius,
                    center = center
                )

                drawCircle(
                    color = ObsidianBackground.copy(alpha = 0.35f),
                    radius = baseRadius * 0.84f,
                    center = center
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.7f),
                    radius = 3.dp.toPx(),
                    center = Offset(startX, startY)
                )

                val barCount = 5
                val barSpacing = 7.dp.toPx()
                val totalSpan = (barCount - 1) * barSpacing
                for (b in 0 until barCount) {
                    val waveFactor = when (phase) {
                        VoicePhase.SPEAKING -> ((sin(pulsePhase * 4 * PI + b * 0.9) + 1.0) / 2.0).toFloat()
                        VoicePhase.LISTENING -> ((cos(pulsePhase * 3 * PI + b * 1.1) + 1.0) / 2.0).toFloat() * audioLevel + 0.25f
                        VoicePhase.THINKING -> ((sin(pulsePhase * 2 * PI + b * 0.7) + 1.0) / 2.0).toFloat() * 0.55f + 0.2f
                        else -> 0.22f
                    }
                    val barHeight = (10.dp.toPx() + waveFactor * 22.dp.toPx()).coerceAtMost(baseRadius * 0.9f)
                    val bx = center.x - totalSpan / 2f + b * barSpacing
                    drawLine(
                        color = TextPrimary,
                        start = Offset(bx, center.y - barHeight / 2f),
                        end = Offset(bx, center.y + barHeight / 2f),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = when (phase) {
                        VoicePhase.SPEAKING -> Icons.Rounded.VolumeUp
                        VoicePhase.THINKING -> Icons.Rounded.GraphicEq
                        VoicePhase.MUTED -> Icons.Rounded.MicOff
                        else -> Icons.Rounded.Mic
                    },
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TranscriptSection(
    transcripts: List<TranscriptEntry>,
    listState: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = ObsidianSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(transcripts, key = { it.id }) { entry ->
                TranscriptBubble(entry = entry)
            }
        }
    }
}

@Composable
private fun TranscriptBubble(entry: TranscriptEntry) {
    val alignment = if (entry.isFromUser) Alignment.End else Alignment.Start
    val bubbleColor = if (entry.isFromUser) ObsidianCardUser else ObsidianCardLana
    val borderColor = if (entry.isFromUser) ElectricCyan.copy(alpha = 0.35f) else VioletPulse.copy(alpha = 0.28f)
    val speakerLabel = if (entry.isFromUser) {
        if (entry.isPartial) "You • Listening..." else "You"
    } else {
        "Lana"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Text(
            text = "$speakerLabel • ${entry.timestamp}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (entry.isFromUser) 16.dp else 4.dp,
                bottomEnd = if (entry.isFromUser) 4.dp else 16.dp
            ),
            color = bubbleColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Text(
                text = entry.text,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                color = if (entry.isPartial) TextPrimary.copy(alpha = 0.78f) else TextPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun CallControlsBar(
    isCallActive: Boolean,
    isMuted: Boolean,
    accentColor: Color,
    onToggleCall: () -> Unit,
    onToggleMute: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onToggleMute,
            enabled = isCallActive,
            shape = RoundedCornerShape(20.dp),
            color = if (isMuted) CoralEnd.copy(alpha = 0.18f) else ObsidianSurface,
            border = BorderStroke(
                1.dp,
                when {
                    !isCallActive -> ObsidianBorder
                    isMuted -> CoralEnd.copy(alpha = 0.65f)
                    else -> accentColor.copy(alpha = 0.45f)
                }
            ),
            modifier = Modifier.height(56.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = if (isMuted) "Unmute Microphone" else "Mute Microphone",
                    tint = when {
                        !isCallActive -> TextSecondary.copy(alpha = 0.5f)
                        isMuted -> CoralEnd
                        else -> TextPrimary
                    }
                )
                Text(
                    text = if (isMuted) "Unmute" else "Mute",
                    style = MaterialTheme.typography.labelLarge,
                    color = when {
                        !isCallActive -> TextSecondary.copy(alpha = 0.5f)
                        isMuted -> CoralEnd
                        else -> TextPrimary
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Button(
            onClick = onToggleCall,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isCallActive) CoralEnd else ElectricCyan,
                contentColor = if (isCallActive) Color.White else Color(0xFF041018)
            ),
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = Modifier.height(56.dp)
        ) {
            Icon(
                imageVector = if (isCallActive) Icons.Rounded.CallEnd else Icons.Rounded.Call,
                contentDescription = if (isCallActive) "Stop Live Call" else "Start Live Call",
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isCallActive) "Stop Call" else "Start Call",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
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
    var draftPitch by remember { mutableFloatStateOf(initialPitch) }
    var draftSpeed by remember { mutableFloatStateOf(initialSpeed) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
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
                            color = TextSecondary
                        )
                        Text(
                            text = String.format(Locale.US, "%.2fx", draftPitch),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ElectricCyan
                        )
                    }
                    Slider(
                        value = draftPitch,
                        onValueChange = { draftPitch = it },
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
                            color = TextSecondary
                        )
                        Text(
                            text = String.format(Locale.US, "%.2fx", draftSpeed),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = VioletPulse
                        )
                    }
                    Slider(
                        value = draftSpeed,
                        onValueChange = { draftSpeed = it },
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
                Text("Save", color = ElectricCyan, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

private fun generateLanaReply(input: String, language: AssistantLanguage): String {
    val trimmed = input.trim()
    val lower = trimmed.lowercase(Locale.ROOT)
    val containsBengali = trimmed.any { it.code in 0x0980..0x09FF }

    return if (language == AssistantLanguage.BENGALI || containsBengali) {
        when {
            lower.contains("hello") || lower.contains("hi") || trimmed.contains("হ্যালো") || trimmed.contains("নমস্কার") ->
                "হ্যালো! আমি লানা। আপনার সাথে কথা বলে ভালো লাগছে। আজ কীভাবে সাহায্য করতে পারি?"
            lower.contains("time") || trimmed.contains("সময়") || trimmed.contains("কটা বাজে") ->
                "এখন স্থানীয় সময় ${currentTimeFormatted()}।"
            lower.contains("help") || trimmed.contains("সাহায্য") ->
                "আপনি বাংলা বা ইংরেজিতে যেকোনো প্রশ্ন করতে পারেন। আমি কথা শুনে সাথে সাথে উত্তর দেব।"
            else ->
                "আপনি বলেছেন: \"$trimmed\"। আমি শুনছি—আরও কিছু জানতে চাইলে বলুন।"
        }
    } else {
        when {
            lower.contains("hello") || lower.contains("hi") || lower.contains("hey") ->
                "Hey there! I'm Lana. What's on your mind right now?"
            lower.contains("time") ->
                "It's currently ${currentTimeFormatted()}."
            lower.contains("language") || lower.contains("bengali") || lower.contains("bangla") ->
                "You can switch between English and বাংলা anytime using the top language chips."
            else ->
                "Got it—you said \"$trimmed\". Ask me anything else or switch to বাংলা anytime."
        }
    }
}

private fun currentTimeFormatted(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
