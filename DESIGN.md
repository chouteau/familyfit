---
name: HeavyFit
description: Un rendez-vous sportif familial, joyeux et encourageant.
colors:
  bg: "#101215"
  surface: "#22262c"
  sidebar: "#191c21"
  raised: "#343941"
  hover: "#414751"
  ink: "#f6f7fa"
  muted: "#c1c7ce"
  accent: "#ff832e"
  accent-hover: "#ffa05c"
  accent-soft: "#482d1c"
  line: "#393f47"
  control-line: "#79828e"
  success: "#88dfba"
  success-soft: "#163c32"
  warning: "#ffd285"
  warning-soft: "#48351b"
  error: "#ffaaa6"
  error-soft: "#49262c"
typography:
  display:
    fontFamily: "Nunito Sans, sans-serif"
    fontSize: "clamp(1.8rem, 2.7vw, 2.8rem)"
    fontWeight: 900
    lineHeight: 1.16
    letterSpacing: "-0.025em"
  headline:
    fontFamily: "Nunito Sans, sans-serif"
    fontSize: "1.55rem"
    fontWeight: 850
    lineHeight: 1.25
    letterSpacing: "-0.02em"
  title:
    fontFamily: "Nunito Sans, sans-serif"
    fontSize: "1.1rem"
    fontWeight: 800
    lineHeight: 1.3
  body:
    fontFamily: "Nunito Sans, sans-serif"
    fontSize: "16px"
    lineHeight: 1.5
  label:
    fontFamily: "Nunito Sans, sans-serif"
    fontSize: "0.86rem"
    fontWeight: 750
rounded:
  card: "16px"
  button: "11px"
  control: "9px"
  nav: "13px"
spacing:
  calendar-gap: "clamp(18px, 3vw, 42px)"
  member-gap: "14px"
  page-block: "30px"
  page-inline: "32px"
components:
  button-primary:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.bg}"
    rounded: "{rounded.button}"
    padding: "10px 18px"
  button-secondary:
    backgroundColor: "{colors.raised}"
    textColor: "{colors.ink}"
    rounded: "{rounded.button}"
    padding: "10px 18px"
  button-orange:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.bg}"
    rounded: "{rounded.button}"
    padding: "10px 18px"
  input:
    backgroundColor: "{colors.bg}"
    textColor: "{colors.ink}"
    rounded: "{rounded.control}"
    padding: "10px 12px"
  navigation-active:
    backgroundColor: "{colors.accent}"
    textColor: "{colors.bg}"
    rounded: "{rounded.nav}"
    padding: "14px 17px"
  status-completed:
    backgroundColor: "{colors.success-soft}"
    textColor: "{colors.success}"
    rounded: "{rounded.control}"
    padding: "5px 9px"
  member-card:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    rounded: "{rounded.card}"
    padding: "18px 16px"
---

# Design System: HeavyFit

## Overview

**Creative North Star: "Le rendez-vous sportif en famille"**

Le site reprend la palette du lecteur d’exercices Android. Les panneaux gris foncé se détachent du fond anthracite. L’orange du pélican indique la page active, la progression et les actions principales.

Le système privilégie la lisibilité et une progression familiale bienveillante. Les composants restent de vrais liens, boutons, formulaires et tableaux. Les données illustratives portent un repère visible, distinct des données réelles.

**Key Characteristics:**
- Anthracite, panneaux gris foncé et orange vif.
- Typographie arrondie, boutons généreux et cartes souples.
- Historique des séances reçues et indication des séances partielles.
- Navigation et consultation adaptées au téléphone.

## Colors

### Palette de l’application

