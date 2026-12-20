package com.example.triduofit.gym

import com.example.triduofit.garmin.Performance
import com.example.triduofit.garmin.WatchReading

internal data class Machine(val id: String, val tile: Int, val name: String, val setup: String, val example: String)
internal data class Station(val machine: Machine, val target: String, val sets: Int, val phase: Phase, val alternative: Machine? = null, val seconds: Int = 45)
internal data class GymSession(val title: String, val stations: List<Station>)

private val bike = Machine("bike", 0,
    "Vélo droit",
    "Règle la selle pour garder le genou un peu fléchi en bas du tour. Ajuste le guidon pour détendre les épaules.",
    "Pédale assis, bassin stable. Augmente la résistance d’un cran si tu restes à l’aise."
)

private val ell = Machine("ell", 1,
    "Elliptique",
    "Monte en tenant les poignées fixes. Pose les pieds au centre et garde les genoux souples.",
    "Fais dix cycles lents vers l’avant, talons en appui. Ajoute le mouvement des bras si tu es stable."
)

private val rower = Machine("rower", 2,
    "Rameur",
    "Sangle l’avant du pied, règle une résistance basse et garde le dos neutre.",
    "Pousse avec les jambes, ouvre légèrement les hanches puis tire vers les côtes. Reviens bras, buste, jambes. Essaie cinq coups lents."
)

private val press = Machine("press", 3,
    "Presse à jambes",
    "Dos et bassin au dossier, pieds largeur des épaules. Ajuste le siège pour ne pas arrondir le bas du dos. Si absente, fais des squats au banc.",
    "Pousse avec tout le pied sans verrouiller les genoux. Reviens lentement, genoux dans l’axe des pieds."
)

private val pull = Machine("pull", 4,
    "Lat Pulldown",
    "Bloque les cuisses sous le coussin. Saisis la barre un peu plus large que les épaules.",
    "Descends les coudes vers les côtes et amène la barre devant toi vers le haut du torse. Remonte sans élan."
)

private val row = Machine("row", 5,
    "Seated Row",
    "Règle le support contre la poitrine pour saisir les poignées sans arrondir le dos.",
    "Tire vers les côtes, épaules basses. Marque une pause puis tends lentement les bras, sans basculer le buste."
)

private val curl = Machine("curl", 6,
    "Leg curl assis",
    "Aligne les genoux avec le pivot. Place le rouleau au bas des mollets et cale les cuisses. Si absent, passe au pont fessier.",
    "Ramène les talons sous le siège en gardant les hanches posées. Freine le retour sans claquer les poids."
)

private val shoulder = Machine("shoulder", 7,
    "Converging Shoulder Press",
    "Règle les poignées à hauteur d’épaules. Garde le dos calé et les avant-bras verticaux.",
    "Pousse vers le haut sans cambrer le dos. Reviens à une hauteur confortable. Passe cet exercice en cas de gêne."
)

private val rear = Machine("rear", 8,
    "Rear Delt",
    "Sur la machine reverse fly, face au dossier, règle les poignées à hauteur des épaules, coudes souples.",
    "Ouvre les bras jusqu’à l’alignement avec le torse sans hausser les épaules. Referme doucement."
)

private val drow = Machine("drow", 5,
    "Diverging Seated Row",
    "Règle le siège pour saisir les poignées à hauteur des côtes, buste contre le support.",
    "Tire les deux poignées en les laissant s’écarter selon les rails. Serre légèrement les omoplates puis freine le retour."
)

private val dpull = Machine("dpull", 15,
    "Diverging Lat Pulldown",
    "Cale les cuisses. Attrape les deux poignées au-dessus de toi, épaules basses.",
    "Descends les coudes vers les flancs en suivant les bras indépendants. Remonte lentement et symétriquement."
)

private val abs = Machine("abs", 9,
    "Abdominal Crunch",
    "Cale ton dos et place les bras sur les appuis comme sur le pictogramme. Commence très léger.",
    "Souffle et rapproche les côtes du bassin sur une petite amplitude. Reviens en contrôle sans tirer sur la nuque."
)

private val ab2 = Machine("ab2", 9,
    "Abdominal",
    "Assieds-toi face au rouleau, pieds stables, poitrine en appui selon le dessin de la machine.",
    "Enroule doucement le haut du buste en expirant. Remonte sans laisser la charge t’entraîner en arrière."
)

private val back = Machine("back", 10,
    "Back Extension",
    "Pieds calés, place le coussin contre le haut du dos. Limite la course au départ.",
    "Redresse le buste depuis une légère inclinaison jusqu’à l’alignement naturel. Ne te cambre pas en fin de course."
)

