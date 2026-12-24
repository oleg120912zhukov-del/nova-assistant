package app.nova

import android.app.Application
import app.nova.core.keys.CloudKeyRepository
import app.nova.core.keys.KeyStoreManager

class NovaApp : Application() {

    lateinit var keyRepository: CloudKeyRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val keyStore = KeyStoreManager(this)
        keyRepository = CloudKeyRepository(keyStore)
    }
}