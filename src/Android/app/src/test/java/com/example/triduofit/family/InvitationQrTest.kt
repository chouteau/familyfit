package com.example.triduofit.family

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import org.junit.Assert.*
import org.junit.Test

class InvitationQrTest {
    private val payload = "familyfit://enroll?code=ABCD23456Z&server=https%3A%2F%2FSPORT.example.org%3A7065"

    @Test fun siteInvitationRoundTrip() {
        val image = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 400, 400)
        val pixels = IntArray(400 * 400) { if (image[it % 400, it / 400]) 0 else 0xffffff }
        val bitmap = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(400, 400, pixels)))
        val invitation = requireNotNull(InvitationQr.parse(QRCodeReader().decode(bitmap).text))
        assertEquals("https://sport.example.org:7065", invitation.server)
        assertEquals("ABCD23456Z", invitation.code)
    }

    @Test fun alternateSchemeAndQueryOrder() {
        val invitation = requireNotNull(InvitationQr.parse("heavyfit://enroll?server=https%3A%2F%2Fexample.org%2F&code=ABCDEFGH23"))
        assertEquals("https://example.org", invitation.server)
        assertEquals("ABCDEFGH23", invitation.code)
    }

    @Test fun ignoresNonInvitationsAndMalformedOrUnsafeOrigins() {
        listOf("", "https://example.org", "familyfit://enroll", "not a uri",
            payload.replace("enroll", "login"), payload.replace("enroll", "user@enroll"),
            payload.replace("enroll", "enroll/other"), payload.replace("familyfit", "other"),
            payload.replace("https", "http"), payload.replace("SPORT", "user%40SPORT"),
            payload.replace("ABCD23456Z", "ABCD123456"), payload.replace("ABCD23456Z", "ABCD"),
            payload.substringBefore("&server"), payload.replace("server=", "code="),
            payload + "&server=https://other.example.org", payload + "&code=ABCDEFGH23",
            payload + "%2Fpath", payload + "%3Fnext", payload + "#fragment",
            payload + "%23fragment", payload + "%ZZ", payload + "a".repeat(3000)
        ).forEach { assertNull(it, InvitationQr.parse(it)) }
    }
}
