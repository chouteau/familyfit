package com.example.triduofit.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.triduofit.data.SettingsRepository
import com.example.triduofit.data.WorkoutProgramRepository
import com.example.triduofit.model.WorkoutSession
import com.example.triduofit.theme.DuoBackgroundSubtle
import com.example.triduofit.theme.DuoBlue
import com.example.triduofit.theme.DuoGray
import com.example.triduofit.theme.DuoGrayDark
import com.example.triduofit.theme.DuoOrange
import com.example.triduofit.theme.DuoOrangeDark
import com.example.triduofit.theme.DuoTextDark
import com.example.triduofit.theme.DuoTextMuted
import com.example.triduofit.ui.components.DuoCard
import com.example.triduofit.ui.components.MascotMood
import com.example.triduofit.ui.components.MascotView

@Composable
fun HomeScreen(
    onStartWorkout: (WorkoutSession) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val settingsRepo = remember { SettingsRepository(context) }
    val workoutRepo = remember { WorkoutProgramRepository() }

    val sessions = remember { workoutRepo.getWeeklySplitSessions().filterNot { it.isRestDay } }
    val streak = settingsRepo.getUserStreak()
    val xp = settingsRepo.getUserXp()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DuoBackgroundSubtle)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(bottom = 12.dp)
    ) {
        // 1. Barre supérieure Duolingo (Streaks, XP, Paramètres)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Flamme de Streak
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("🔥", fontSize = 20.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$streak JOURS",
                    fontWeight = FontWeight.Black,
                    color = DuoOrange,
                    fontSize = 15.sp
                )
            }

            // Points d'expérience (XP)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("⚡", fontSize = 20.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$xp XP",
                    fontWeight = FontWeight.Black,
                    color = DuoBlue,
                    fontSize = 15.sp
                )
            }

            // Bouton Réglages
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            ) {
                Text("⚙️", fontSize = 20.sp)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 2. Zone Mascotte & Message de motivation du coach
            item {
                DuoCard(
                    backgroundColor = Color.White,
                    borderColor = DuoGray,
                    shadowColor = DuoGrayDark
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MascotView(
                            size = 100.dp,
                            mood = MascotMood.CHEERING
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text(
                                text = "COACH PÉLICAN",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = DuoOrangeDark,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Choisis ton circuit selon tes envies et le temps dont tu disposes.",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = DuoTextDark,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            item {
                val posterSession = remember { workoutRepo.getDedicatedPosterSession() }
                DuoCard(
                    backgroundColor = Color(0xFFFFF9E6),
                    borderColor = DuoOrange,
                    shadowColor = DuoOrangeDark,
                    onClick = { onStartWorkout(posterSession) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(DuoOrange),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("📋", fontSize = 22.sp)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "CIRCUIT POSTER MUR",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                    color = DuoOrangeDark,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "100% Poids de Corps (12 Ateliers)",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = DuoTextDark
                                )
                                Text(
                                    text = "Burpees • Pompes • Fentes • Nageur • Gainage",
                                    fontSize = 12.sp,
                                    color = DuoTextMuted
                                )
                            }
                        }
                        Text("⚡", fontSize = 22.sp)
                    }
                }
            }

            item {
                Text("Séances au choix", fontWeight = FontWeight.Black, fontSize = 19.sp, color = DuoTextDark)
            }

            items(sessions, key = { it.id }) { session ->
                DuoCard(
                    backgroundColor = Color.White,
                    borderColor = DuoGray,
                    shadowColor = DuoGrayDark,
                    onClick = { onStartWorkout(session) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(session.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DuoTextDark)
                            Text(session.exercises.drop(1).take(3).joinToString(" · ") { it.name },
                                fontSize = 13.sp, color = DuoTextMuted)
                            Text("${session.exercises.size} exercices · ${session.estimatedDurationMinutes} min",
                                fontSize = 13.sp, color = DuoTextDark)
                        }
                        Text("▶", fontSize = 20.sp, color = DuoOrangeDark)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
