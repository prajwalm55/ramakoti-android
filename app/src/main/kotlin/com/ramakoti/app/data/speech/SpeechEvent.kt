package com.ramakoti.app.data.speech

/**
 * Sealed hierarchy describing one-shot events emitted by the speech pipeline.
 *
 * The manager exposes a hot [kotlinx.coroutines.flow.SharedFlow] of these events
 * so higher layers can react to counting, errors, and lifecycle without
 * touching the platform recognizer.
 */
sealed interface SpeechEvent {
    /** Recognizer is ready and actively listening. */
    data object Listening : SpeechEvent

    /** Recognizer is temporarily paused (user-initiated or between restarts). */
    data object Paused : SpeechEvent

    /** Recognizer is fully stopped. */
    data object Stopped : SpeechEvent

    /** A partial (interim) hypothesis was received. */
    data class Partial(val text: String) : SpeechEvent

    /** A finalised hypothesis was received. */
    data class FinalResult(val text: String) : SpeechEvent

    /**
     * The active chant was detected [increment] additional times.
     *
     * Emitted after each recognizer result so UIs can update in real time
     * while sessions are running.
     */
    data class Counted(val increment: Int, val totalInSession: Int) : SpeechEvent

    /** Non-fatal recognition error (recovery is automatic). */
    data class RecoverableError(val code: Int, val message: String) : SpeechEvent

    /** Fatal recognition failure (recognizer stopped). */
    data class FatalError(val code: Int, val message: String) : SpeechEvent
}