private val pec = Machine("pec", 8,
    "Pec Fly",
    "Dos au dossier, poignées à mi-poitrine, bras légèrement fléchis. Règle la butée sans étirer fortement les épaules.",
    "Rapproche les bras comme pour entourer un ballon. Rouvre lentement, sans passer derrière le torse."
)

private val tri = Machine("tri", 11,
    "Seated Triceps Press",
    "Pieds au sol, buste au dossier. Saisis les poignées latérales, coudes près des côtes.",
    "Abaisse les poignées sans hausser les épaules. Remonte jusqu’à une flexion confortable des coudes."
)

private val chin = Machine("chin", 12,
    "Chin Assist",
    "Plus de contrepoids facilite le mouvement. Fais vérifier la plateforme mobile et la montée par un coach la première fois.",
    "Prends les poignées hautes et installe-toi sur le support selon le schéma. Tire les coudes vers les côtes puis redescends sans lâcher prise."
)

private val dip = Machine("dip", 12,
    "Dip Assist",
    "Utilise les barres latérales avec une assistance importante. Apprends d’abord à monter et descendre avec un coach.",
    "Fléchis légèrement les coudes, épaules basses. Repousse pour remonter sans verrouiller. Évite une descente profonde."
)

private val squat = Machine("squat", 13,
    "Squat au banc",
    "Si la presse est absente, utilise un banc stable derrière toi. Pieds à largeur des épaules.",
    "Recule les hanches jusqu’à effleurer le siège. Redresse-toi en poussant sur les deux pieds, genoux dans leur axe."
)

private val bridge = Machine("bridge", 14,
    "Pont fessier",
    "Si le leg curl est absent, allonge-toi sur un tapis, genoux fléchis, pieds à plat.",
    "Pousse dans les talons et soulève le bassin jusqu’à aligner épaules, hanches et genoux. Redescends sans cambrer."
)

private val extension = Machine("extension", -1, "Extension des genoux",
    "Aligne les genoux avec le pivot. Place le rouleau devant le bas des tibias.",
    "Monte les deux pieds sans bloquer les genoux puis freine la descente.")
private val abduct = Machine("abduct", -1, "Abducteurs",
    "Place les coussins à l’extérieur des genoux. Garde le dos au dossier.",
    "Écarte les genoux puis reviens lentement, sans élan.")
private val adduct = Machine("adduct", -1, "Adducteurs",
    "Place les coussins à l’intérieur des cuisses. Choisis une ouverture confortable.",
    "Rapproche les cuisses puis contrôle la réouverture.")
private val lyingCurl = Machine("lying_curl", -1, "Leg curl couché",
    "Aligne les genoux avec le pivot et place le rouleau derrière les chevilles.",
    "Ramène les talons vers les fessiers, bassin en appui, puis redescends doucement.")
private val calves = Machine("calf_stand", -1, "Mollets debout",
    "Pose les avant-pieds sur le support et tiens les poignées, genoux souples.",
    "Monte sur les pointes des pieds, marque une pause, puis abaisse les talons.")

internal val coreMachines = listOf(abs, ab2, back)

internal enum class Phase(val label: String) {
    WARMUP("Échauffement"), UPPER("Haut du corps"), LOWER("Bas du corps")
}

internal const val WARMUP_SECONDS = 600
internal fun warmupCue(elapsedMs: Long) = when {
    elapsedMs < 180_000 -> "1/3 · Très facile"
    elapsedMs < 420_000 -> "2/3 · Accélère un peu"
    elapsedMs < WARMUP_SECONDS * 1000L -> "3/3 · Allure modérée"
    else -> "Prêt pour le haut du corps"
}

private fun circuit(title: String, cardio: Machine, vararg pairs: Pair<Machine, Machine>): GymSession {
    val stations = buildList {
        add(Station(cardio, "Progressif", 1, Phase.WARMUP, seconds = WARMUP_SECONDS))
        for ((upper, lower) in pairs) {
            val reps = if (upper == chin || upper == dip) "6–10 répétitions" else "8–12 répétitions"
            add(Station(upper, reps, 2, Phase.UPPER))
            val alternative = when (lower) {
                press, extension, calves -> squat
                curl, lyingCurl, abduct, adduct -> bridge
                else -> null
            }
            add(Station(lower, "10–15 répétitions", 2, Phase.LOWER, alternative))
        }
    }
    return GymSession(title, stations)
}

