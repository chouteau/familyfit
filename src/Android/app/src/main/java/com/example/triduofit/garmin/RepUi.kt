package com.example.triduofit.garmin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
internal fun RepLine(counter: RepCounter, target: Int? = null) {
    if (!counter.available) return
    val current = counter.count?.toString() ?: "—"
    val goal = target?.let { " / $it" }.orEmpty()
    val reading = LocalWatch.current?.latest
    val note = when {
        counter.interrupted -> "Signal incomplet"
        counter.estimate != counter.count -> "Corrigé"
        reading != null && reading.motion == null -> "Saisie manuelle"
        counter.learnedSets > 0 -> "Personnalisé"
        else -> "Estimation"
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text("$current$goal répétitions", fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)
        Text(note, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun RepDialog(
    counter: RepCounter,
    name: String,
    onCancel: () -> Unit,
    onConfirm: (Int?) -> Unit
) {
    // Follow late sensor packets until the first manual edit, then respect the user's value.
    var edited by rememberSaveable(counter.revision) { mutableStateOf<String?>(null) }
    val suggested = counter.estimate
    val text = edited ?: counter.count?.toString().orEmpty()
    val actual = text.toIntOrNull()
    val explanation = when {
        counter.interrupted -> "Signal incomplet. Vérifie le total. Cette série ne modifiera pas ton profil."
        suggested == null -> "Pas assez de mouvements détectés. Tu peux saisir ton total ou continuer sans le renseigner."
        else -> "Estimation · $suggested répétitions. Corrige le total si besoin pour personnaliser le compteur."
    }
    Dialog(onDismissRequest = onCancel) {
        Surface(shape = MaterialTheme.shapes.extraLarge, tonalElevation = 6.dp) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Répétitions", style = MaterialTheme.typography.headlineSmall)
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { edited = ((actual ?: 0) - 1).toString() }, enabled = (actual ?: 0) > 0,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(50.dp).semantics { contentDescription = "Retirer une répétition" }) {
                            Text("−", fontSize = 26.sp)
                        }
                        OutlinedTextField(
                            value = text, onValueChange = { input ->
                                if (input.length <= 3 && input.all { it in '0'..'9' }) edited = input
                            },
                            singleLine = true,
                            placeholder = { Text("—", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
                            modifier = Modifier.weight(1f).semantics { contentDescription = "Nombre de répétitions" }
                        )
                        OutlinedButton(onClick = { edited = ((actual ?: 0) + 1).toString() }, enabled = (actual ?: 0) < 999,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(50.dp).semantics { contentDescription = "Ajouter une répétition" }) {
                            Text("+", fontSize = 26.sp)
                        }
                    }
                    Text(explanation, style = MaterialTheme.typography.bodyMedium)
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCancel) { Text("Retour") }
                    Spacer(Modifier.width(6.dp))
                    Button(onClick = { onConfirm(actual) }) { Text(if (actual == null) "Sans saisie" else "Valider") }
                }
            }
        }
    }
}

@Composable
internal fun ForgetProfilesButton() {
    val context = LocalContext.current
    var asking by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    if (done) Text("Apprentissage réinitialisé.")
    else TextButton(onClick = { asking = true }) { Text("Réinitialiser l’apprentissage") }
    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text("Effacer les réglages appris ?") },
        text = { Text("Le compteur repartira de zéro pour tous les exercices. Tes bilans resteront disponibles.") },
        dismissButton = { TextButton(onClick = { asking = false }) { Text("Annuler") } },
        confirmButton = {
            TextButton(onClick = {
                RepProfiles(context).clear()
                done = true
                asking = false
            }) { Text("Effacer") }
        }
    )
}
