package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.example.ui.JarvisCockpitScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MainViewModel
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private val viewModel: MainViewModel by viewModels()

    // Speech synthesis & recognition
    private var textToSpeech: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var speechRecognizerIntent: Intent? = null

    // Request Audio Permission Launcher
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startSpeechListening()
        } else {
            Toast.makeText(this, "Microphone permission required for voice module", Toast.LENGTH_LONG).show()
            viewModel.addLog("Failure: Microphone permission denied by user.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize Text-To-Speech (TTS)
        textToSpeech = TextToSpeech(this, this)

        // 2. Initialize Speech Recognizer (STT)
        initSpeechRecognizer()

        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    JarvisCockpitScreen(
                        viewModel = viewModel,
                        onMicClicked = { handleMicClicked() },
                        onStopSpeechClicked = { handleStopVoice() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    // --- Init Speech Recognizer ---
    private fun initSpeechRecognizer() {
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizerIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                // Request Bengali and English mixed language
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }

            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    viewModel.setSpeechState("LISTENING")
                    viewModel.setVoiceTranscript("কথা বলুন স্যার, আমি শুনছি... (Listening...)")
                    viewModel.addLog("Voice Interface: Microphone channel opened.")
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    viewModel.setSpeechState("THINKING")
                }

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_CLIENT -> "Client side connection issue"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                        SpeechRecognizer.ERROR_NETWORK -> "Network failure"
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech matching your voice"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy, please retry"
                        SpeechRecognizer.ERROR_SERVER -> "API Server error"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input received"
                        else -> "Speech recognizer failure ($error)"
                    }
                    viewModel.setSpeechState("IDLE")
                    viewModel.setVoiceTranscript("দুঃখিত স্যার, রিডিং ব্যাহত হয়েছে: $message। আবার চেষ্টা করার জন্য মাইক চাপুন।")
                    viewModel.addLog("Synthesizer Alert: SpeechRecognizer failed ($message)")
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val spokenText = matches[0]
                        viewModel.setVoiceTranscript(spokenText)
                        viewModel.addLog("Voice Command Received: \"$spokenText\"")
                        
                        // Send speech result to Gemini and activate TTS once response comes in!
                        viewModel.sendMessage(spokenText, isVoiceMode = true) { response ->
                            speakOut(response)
                        }
                    } else {
                        viewModel.setSpeechState("IDLE")
                        viewModel.setVoiceTranscript("কথা বুঝতে পারিনি স্যার। অনুগ্রহ করে আবার বলুন।")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        viewModel.setVoiceTranscript(matches[0])
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        } else {
            viewModel.addLog("Synthesizer System Alert: Native SpeechRecognizer is unavailable on this environment.")
        }
    }

    // --- Permissions / Action handlers ---
    private fun handleMicClicked() {
        stopSpeaking()
        
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED -> {
                startSpeechListening()
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    private fun startSpeechListening() {
        stopSpeaking()
        if (speechRecognizer == null) {
            initSpeechRecognizer()
        }
        
        try {
            speechRecognizer?.startListening(speechRecognizerIntent)
        } catch (e: Exception) {
            viewModel.addLog("Failure launching speech engine: ${e.message}")
            viewModel.setSpeechState("IDLE")
        }
    }

    private fun handleStopVoice() {
        stopSpeaking()
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
        } catch (e: Exception) {
            // ignore
        }
        viewModel.setSpeechState("IDLE")
        viewModel.setVoiceTranscript("")
        viewModel.addLog("Voice Interface: Stopped.")
    }

    // --- Text To Speech engine callback ---
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            // Set Bangladeshi Bengali Locale or Fallback
            val result = textToSpeech?.setLanguage(Locale("bn", "BD"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                textToSpeech?.language = Locale.getDefault()
            }
            viewModel.addLog("Speech Synthesis Engine initialized successfully.")
        } else {
            viewModel.addLog("Failure: Speech Synthesis (TTS) failed to initialize.")
        }
    }

    fun speakOut(text: String) {
        if (textToSpeech == null) return
        
        val cleanSpeechText = sanitizeForSpeech(text)
        viewModel.setSpeechState("SPEAKING")
        viewModel.setVoiceTranscript(cleanSpeechText)
        
        viewModel.addLog("Synthesizing verbal response...")
        val speechId = "JARVIS_SPEECH_ID_${System.currentTimeMillis()}"
        textToSpeech?.speak(cleanSpeechText, TextToSpeech.QUEUE_FLUSH, null, speechId)
        
        // Wait till speaking completes to revert back to IDLE or continue automatic listening
        Thread {
            while (textToSpeech?.isSpeaking == true) {
                Thread.sleep(150)
            }
            runOnUiThread {
                if (viewModel.speechState.value == "SPEAKING") {
                    if (viewModel.liveVoiceAssistActive.value) {
                        viewModel.addLog("Voice Assist: Spoken cycle finished. Reactivating microphone.")
                        startSpeechListening()
                    } else {
                        viewModel.setSpeechState("IDLE")
                        viewModel.addLog("Voice Assist: Spoken cycle finished.")
                    }
                }
            }
        }.start()
    }

    private fun sanitizeForSpeech(input: String): String {
        return input
            // 1. Remove raw markdown code blocks
            .replace(Regex("`{3}[\\s\\S]*?`{3}"), " [কোড ব্লক] ")
            // 2. Remove backtick phrases
            .replace(Regex("`.*?`"), "")
            // 3. Remove markdown symbols (asterisks, underscores, hashtags, tildes)
            .replace(Regex("[#*_*~]"), "")
            // 4. Clean brackets
            .replace(Regex("\\[.*?\\]"), "")
            .replace(Regex("\\{.*?\\}"), "")
            // 5. Shorten extra ellipses or spaces
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun stopSpeaking() {
        if (textToSpeech?.isSpeaking == true) {
            textToSpeech?.stop()
        }
    }

    override fun onDestroy() {
        stopSpeaking()
        textToSpeech?.shutdown()
        
        try {
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            // ignore
        }
        super.onDestroy()
    }
}