internal val gymSessions = listOf(
    circuit("Dos, pectoraux et jambes", bike, drow to press, pec to lyingCurl, pull to calves),
    circuit("Épaules et hanches", ell, shoulder to abduct, row to extension, rear to adduct),
    circuit("Tirages et jambes", rower, pull to press, tri to curl, drow to calves),
    circuit("Circuit léger", bike, rear to abduct, pec to bridge, row to adduct),
    circuit("Poussées et jambes", ell, shoulder to press, dpull to lyingCurl, tri to extension),
    circuit("Tractions et dips assistés", bike, chin to extension, dip to abduct, rear to calves),
    circuit("Dos et chaîne postérieure", rower, row to lyingCurl, pec to adduct, dpull to bridge)
)

internal data class Step(val index: Int, val number: Int, val total: Int)

// Un tour complet avant de reprendre le premier appareil.
internal fun GymSession.steps(light: Boolean): List<Step> = buildList {
    val rounds = if (light) 1 else stations.maxOf { it.sets }
    for (round in 1..rounds) {
        stations.forEachIndexed { index, station ->
            val total = if (light) 1 else station.sets
            if (round <= total) add(Step(index, round, total))
        }
    }
}

internal const val RECOVERY_MS = 90_000L

internal data class GymProgress(
    val session: Int = 0,
    val position: Int = -1,
    val light: Boolean = true,
    val elapsedMs: Long = 0,
    val recoveryUntilMs: Long = 0,
    val effortStartedAtMs: Long = 0,
    val performance: Performance = Performance()
) {
    val workout get() = gymSessions[session]
    val nextIndex get() = (session + 1) % gymSessions.size
    val inProgress get() = position >= 0

    fun moveTo(to: Int) = copy(position = to, elapsedMs = 0, recoveryUntilMs = 0, effortStartedAtMs = 0,
        performance = if (to < 0) Performance() else performance.copy(pending = null))

    fun measure(reading: WatchReading): GymProgress {
        if (effortStartedAtMs == 0L || recoveryUntilMs != 0L) return this
        val step = workout.steps(light).getOrNull(position) ?: return this
        val station = workout.stations[step.index]
        val name = station.machine.name + if (step.total > 1) " · Tour ${step.number}" else ""
        val end = effortStartedAtMs + station.seconds * 1000L - elapsedMs
        return copy(performance = performance.add(position, name, reading, effortStartedAtMs, end))
    }

    fun startEffort(nowMs: Long, limit: Long): GymProgress {
        require(recoveryUntilMs == 0L && position in workout.steps(light).indices)
        return copy(elapsedMs = if (elapsedMs >= limit) 0 else elapsedMs, effortStartedAtMs = nowMs,
            performance = if (performance.startedAtMs > 0) performance else performance.copy(startedAtMs = nowMs))
    }

    // Only the start timestamp crosses process boundaries. Use a monotonic clock while visible.
    fun clockAt(wallMs: Long, monotonicMs: Long, limit: Long): EffortClock {
        if (effortStartedAtMs == 0L) return EffortClock(elapsedMs.coerceIn(0, limit))
        val spent = (wallMs - effortStartedAtMs).coerceIn(0, limit)
        return EffortClock((elapsedMs + spent).coerceAtMost(limit), monotonicMs)
    }

    fun pauseEffort(elapsed: Long) = copy(elapsedMs = elapsed, effortStartedAtMs = 0)

    // Pendant la récupération, la position désigne déjà le prochain poste.
    fun completeStep(nowMs: Long): GymProgress {
        val steps = workout.steps(light)
        require(position in steps.indices && recoveryUntilMs == 0L)
        val limit = workout.stations[steps[position].index].seconds * 1000L
        val spent = elapsedMs + if (effortStartedAtMs > 0) (nowMs - effortStartedAtMs).coerceAtLeast(0) else 0
        val seconds = (spent.coerceIn(0, limit) / 1000).toInt()
        val confirmed = performance.copy(
            startedAtMs = performance.startedAtMs.takeIf { it > 0 } ?: (nowMs - seconds * 1000L),
            validatedSeconds = performance.validatedSeconds + (position to seconds)
        )
        val next = copy(performance = confirmed).moveTo(position + 1)
        return if (next.position in steps.indices) next.copy(recoveryUntilMs = nowMs + RECOVERY_MS)
        else next
    }

    fun recoveryRemaining(nowMs: Long) = (recoveryUntilMs - nowMs).coerceAtLeast(0L)

    fun extendRecovery(nowMs: Long): GymProgress {
        require(recoveryUntilMs > 0)
        return copy(recoveryUntilMs = maxOf(nowMs, recoveryUntilMs) + 30_000L)
    }

    fun finish(): GymProgress {
        require(position == workout.steps(light).size)
        return GymProgress(session = nextIndex, light = light)
    }
}
