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

    LaunchedEffect(transcripts.size) {
        if (transcripts.isNotEmpty()) {
            listState.animateScrollToItem(transcripts.size - 1)
        }
    }

    val ttsHolder = remember { arrayOfNulls<TextToSpeech>(1) }
    val recognizerHolder = remember { arrayOfNulls<SpeechRecognizer>(1) }

    fun applyTtsVoiceSettings(
        tts: TextToSpeech?,
        lang: AssistantLanguage,
        pitch: Float,
        speed: Float
    ) {
        tts ?: return
        val res = tts.setLanguage(lang.locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            if (lang == AssistantLanguage.BENGALI) {
                val bnInRes = tts.setLanguage(Locale("bn", "IN"))
                if (bnInRes == TextToSpeech.LANG_MISSING_DATA || bnInRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.US)
                }
            } else {
                tts.setLanguage(Locale.US)
            }
        }
        tts.setPitch(pitch.coerceIn(0.5f, 2.0f))
        tts.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
    }

    fun stopListeningInternal() {
        mainHandler.removeCallbacksAndMessages(null)
        isListening = false
        audioLevel = 0.12f
        try {
            recognizerHolder[0]?.stopListening()
            recognizerHolder[0]?.cancel()
        } catch (_: Exception) {
        }
    }

    fun startListeningInternal() {
        mainHandler.removeCallbacksAndMessages(null)
        if (!isCallActiveRef.value || isMutedRef.value || isSpeakingRef.value || isThinkingRef.value) {
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            statusMessage = "Speech recognition unavailable on this device"
            isListening = false
            return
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
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang.recognizerTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang.recognizerTag)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value) {
                    isListening = true
                    statusMessage = if (lang == AssistantLanguage.BENGALI) {
                        "শুনছি... কথা বলুন"
                    } else {
                        "Listening... speak naturally"
                    }
                }
            }

            override fun onBeginningOfSpeech() {
                if (isCallActiveRef.value && !isMutedRef.value) {
                    isListening = true
                    audioLevel = 0.55f
                }
            }

            override fun onRmsChanged(rmsdB: Float) {
                if (isListening && !isMutedRef.value) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0.15f, 1.0f)
                    audioLevel = normalized
                }
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                isListening = false
                audioLevel = 0.25f
            }

            override fun onError(error: Int) {
                isListening = false
                audioLevel = 0.12f

                val currentId = partialUserId
                if (currentId != null) {
                    val idx = transcripts.indexOfFirst { it.id == currentId }
                    if (idx >= 0 && transcripts[idx].isPartial) {
                        transcripts.removeAt(idx)
                    }
                    partialUserId = null
                }

                if (!isCallActiveRef.value || isMutedRef.value || isSpeakingRef.value || isThinkingRef.value) {
                    return
                }

                when (error) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        statusMessage = "Microphone permission required"
                        isCallActive = false
                    }
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        mainHandler.postDelayed({
                            if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                                startListeningInternal()
                            }
                        }, 350L)
                    }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                        mainHandler.postDelayed({
                            if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                                startListeningInternal()
                            }
                        }, 600L)
                    }
                    else -> {
                        statusMessage = "Reconnecting voice listener..."
                        mainHandler.postDelayed({
                            if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                                startListeningInternal()
                            }
                        }, 750L)
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                audioLevel = 0.15f
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spokenText = matches?.firstOrNull()?.trim().orEmpty()

                val existingPartialId = partialUserId
                partialUserId = null

                if (spokenText.isEmpty()) {
                    if (existingPartialId != null) {
                        val idx = transcripts.indexOfFirst { it.id == existingPartialId }
                        if (idx >= 0 && transcripts[idx].isPartial) {
                            transcripts.removeAt(idx)
                        }
                    }
                    if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                        mainHandler.postDelayed({ startListeningInternal() }, 250L)
                    }
                    return
                }

                if (existingPartialId != null) {
                    val idx = transcripts.indexOfFirst { it.id == existingPartialId }
                    if (idx >= 0) {
                        transcripts[idx] = TranscriptEntry(
                            id = existingPartialId,
                            isFromUser = true,
                            text = spokenText,
                            timestamp = currentTimeFormatted(),
                            isPartial = false
                        )
                    } else {
                        transcripts.add(
                            TranscriptEntry(
                                isFromUser = true,
                                text = spokenText,
                                timestamp = currentTimeFormatted(),
                                isPartial = false
                            )
                        )
                    }
                } else {
                    transcripts.add(
                        TranscriptEntry(
                            isFromUser = true,
                            text = spokenText,
                            timestamp = currentTimeFormatted(),
                            isPartial = false
                        )
                    )
                }

                if (!isCallActiveRef.value) return

                isThinking = true
                statusMessage = if (languageRef.value == AssistantLanguage.BENGALI) {
                    "ভাবছি..."
                } else {
                    "Thinking..."
                }

                coroutineScope.launch {
                    delay(450L)
                    if (!isCallActiveRef.value) {
                        isThinking = false
                        return@launch
                    }
                    val reply = generateLanaReply(
                        userText = spokenText,
                        language = languageRef.value,
                        pitch = pitchRef.value,
                        speed = speedRef.value
                    )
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
                        applyTtsVoiceSettings(tts, languageRef.value, pitchRef.value, speedRef.value)
                        isSpeaking = true
                        statusMessage = if (languageRef.value == AssistantLanguage.BENGALI) {
                            "লানা বলছে..."
                        } else {
                            "Lana is speaking..."
                        }
                        val utteranceId = "lana_${UUID.randomUUID()}"
                        val params = Bundle().apply {
                            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
                        }
                        val speakResult = tts.speak(reply, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                        if (speakResult == TextToSpeech.ERROR) {
                            isSpeaking = false
                            if (isCallActiveRef.value && !isMutedRef.value) {
                                startListeningInternal()
                            }
                        }
                    } else if (isCallActiveRef.value && !isMutedRef.value) {
                        startListeningInternal()
                    }
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (!isCallActiveRef.value || isMutedRef.value) return
                val partials = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val partialText = partials?.firstOrNull()?.trim().orEmpty()
                if (partialText.isEmpty()) return

                val currentId = partialUserId
                if (currentId != null) {
                    val idx = transcripts.indexOfFirst { it.id == currentId }
                    if (idx >= 0) {
                        transcripts[idx] = transcripts[idx].copy(text = partialText, isPartial = true)
                    }
                } else {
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
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        try {
            recognizer.startListening(intent)
        } catch (_: Exception) {
            isListening = false
            statusMessage = "Unable to start voice listener"
        }
    }

    fun beginLiveCall() {
        isCallActive = true
        isMuted = false
        isThinking = false
        isSpeaking = false
        statusMessage = if (selectedLanguage == AssistantLanguage.BENGALI) {
            "কল শুরু হয়েছে..."
        } else {
            "Starting live session..."
        }
        mainHandler.postDelayed({
            if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value) {
                startListeningInternal()
            }
        }, 200L)
    }

    fun endLiveCall() {
        pendingCallStart = false
        isCallActive = false
        isMuted = false
        isThinking = false
        isSpeaking = false
        stopListeningInternal()
        try {
            ttsHolder[0]?.stop()
        } catch (_: Exception) {
        }
        statusMessage = "Call ended • Tap Start Call anytime"
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingCallStart) {
                pendingCallStart = false
                beginLiveCall()
            }
        } else {
            pendingCallStart = false
            isCallActive = false
            statusMessage = "Microphone permission denied. Enable it in Settings to talk."
        }
    }

    fun requestStartCallWithPermission() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            beginLiveCall()
        } else {
            pendingCallStart = true
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                applyTtsVoiceSettings(
                    ttsHolder[0],
                    languageRef.value,
                    pitchRef.value,
                    speedRef.value
                )
            } else {
                ttsReady = false
            }
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                mainHandler.post {
                    isSpeaking = true
                    isListening = false
                    audioLevel = 0.65f
                }
            }

            override fun onDone(utteranceId: String?) {
                mainHandler.post {
                    isSpeaking = false
                    audioLevel = 0.15f
                    if (isCallActiveRef.value && !isMutedRef.value && !isThinkingRef.value) {
                        startListeningInternal()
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
                    if (isCallActiveRef.value && !isMutedRef.value && !isThinkingRef.value) {
                        startListeningInternal()
                    }
                }
            }
        })
        ttsHolder[0] = tts

        onDispose {
            mainHandler.removeCallbacksAndMessages(null)
            stopListeningInternal()
            try {
                recognizerHolder[0]?.destroy()
            } catch (_: Exception) {
            }
            recognizerHolder[0] = null
            try {
                tts.stop()
                tts.shutdown()
            } catch (_: Exception) {
            }
            ttsHolder[0] = null
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_DESTROY) {
                stopListeningInternal()
                try {
                    ttsHolder[0]?.stop()
                } catch (_: Exception) {
                }
            } else if (event == Lifecycle.Event.ON_RESUME) {
                if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value && !isThinkingRef.value) {
                    mainHandler.postDelayed({ startListeningInternal() }, 250L)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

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
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TopHeaderBar(
                selectedLanguage = selectedLanguage,
                onSelectLanguage = { newLang ->
                    if (selectedLanguage != newLang) {
                        selectedLanguage = newLang
                        prefs.edit().putString(LanaPrefs.KEY_LANGUAGE, newLang.code).apply()
                        applyTtsVoiceSettings(ttsHolder[0], newLang, voicePitch, speechSpeed)
                        if (isCallActive && !isMuted && !isSpeaking && !isThinking) {
                            startListeningInternal()
                        }
                    }
                },
                onOpenSettings = { showSettingsDialog = true }
            )

            Spacer(modifier = Modifier.height(8.dp))

            GlowingVoiceOrb(
                phase = voicePhase,
                audioLevel = audioLevel,
                statusMessage = statusMessage,
                onOrbClick = {
                    if (!isCallActive) {
                        requestStartCallWithPermission()
                    } else if (isSpeaking) {
                        ttsHolder[0]?.stop()
                        isSpeaking = false
                        if (!isMuted) {
                            startListeningInternal()
                        }
                    } else if (isMuted) {
                        isMuted = false
                        startListeningInternal()
                    }
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(transcripts, key = { it.id }) { item ->
                    TranscriptBubble(entry = item)
                }
            }

            BottomCallControls(
                isCallActive = isCallActive,
                isMuted = isMuted,
                onToggleCall = {
                    if (isCallActive) {
                        endLiveCall()
                    } else {
                        requestStartCallWithPermission()
                    }
                },
                onToggleMute = {
                    if (!isCallActive) return@BottomCallControls
                    val nextMuted = !isMuted
                    isMuted = nextMuted
                    if (nextMuted) {
                        stopListeningInternal()
                        try {
                            ttsHolder[0]?.stop()
                        } catch (_: Exception) {
                        }
                        isSpeaking = false
                        statusMessage = if (selectedLanguage == AssistantLanguage.BENGALI) {
                            "মাইক্রোফোন মিউট করা আছে"
                        } else {
                            "Microphone muted"
                        }
                    } else {
                        statusMessage = if (selectedLanguage == AssistantLanguage.BENGALI) {
                            "মাইক্রোফোন চালু হচ্ছে..."
                        } else {
                            "Unmuting microphone..."
                        }
                        mainHandler.postDelayed({
                            if (isCallActiveRef.value && !isMutedRef.value && !isSpeakingRef.value) {
                                startListeningInternal()
                            }
                        }, 180L)
                    }
                }
            )
        }
    }

    if (showSettingsDialog) {
        VoiceSettingsDialog(
            initialPitch = voicePitch,
            initialSpeed = speechSpeed,
            onDismiss = { showSettingsDialog = false },
            onSave = { newPitch, newSpeed ->
                val clampedPitch = newPitch.coerceIn(0.5f, 2.0f)
                val clampedSpeed = newSpeed.coerceIn(0.5f, 2.0f)
                voicePitch = clampedPitch
                speechSpeed = clampedSpeed
                prefs.edit()
                    .putFloat(LanaPrefs.KEY_PITCH, clampedPitch)
                    .putFloat(LanaPrefs.KEY_SPEED, clampedSpeed)
                    .apply()
                applyTtsVoiceSettings(ttsHolder[0], selectedLanguage, clampedPitch, clampedSpeed)
                showSettingsDialog = false
            }
        )
    }
}

