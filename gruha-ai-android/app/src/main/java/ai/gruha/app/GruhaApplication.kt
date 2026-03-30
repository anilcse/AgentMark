package ai.gruha.app

import android.app.Application
import ai.gruha.app.data.local.GruhaDatabase
import ai.gruha.app.data.remote.ApiClient

class GruhaApplication : Application() {
    val database by lazy { GruhaDatabase.get(this) }
    val api by lazy { ApiClient.create(this) }
    val container by lazy { AppContainer(this) }

    /** Absolute path to last compressed JPEG from paint capture (MVP handoff). */
    var pendingPaintImagePath: String? = null
}
