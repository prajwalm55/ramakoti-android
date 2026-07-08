package com.ramakoti.app.data.speech

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.MainThread
import androidx.core.content.getSystemService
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
 * Android's `SpeechRecognizer` is a one-shot API: it returns exactly one
 * result (or error) and then stops. To provide continuous listening we
 * automatically restart it after every result / recoverable error, with
 * exponential backoff on hard failures.
 *
 * ### Counting (accuracy fix)
 * Earlier versions of this class only counted on final results. That caused
 * missed chants whenever a chant sequence spanned the ~150 ms gap between
 * `onResults` and the next `startListening`. This version counts from *both*
 * partial and final results, guarded by a per-segment water-mark
 * ([segmentHitsCounted]) so within one recognition segment we never
 * double-count. The water-mark is reset every time a fresh recognition
 * segment begins ([resetSegmentCounter]).
 *
 * ### Beep suppression
 * `SpeechRecognizer` plays a "beep" at the start and end of every recognition
 * segment. Because we restart continuously, these beeps fire many times per
 * minute at unpredictable moments. We suppress them by muting the audio
 * streams typically used for system UI sounds while a session is active, and
 * restore them on `stop()`. See [muteBeepStreams] / [restoreBeepStreams].
 */
@Singleton
class SpeechRecognitionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager: AudioManager? = context.getSystemService()

    private var recognizer: SpeechRecognizer? = null
    private var activeChant: Chant? = null

    /** Cumulative chants counted in the current user-facing session. */
    private var sessionCount: Int = 0

    /**
     * Water-mark of chants already emitted for the *current recognition
     * segment*. Reset at the start of each `startListening` call. Because
     * partial results are cumulative within a segment, taking `hits -
     * segmentHitsCounted` gives us the delta since the previous partial.
     */
    private var segmentHitsCounted: Int = 0

    /**
     * Word-match ratio threshold used by the fuzzy matcher.
     *
     *  * `null` — exact word-boundary matching (strictest, no false positives).
     *  * `0.5` — at least 50 % of phrase words must fuzzy-match. Default for
     *    the "lenient mode" preference; recommended for elderly devotees.
     */
    @Volatile private var fuzzyWordRatio: Double? = 0.5

    /** Update the fuzzy matching threshold from the UI / preferences. */
    fun setFuzzyWordRatio(ratio: Double?) {
        fuzzyWordRatio = ratio?.coerceIn(0.0, 1.0)?.takeIf { it > 0.0 }
    }

    private var errorBackoffMs: Long = INITIAL_BACKOFF_MS
    private var isActive: Boolean = false
    private var isPaused: Boolean = false
    private val supportsOnDevice: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    // Beep suppression bookkeeping.
    private var beepsMuted: Boolean = false
    private var streamsMutedThisSession: IntArray = IntArray(0)
    private val allBeepStreams = intArrayOf(
        AudioManager.STREAM_SYSTEM,
        AudioManager.STREAM_NOTIFICATION,
        AudioManager.STREAM_MUSIC,
        AudioManager.STREAM_RING,
        AudioManager.STREAM_DTMF
    )

    private val _state = MutableStateFlow(RecognitionState.IDLE)
    val state: StateFlow<RecognitionState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<SpeechEvent>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<SpeechEvent> = _events.asSharedFlow()

    fun isRecognitionAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    val currentSessionCount: Int get() = sessionCount

    fun start(chant: Chant) = runOnMain {
        if (!isRecognitionAvailable()) {
            emit(SpeechEvent.FatalError(FATAL_UNAVAILABLE, "SpeechRecognizer not available"))
            _state.value = RecognitionState.ERROR
            return@runOnMain
        }
        val wasRunning = isActive && !isPaused
        activeChant = chant
        if (!isActive) sessionCount = 0
        isActive = true
        isPaused = false
        errorBackoffMs = INITIAL_BACKOFF_MS
        muteBeepStreams()
        ensureRecognizer()
        if (wasRunning) {
            // Mid-session restart (e.g., user changed chants). Cancel the
            // in-flight recognition first so `startListening` below doesn't
            // race with a still-active segment and produce ERROR_RECOGNIZER_BUSY.
            cancelRecognizer()
        }
        startInternal()
    }

    fun pause() = runOnMain {
        if (!isActive || isPaused) return@runOnMain
        isPaused = true
        cancelRecognizer()
        _state.value = RecognitionState.PAUSED
        emit(SpeechEvent.Paused)
        // Beep suppression stays active on pause — the user may resume within
        // seconds and we don't want a mute-unmute flicker.
    }

    fun resume() = runOnMain {
        if (activeChant == null) return@runOnMain
        if (!isPaused) return@runOnMain
        isPaused = false
        errorBackoffMs = INITIAL_BACKOFF_MS
        muteBeepStreams()
        ensureRecognizer()
        startInternal()
        _state.value = RecognitionState.LISTENING
        emit(SpeechEvent.Listening)
    }

    fun stop(): Int {
        val finalCount = sessionCount
        runOnMain {
            isActive = false
            isPaused = false
            cancelRecognizer()
            destroyRecognizer()
            restoreBeepStreams()
            _state.value = RecognitionState.IDLE
            emit(SpeechEvent.Stopped)
        }
        return finalCount
    }

    fun resetSessionCount() = runOnMain {
        sessionCount = 0
        segmentHitsCounted = 0
        emit(SpeechEvent.Counted(increment = 0, totalInSession = 0))
    }

    /** Manually feed text into the counter (used by unit tests). */
    internal fun countIn(text: String) {
        applyRecognizedText(text)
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
        // Fresh recognition segment — reset the segment-scoped water-mark so
        // partial-result counting starts from zero for this segment.
        resetSegmentCounter()

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsOnDevice) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            // Keep each recognition segment alive for as long as the platform
            // permits — this dramatically reduces the number of start/end
            // beeps (from ~40 per minute down to a handful) and closes the
            // "counting gap" between segments.
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, MIN_SPEECH_LENGTH_MS)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, SILENCE_LENGTH_MS)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, POSSIBLY_SILENCE_LENGTH_MS)
        }
        runCatching { r.startListening(intent) }
            .onFailure { throwable ->
                emit(SpeechEvent.RecoverableError(SpeechRecognizer.ERROR_CLIENT, throwable.message.orEmpty()))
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

    private fun resetSegmentCounter() {
        segmentHitsCounted = 0
    }

    /**
     * Compute how many chants exist in the (cumulative) recognised [text] for
     * the current segment. If that number is greater than what we've already
     * counted for this segment, emit the delta and bump [sessionCount].
     */
    private fun applyRecognizedText(text: String) {
        val chant = activeChant ?: return
        if (text.isBlank()) return
        val hits = ChantNormalizer.countOccurrences(
            haystack = text,
            phrases = chant.allPhrases,
            fuzzyWordRatio = fuzzyWordRatio
        )
        if (hits > segmentHitsCounted) {
            val delta = hits - segmentHitsCounted
            segmentHitsCounted = hits
            sessionCount += delta
            emit(SpeechEvent.Counted(increment = delta, totalInSession = sessionCount))
        }
    }

    // -------- audio-stream mute helpers -------------------------------------

    /**
     * Mute the audio streams that Android's [SpeechRecognizer] uses to play
     * start / end beeps.
     *
     * If music is actively playing on `STREAM_MUSIC` (e.g. the user is
     * listening to a bhajan or podcast), we deliberately skip that stream —
     * silencing the user's own audio would be worse than the occasional beep.
     * Every other beep-carrying stream (system, notification, ring, DTMF) is
     * still muted, which covers the beep on nearly every OEM.
     *
     * We record the exact streams we muted so [restoreBeepStreams] only
     * un-mutes the ones we touched.
     */
    private fun muteBeepStreams() {
        val am = audioManager ?: return
        if (beepsMuted) return
        val musicActive = runCatching { am.isMusicActive }.getOrDefault(false)
        val effective = if (musicActive) {
            allBeepStreams.filter { it != AudioManager.STREAM_MUSIC }.toIntArray()
        } else {
            allBeepStreams
        }
        effective.forEach { stream ->
            runCatching { am.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, 0) }
        }
        streamsMutedThisSession = effective
        persistMutedStreams(effective)
        beepsMuted = true
    }

    private fun restoreBeepStreams() {
        val am = audioManager ?: return
        if (!beepsMuted) return
        streamsMutedThisSession.forEach { stream ->
            runCatching { am.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, 0) }
        }
        streamsMutedThisSession = IntArray(0)
        clearMutedStreamsFlag()
        beepsMuted = false
    }

    /**
     * Process-start recovery: if the previous run crashed while beep streams
     * were muted by us, un-mute exactly the streams we recorded in the
     * "muted-by-recognizer" flag. Streams the user has muted themselves are
     * left untouched.
     */
    fun ensureBeepStreamsRestored() {
        val am = audioManager ?: return
        val prefs = context.getSharedPreferences(BEEP_STATE_PREFS, Context.MODE_PRIVATE)
        val mutedRaw = prefs.getString(BEEP_STATE_KEY, null) ?: return
        val streams = mutedRaw.split(',').mapNotNull { it.toIntOrNull() }
        streams.forEach { stream ->
            runCatching { am.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, 0) }
        }
        prefs.edit().remove(BEEP_STATE_KEY).apply()
    }

    private fun persistMutedStreams(streams: IntArray) {
        val prefs = context.getSharedPreferences(BEEP_STATE_PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(BEEP_STATE_KEY, streams.joinToString(","))
            .apply()
    }

    private fun clearMutedStreamsFlag() {
        val prefs = context.getSharedPreferences(BEEP_STATE_PREFS, Context.MODE_PRIVATE)
        prefs.edit().remove(BEEP_STATE_KEY).apply()
    }

    // -------- recognition listener -----------------------------------------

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
            val text = firstText(partialResults).orEmpty()
            if (text.isBlank()) return
            emit(SpeechEvent.Partial(text))
            // Real-time counting: increments as soon as any partial hypothesis
            // contains an additional chant. The water-mark prevents duplicates
            // if a later partial or the final result repeats the same text.
            applyRecognizedText(text)
        }

        override fun onResults(results: Bundle?) {
            val text = firstText(results).orEmpty()
            if (text.isNotBlank()) {
                emit(SpeechEvent.FinalResult(text))
                applyRecognizedText(text)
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
        private const val RESTART_BACKOFF_MS = 80L

        // Keep segments alive as long as possible so beeps + counting-gaps are
        // rare. Android caps these on some devices, but larger requested values
        // are simply clamped.
        private const val MIN_SPEECH_LENGTH_MS = 30_000L
        private const val SILENCE_LENGTH_MS = 6_000L
        private const val POSSIBLY_SILENCE_LENGTH_MS = 4_000L

        private val RESTART_TOKEN = Any()

        private const val BEEP_STATE_PREFS = "ramakoti_beep_state"
        private const val BEEP_STATE_KEY = "muted_streams"
    }
}
