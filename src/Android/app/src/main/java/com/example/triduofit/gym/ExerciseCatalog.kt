package com.example.triduofit.gym

internal data class ExerciseEntry(val id: String, val name: String, val group: String, val gear: String, val instruction: String) {
    // The exported clips include extra views of the same movement.
    val clipIds get() = when (id) {
        "ell", "rower" -> listOf(id, "${id}_b")
        "extension" -> listOf(id, "extension_b", "extension_c")
        else -> listOf(id)
    }

    val machine get() = sessionMachines[id]
}

private val sessionMachines = (coreMachines + gymSessions.flatMap { it.stations }
    .flatMap { listOfNotNull(it.machine, it.alternative) }).associateBy { it.id }

internal val exerciseCatalog = listOf(
    ExerciseEntry("bike", "Vélo droit", "Cardio", "Vélo droit", "Pédales opposées, pieds solidaires du pédalier."),
    ExerciseEntry("ell", "Elliptique", "Cardio", "Elliptique", "Les mains suivent les leviers, sans glissement des pieds."),
    ExerciseEntry("rower", "Rameur", "Cardio", "Rameur", "Le siège coulisse, la chaîne reste tendue."),
    ExerciseEntry("press", "Presse à jambes", "Jambes", "Presse à jambes · modèle à confirmer au club", "Le bassin ne décolle pas, les genoux ne se verrouillent pas."),
    ExerciseEntry("pull", "Lat Pulldown", "Dos", "Tirage vertical", "La barre passe devant la tête."),
    ExerciseEntry("row", "Seated Row", "Dos", "Tirage assis", "Les poignées restent parallèles."),
    ExerciseEntry("curl", "Leg curl assis", "Jambes", "Leg curl assis · à confirmer au club", "Le rouleau reste derrière les mollets."),
    ExerciseEntry("shoulder", "Converging Shoulder Press", "Épaules", "Presse épaules", "Les leviers convergent sans se croiser."),
    ExerciseEntry("rear", "Rear Delt", "Épaules", "Pec Fly / Rear Delt", "Poitrine face au dossier, mouvement vers l’extérieur."),
    ExerciseEntry("drow", "Diverging Seated Row", "Dos", "Tirage divergent", "Les poignées s’écartent pendant le tirage."),
    ExerciseEntry("dpull", "Diverging Lat Pulldown", "Dos", "Tirage vertical divergent", "Deux poignées distinctes, aucune barre ajoutée."),
    ExerciseEntry("abs", "Abdominal Crunch", "Tronc", "Abdominal Crunch", "Les bras ne tirent pas sur la tête."),
    ExerciseEntry("ab2", "Abdominal", "Tronc", "Abdominal à rouleau", "Le rouleau accompagne le haut du torse."),
    ExerciseEntry("back", "Back Extension", "Tronc", "Extension lombaire", "Arrêt en position neutre."),
    ExerciseEntry("pec", "Pec Fly", "Pectoraux", "Pec Fly / Rear Delt", "Dos face au dossier, mains vers le centre."),
    ExerciseEntry("tri", "Seated Triceps Press", "Bras", "Presse triceps", "Les poignées bougent, le siège reste fixe."),
    ExerciseEntry("chin", "Chin Assist", "Dos", "Tractions et dips assistés", "La plateforme suit les genoux sur toute la montée."),
    ExerciseEntry("dip", "Dip Assist", "Bras", "Tractions et dips assistés", "Les barres sont fixes, les épaules restent basses."),
    ExerciseEntry("squat", "Squat au banc", "Jambes", "Banc stable", "Contact léger avec le banc, talons au sol."),
    ExerciseEntry("squat_free", "Squat libre", "Jambes", "Poids du corps · sans banc", "Recule les hanches puis remonte en gardant les deux pieds au sol."),
    ExerciseEntry("bridge", "Pont fessier", "Jambes", "Tapis de sol", "Le bassin monte sans cambrure excessive."),
    ExerciseEntry("ell_fixed", "Elliptique mains fixes", "Cardio", "Elliptique", "Avance en alternant les pieds, mains sur les poignées fixes."),
    ExerciseEntry("rower_legs", "Rameur en jambes seules", "Cardio", "Rameur", "Pousse avec les jambes puis replie les genoux sans tirer sur la poignée."),
    ExerciseEntry("walk", "Marche sur tapis", "Cardio", "Tapis de course · à confirmer au club", "Marche à allure régulière au centre du tapis."),
    ExerciseEntry("incline", "Marche inclinée", "Cardio", "Tapis de course · à confirmer au club", "Marche en pente légère, buste droit et pas courts."),
    ExerciseEntry("stairs", "Escalier rotatif", "Cardio", "Escalier mécanique · à confirmer au club", "Pose le pied à plat sur chaque marche et monte régulièrement."),
    ExerciseEntry("recumbent", "Vélo semi-allongé", "Cardio", "Vélo semi-allongé · à confirmer au club", "Pédale le dos calé contre le dossier."),
    ExerciseEntry("airbike", "Vélo à résistance à air", "Cardio", "Air bike · à confirmer au club", "Pédale en poussant et tirant les poignées alternativement."),
    ExerciseEntry("ski", "Tirage ski", "Cardio", "Ergomètre de ski · à confirmer au club", "Tire les deux poignées vers les hanches en fléchissant légèrement les genoux."),
    ExerciseEntry("extension", "Extension des genoux", "Jambes", "Leg extension · à confirmer au club", "Tends les genoux sans les verrouiller puis redescends le rouleau."),
    ExerciseEntry("lying_curl", "Flexion des genoux allongée", "Jambes", "Leg curl couché · à confirmer au club", "Ramène les talons vers les fessiers puis redescends lentement."),
    ExerciseEntry("abduct", "Abduction de hanches", "Jambes", "Abducteurs · à confirmer au club", "Écarte les genoux contre les coussins puis reviens lentement."),
    ExerciseEntry("adduct", "Adduction de hanches", "Jambes", "Adducteurs · à confirmer au club", "Rapproche les cuisses puis laisse-les s’écarter sans forcer."),
    ExerciseEntry("calf_seated", "Mollets assis", "Jambes", "Presse à mollets assise · à confirmer au club", "Monte les talons en poussant sur les avant-pieds, puis redescends."),
    ExerciseEntry("calf_stand", "Mollets debout", "Jambes", "Mollets debout guidés · à confirmer au club", "Élève les talons ensemble et redescends doucement."),
    ExerciseEntry("glute_drive", "Extension de hanches guidée", "Jambes", "Glute drive · à confirmer au club", "Soulève le bassin en contractant les fessiers, sans creuser le dos."),
    ExerciseEntry("kick", "Extension de hanche", "Jambes", "Machine à fessiers · à confirmer au club", "Pousse le pied vers l’arrière puis reviens sans pivoter. Change de côté."),
    ExerciseEntry("hack", "Hack squat guidé", "Jambes", "Hack squat · à confirmer au club", "Fléchis les genoux, dos contre le dossier, puis repousse le chariot."),
    ExerciseEntry("stepup", "Montée sur marche", "Jambes", "Step bas · à confirmer au club", "Monte sur une marche basse puis redescends en contrôlant. Alterne."),
    ExerciseEntry("split", "Fente statique", "Jambes", "Poids du corps", "En position décalée, fléchis les deux genoux puis remonte. Change de côté."),
    ExerciseEntry("goblet", "Squat avec haltère", "Jambes", "Haltère · à confirmer au club", "Tiens l’haltère contre la poitrine et descends comme pour t’asseoir, puis remonte."),
    ExerciseEntry("chest", "Développé guidé", "Pectoraux", "Chest press · à confirmer au club", "Pousse les poignées devant toi puis ramène-les doucement."),
    ExerciseEntry("incline_chest", "Développé incliné guidé", "Pectoraux", "Presse inclinée · à confirmer au club", "Pousse les poignées vers le haut et l’avant puis contrôle le retour."),
    ExerciseEntry("cable_fly", "Écarté vis-à-vis", "Pectoraux", "Double poulie · à confirmer au club", "Rapproche les poignées devant toi, coudes souples, puis ouvre les bras."),
    ExerciseEntry("bench_push", "Pompe inclinée", "Pectoraux", "Banc stable · à confirmer au club", "Mains sur un banc stable, approche la poitrine du banc puis repousse."),
    ExerciseEntry("low_row", "Tirage horizontal à la poulie", "Dos", "Poulie basse · à confirmer au club", "Tire la poignée vers le ventre puis allonge les bras sans te balancer."),
    ExerciseEntry("straight_pull", "Tirage bras tendus", "Dos", "Poulie haute · à confirmer au club", "Ramène la barre de la poulie haute vers les cuisses puis remonte."),
    ExerciseEntry("one_row", "Tirage unilatéral", "Dos", "Poulie réglable · à confirmer au club", "Tire la poignée vers la hanche sans tourner le buste. Change de bras."),
    ExerciseEntry("face_pull", "Tirage corde au visage", "Épaules", "Poulie haute et corde · à confirmer au club", "Tire la corde vers le visage en écartant les mains, puis reviens."),
    ExerciseEntry("lateral", "Élévations latérales guidées", "Épaules", "Machine deltoïdes · à confirmer au club", "Soulève les coudes sur les côtés contre les coussins puis redescends."),
    ExerciseEntry("raise", "Élévations avec haltères", "Épaules", "Haltères · à confirmer au club", "Monte les haltères sur les côtés jusqu’à hauteur des épaules puis redescends."),
    ExerciseEntry("biceps", "Curl guidé", "Bras", "Machine biceps · à confirmer au club", "Fléchis les coudes pour lever les poignées puis contrôle le retour."),
    ExerciseEntry("rope_curl", "Curl marteau à la corde", "Bras", "Poulie basse et corde · à confirmer au club", "Remonte la corde en pliant les coudes, puis redescends."),
    ExerciseEntry("hammer", "Curl marteau avec haltères", "Bras", "Haltères · à confirmer au club", "Plie les coudes en gardant les paumes face à face puis redescends."),
    ExerciseEntry("pushdown", "Extension à la corde", "Bras", "Poulie haute et corde · à confirmer au club", "Déplie les coudes vers le bas puis laisse la corde remonter."),
    ExerciseEntry("bar_push", "Extension à la barre", "Bras", "Poulie haute et barre · à confirmer au club", "Abaisse la barre en tendant les bras, puis freine la remontée."),
    ExerciseEntry("pallof", "Presse antirotation", "Tronc", "Poulie réglable · à confirmer au club", "De profil à la poulie, tends les bras devant toi sans tourner. Change de côté."),
    ExerciseEntry("deadbug", "Extension alternée au sol", "Tronc", "Tapis de sol", "Sur le dos, descends le bras et la jambe opposée sans creuser le dos. Alterne."),
    ExerciseEntry("bird_dog", "Équilibre à quatre appuis", "Tronc", "Tapis de sol", "À quatre appuis, allonge un bras et la jambe opposée puis alterne."),
    ExerciseEntry("side_plank", "Gainage latéral sur les genoux", "Tronc", "Tapis de sol", "En appui sur l’avant-bras et les genoux, soulève le bassin. Change de côté."),
    ExerciseEntry("carry", "Marche sur place lestée", "Tronc", "Haltères · à confirmer au club", "Haltères le long du corps, marche sur place sans pencher le buste."),
)
