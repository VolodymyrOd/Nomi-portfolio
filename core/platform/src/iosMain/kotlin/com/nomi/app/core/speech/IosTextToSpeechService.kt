package com.nomi.app.core.speech

import com.nomi.app.core.common.KmpLogger
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryOptionDuckOthers
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.AVSpeechBoundary
import platform.AVFAudio.AVSpeechSynthesisVoice
import platform.AVFAudio.AVSpeechSynthesizer
import platform.AVFAudio.AVSpeechSynthesizerDelegateProtocol
import platform.AVFAudio.AVSpeechUtterance
import platform.AVFAudio.setActive
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSObject
import platform.darwin.dispatch_after
import platform.darwin.dispatch_async
import platform.darwin.dispatch_queue_create
import platform.darwin.dispatch_time

@OptIn(ExperimentalForeignApi::class)
class IosTextToSpeechService : TextToSpeechService {

    /**
     * Strong reference, held for the life of this (singleton) service. AVSpeechSynthesizer
     * must outlive the utterance it is speaking: if the last reference drops mid-sentence
     * ARC deallocates it and playback cuts off silently.
     */
    private val synthesizer = AVSpeechSynthesizer()

    /**
     * Also strong, and this one is load-bearing: AVSpeechSynthesizer.delegate is a *weak*
     * property. A delegate created inline at the assignment below would be collected
     * immediately, the session would never deactivate, and other apps' audio would stay
     * ducked forever.
     */
    private val delegate = SynthesizerDelegate { onUtteranceEnded(it) }

    /**
     * Serial queue owning every AVAudioSession and voice-registry call. setActive is a
     * documented blocking call (typically 50-200ms) and the first voiceWithLanguage
     * faults in the whole voice registry — on the main thread both showed up as a stutter
     * between tapping the speaker and hearing the word. All mutable state below is only
     * touched from this queue.
     */
    private val audioQueue = dispatch_queue_create("com.nomi.tts.audio", null)

    /**
     * Resolved voices per BCP-47 tag, misses included (a tag with no installed voice
     * stays a fast no-op instead of re-scanning the registry on every tap). Not
     * invalidated when the user installs a voice mid-run: the next process start —
     * or the engine's own fallback — covers that rare case.
     */
    private val voiceCache = HashMap<String, AVSpeechSynthesisVoice?>()

    private var categoryConfigured = false
    private var sessionActive = false

    /**
     * Bumped by every [speak] and every utterance end. The delayed deactivation captures
     * the value at scheduling time and only fires if nothing bumped it since, so tapping
     * through cards keeps one continuous session instead of thrashing
     * activate/deactivate (each a main-audible duck/unduck and a blocking call).
     */
    private var generation = 0L

    /**
     * The utterance currently owning the session. A flushed word's didCancel arrives
     * *after* its replacement started; comparing against this keeps that stale callback
     * from scheduling a deactivation under the word that is still speaking.
     */
    private var currentUtterance: AVSpeechUtterance? = null

    init {
        synthesizer.delegate = delegate
    }

    override fun warmUp(languageCode: String) {
        dispatch_async(audioQueue) {
            resolveVoice(languageCode)
        }
    }

