package com.example.triduofit.family

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.triduofit.ui.components.HubAction
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.triduofit.R
import com.example.triduofit.garmin.Performance
import com.example.triduofit.garmin.PerformanceReport
import com.example.triduofit.garmin.WatchButton
import com.example.triduofit.ui.components.HeavyFitLogo

@Composable
internal fun FamilyHubScreen(
    repository: FamilyRepository,
    onGym: () -> Unit,
    onLocalCoach: () -> Unit,
    onOpenSettings: () -> Unit,
    onResume: (String) -> Unit
) {
    var library by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    if (library) {
        com.example.triduofit.gym.ExerciseLibrary { library = false }
        return
    }
    val orange = colorResource(R.color.heavyfit_orange)
    val ink = colorResource(R.color.heavyfit_ink)
    MaterialTheme(colorScheme = darkColorScheme(
        primary = orange, onPrimary = ink, background = Color.Black, surface = Color(0xFF181B20),
        onSurface = Color(0xFFF6F7FA), onSurfaceVariant = Color(0xFFB7BEC9),
        surfaceContainerHigh = Color(0xFF22262C), outline = Color(0xFF79818C)
    )) {
        Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = Color.White) {
            HubContent(repository, onGym, onLocalCoach, onOpenSettings, onResume, onLibrary = { library = true })
        }
    }
}

@Composable
private fun HubContent(
    repository: FamilyRepository,
    onGym: () -> Unit,
    onLocalCoach: () -> Unit,
    onOpenSettings: () -> Unit,
    onResume: (String) -> Unit,
    onLibrary: () -> Unit
) {
    val context = LocalContext.current
    val profile = remember { context.getSharedPreferences("heavyfit.profile", android.content.Context.MODE_PRIVATE) }
    var name by remember { mutableStateOf(profile.getString("nickname", "").orEmpty()) }
    var editingName by remember { mutableStateOf(name.isBlank()) }
    var draft by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(name) }
    var recent by remember { mutableStateOf(emptyList<WorkoutRecord>()) }
    var active by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(repository) {
        try {
            recent = repository.recent()
            active = repository.activeSession()?.id
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { error = true }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val accent = MaterialTheme.colorScheme.primary
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            HeavyFitLogo(Modifier.size(56.dp))
            val brand = stringResource(R.string.app_name)
            Text(buildAnnotatedString {
                append(brand.removeSuffix("Fit"))
                if (brand.endsWith("Fit")) withStyle(SpanStyle(color = accent)) { append("Fit") }
            }, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black)
        }
        if (editingName) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = draft, onValueChange = { draft = it.take(40) }, singleLine = true,
                    modifier = Modifier.weight(1f), label = { Text("Nom ou pseudo") })
                Button(enabled = draft.isNotBlank(), onClick = {
                    name = draft.trim()
                    profile.edit().putString("nickname", name).apply()
                    editingName = false
                }) { Text("Valider") }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bonjour " + name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = { draft = name; editingName = true }) { Text("Modifier") }
            }
        }
        Spacer(Modifier.height(2.dp))
        active?.let { id ->
            HubAction("Reprendre mon entraînement", R.drawable.ic_hub_play) { onResume(id) }
        }
        HubAction("Ma séance Basic-Fit", R.drawable.ic_hub_gym, primary = true, onClick = onGym)
        HubAction("Coach à la maison", R.drawable.ic_hub_house, onClick = onLocalCoach)
        HubAction("Bibliothèque des exercices", R.drawable.ic_hub_library, onClick = onLibrary)
        Spacer(Modifier.height(4.dp))
        HubAction("Réglages", R.drawable.ic_hub_sliders, onClick = onOpenSettings)
        WatchButton { title, open -> HubAction(title, R.drawable.ic_hub_watch, onClick = open) }
        SyncButton(name)
        if (error) Text("Impossible de lire les séances enregistrées.", color = MaterialTheme.colorScheme.error)
        if (recent.isNotEmpty()) {
            Text("Mes dernières séances", modifier = Modifier.padding(top = 14.dp),
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            recent.forEach { record ->
                key(record.id) {
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(record.title, style = MaterialTheme.typography.titleMedium)
                            PerformanceReport(remember(record) { Performance.decode(record.performanceJson) })
                        }
                    }
                }
            }
        }
    }
}