@Composable
private fun TopHeaderBar(
    selectedLanguage: AssistantLanguage,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(ElectricCyan.copy(alpha = 0.25f), VioletPulse.copy(alpha = 0.25f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Lana Live",
                    tint = ElectricCyan,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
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
                    text = "Obsidian Voice AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            AssistantLanguage.entries.forEach { lang ->
                val isSelected = selectedLanguage == lang
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectLanguage(lang) },
                    label = {
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = if (isSelected) {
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
                        selected = isSelected,
                        borderColor = ObsidianBorder,
                        selectedBorderColor = ElectricCyan.copy(alpha = 0.65f)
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
    onOrbClick: () -> Unit
) {
    val targetAccent = when (phase) {
        VoicePhase.IDLE -> ElectricCyan
        VoicePhase.LISTENING -> EmeraldActive
        VoicePhase.THINKING -> AmberThinking
        VoicePhase.SPEAKING -> VioletPulse
        VoicePhase.MUTED -> CoralEnd
    }

    val accentColor by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "orbAccent"
    )

    val smoothedLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0.1f, 1.0f),
        animationSpec = tween(durationMillis = 120, easing = LinearEasing),
        label = "smoothedLevel"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    VoicePhase.THINKING -> 1100
                    VoicePhase.SPEAKING -> 1300
                    VoicePhase.LISTENING -> 1700
                    else -> 2600
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseRing"
    )

    val secondPulse by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 2200,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "innerGlow"
    )

    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arcSweep"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Surface(
            onClick = onOrbClick,
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier.size(184.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseRadius = size.minDimension * 0.27f
                    val maxRadius = size.minDimension * 0.48f

                    val activityBoost = when (phase) {
                        VoicePhase.IDLE -> 0.06f
                        VoicePhase.MUTED -> 0.04f
                        VoicePhase.THINKING -> 0.16f
                        VoicePhase.LISTENING, VoicePhase.SPEAKING -> smoothedLevel * 0.24f
                    }

                    // Outer ambient glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.26f + activityBoost * 0.4f),
                                VioletPulse.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = maxRadius * 1.05f
                        ),
                        radius = maxRadius * 1.05f,
                        center = center
                    )

                    // Expanding pulsing ring 1
                    val ring1Radius = baseRadius + (maxRadius - baseRadius) * pulseProgress
                    val ring1Alpha = ((1f - pulseProgress) * (if (phase == VoicePhase.IDLE) 0.22f else 0.48f)).coerceIn(0f, 1f)
                    drawCircle(
                        color = accentColor.copy(alpha = ring1Alpha),
                        radius = ring1Radius,
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx())
                    )

                    // Expanding pulsing ring 2 (phase-offset)
                    val offsetProgress = (pulseProgress + 0.5f) % 1f
                    val ring2Radius = baseRadius + (maxRadius - baseRadius) * offsetProgress
                    val ring2Alpha = ((1f - offsetProgress) * (if (phase == VoicePhase.IDLE) 0.15f else 0.34f)).coerceIn(0f, 1f)
                    drawCircle(
                        color = VioletPulse.copy(alpha = ring2Alpha),
                        radius = ring2Radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Rotating orbital arc
                    val sweepRadius = baseRadius * (1.16f + activityBoost * 0.25f)
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color.Transparent,
                                accentColor.copy(alpha = 0.85f),
                                ElectricCyan.copy(alpha = 0.45f),
                                Color.Transparent
                            ),
                            center = center
                        ),
                        startAngle = rotationAngle,
                        sweepAngle = 135f,
                        useCenter = false,
                        topLeft = Offset(center.x - sweepRadius, center.y - sweepRadius),
                        size = androidx.compose.ui.geometry.Size(sweepRadius * 2f, sweepRadius * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Core orb sphere
                    val coreRadius = baseRadius * (0.94f + activityBoost * 0.35f + (secondPulse - 1f) * 0.04f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.38f),
                                accentColor.copy(alpha = 0.92f),
                                Color(0xFF0D1322)
                            ),
                            center = Offset(center.x - coreRadius * 0.25f, center.y - coreRadius * 0.25f),
                            radius = coreRadius * 1.25f
                        ),
                        radius = coreRadius,
                        center = center
                    )

                    // Subtle audio waveform bars inside core when active
                    if (phase == VoicePhase.LISTENING || phase == VoicePhase.SPEAKING) {
                        val barCount = 5
                        val barSpacing = 12.dp.toPx()
                        val startX = center.x - ((barCount - 1) * barSpacing) / 2f
                        for (i in 0 until barCount) {
                            val waveFactor = ((sin(rotationAngle * PI / 180.0 + i * 1.1) + 1.0) * 0.5).toFloat()
                            val barHeight = (10.dp.toPx() + (22.dp.toPx() * smoothedLevel * (0.45f + 0.55f * waveFactor)))
                            val bx = startX + i * barSpacing
                            drawLine(
                                color = Color.White.copy(alpha = 0.92f),
                                start = Offset(bx, center.y - barHeight / 2f),
                                end = Offset(bx, center.y + barHeight / 2f),
                                strokeWidth = 4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                if (phase == VoicePhase.IDLE || phase == VoicePhase.MUTED || phase == VoicePhase.THINKING) {
                    Icon(
                        imageVector = when (phase) {
                            VoicePhase.MUTED -> Icons.Rounded.MicOff
                            VoicePhase.THINKING -> Icons.Rounded.GraphicEq
                            else -> Icons.Rounded.Mic
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = when (phase) {
                VoicePhase.IDLE -> "STANDBY"
                VoicePhase.LISTENING -> "LISTENING"
                VoicePhase.THINKING -> "THINKING"
                VoicePhase.SPEAKING -> "SPEAKING"
                VoicePhase.MUTED -> "MUTED"
            },
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp
            ),
            color = accentColor
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = statusMessage,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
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
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) ObsidianCardUser else ObsidianCardLana,
            border = BorderStroke(
                width = 1.dp,
                color = if (isUser) ElectricCyan.copy(alpha = 0.28f) else ObsidianBorder
            ),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isUser) "You" else "Lana",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isUser) ElectricCyan else VioletPulse
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (entry.isPartial) "live" else entry.timestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary.copy(alpha = 0.75f)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.text,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = if (entry.isPartial) TextPrimary.copy(alpha = 0.78f) else TextPrimary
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
    Surface(
        color = ObsidianSurface.copy(alpha = 0.94f),
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, ObsidianBorder),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onToggleMute,
                    enabled = isCallActive,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !isCallActive -> ObsidianCardLana.copy(alpha = 0.45f)
                                isMuted -> CoralEnd.copy(alpha = 0.22f)
                                else -> ObsidianCardUser
                            }
                        )
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (isMuted) "Unmute Microphone" else "Mute Microphone",
                        tint = when {
                            !isCallActive -> TextSecondary.copy(alpha = 0.4f)
                            isMuted -> CoralEnd
                            else -> TextPrimary
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isMuted) "Unmute" else "Mute",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isCallActive) TextSecondary else TextSecondary.copy(alpha = 0.45f)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Button(
                    onClick = onToggleCall,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCallActive) CoralEnd else EmeraldActive,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(68.dp)
                ) {
                    Icon(
                        imageVector = if (isCallActive) Icons.Rounded.CallEnd else Icons.Rounded.Call,
                        contentDescription = if (isCallActive) "Stop Live Call" else "Start Live Call",
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isCallActive) "End Call" else "Start Call",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isCallActive) CoralEnd else EmeraldActive
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(ObsidianCardLana.copy(alpha = 0.65f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = ElectricCyan.copy(alpha = if (isCallActive) 0.9f else 0.45f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Hands-Free",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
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
            Button(
                onClick = { onSave(draftPitch, draftSpeed) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = Color(0xFF041018)
                )
            ) {
                Text("Save", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

private fun generateLanaReply(
    userText: String,
    language: AssistantLanguage,
    pitch: Float,
    speed: Float
): String {
    val clean = userText.trim()
    val lower = clean.lowercase(Locale.ROOT)
    val nowTime = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())

    return if (language == AssistantLanguage.BENGALI) {
        when {
            lower.contains("hello") || lower.contains("hi") || clean.contains("হ্যালো") || clean.contains("নমস্কার") ->
                "নমস্কার! আমি লানা। বলুন, আজ আপনাকে কীভাবে সাহায্য করতে পারি?"
            lower.contains("time") || clean.contains("সময়") || clean.contains("কটা বাজে") ->
                "এখন সময় $nowTime।"
            clean.contains("ভালো") || lower.contains("how are you") ->
                "আমি একদম প্রস্তুত আছি। আপনি কেমন আছেন? নির্দ্বিধায় কথা বলুন।"
            else ->
                "আমি শুনেছি: \"$clean\"। ভয়েস পিচ ${String.format(Locale.US, "%.2f", pitch)}x এবং স্পিড ${String.format(Locale.US, "%.2f", speed)}x সেট করা আছে। আর কী জানতে চান?"
        }
    } else {
        when {
            lower.contains("hello") || lower.contains("hi") || lower.contains("hey") ->
                "Hey there! I'm Lana. What's on your mind right now?"
            lower.contains("time") ->
                "It's currently $nowTime."
            lower.contains("how are you") ->
                "Running smooth and ready to chat hands-free. What would you like to explore?"
            lower.contains("settings") || lower.contains("pitch") || lower.contains("speed") ->
                "Your voice pitch is set to ${String.format(Locale.US, "%.2f", pitch)}x and speech speed is ${String.format(Locale.US, "%.2f", speed)}x."
            else ->
                "I heard you say: \"$clean\". Keep talking whenever you're ready, or tap settings to tune my voice."
        }
    }
}

private fun currentTimeFormatted(): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}
