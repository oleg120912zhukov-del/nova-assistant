package app.nova

import android.app.Application
import app.nova.core.agent.AgentEngine
import app.nova.core.assets.AssetManager
import app.nova.core.assets.AssetStateStore
import app.nova.core.keys.CloudKeyRepository
import app.nova.core.keys.KeyStoreManager
import app.nova.core.scenarios.ScenarioEngine
import app.nova.core.scenarios.ScenarioRepository
import app.nova.core.voiceid.VoiceIdEngine
import app.nova.core.voiceid.VoiceIdSettingsStore

class NovaApp : Application() {

    lateinit var keyRepository: CloudKeyRepository
        private set

    lateinit var assetManager: AssetManager
        private set

    lateinit var scenarioRepository: ScenarioRepository
        private set

    lateinit var scenarioEngine: ScenarioEngine
        private set

    lateinit var voiceIdSettingsStore: VoiceIdSettingsStore
        private set

    lateinit var voiceIdEngine: VoiceIdEngine
        private set

    lateinit var agentEngine: AgentEngine
        private set

    override fun onCreate() {
        super.onCreate()

        val keyStore = KeyStoreManager(this)
        keyRepository = CloudKeyRepository(keyStore)

        val stateStore = AssetStateStore(this)
        assetManager = AssetManager(this, stateStore)

        scenarioRepository = ScenarioRepository(this)
        scenarioEngine = ScenarioEngine(this, scenarioRepository)

        voiceIdSettingsStore = VoiceIdSettingsStore(this)
        voiceIdEngine = VoiceIdEngine(this, voiceIdSettingsStore, assetManager)

        agentEngine = AgentEngine(this)
    }
}