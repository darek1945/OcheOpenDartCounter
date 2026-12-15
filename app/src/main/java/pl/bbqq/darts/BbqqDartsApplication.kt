package pl.bbqq.darts

import android.app.Application
import pl.bbqq.darts.data.local.DartsDatabase
import pl.bbqq.darts.data.repository.CallerMode
import pl.bbqq.darts.data.repository.DartsRepository
import pl.bbqq.darts.data.repository.SettingsRepository
import pl.bbqq.darts.domain.caller.AndroidTtsScoreCaller
import pl.bbqq.darts.domain.caller.NoOpScoreCaller
import pl.bbqq.darts.domain.caller.ScoreCaller
import pl.bbqq.darts.domain.caller.VoicePackScoreCaller
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(private val application: Application) {
    val database: DartsDatabase by lazy { DartsDatabase.getInstance(application) }
    val repository: DartsRepository by lazy { DartsRepository(database) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(application) }

    private var ttsCaller: AndroidTtsScoreCaller? = null
    private val voicePackCaller: VoicePackScoreCaller by lazy {
        VoicePackScoreCaller(application, packId = "tournament_george", displayName = "Tournament Caller (George)")
    }
    private val noOpCaller = NoOpScoreCaller()

    fun currentCaller(): ScoreCaller {
        return when (settingsRepository.settings.value.callerMode) {
            CallerMode.OFF -> noOpCaller
            CallerMode.VOICE_PACK_GEORGE -> voicePackCaller
            CallerMode.ANDROID_TTS -> {
                if (ttsCaller == null) {
                    ttsCaller = AndroidTtsScoreCaller(application)
                }
                ttsCaller!!
            }
        }
    }

    fun release() {
        ttsCaller?.release()
        ttsCaller = null
        voicePackCaller.release()
    }
}

class BbqqDartsApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.ensureDefaultPlayers()
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        container.release()
    }
}
