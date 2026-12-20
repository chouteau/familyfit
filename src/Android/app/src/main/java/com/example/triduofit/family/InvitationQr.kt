package com.example.triduofit.family

import java.net.URI
import java.net.URLDecoder

internal class InvitationQr private constructor(val server: String, val code: String) {
    companion object {
        private val invitationCode = Regex("[A-HJ-NP-Z2-9]{10}")

        fun parse(text: String): InvitationQr? {
            if (text.length !in 1..2048) return null
            return try {
                val uri = URI(text)
                // The web and iOS clients still share the familyfit://enroll format.
                if (uri.scheme != "familyfit" && uri.scheme != "heavyfit") return null
                if (uri.rawAuthority != "enroll" || uri.rawPath != "" || uri.rawFragment != null) return null
                val fields = uri.rawQuery?.split('&') ?: return null
                if (fields.size != 2) return null
                val params = fields.associate { it.substringBefore('=') to it.substringAfter('=', "") }
                val code = params["code"]?.takeIf(invitationCode::matches) ?: return null
                val address = URLDecoder.decode(params["server"] ?: return null, "UTF-8")
                if (address != address.trim()) return null
                InvitationQr(serverOrigin(address), code)
            } catch (_: java.net.URISyntaxException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }
}
