package com.example.triduofit.ui.workout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.triduofit.data.SettingsRepository
import com.example.triduofit.ui.components.MascotMood
import com.example.triduofit.ui.components.MascotView

@Composable
fun WorkoutSuccessScreen(completed: Boolean = true, onContinue: () -> Unit) {
    val context = LocalContext.current
    val settings = remember(context) { SettingsRepository(context) }
    val colors = MaterialTheme.colorScheme

    // The action has its own space; only the recap scrolls on short screens or large fonts.
    Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MascotView(size = 112.dp, mood = MascotMood.CELEBRATING)
                Text(
                    if (completed) "Séance terminée !" else "Séance enregistrée",
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                    color = colors.onBackground, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
                Text(
                    if (completed) "Bravo pour ta séance !"
                    else "Ton effort compte. Le suivi indiquera une séance partielle ou abandonnée.",
                    style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant, textAlign = TextAlign.Center
                )
            }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RecapStat("${settings.getUserStreak()} jours", "Série en cours", Modifier.weight(1f).fillMaxHeight().testTag("streak_stat"))
                RecapStat(if (completed) "+60 XP" else "Effort conservé", "Total : ${settings.getUserXp()} XP", Modifier.weight(1f).fillMaxHeight().testTag("xp_stat"))
            }
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("family_summary"), shape = MaterialTheme.shapes.large,
                color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mon suivi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Tes résultats sont enregistrés sur ce téléphone.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
        Surface(color = colors.background) {
            Box(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp)) {
                Button(
                    onClick = onContinue, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("continue_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.onPrimaryContainer, contentColor = colors.surface),
                    shape = MaterialTheme.shapes.medium
                ) { Text("Continuer", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(vertical = 4.dp)) }
            }
        }
    }
}

@Composable
private fun RecapStat(value: String, label: String, modifier: Modifier = Modifier) {
    OutlinedCard(
        modifier = modifier, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
