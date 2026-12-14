package com.ochedarts.app

import android.app.Application
import com.ochedarts.app.data.local.OcheDatabase
import com.ochedarts.app.data.repository.CallerMode
import com.ochedarts.app.data.repository.OcheRepository
import com.ochedarts.app.data.repository.SettingsRepository
import com.ochedarts.app.domain.caller.AndroidTtsScoreCaller
import com.ochedarts.app.domain.caller.NoOpScoreCaller
import com.ochedarts.app.domain.caller.ScoreCaller
import com.ochedarts.app.domain.caller.VoicePackScoreCaller
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(private val application: Application) {
    val database: OcheDatabase by lazy { OcheDatabase.getInstance(application) }
    val repository: OcheRepository by lazy { OcheRepository(database) }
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

class OcheApplication : Application() {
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
