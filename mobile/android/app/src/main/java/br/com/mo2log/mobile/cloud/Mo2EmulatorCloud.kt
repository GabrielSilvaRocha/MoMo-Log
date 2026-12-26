package br.com.mo2log.mobile.cloud

import android.content.Context
import android.content.Intent
import android.os.Build
import br.com.mo2log.mobile.BuildConfig
import java.io.File
import java.io.IOException

/**
 * Drive de mentira para conferir as telas no emulador, que nao tem conta Google.
 * So liga em build debug, dentro do emulador, com `--ez cloud_fake true`; `cloud_offline` simula falta de internet.
 */
class Mo2EmulatorCloud private constructor(context: Context, private val offline: Boolean) : Mo2CloudStore, Mo2TokenSource {
    private val file = File(context.filesDir, "fake-drive.json")
    private val stamp = File(context.filesDir, "fake-drive.fingerprint")

    override fun user(token: String) = Mo2CloudUser("Teste Emulador", ACCOUNT)

    override fun find(token: String): Mo2RemoteFile? {
        if (offline) throw IOException("sem internet")
        return if (file.exists()) Mo2RemoteFile("fake", file.lastModified().toString(), stamp.readText()) else null
    }

    override fun download(token: String, file: Mo2RemoteFile): String = this.file.readText()

    override fun upload(token: String, current: Mo2RemoteFile?, content: String, fingerprint: String): Mo2RemoteFile {
        file.writeText(content)
        stamp.writeText(fingerprint)
        return find(token)!!
    }

    override fun token(account: String, onResult: (Mo2TokenResult) -> Unit) = onResult(Mo2TokenResult.Ok("fake"))
    override fun discard(token: String) = Unit

    companion object {
        const val ACCOUNT = "emulador@example.com"

        fun from(context: Context, intent: Intent): Mo2EmulatorCloud? =
            if (BuildConfig.DEBUG && Build.HARDWARE in setOf("ranchu", "goldfish") && intent.getBooleanExtra("cloud_fake", false)) {
                Mo2EmulatorCloud(context, intent.getBooleanExtra("cloud_offline", false))
            } else {
                null
            }
    }
}
