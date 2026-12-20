package com.example.triduofit.family

import kotlinx.serialization.json.*
import java.io.IOException
import java.net.URI
import javax.net.ssl.HttpsURLConnection

internal fun serverOrigin(value: String): String {
    val uri = URI(value.trim())
    require(uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank() && uri.userInfo == null &&
        uri.path in listOf("", "/") && uri.query == null && uri.fragment == null && (uri.port == -1 || uri.port in 1..65535) && !uri.rawAuthority.endsWith(":"))
    return "https://" + uri.rawAuthority.lowercase()
}

internal class HttpFailure(val status: Int) : IOException()
internal data class Pairing(val server: String, val code: String, val member: String, val nickname: String)

internal class SyncApi(private val server: String) {
    private fun post(path: String, payload: String, token: String? = null): String {
        val connection = URI(serverOrigin(server) + "/api/v1/" + path).toURL().openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 10000
            connection.readTimeout = 15000
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("X-FamilyFit-Request", "1")
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            connection.outputStream.use { it.write(payload.toByteArray()) }
            if (connection.responseCode !in 200..299) throw HttpFailure(connection.responseCode)
            return connection.inputStream.bufferedReader().use { reader ->
                val buffer = CharArray(4096)
                buildString {
                    while (true) {
                        val n = reader.read(buffer)
                        if (n < 0) break
                        if (length + n > 256000) throw IOException()
                        append(buffer, 0, n)
                    }
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun JsonObject.field(name: String) = getValue(name).jsonPrimitive.content

    fun preview(code: String): Pairing {
        val body = buildJsonObject { put("code", code) }
        val reply = Json.parseToJsonElement(post("auth/invitations/preview", body.toString())).jsonObject
        val member = java.util.UUID.fromString(reply.field("memberId")).toString()
        val nickname = reply.field("nickname").also { require(it.isNotBlank() && it.length <= 40) }
        return Pairing(server, code, member, nickname)
    }

    fun enroll(pairing: Pairing, name: String): String {
        require(pairing.server == server && name.isNotBlank() && name.length <= 40)
        val body = buildJsonObject {
            put("code", pairing.code)
            put("deviceName", "Android · $name")
        }
        val reply = Json.parseToJsonElement(post("auth/enroll", body.toString())).jsonObject
        check(reply.getValue("member").jsonObject.field("id") == pairing.member)
        return reply.field("token").also { check(it.isNotBlank()) }
    }

    fun approve(code: String, token: String) {
        post("auth/browser/approve", buildJsonObject { put("code", code) }.toString(), token)
    }

    fun upload(item: OutboxEntity, member: String, token: String) {
        val reply = Json.parseToJsonElement(post("workouts", item.payload, token)).jsonObject
        check(reply.field("id") == item.id && reply.field("memberId") == member)
    }
}