Le fond `bg` (#101215), les panneaux `surface` (#22262C), le texte secondaire `muted` (#C1C7CE) et l’orange `accent` (#FF832E) correspondent aux couleurs du lecteur Android. Les panneaux secondaires, le menu et les champs utilisent des nuances distinctes de gris. Les QR codes conservent leur fond blanc pour la lecture par téléphone.

**The Action Contrast Rule.** Sur les boutons orange vif, le texte est anthracite. Sur les panneaux sombres, les liens sont orange et les textes secondaires gris clair.

**The Labeled Status Rule.** Chaque statut combine couleur, pictogramme et libellé. Dans le tableau compact, le libellé reste disponible pour les lecteurs d’écran.

## Typography

Nunito Sans est auto-hébergée dans `/fonts/nunito-sans.woff2`, avec repli `sans-serif`, poids variables de 200 à 1000 et `font-display: swap`. Le corps est confortable ; la hiérarchie utilise des titres très gras et des espacements de lettres légèrement resserrés.

Les rôles généraux sont définis dans le frontmatter. Les titres de cartes membre montent à 1.25rem ; les titres du panneau de séance à 1.65rem. Les libellés de statut utilisent généralement 0.8rem, avec des variantes plus compactes dans les jours. Les légendes de synchronisation sont à 0.75rem, puis 0.72rem sur mobile. Ces petites tailles restent réservées aux informations complémentaires.

À 800px et moins, le titre principal passe à 1.9rem et les titres de section à 1.3rem. Les longs titres et informations peuvent revenir à la ligne, y compris dans les cartes et les pastilles d'information.

## Layout

Le cadre desktop combine une barre latérale de 220px, collante sur la hauteur de fenêtre, et une colonne principale réductible. Le contenu centré atteint 1600px, avec un retrait de 30px vertical et 32px horizontal. La barre supérieure mesure 74px. Le calendrier mensuel et les séances du jour sélectionné partagent la largeur disponible.

- À partir de 1650px, le pélican du bilan est agrandi.
- À 1200px et moins : barre latérale de 190px, retrait de contenu de 25px/22px, cartes membres sur trois colonnes.
- À 980px et moins, le détail des séances passe sous le calendrier.
- À 800px et moins : navigation horizontale collante, marque compacte dans la barre supérieure de 55px, contenu en 23px/16px, cartes membres sur deux colonnes et gestion sur une colonne. Le menu de compte conserve son avatar et ses accès aux appareils et à la déconnexion.
- À 450px et moins : illustration du pélican retirée du bilan pour laisser place au texte, formulaires sur une colonne.

Le mois tient sur sept colonnes sans défilement horizontal. Un point orange marque les dates des séances reçues. La sélection montre toutes les séances du jour, classées par heure de début à Paris.

## Elevation & Depth

Les cartes utilisent une ombre noire diffuse et se soulèvent de 2px au survol. Le menu du compte utilise une ombre plus profonde. Les boutons principaux sont pleins et les boutons secondaires ont un contour gris.

## Shapes

Les cartes et grands panneaux partagent des angles doux. Les boutons sont un peu plus compacts ; les champs et statuts utilisent des angles de contrôle. Les avatars sont circulaires, les sélecteurs de membre en capsule. Le calendrier distingue le jour sélectionné par un fond orange et un chiffre anthracite. Éviter d'uniformiser toutes les formes en capsules : chaque famille a sa silhouette.

## Components

- Les actions principales ont un fond orange, les actions secondaires un fond gris. Le focus est un contour orange de 3px.
- Les champs ont un fond anthracite et un contour gris. Les messages de validation rouges restent proches du champ.
- **Navigation :** liens avec icônes et libellés, sélection sur fond orange avec texte et icône anthracite. Sur téléphone, conserver les libellés et l'accès au compte dans un menu natif `details`/`summary` accessible au clavier.
- **Cartes membre :** avatar, prénom, repères utiles, statut et action alignés dans une colonne. Les noms longs restent contenus. Les couleurs d'avatar servent à reconnaître les membres, sans classement de performance.
- Une séance partielle porte la mention « Partielle ». Un jour vide ne crée aucune obligation.
- Le calendrier indique le membre actif avec `aria-current` et le jour sélectionné avec `aria-pressed`. Le détail est annoncé avec `aria-live="polite"`.
- **Mouvement :** transitions brèves de 150ms sur les actions et de 180ms sur les cartes. Avec `prefers-reduced-motion`, retirer transitions et animations et conserver un défilement immédiat.

## Do's and Don'ts

### Do:
- Construire des composants réels à partir des compositions approuvées.
- Conserver les libellés d'état, le focus visible et les messages de validation.
- Garder le compte accessible sur mobile et le calendrier lisible sans défilement horizontal.
- Identifier les données de démonstration.

### Don't:
- Utiliser une image de maquette comme interface.
- Utiliser du texte blanc sur les boutons orange vif.
- Introduire un classement par poids ou une inscription publique.
- Présenter une synchronisation Garmin fictive comme une réussite réelle.
