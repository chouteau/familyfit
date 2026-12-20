package com.example.triduofit.family

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun SiteSettings(onSaved: (() -> Unit)? = null, onCancel: (() -> Unit)? = null) {
    val context = LocalContext.current
    val sync = remember { WorkoutSync(context) }
    var saved by remember { mutableStateOf(sync.server) }
    var draft by remember { mutableStateOf(saved) }
    var confirming by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    val origin = remember(draft) { runCatching { serverOrigin(draft) }.getOrNull() }
    val invalid = draft.isNotBlank() && origin == null

    fun save() {
        val site = origin ?: return
        sync.configure(site, confirmUnlink = confirming)
        confirming = false
        draft = site
        saved = site
        success = true
        onSaved?.invoke()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (onSaved == null) "Site de synchronisation" else "Saisie manuelle", style = MaterialTheme.typography.titleLarge)
        if (confirming) {
            Text("Passer de $saved à $origin dissociera ce téléphone. Il faudra un code du nouveau site. L’historique reste sur le téléphone et les envois en attente restent liés à l’ancien profil.")
            Button(onClick = ::save, modifier = Modifier.fillMaxWidth()) { Text("Dissocier et changer de site") }
            TextButton(onClick = { confirming = false }) { Text("Annuler") }
        } else {
            Text("Indique l’adresse HTTPS de ton site HeavyFit, sans chemin ni code d’invitation.")
            OutlinedTextField(
                value = draft, onValueChange = { draft = it; success = false },
                singleLine = true, modifier = Modifier.fillMaxWidth(), isError = invalid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                label = { Text("Adresse du site") }, placeholder = { Text("https://…") }
            )
            if (invalid) Text("Adresse HTTPS invalide.", color = MaterialTheme.colorScheme.error)
            Button(
                enabled = origin != null && origin != saved,
                onClick = { if (sync.nickname == null) save() else confirming = true },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Enregistrer le site") }
            if (success) Text("Site enregistré.", color = MaterialTheme.colorScheme.primary)
            if (onCancel != null) TextButton(onClick = onCancel) { Text("Annuler") }
        }
    }
}
