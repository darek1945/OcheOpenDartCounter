package pl.bbqq.darts.domain.caller

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Ready-to-use Android TextToSpeech caller (off by default in Settings).
 * Future custom voice packs (e.g., recorded MP3/WAV caller audio) can implement
 * [ScoreCaller] with SoundPool/ExoPlayer alongside this class.
 */
class AndroidTtsScoreCaller(context: Context) : ScoreCaller {
    override val id: String = "android_tts"
    override val displayName: String = "System Voice (TTS)"

    @Volatile
    private var ready = false

    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.UK
                tts?.setSpeechRate(0.95f)
                ready = true
            }
        }
    }

    override fun announce(event: CallerEvent) {
        if (!ready) return
        val engine = tts ?: return
        val phrase = when (event) {
            is CallerEvent.GameOn -> "Game on!"
            is CallerEvent.Bust -> "No score."
            is CallerEvent.ScoreEntered -> when (event.score) {
                180 -> "One hundred and eighty!"
                0 -> "No score."
                else -> event.score.toString()
            }
            is CallerEvent.CheckoutRequired -> "${event.playerName}, you require ${event.remaining}."
            is CallerEvent.LegWon -> "Game shot, and the leg, ${event.playerName}!"
            is CallerEvent.SetWon -> "Game shot, and the set, ${event.playerName}!"
            is CallerEvent.MatchWon -> "Game shot, and the match, ${event.playerName}!"
        }
        engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "bbqq_darts_${System.nanoTime()}")
    }

    override fun release() {
        ready = false
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
