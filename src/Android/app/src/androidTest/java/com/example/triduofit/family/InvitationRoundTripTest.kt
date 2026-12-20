package com.example.triduofit.family

import android.graphics.BitmapFactory
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import com.example.triduofit.theme.HeavyFitTheme
import com.google.zxing.BinaryBitmap
import com.google.zxing.LuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.journeyapps.barcodescanner.BarcodeView
import com.journeyapps.barcodescanner.Decoder
import java.security.KeyStore
import java.security.cert.CertificateFactory
import javax.net.ssl.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

// Optional local integration test on an empty emulator with camera access.
// Supply a screenshot of the invitation and the localhost development certificate in cache/.
@SdkSuppress(minSdkVersion = 29)
class InvitationRoundTripTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun findCamera(view: View): BarcodeView? {
        if (view is BarcodeView) return view
        if (view is ViewGroup) for (index in 0 until view.childCount) {
            findCamera(view.getChildAt(index))?.let { return it }
        }
        return null
    }

    @Test fun siteQrOpensPreviewThenEnablesSync() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("localInvitation") == "true")
        val context = compose.activity.applicationContext
        val sync = WorkoutSync(context)
        val prefs = context.getSharedPreferences("heavyfit.sync", android.content.Context.MODE_PRIVATE)
        assumeTrue(prefs.all.isEmpty())
        val bitmap = requireNotNull(BitmapFactory.decodeFile(context.cacheDir.resolve("invite.png").path))
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val frame = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        val payload = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(frame))).text
        assertEquals("https://localhost:17065", InvitationQr.parse(payload)?.server)

        val certificate = context.cacheDir.resolve("localhost.der").inputStream().use {
            CertificateFactory.getInstance("X.509").generateCertificate(it)
        }
        val store = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null)
            setCertificateEntry("localhost", certificate)
        }
        val trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(store) }
        val original = HttpsURLConnection.getDefaultSSLSocketFactory()
        try {
            HttpsURLConnection.setDefaultSSLSocketFactory(SSLContext.getInstance("TLS").apply {
                init(null, trust.trustManagers, null)
            }.socketFactory)
            compose.setContent { HeavyFitTheme { SyncButton("Test QR") } }
            compose.onNodeWithText("Synchronisation").performClick()
            compose.onNodeWithText("Scanner le QR code").performClick()
            compose.onNodeWithContentDescription("Viseur du QR code").assertIsDisplayed()
            compose.waitUntil(15000) {
                compose.runOnUiThread { WindowInspector.getGlobalWindowViews().firstNotNullOfOrNull(::findCamera)?.isPreviewActive == true }
            }
            // Keep the scanner's callback and decoder pipeline, substitute the photographed frame.
            compose.runOnUiThread {
                val camera = WindowInspector.getGlobalWindowViews().firstNotNullOf(::findCamera)
                camera.decoderFactory = com.journeyapps.barcodescanner.DecoderFactory {
                    object : Decoder(QRCodeReader()) {
                        override fun decode(source: LuminanceSource) = super.decode(frame)
                    }
                }
            }
            compose.waitUntil(20000) { compose.onAllNodesWithText("Associer et synchroniser").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("https://localhost:17065").assertExists()
            compose.onNodeWithText("Noé").assertExists()
            assertTrue(sync.server.isEmpty())
            assertNull(sync.activeScope)
            compose.onNodeWithText("Associer et synchroniser").performScrollTo().performClick()
            compose.waitUntil(15000) { sync.activeScope != null }
            assertEquals("https://localhost:17065", sync.server)
            assertEquals("Noé", sync.nickname)
            assertTrue(sync.activeScope!!.startsWith(sync.server + "|"))
            compose.waitUntil(10000) {
                compose.onAllNodesWithText("Envoi automatique", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNode(isToggleable()).assertIsOn()
        } finally {
            HttpsURLConnection.setDefaultSSLSocketFactory(original)
            sync.unlink()
            prefs.edit().remove("server").commit()
        }
    }
}
