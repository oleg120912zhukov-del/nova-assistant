package app.nova

import android.app.Application
import app.nova.core.agent.AgentEngine
import app.nova.core.assets.AssetManager
import app.nova.core.assets.AssetStateStore
import app.nova.core.character.CharacterSettingsStore
import app.nova.core.keys.CloudKeyRepository
import app.nova.core.keys.KeyStoreManager
import app.nova.core.live.LiveSession
import app.nova.core.llm.DialogueEngine
import app.nova.core.llm.LlmService
import app.nova.core.memory.MemoryRepository
import app.nova.core.scenarios.ScenarioEngine
import app.nova.core.scenarios.ScenarioRepository
import app.nova.core.voice.AsrEngine
import app.nova.core.voice.TtsEngine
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

    lateinit var characterSettingsStore: CharacterSettingsStore
        private set

    lateinit var memoryRepository: MemoryRepository
        private set

    lateinit var liveSession: LiveSession
        private set

    lateinit var dialogueEngine: DialogueEngine
        private set

    lateinit var asrEngine: AsrEngine
        private set

    lateinit var ttsEngine: TtsEngine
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

        characterSettingsStore = CharacterSettingsStore(this)
        memoryRepository = MemoryRepository(this)
        liveSession = LiveSession()

        val llm = LlmService(keyRepository)
        dialogueEngine = DialogueEngine(llm, characterSettingsStore, memoryRepository)

        asrEngine = AsrEngine(this)
        ttsEngine = TtsEngine(this)
    }
}