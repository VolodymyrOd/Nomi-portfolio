package com.nomi.app.core.speech

/**
 * Speaks a single word in a given language.
 *
 * Fire-and-forget: a new [speak] replaces whatever is currently playing, because a
 * learner tapping card after card wants the latest word, not a queue of old ones.
 *
 * A missing engine, missing voice data or an unsupported language is a silent no-op —
 * the caller has nothing useful to do about any of them.
 *
 * Bound per-platform in the platform module as a `single`: the underlying engines are
 * expensive to construct and cheap to keep.
 */
interface TextToSpeechService {

    /**
     * Pre-resolves engine resources for [languageCode] (a BCP-47 tag) so the first
     * [speak] plays without the engine's cold-start cost. Cheap and idempotent; call it
     * when a study session starts, once per language the session will speak.
     */
    fun warmUp(languageCode: String)

    /** Speaks [text] using the voice for [languageCode], a BCP-47 tag (see [ttsTag]). */
    fun speak(text: String, languageCode: String)

    /** Halts the current utterance and drops any not-yet-started one. */
    fun stop()

    /** Releases the platform engine. The instance is unusable afterwards. */
    fun shutdown()
}
