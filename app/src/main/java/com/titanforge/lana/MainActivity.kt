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

    val voicePhase = when {
        !isCallActive -> VoicePhase.IDLE
        isMuted -> VoicePhase.MUTED
        isSpeaking -> VoicePhase.SPEAKING
        isThinking -> VoicePhase.THINKING
        isListening -> VoicePhase.LISTENING
        else -> VoicePhase.LISTENING
    }

    LaunchedEffect(isCallActive) {
        activity?.window?.let { win ->
            if (isCallActive) {
                win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                win.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }

    LaunchedEffect(transcripts.size, transcripts.lastOrNull()?.text) {
        if (transcripts.isNotEmpty()) {
            listState.animateScrollToItem(transcripts.lastIndex)
        }
    }

    val ttsHolder = remember { arrayOfNulls<TextToSpeech>(1) }
    val recognizerHolder = remember { arrayOfNulls<SpeechRecognizer>(1) }

    fun stopRecognizerSafely() {
        mainHandler.post {
            try {
                recognizerHolder[0]?.stopListening()
                recognizerHolder[0]?.cancel()
            } catch (_: Exception) {
            }
            isListening = false
            audioLevel = 0.12f
        }
    }

    fun startListeningLoop() {
        mainHandler.post {
            if (!isCallActiveRef.value || isMutedRef.value || isSpeakingRef.value || isThinkingRef.value) {
                return@post
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED
            ) {
                isCallActive = false
                statusMessage = "Microphone permission required"
                return@post
            }
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                statusMessage = "Speech recognizer unavailable on this device"
                return@post
            }

            try {
                recognizerHolder[0]?.cancel()
                recognizerHolder[0]?.destroy()
            } catch (_: Exception) {
            }

            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizerHolder[0] = recognizer

            val lang = languageRef.value
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.recognizerTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang.recognizerTag)
                putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    statusMessage = if (lang == AssistantLanguage.BENGALI) {
                        "শুনছি... কথা বলুন"
                    } else {
                        "Listening..."
                    }
                }

                override fun onBeginningOfSpeech() {
                    audioLevel = 0.65f
                }

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.1f, 1.0f)
                    audioLevel = normalized
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    isListening = false
                    audioLevel = 0.25f
                }

                override fun onError(error: Int) {
                    isListening = false
                    audioLevel = 0.12f
                    val currentId = partialUserId
                    if (currentId != null) {
                        transcripts.removeAll { it.id == currentId && it.isPartial }
                        partialUserId = null
                    }
                    if (!isCallActiveRef.value || isMutedRef.value) return

                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                            mainHandler.postDelayed({ startListeningLoop() }, 350L)
                        }

                        SpeechRecognizer.ERROR_AUDIO,
                        SpeechRecognizer.ERROR_CLIENT -> {
                            mainHandler.postDelayed({ startListeningLoop() }, 600L)
                        }

                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                            isCallActive = false
                            statusMessage = "Microphone permission denied"
                        }

                        else -> {
                            statusMessage = "Retrying voice capture..."
                            mainHandler.postDelayed({ startListeningLoop() }, 900L)
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    audioLevel = 0.15f
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spokenText = matches?.firstOrNull()?.trim().orEmpty()

                    val currentPartialId = partialUserId
                    if (currentPartialId != null) {
                        transcripts.removeAll { it.id == currentPartialId }
                        partialUserId = null
                    }

                    if (spokenText.isEmpty() || !isCallActiveRef.value) {
                        if (isCallActiveRef.value && !isMutedRef.value) {
                            mainHandler.postDelayed({ startListeningLoop() }, 300L)
                        }
                        return
                    }

                    transcripts.add(
                        TranscriptEntry(
                            isFromUser = true,
                            text = spokenText,
                            timestamp = currentTimeFormatted(),
                            isPartial = false
                        )
                    )

                    isThinking = true
                    statusMessage = if (lang == AssistantLanguage.BENGALI) {
                        "ভাবছি..."
                    } else {
                        "Thinking..."
                    }

                    coroutineScope.launch {
                        delay(650L)
                        if (!isCallActiveRef.value) {
                            isThinking = false
                            return@launch
                        }
                        val reply = generateAssistantReply(spokenText, languageRef.value)
                        isThinking = false
                        transcripts.add(
                            TranscriptEntry(
                                isFromUser = false,
                                text = reply,
                                timestamp = currentTimeFormatted(),
                                isPartial = false
                            )
                        )

                        val tts = ttsHolder[0]
                        if (tts != null && ttsReady) {
                            isSpeaking = true
                            statusMessage = if (languageRef.value == AssistantLanguage.BENGALI) {
                                "লানা বলছে..."
                            } else {
                                "Lana speaking..."
                            }
                            tts.setPitch(pitchRef.value)
                            tts.setSpeechRate(speedRef.value)
                            tts.language = languageRef.value.locale
                            val utteranceId = UUID.randomUUID().toString()
                            tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                        } else {
                            if (isCallActiveRef.value && !isMutedRef.value) {
                                startListeningLoop()
                            }
                        }
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (!isCallActiveRef.value || isMutedRef.value) return
                    val partialMatches =
                        partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partialText = partialMatches?.firstOrNull()?.trim().orEmpty()
                    if (partialText.isEmpty()) return

                    val existingId = partialUserId
                    if (existingId == null) {
                        val newId = UUID.randomUUID().toString()
                        partialUserId = newId
                        transcripts.add(
                            TranscriptEntry(
                                id = newId,
                                isFromUser = true,
                                text = partialText,
                                timestamp = currentTimeFormatted(),
                                isPartial = true
                            )
                        )
                    } else {
                        val idx = transcripts.indexOfFirst { it.id == existingId }
                        if (idx != -1) {
                            transcripts[idx] = transcripts[idx].copy(text = partialText)
                        }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            try {
                recognizer.startListening(intent)
            } catch (_: Exception) {
                isListening = false
                mainHandler.postDelayed({ startListeningLoop() }, 700L)
            }
        }
    }

    DisposableEffect(context) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsHolder[0]?.let { engine ->
                    engine.language = languageRef.value.locale
                    engine.setPitch(pitchRef.value)
                    engine.setSpeechRate(speedRef.value)
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            mainHandler.post {
                                isSpeaking = true
                                audioLevel = 0.72f
                            }
                        }

                        override fun onDone(utteranceId: String?) {
                            mainHandler.post {
                                isSpeaking = false
                                audioLevel = 0.15f
                                if (isCallActiveRef.value && !isMutedRef.value) {
                                    startListeningLoop()
                                } else if (isCallActiveRef.value && isMutedRef.value) {
                                    statusMessage = "Microphone muted"
                                }
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            mainHandler.post {
                                isSpeaking = false
                                audioLevel = 0.15f
                                if (isCallActiveRef.value && !isMutedRef.value) {
                                    startListeningLoop()
                                }
                            }
                        }
                    })
                }
                ttsReady = true
            }
        }
        ttsHolder[0] = tts

        onDispose {
            stopRecognizerSafely()
            try {
                recognizerHolder[0]?.destroy()
            } catch (_: Exception) {
            }
            try {
                tts.stop()
                tts.shutdown()
            } catch (_: Exception) {
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingCallStart) {
                pendingCallStart = false
                isCallActive = true
                isMuted = false
                startListeningLoop()
            }
        } else {
            pendingCallStart = false
            isCallActive = false
            statusMessage = "Microphone permission is required for live voice"
        }
    }

    fun activateCallWithPermissionCheck() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            isCallActive = true
            isMuted = false
            isThinking = false
            isSpeaking = false
            startListeningLoop()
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
        val currentId = partialUserId
        if (currentId != null) {
            transcripts.removeAll { it.id == currentId && it.isPartial }
            partialUserId = null
        }
        stopRecognizerSafely()
        try {
            ttsHolder[0]?.stop()
        } catch (_: Exception) {
        }
        statusMessage = "Call ended • Tap Start Call anytime"
    }

    fun toggleMute() {
        if (!isCallActive) return
        val nextMuted = !isMuted
        isMuted = nextMuted
        if (nextMuted) {
            stopRecognizerSafely()
            try {
                ttsHolder[0]?.stop()
            } catch (_: Exception) {
            }
            isSpeaking = false
            statusMessage = "Microphone muted"
        } else {
            statusMessage = if (selectedLanguage == AssistantLanguage.BENGALI) {
                "মাইক চালু • শুনছি..."
            } else {
                "Mic unmuted • Listening..."
            }
            startListeningLoop()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    if (isCallActiveRef.value) {
                        stopRecognizerSafely()
                        try {
                            ttsHolder[0]?.stop()
                        } catch (_: Exception) {
                        }
                        isSpeaking = false
                        statusMessage = "Paused in background"
                    }
                }

                Lifecycle.Event.ON_RESUME -> {
                    if (isCallActiveRef.value && !isMutedRef.value) {
                        startListeningLoop()
                    }
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TopLiveHeader(
            selectedLanguage = selectedLanguage,
            isCallActive = isCallActive,
            onSelectLanguage = { lang ->
                selectedLanguage = lang
                prefs.edit().putString(LanaPrefs.KEY_LANGUAGE, lang.code).apply()
                ttsHolder[0]?.language = lang.locale
                if (isCallActive && !isMuted) {
                    stopRecognizerSafely()
                    mainHandler.postDelayed({ startListeningLoop() }, 200L)
                }
            },
            onOpenSettings = { showSettingsDialog = true }
        )

        Spacer(modifier = Modifier.height(10.dp))

        GlowingVoiceOrb(
            phase = voicePhase,
            audioLevel = audioLevel,
            statusMessage = statusMessage,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(24.dp),
            color = ObsidianSurface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            if (transcripts.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Live transcript will appear here",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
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
                if (isCallActive) endLiveCall() else activateCallWithPermissionCheck()
            },
            onToggleMute = { toggleMute() }
        )
    }

    if (showSettingsDialog) {
        var draftPitch by remember(voicePitch) { mutableFloatStateOf(voicePitch) }
        var draftSpeed by remember(speechSpeed) { mutableFloatStateOf(speechSpeed) }

        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = ObsidianSurface,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Voice & Speech Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Voice Pitch", color = TextPrimary, fontSize = 14.sp)
                            Text(
                                text = String.format(Locale.US, "%.2fx", draftPitch),
                                color = ElectricCyan,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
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
                            Text("Speech Speed", color = TextPrimary, fontSize = 14.sp)
                            Text(
                                text = String.format(Locale.US, "%.2fx", draftSpeed),
                                color = VioletPulse,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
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

                    TextButton(
                        onClick = {
                            draftPitch = LanaPrefs.DEFAULT_PITCH
                            draftSpeed = LanaPrefs.DEFAULT_SPEED
                        }
                    ) {
                        Text("Reset to Default (1.00x)", color = TextSecondary)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        voicePitch = draftPitch
                        speechSpeed = draftSpeed
                        prefs.edit()
                            .putFloat(LanaPrefs.KEY_PITCH, draftPitch)
                            .putFloat(LanaPrefs.KEY_SPEED, draftSpeed)
                            .apply()
                        ttsHolder[0]?.setPitch(draftPitch)
                        ttsHolder[0]?.setSpeechRate(draftSpeed)
                        showSettingsDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = Color(0xFF041018)
                    )
                ) {
                    Text("Save", fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun TopLiveHeader(
    selectedLanguage: AssistantLanguage,
    isCallActive: Boolean,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (isCallActive) EmeraldActive else ElectricCyan.copy(alpha = 0.55f))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "LANA LIVE",
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                fontSize = 15.sp
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AssistantLanguage.entries.forEach { lang ->
                val selected = selectedLanguage == lang
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLanguage(lang) },
                    label = {
                        Text(
                            text = lang.label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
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
                        selected = selected,
                        borderColor = ObsidianBorder,
                        selectedBorderColor = ElectricCyan.copy(alpha = 0.6f)
                    )
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(ObsidianSurface)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Voice Settings",
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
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
        VoicePhase.IDLE -> ElectricCyan.copy(alpha = 0.65f)
        VoicePhase.LISTENING -> ElectricCyan
        VoicePhase.THINKING -> AmberThinking
        VoicePhase.SPEAKING -> VioletPulse
        VoicePhase.MUTED -> CoralEnd.copy(alpha = 0.75f)
    }
    val targetSecondaryColor = when (phase) {
        VoicePhase.IDLE -> VioletPulse.copy(alpha = 0.45f)
        VoicePhase.LISTENING -> EmeraldActive
        VoicePhase.THINKING -> ElectricCyan
        VoicePhase.SPEAKING -> ElectricCyan
        VoicePhase.MUTED -> ObsidianBorder
    }

    val primaryColor by animateColorAsState(
        targetValue = targetPrimaryColor,
        animationSpec = tween(durationMillis = 350),
        label = "orbPrimary"
    )
    val secondaryColor by animateColorAsState(
        targetValue = targetSecondaryColor,
        animationSpec = tween(durationMillis = 350),
        label = "orbSecondary"
    )

    val animatedLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0.08f, 1.0f),
        animationSpec = tween(durationMillis = 120),
        label = "audioLevelAnim"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
    val ring1Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (phase == VoicePhase.SPEAKING) 1250 else 1900,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring1"
    )
    val ring2Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (phase == VoicePhase.SPEAKING) 1250 else 1900,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring2"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )

    val ring2Delayed = (ring2Progress + 0.5f) % 1f
    val activePulseBoost = if (phase == VoicePhase.IDLE || phase == VoicePhase.MUTED) 0.04f else animatedLevel * 0.18f

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(176.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.24f * (1f + activePulseBoost * 0.45f)

                if (phase != VoicePhase.IDLE) {
                    val maxRingRadius = size.minDimension * 0.48f
                    val r1 = baseRadius + (maxRingRadius - baseRadius) * ring1Progress
                    val alpha1 = ((1f - ring1Progress) * (0.25f + activePulseBoost)).coerceIn(0f, 0.45f)
                    drawCircle(
                        color = primaryColor.copy(alpha = alpha1),
                        radius = r1,
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx())
                    )

                    val r2 = baseRadius + (maxRingRadius - baseRadius) * ring2Delayed
                    val alpha2 = ((1f - ring2Delayed) * (0.20f + activePulseBoost)).coerceIn(0f, 0.35f)
                    drawCircle(
                        color = secondaryColor.copy(alpha = alpha2),
                        radius = r2,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.34f + activePulseBoost * 0.5f),
                            secondaryColor.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseRadius * 1.65f
                    ),
                    radius = baseRadius * 1.65f,
                    center = center
                )

                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(primaryColor, secondaryColor, Color(0xFF141B2D)),
                        start = Offset(center.x - baseRadius, center.y - baseRadius),
                        end = Offset(center.x + baseRadius, center.y + baseRadius)
                    ),
                    radius = baseRadius,
                    center = center
                )

                drawCircle(
                    color = Color.White.copy(alpha = 0.16f),
                    radius = baseRadius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )

                val rad = (orbitAngle * PI / 180.0).toFloat()
                val dotRadius = baseRadius * 1.18f
                val dotCenter = Offset(
                    x = center.x + cos(rad) * dotRadius,
                    y = center.y + sin(rad) * dotRadius
                )
                drawCircle(
                    color = primaryColor,
                    radius = 4.dp.toPx(),
                    center = dotCenter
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

        Text(
            text = statusMessage,
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
                width = 1.dp,
                color = if (entry.isPartial) {
                    ElectricCyan.copy(alpha = 0.55f)
                } else if (isUser) {
                    ElectricCyan.copy(alpha = 0.22f)
                } else {
                    ObsidianBorder
                }
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isUser) "You" else "Lana",
                        color = if (isUser) ElectricCyan else VioletPulse,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (entry.isPartial) {
                        Text(
                            text = "live",
                            color = EmeraldActive,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = entry.timestamp,
                        color = TextSecondary.copy(alpha = 0.7f),
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = entry.text,
                    color = if (entry.isPartial) TextPrimary.copy(alpha = 0.85f) else TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 20.sp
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isCallActive) {
            Button(
                onClick = onToggleMute,
                modifier = Modifier.height(54.dp),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isMuted) CoralEnd.copy(alpha = 0.22f) else ObsidianSurface,
                    contentColor = if (isMuted) CoralEnd else TextPrimary
                ),
                border = BorderStroke(
                    1.dp,
                    if (isMuted) CoralEnd.copy(alpha = 0.6f) else ObsidianBorder
                )
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isMuted) "Unmute" else "Mute",
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Button(
            onClick = onToggleCall,
            modifier = Modifier
                .weight(1f, fill = !isCallActive)
                .height(54.dp),
            shape = RoundedCornerShape(27.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isCallActive) CoralEnd else EmeraldActive,
                contentColor = if (isCallActive) Color.White else Color(0xFF041A12)
            )
        ) {
            Icon(
                imageVector = if (isCallActive) Icons.Rounded.CallEnd else Icons.Rounded.Call,
                contentDescription = if (isCallActive) "End Call" else "Start Call",
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isCallActive) "End Live Call" else "Start Live Call",
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private fun generateAssistantReply(userInput: String, language: AssistantLanguage): String {
    val trimmed = userInput.trim()
    val lower = trimmed.lowercase(Locale.ROOT)
    return if (language == AssistantLanguage.BENGALI) {
        when {
            lower.contains("hello") || lower.contains("hi") || trimmed.contains("হ্যালো") || trimmed.contains("হাই") ->
                "হ্যালো! আমি লানা। বলুন, আজ আপনাকে কীভাবে সাহায্য করতে পারি?"
            trimmed.contains("কেমন আছ") || lower.contains("how are you") ->
                "আমি একদম ভালো আছি, ধন্যবাদ! আপনি কেমন আছেন?"
            else ->
                "আপনি বলেছেন: \"$trimmed\"। আমি শুনছি—আরও কিছু জানতে বা বলতে চাইলে বলুন।"
        }
    } else {
        when {
            lower.contains("hello") || lower.contains("hi") || lower.contains("hey") ->
                "Hey there! I'm Lana. What's on your mind right now?"
            lower.contains("how are you") ->
                "Running smooth and ready to listen. How's your day going?"
            lower.contains("bengali") || lower.contains("bangla") ->
                "You can switch to বাংলা anytime using the language toggle at the top."
            else ->
                "I heard you say: \"$trimmed\". Want to dig deeper into that or try something else?"
        }
    }
}

private fun currentTimeFormatted(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}
