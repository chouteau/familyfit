package com.example.triduofit.family

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import java.text.DateFormat
import com.example.triduofit.R
import com.example.triduofit.ui.components.HubAction

@Composable
internal fun SyncButton(name: String) {
    var open by remember { mutableStateOf(false) }
    HubAction("Synchronisation", R.drawable.ic_hub_sync) { open = true }
    if (open) SyncDialog(name) { open = false }
}

@Composable
private fun SyncDialog(name: String, close: () -> Unit) {
    val context = LocalContext.current
    val sync = remember { WorkoutSync(context) }
    val scope = rememberCoroutineScope()
    var server by remember { mutableStateOf(sync.server) }
    var editingSite by remember { mutableStateOf(server.isBlank()) }
    var nickname by remember { mutableStateOf(sync.nickname) }
    var enabled by remember { mutableStateOf(sync.activeScope != null) }
    var pairing by remember { mutableStateOf<Pairing?>(null) }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var confirmUnlink by remember { mutableStateOf(false) }
    var login by remember { mutableStateOf(false) }

    LaunchedEffect(nickname, enabled, busy) {
        while (nickname != null && !busy) {
            val pending = sync.pending()
            status = listOfNotNull(
                if (pending.isEmpty()) "Aucune séance en attente." else "${pending.size} en attente.",
                sync.lastSent.takeIf { it > 0 }?.let { "Dernier envoi le " + DateFormat.getDateTimeInstance().format(it) },
                sync.message, pending.firstNotNullOfOrNull { it.lastError }
            ).joinToString("\n")
            delay(2500)
        }
    }

    fun runAction(block: suspend () -> Unit) {
        busy = true
        message = ""
        scope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (e: HttpFailure) {
                pairing = null
                message = when (e.status) {
                    400, 403, 404, 410 -> "Code invalide ou expiré. Vérifie le code sur le site."
                    429 -> "Trop de tentatives. Réessaie dans quelques minutes."
                    else -> "Le site a refusé la demande."
                }
            } catch (_: Exception) { message = "Vérifie l’adresse HTTPS du site et ta connexion." }
            finally { busy = false }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) close() },
        title = { Text("Synchronisation") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val preview = pairing
                if (message.isNotBlank()) Text(message)
                if (busy) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(if (preview == null) "Contact du site…" else "Association en cours…")
                } else if (preview != null) {
                    Text("Vérifie ton profil", style = MaterialTheme.typography.titleLarge)
                    Text(preview.server, style = MaterialTheme.typography.bodyLarge)
                    Text(preview.nickname, style = MaterialTheme.typography.titleMedium)
                    if (nickname != null) {
                        Text("Cette association remplacera celle de $nickname sur $server. Les séances en attente resteront liées à leur profil d’origine.")
                    }
                    Text("Le site identifiera ce téléphone comme « Android · $name ». La famille verra tes nouvelles séances, leurs horaires et les exercices validés. Les mesures cardio restent sur le téléphone.")
                    Button(modifier = Modifier.fillMaxWidth(), onClick = {
                        runAction {
                            withContext(Dispatchers.IO) { sync.associate(preview, name) }
                            server = sync.server
                            nickname = sync.nickname
                            enabled = sync.activeScope != null
                            editingSite = false
                            status = ""
                            pairing = null
                            code = ""
                            message = "Téléphone associé. Synchronisation activée."
                        }
                    }) { Text("Associer et synchroniser") }
                    TextButton(onClick = { pairing = null; message = "" }) { Text("Annuler") }
                } else {
                    if (!login && !confirmUnlink) {
                        if (name.isBlank()) {
                            Text("Valide ton nom ou pseudo sur l’accueil avant l’association.")
                        } else {
                            ScanInvitationButton(
                                enabled = !busy,
                                onError = { message = it },
                                onInvitation = { invitation ->
                                    code = ""
                                    runAction {
                                        pairing = withContext(Dispatchers.IO) {
                                            SyncApi(invitation.server).preview(invitation.code)
                                        }
                                    }
                                }
                            )
                        }
                    }
                    if (editingSite) {
                        SiteSettings(onSaved = {
                            server = sync.server
                            nickname = sync.nickname
                            enabled = sync.activeScope != null
                            pairing = null
                            code = ""
                            message = ""
                            status = ""
                            editingSite = false
                        }, onCancel = if (server.isBlank()) null else ({ editingSite = false }))
                    } else if (nickname == null) {
                        Text(server, style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { editingSite = true; message = "" }) { Text("Modifier le site") }
                        if (name.isNotBlank()) {
                            Text("Tu peux aussi saisir le code affiché dans Membres → Inviter son mobile.")
                            OutlinedTextField(code, { code = it.take(32) }, singleLine = true, label = { Text("Code d’invitation") })
                            OutlinedButton(enabled = code.isNotBlank(), onClick = {
                                runAction { pairing = withContext(Dispatchers.IO) { SyncApi(server).preview(code) } }
                            }) { Text("Vérifier le profil") }
                        }
                    } else {
                        Text("$nickname · ${sync.server}", style = MaterialTheme.typography.titleMedium)
                        if (confirmUnlink) {
                            Text("L’historique reste sur ce téléphone. Les envois en attente reprendront seulement si tu associes à nouveau ce profil. Pour révoquer l’accès, ouvre Mes appareils sur le site.")
                            Button(onClick = {
                                sync.unlink()
                                nickname = null
                                confirmUnlink = false
                                message = ""
                            }) { Text("Confirmer la dissociation") }
                            TextButton(onClick = { confirmUnlink = false }) { Text("Annuler") }
                        } else if (login) {
                            Text("Confirme uniquement une connexion que tu viens de demander sur le site.")
                            OutlinedTextField(code, { code = it.take(32) }, singleLine = true, enabled = !busy, label = { Text("Code de connexion") })
                            Button(enabled = !busy && code.isNotBlank(), onClick = {
                                runAction {
                                    withContext(Dispatchers.IO) { sync.approve(code) }
                                    login = false
                                    code = ""
                                    message = "Connexion validée."
                                }
                            }) { Text("Valider la connexion") }
                            TextButton(enabled = !busy, onClick = { login = false; code = "" }) { Text("Annuler") }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text("Envoi automatique", Modifier.weight(1f))
                                Switch(checked = enabled, enabled = !busy, onCheckedChange = { sync.enable(it); enabled = it })
                            }
                            if (!enabled) Text("Les séances terminées pendant la pause resteront sur le téléphone.")
                            Text(status)
                            if (enabled) Button(enabled = !busy, onClick = {
                                runAction { if (withContext(Dispatchers.IO) { sync.send() }) sync.schedule() }
                            }) { Text("Synchroniser maintenant") }
                            OutlinedButton(enabled = !busy, onClick = { login = true; message = "" }) { Text("Connexion au site") }
                            TextButton(enabled = !busy, onClick = { editingSite = true; message = "" }) { Text("Modifier le site") }
                            TextButton(enabled = !busy, onClick = { confirmUnlink = true }) { Text("Dissocier le téléphone") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = !busy, onClick = close) { Text("Fermer") } }
    )
}