    override fun speak(text: String, languageCode: String) {
        if (text.isBlank()) return
        dispatch_async(audioQueue) {
            generation++
            val voice = resolveVoice(languageCode)
            if (voice == null) {
                // No installed voice for this tag. Bail before touching the audio session
                // so we don't duck the user's music for an utterance that will never play.
                KmpLogger.d(TAG, "No AVSpeechSynthesisVoice for $languageCode")
                return@dispatch_async
            }

            configureCategoryOnce()
            if (!sessionActive) {
                AVAudioSession.sharedInstance().setActive(true, null)
                sessionActive = true
            }

            // Unconditional: stopSpeakingAtBoundary is a no-op returning false when idle,
            // which avoids depending on how Kotlin/Native exposes the ObjC isSpeaking getter.
            synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)

            val utterance = AVSpeechUtterance(string = text)
            utterance.voice = voice
            currentUtterance = utterance
            synthesizer.speakUtterance(utterance)
        }
    }

    /** Must only be called on [audioQueue]. */
    private fun resolveVoice(languageCode: String): AVSpeechSynthesisVoice? {
        // Not getOrPut: that re-runs the lookup for cached nulls, and a missing voice is
        // exactly the case that must stay cheap.
        if (voiceCache.containsKey(languageCode)) return voiceCache[languageCode]
        val voice = AVSpeechSynthesisVoice.voiceWithLanguage(languageCode)
        voiceCache[languageCode] = voice
        return voice
    }

    private fun onUtteranceEnded(utterance: AVSpeechUtterance) {
        // Delegate callbacks arrive on the main thread; hop to the queue that owns state.
        dispatch_async(audioQueue) {
            if (utterance != currentUtterance) return@dispatch_async // flushed by a newer word
            currentUtterance = null
            val endedGeneration = ++generation
            // Deactivate only after a quiet gap: a learner tapping card after card keeps
            // one session (and one duck of their music) instead of pumping it per word.
            dispatch_after(
                dispatch_time(DISPATCH_TIME_NOW, DEACTIVATE_DELAY_NANOS),
                audioQueue
            ) {
                if (generation == endedGeneration && sessionActive) {
                    deactivateSession()
                }
            }
        }
    }

    /**
     * The category is set on first speak, never at construction: grabbing the shared
     * session at app start would assert our audio policy over apps that are actually
     * playing something.
     *
     * Playback (rather than the default soloAmbient, or ambient) is what makes the word
     * audible with the Ring/Silent switch on — a learner who hears nothing gets no
     * feedback about why. duckOthers dips background music instead of stopping it.
     */
    private fun configureCategoryOnce() {
        if (categoryConfigured) return
        val session = AVAudioSession.sharedInstance()
        val ok = session.setCategory(
            category = AVAudioSessionCategoryPlayback,
            withOptions = AVAudioSessionCategoryOptionDuckOthers,
            error = null
        )
        if (!ok) KmpLogger.d(TAG, "setCategory(playback, duckOthers) failed")
        categoryConfigured = true
    }

    /** Must only be called on [audioQueue]. */
    private fun deactivateSession() {
        // notifyOthersOnDeactivation is what un-ducks the user's music.
        AVAudioSession.sharedInstance().setActive(
            active = false,
            withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation,
            error = null
        )
        sessionActive = false
    }

    override fun stop() {
        dispatch_async(audioQueue) {
            generation++
            currentUtterance = null
            synthesizer.stopSpeakingAtBoundary(AVSpeechBoundary.AVSpeechBoundaryImmediate)
            // Leaving the screen deactivates immediately — no reason to hold the duck for
            // the quiet-gap window when we know no further word is coming.
            if (sessionActive) deactivateSession()
        }
    }

    /** AVSpeechSynthesizer has no teardown; stopping and dropping the delegate is all there is. */
    override fun shutdown() {
        stop()
        synthesizer.delegate = null
    }

    private companion object {
        const val TAG = "TextToSpeechService"

        /** Quiet gap after the last word before the session (and the music duck) is released. */
        const val DEACTIVATE_DELAY_NANOS = 2_000_000_000L // 2s
    }
}

/**
 * Minimal AVSpeechSynthesizerDelegate: the only thing needed from it is "this utterance
 * ended", so the owning service can decide when to release the audio session. The ended
 * utterance is passed through so a cancelled word can be told apart from the one that
 * replaced it.
 *
 * The protocol declares six speechSynthesizer(AVSpeechSynthesizer, AVSpeechUtterance)
 * methods that differ only by ObjC selector, so they all collapse onto one Kotlin
 * signature. @ObjCSignatureOverride is what tells the compiler that overriding two of
 * them is intentional rather than a conflicting overload.
 */
@OptIn(ExperimentalForeignApi::class)
private class SynthesizerDelegate(
    private val onEnded: (AVSpeechUtterance) -> Unit
) : NSObject(), AVSpeechSynthesizerDelegateProtocol {

    @ObjCSignatureOverride
    override fun speechSynthesizer(
        synthesizer: AVSpeechSynthesizer,
        didFinishSpeechUtterance: AVSpeechUtterance
    ) = onEnded(didFinishSpeechUtterance)

    @ObjCSignatureOverride
    override fun speechSynthesizer(
        synthesizer: AVSpeechSynthesizer,
        didCancelSpeechUtterance: AVSpeechUtterance
    ) = onEnded(didCancelSpeechUtterance)
}
