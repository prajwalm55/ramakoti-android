package com.ramakoti.app.data.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.MainThread
import com.ramakoti.app.domain.model.Chant
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Long-lived wrapper around Android's [SpeechRecognizer] that provides
 * continuous chant counting.
 *
 * ### Threading
 * `SpeechRecognizer` must be created and controlled on the main thread. This
 * class enforces that internally by dispatching every recognizer call onto the
 * main [Handler], so it is safe to invoke from a coroutine on any dispatcher.
 *
 * ### Continuous listening
 * Android's `SpeechRecognizer` is a one-shot API: it returns exactly one result
 * (or error) and then stops. To provide continuous listening we automatically
 * restart the recognizer after every result / recoverable error, backing off
 * briefly on repeated errors to avoid busy-looping.
 *
 * ### Counting
 * We only count on final results, and we use "partial results" purely to
 * update the live UI hint. This prevents double counting where a partial and a
 * final result both contain the same phrase. Every final hypothesis is
 * counted independently — the recognizer resets its transcript between
 * segments, so a rolling offset is unnecessary.
 */
@Singleton
class SpeechRecognitionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val mainHandler = Handler(Looper.getMainLooper())

    private var recognizer: SpeechRecognizer? = null
    private var activeChant: Chant? = null
    private var sessionCount: Int = 0
    private var errorBackoffMs: Long = INITIAL_BACKOFF_MS
    private var isActive: Boolean = false
    private var isPaused: Boolean = false
    private var supportsOnDevice: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    private val _state = MutableStateFlow(RecognitionState.IDLE)
    val state: StateFlow<RecognitionState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<SpeechEvent>(
        replay = 0,
        extraBufferCapacity = 32,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<SpeechEvent> = _events.asSharedFlow()

    /** True if the platform provides a usable recognizer on this device. */
    fun isRecognitionAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    /** Session count since the last [start] call. */
    val currentSessionCount: Int get() = sessionCount

    /** Begin (or restart) a chanting session for [chant]. */
    fun start(chant: Chant) = runOnMain {
        if (!isRecognitionAvailable()) {
            emit(SpeechEvent.FatalError(FATAL_UNAVAILABLE, "SpeechRecognizer not available"))
            _state.value = RecognitionState.ERROR
            return@runOnMain
        }
        activeChant = chant
        if (!isActive) sessionCount = 0
        isActive = true
        isPaused = false
        errorBackoffMs = INITIAL_BACKOFF_MS
        ensureRecognizer()
        startInternal()
    }

    fun pause() = runOnMain {
        if (!isActive || isPaused) return@runOnMain
        isPaused = true
        cancelRecognizer()
        _state.value = RecognitionState.PAUSED
        emit(SpeechEvent.Paused)
    }

    fun resume() = runOnMain {
        val chant = activeChant ?: return@runOnMain
        if (!isPaused) return@runOnMain
        isPaused = false
        errorBackoffMs = INITIAL_BACKOFF_MS
        ensureRecognizer()
        startInternal()
        _state.value = RecognitionState.LISTENING
        emit(SpeechEvent.Listening)
        // chant is referenced to keep the variable "used" in a lint sense.
        chant.id
    }

    /** Stop the session and release the recognizer. Returns the final count. */
    fun stop(): Int {
        val finalCount = sessionCount
        runOnMain {
            isActive = false
            isPaused = false
            cancelRecognizer()
            destroyRecognizer()
            _state.value = RecognitionState.IDLE
            emit(SpeechEvent.Stopped)
        }
        return finalCount
    }

    /** Reset the running session counter to zero without stopping. */
    fun resetSessionCount() = runOnMain {
        sessionCount = 0
        emit(SpeechEvent.Counted(increment = 0, totalInSession = 0))
    }

    /** Manually inject text for tests / debugging. */
    internal fun countIn(text: String) {
        val chant = activeChant ?: return
        val hits = ChantNormalizer.countOccurrences(text, chant.allPhrases)
        if (hits > 0) {
            sessionCount += hits
            emit(SpeechEvent.Counted(increment = hits, totalInSession = sessionCount))
        }
    }

    @MainThread
    private fun ensureRecognizer() {
        if (recognizer != null) return
        val r: SpeechRecognizer = if (supportsOnDevice) {
            runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }
                .getOrElse { SpeechRecognizer.createSpeechRecognizer(context) }
        } else {
            SpeechRecognizer.createSpeechRecognizer(context)
        }
        r.setRecognitionListener(listener)
        recognizer = r
    }

    @MainThread
    private fun cancelRecognizer() {
        runCatching { recognizer?.cancel() }
        mainHandler.removeCallbacksAndMessages(RESTART_TOKEN)
    }

    @MainThread
    private fun destroyRecognizer() {
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    @MainThread
    private fun startInternal() {
        if (!isActive || isPaused) return
        val r = recognizer ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsOnDevice) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS,
                MIN_SPEECH_LENGTH_MS
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                SILENCE_LENGTH_MS
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                SILENCE_LENGTH_MS
            )
        }
        runCatching { r.startListening(intent) }
            .onFailure { throwable ->
                emit(
                    SpeechEvent.RecoverableError(
                        code = SpeechRecognizer.ERROR_CLIENT,
                        message = throwable.message.orEmpty()
                    )
                )
                scheduleRestart(RESTART_BACKOFF_MS)
            }
        _state.value = RecognitionState.LISTENING
    }

    @MainThread
    private fun scheduleRestart(delayMs: Long = 0L) {
        if (!isActive || isPaused) return
        mainHandler.removeCallbacksAndMessages(RESTART_TOKEN)
        mainHandler.postDelayed(
            {
                if (!isActive || isPaused) return@postDelayed
                cancelRecognizer()
                startInternal()
            },
            RESTART_TOKEN,
            delayMs
        )
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block()
        else mainHandler.post(block)
    }

    private fun emit(event: SpeechEvent) {
        _events.tryEmit(event)
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = RecognitionState.LISTENING
            emit(SpeechEvent.Listening)
        }

        override fun onBeginningOfSpeech() = Unit
        override fun onRmsChanged(rmsdB: Float) = Unit
        override fun onBufferReceived(buffer: ByteArray?) = Unit
        override fun onEndOfSpeech() = Unit

        override fun onError(error: Int) {
            when (error) {
                SpeechRecognizer.ERROR_CLIENT,
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    emit(SpeechEvent.RecoverableError(error, errorMessage(error)))
                    scheduleRestart(nextBackoff())
                }

                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    // Very common; just restart with a tiny gap.
                    emit(SpeechEvent.RecoverableError(error, errorMessage(error)))
                    errorBackoffMs = INITIAL_BACKOFF_MS
                    scheduleRestart(RESTART_BACKOFF_MS)
                }

                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                SpeechRecognizer.ERROR_SERVER,
                SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> {
                    emit(SpeechEvent.RecoverableError(error, errorMessage(error)))
                    scheduleRestart(nextBackoff())
                }

                SpeechRecognizer.ERROR_AUDIO -> {
                    emit(SpeechEvent.RecoverableError(error, errorMessage(error)))
                    // Rebuild the recognizer — the audio pipeline is in a bad state.
                    destroyRecognizer()
                    if (isActive && !isPaused) {
                        ensureRecognizer()
                        scheduleRestart(nextBackoff())
                    }
                }

                else -> {
                    emit(SpeechEvent.RecoverableError(error, errorMessage(error)))
                    scheduleRestart(nextBackoff())
                }
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val hypothesis = firstText(partialResults) ?: return
            emit(SpeechEvent.Partial(hypothesis))
        }

        override fun onResults(results: Bundle?) {
            val text = firstText(results).orEmpty()
            if (text.isNotBlank()) {
                emit(SpeechEvent.FinalResult(text))
                val chant = activeChant
                if (chant != null) {
                    val hits = ChantNormalizer.countOccurrences(text, chant.allPhrases)
                    if (hits > 0) {
                        sessionCount += hits
                        emit(SpeechEvent.Counted(increment = hits, totalInSession = sessionCount))
                    }
                }
            }
            errorBackoffMs = INITIAL_BACKOFF_MS
            scheduleRestart(RESTART_BACKOFF_MS)
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun firstText(bundle: Bundle?): String? =
        bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()

    private fun nextBackoff(): Long {
        val current = errorBackoffMs
        errorBackoffMs = (errorBackoffMs * 2).coerceAtMost(MAX_BACKOFF_MS)
        return current
    }

    private fun errorMessage(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
        SpeechRecognizer.ERROR_CLIENT -> "Recognizer client error"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
        SpeechRecognizer.ERROR_NETWORK -> "Network error"
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
        SpeechRecognizer.ERROR_NO_MATCH -> "No match"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Recognizer busy"
        SpeechRecognizer.ERROR_SERVER -> "Server error"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Speech timeout"
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "Language not supported"
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "Language unavailable"
        else -> "Unknown error ($code)"
    }

    enum class RecognitionState { IDLE, LISTENING, PAUSED, ERROR }

    companion object {
        const val FATAL_UNAVAILABLE = -1

        private const val INITIAL_BACKOFF_MS = 200L
        private const val MAX_BACKOFF_MS = 3_000L
        private const val RESTART_BACKOFF_MS = 100L

        private const val MIN_SPEECH_LENGTH_MS = 250L
        private const val SILENCE_LENGTH_MS = 750L

        private val RESTART_TOKEN = Any()
    }
}
