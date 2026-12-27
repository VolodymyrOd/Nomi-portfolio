package com.nomi.app.core.speech

import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import android.speech.tts.TextToSpeech
import com.nomi.app.core.common.KmpLogger
import java.util.Locale

class AndroidTextToSpeechService(context: Context) : TextToSpeechService {

    /** applicationContext: this is a Koin single and outlives every Activity. */
    private val appContext = context.applicationContext

    /**
     * Every engine interaction is confined to this thread. setLanguage is a synchronous
     * binder call into the engine process (it checks voice-data availability) and can
     * stall for hundreds of milliseconds — running it on Main froze the navigation
     * transition into the study screen, which warms the engine up as it opens. Posting
     * keeps the public API fire-and-forget and, as a bonus, makes every state field
     * thread-confined instead of racing the init callback.
     */
    private val thread = HandlerThread("nomi-tts").apply { start() }
    private val handler = Handler(thread.looper)

    // Nullable rather than val: the OnInitListener lambda is captured by the TextToSpeech
    // constructor, so it can in principle observe this field before the assignment
    // completes. The engine binds over bindService and always posts the callback later in
    // practice — the null check just makes that a skipped flush instead of an NPE.
    private var engine: TextToSpeech? = null

    private var isReady = false
    private var isDead = false

    /**
     * The one utterance requested before init finished. Deliberately a single slot rather
     * than a queue: [speak] is QUEUE_FLUSH, so a burst of taps during init must play the
     * last word only — exactly what it would do had init already completed.
     */
    private var pending: Utterance? = null

    /**
     * The tag last applied via setLanguage, so the binder call is skipped whenever the
     * language hasn't changed — which in a study session is every tap but the first.
     */
    private var appliedTag: String? = null

    /** Language requested by [warmUp] before init finished; applied from [onInit]. */
    private var warmTag: String? = null

    init {
        // Constructed on the TTS thread too: the constructor resolves the default engine
        // from package metadata (disk I/O) before binding. The init callback may arrive
        // on any thread, so it re-posts onto the confinement thread.
        handler.post {
            engine = TextToSpeech(appContext) { status -> handler.post { onInit(status) } }
        }
    }

    private fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            // No engine installed, or it failed to bind. Nothing here is recoverable.
            isDead = true
            pending = null
            warmTag = null
            KmpLogger.d(TAG, "TextToSpeech init failed: status=$status")
            return
        }
        isReady = true
        val queued = pending
        pending = null
        if (queued != null) {
            speakNow(queued)
        } else {
            warmTag?.let { applyLanguage(it) }
        }
        warmTag = null
    }

    override fun warmUp(languageCode: String) {
        handler.post {
            if (isDead) return@post
            if (!isReady) {
                warmTag = languageCode
                return@post
            }
            applyLanguage(languageCode)
        }
    }

    override fun speak(text: String, languageCode: String) {
        if (text.isBlank()) return
        handler.post {
            if (isDead) return@post
            val utterance = Utterance(text, languageCode)
            if (!isReady) {
                pending = utterance
                return@post
            }
            speakNow(utterance)
        }
    }

    private fun speakNow(utterance: Utterance) {
        if (!applyLanguage(utterance.languageCode)) return
        engine?.speak(utterance.text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
    }

    private fun applyLanguage(tag: String): Boolean {
        if (tag == appliedTag) return true
        val tts = engine ?: return false
        // forLanguageTag is lenient and never throws; an unmappable tag just yields a
        // Locale the engine rejects below. Both paths land in the same no-op.
        val result = tts.setLanguage(Locale.forLanguageTag(tag))
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            // Not cached: the user may install the voice data mid-session.
            KmpLogger.d(TAG, "No voice data for $tag (result=$result)")
            return false
        }
        appliedTag = tag
        return true
    }

    override fun stop() {
        handler.post {
            // Clearing pending matters: without it, tapping the speaker and immediately
            // navigating away would let the init callback fire the word on the next screen.
            pending = null
            engine?.stop()
        }
    }

    override fun shutdown() {
        handler.post {
            isDead = true
            pending = null
            warmTag = null
            appliedTag = null
            engine?.stop()
            engine?.shutdown()
            engine = null
        }
        // Runs the shutdown just posted, then lets the thread exit; anything posted
        // after this point is dropped, matching the "unusable afterwards" contract.
        thread.quitSafely()
    }

    private data class Utterance(val text: String, val languageCode: String)

    private companion object {
        const val TAG = "TextToSpeechService"

        /** Single id: we never track per-utterance progress, only flush-and-replace. */
        const val UTTERANCE_ID = "nomi-word"
    }
}
