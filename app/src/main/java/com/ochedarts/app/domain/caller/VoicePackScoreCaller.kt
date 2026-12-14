package com.ochedarts.app.domain.caller

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import java.util.Locale

/**
 * Plays pre-recorded emotional tournament caller clips from `assets/voice_packs/<packId>/`.
 * Uses uncompressed `.ogg` (Opus) assets via AssetFileDescriptor for instant, crisp offline playback.
 */
class VoicePackScoreCaller(
    private val context: Context,
    private val packId: String = "tournament_george",
    override val displayName: String = "Tournament Caller"
) : ScoreCaller {

    override val id: String = "voice_pack_$packId"

    private val lock = Any()
    private var mediaPlayer: MediaPlayer? = null

    private val audioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    override fun announce(event: CallerEvent) {
        val fileName = when (event) {
            is CallerEvent.GameOn -> "game_on.ogg"
            is CallerEvent.Bust -> "bust.ogg"
            is CallerEvent.ScoreEntered -> {
                val clamped = event.score.coerceIn(0, 180)
                String.format(Locale.US, "%03d.ogg", clamped)
            }
            is CallerEvent.LegWon -> "leg_won.ogg"
            is CallerEvent.SetWon -> "set_won.ogg"
            is CallerEvent.MatchWon -> "match_won.ogg"
            is CallerEvent.CheckoutRequired -> return
        }
        playAsset("voice_packs/$packId/$fileName")
    }

    private fun playAsset(assetPath: String) {
        synchronized(lock) {
            stopCurrentLocked()
            try {
                val afd = context.assets.openFd(assetPath)
                val player = MediaPlayer().apply {
                    setAudioAttributes(audioAttributes)
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    setOnCompletionListener { mp ->
                        synchronized(lock) {
                            if (mediaPlayer === mp) {
                                mediaPlayer = null
                            }
                            runCatching { mp.release() }
                        }
                    }
                    setOnErrorListener { mp, what, extra ->
                        Log.w(TAG, "MediaPlayer error ($what/$extra) on $assetPath")
                        synchronized(lock) {
                            if (mediaPlayer === mp) {
                                mediaPlayer = null
                            }
                            runCatching { mp.release() }
                        }
                        true
                    }
                    prepare()
                    start()
                }
                mediaPlayer = player
            } catch (e: Exception) {
                Log.w(TAG, "Unable to play voice asset: $assetPath", e)
            }
        }
    }

    private fun stopCurrentLocked() {
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
            mediaPlayer = null
        }
    }

    override fun release() {
        synchronized(lock) {
            stopCurrentLocked()
        }
    }

    companion object {
        private const val TAG = "VoicePackScoreCaller"
    }
}
