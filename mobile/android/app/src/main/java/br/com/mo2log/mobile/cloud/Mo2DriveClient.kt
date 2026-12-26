package br.com.mo2log.mobile.cloud

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class Mo2RemoteFile(val id: String, val revision: String, val fingerprint: String)

data class Mo2CloudUser(val name: String, val email: String)

class Mo2DriveException(val status: Int, val reason: String) : IOException("Drive respondeu $status $reason") {
    val needsNewToken: Boolean get() = status == 401
}

/** Onde os dados ficam guardados. Todas as chamadas bloqueiam e devem rodar fora da thread principal. */
interface Mo2CloudStore {
    fun user(token: String): Mo2CloudUser
    fun find(token: String): Mo2RemoteFile?
    fun download(token: String, file: Mo2RemoteFile): String
    fun upload(token: String, current: Mo2RemoteFile?, content: String, fingerprint: String): Mo2RemoteFile
}

/** Um unico arquivo na pasta do app no Drive da pessoa, invisivel para os outros apps. */
class Mo2DriveClient : Mo2CloudStore {
    override fun user(token: String): Mo2CloudUser {
        val user = JSONObject(request("GET", "$API/about?fields=user(displayName,emailAddress)", token)).getJSONObject("user")
        return Mo2CloudUser(user.optString("displayName"), user.optString("emailAddress"))
    }

    override fun find(token: String): Mo2RemoteFile? {
        val query = encode("name = '$FILE_NAME' and trashed = false")
        val url = "$API/files?spaces=appDataFolder&orderBy=${encode("modifiedTime desc")}&pageSize=1" +
            "&q=$query&fields=${encode("files($FIELDS)")}"
        return JSONObject(request("GET", url, token)).getJSONArray("files").optJSONObject(0)?.let(::parse)
    }

    override fun download(token: String, file: Mo2RemoteFile): String =
        request("GET", "$API/files/${file.id}?alt=media", token)

    override fun upload(token: String, current: Mo2RemoteFile?, content: String, fingerprint: String): Mo2RemoteFile {
        val metadata = JSONObject().put("appProperties", JSONObject().put(FINGERPRINT, fingerprint))
        if (current == null) metadata.put("name", FILE_NAME).put("parents", org.json.JSONArray().put("appDataFolder"))
        val boundary = "mo2log-" + UUID.randomUUID()
        val body = buildString {
            append("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$metadata\r\n")
            append("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$content\r\n--$boundary--\r\n")
        }
        val target = if (current == null) "$UPLOAD/files" else "$UPLOAD/files/${current.id}"
        val response = request(
            if (current == null) "POST" else "PATCH",
            "$target?uploadType=multipart&fields=${encode(FIELDS)}",
            token,
            body,
            "multipart/related; boundary=$boundary",
        )
        return parse(JSONObject(response))
    }

    private fun parse(item: JSONObject) = Mo2RemoteFile(
        id = item.getString("id"),
        revision = item.optString("headRevisionId").ifBlank { item.optString("md5Checksum") },
        fingerprint = item.optJSONObject("appProperties")?.optString(FINGERPRINT).orEmpty(),
    )

    private fun request(method: String, url: String, token: String, body: String? = null, type: String? = null): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                val bytes = body.toByteArray(Charsets.UTF_8)
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", type)
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { it.write(bytes) }
            }
            val status = connection.responseCode
            if (status in 200..299) return connection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
            val error = connection.errorStream?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
            throw Mo2DriveException(status, reasonOf(error))
        } finally {
            connection.disconnect()
        }
    }

    private fun reasonOf(error: String): String = runCatching {
        JSONObject(error).getJSONObject("error").getJSONArray("errors").getJSONObject(0).optString("reason")
    }.getOrDefault("")

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private companion object {
        const val API = "https://www.googleapis.com/drive/v3"
        const val UPLOAD = "https://www.googleapis.com/upload/drive/v3"
        const val FILE_NAME = "mo2log-dados.json"
        const val FINGERPRINT = "fingerprint"
        const val FIELDS = "id,headRevisionId,md5Checksum,appProperties"
    }
}
