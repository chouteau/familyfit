package com.example.triduofit.family

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.triduofit.R
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeView
import com.journeyapps.barcodescanner.CameraPreview
import com.journeyapps.barcodescanner.DefaultDecoderFactory

@Composable
internal fun ScanInvitationButton(
    enabled: Boolean,
    onError: (String) -> Unit,
    onInvitation: (InvitationQr) -> Unit
) {
    val context = LocalContext.current
    var scanning by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) scanning = true
        else onError("Accès à la caméra refusé. Autorise la caméra dans les paramètres Android ou saisis le code manuellement.")
    }

    Button(
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        onClick = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                scanning = true
            else permission.launch(Manifest.permission.CAMERA)
        }
    ) {
        Icon(painterResource(R.drawable.ic_scan_qr), null, Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text("Scanner le QR code")
    }

    if (scanning) {
        InvitationScanner(
            onDismiss = { scanning = false },
            onFailure = {
                scanning = false
                onError("Caméra indisponible. Réessaie ou saisis le code manuellement.")
            },
            onRead = { raw ->
                if (scanning) {
                    scanning = false
                    val invitation = InvitationQr.parse(raw)
                    if (invitation == null) onError("Scanne le QR code d’invitation affiché dans Membres → Inviter son mobile.")
                    else onInvitation(invitation)
                }
            }
        )
    }
}

@Composable
private fun InvitationScanner(onDismiss: () -> Unit, onFailure: () -> Unit, onRead: (String) -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = Color.Black, contentColor = Color.White, modifier = Modifier.fillMaxSize()) {
            Column(
                Modifier.safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                Text("Scanner l’invitation", style = MaterialTheme.typography.headlineSmall)
                Text("Place le QR code affiché sur le site dans le cadre.", textAlign = TextAlign.Center)
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(Modifier.sizeIn(maxWidth = 480.dp, maxHeight = 480.dp).aspectRatio(1f).clip(RoundedCornerShape(20.dp))) {
                        CameraView(Modifier.matchParentSize(), onFailure, onRead)
                        val orange = colorResource(R.color.heavyfit_orange)
                        Canvas(Modifier.matchParentSize()) {
                            val edge = size.width * 0.1f
                            val end = edge + size.width * 0.12f
                            repeat(4) { corner ->
                                rotate(90f * corner) {
                                    drawLine(orange, Offset(edge, edge), Offset(end, edge), 4.dp.toPx(), StrokeCap.Round)
                                    drawLine(orange, Offset(edge, edge), Offset(edge, end), 4.dp.toPx(), StrokeCap.Round)
                                }
                            }
                        }
                    }
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Annuler") }
            }
        }
    }
}

@Composable
private fun CameraView(modifier: Modifier, onFailure: () -> Unit, onRead: (String) -> Unit) {
    val context = LocalContext.current
    val read by rememberUpdatedState(onRead)
    val fail by rememberUpdatedState(onFailure)
    val camera = remember(context) {
        BarcodeView(context).apply {
            isUseTextureView = true
            setMarginFraction(0.1)
            decoderFactory = DefaultDecoderFactory(listOf(BarcodeFormat.QR_CODE))
            addStateListener(object : CameraPreview.StateListener {
                override fun cameraError(error: Exception) = fail()
                override fun previewSized() = Unit
                override fun previewStarted() = Unit
                override fun previewStopped() = Unit
                override fun cameraClosed() = Unit
            })
        }
    }
    AndroidView(factory = { camera }, modifier = modifier.semantics { contentDescription = "Viseur du QR code" })
    LifecycleResumeEffect(camera) {
        camera.decodeSingle { read(it.text) }
        camera.resume()
        onPauseOrDispose {
            camera.stopDecoding()
            camera.pause()
        }
    }
}
