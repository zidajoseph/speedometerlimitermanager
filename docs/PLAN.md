# Plan d'implémentation

Design retenu : **Halo**, version d'origine (cadran central lumineux, carte Ville à gauche, carte Route à droite, bleu Glace, rouge en alerte).

## 1. Ce que fait l'app

| Sujet | Règle |
|---|---|
| Limites | Deux limites indépendantes, Ville (50) et Route (90). Un appui active ou coupe. Réglables de 20 à 130 par pas de 5. |
| Déclenchement | Au-dessus de la limite. Arrêt 2 km/h en dessous, pour éviter les bips en rafale. |
| Deux limites dépassées | Seule la plus haute sonne. |
| Son Ville | Double bip (880 Hz) toutes les 3 s |
| Son Route | Triple bip plus aigu (1320 Hz) toutes les 1,5 s |
| Musique | Baissée pendant toute l'alerte, puis rétablie. La baisser à chaque bip la ferait « pomper » toutes les 1,5 s. |
| GPS perdu | Après 3 s sans mesure : `– –` à l'écran, aucun bip. |
| À l'arrêt | Sous 3 km/h, affiche 0 (le GPS « bouge » même à l'arrêt). |
| Cadran | De 0 à 140 km/h. Au-delà, l'arc reste plein et le chiffre continue. |

Les réglages et l'état des deux limites sont conservés d'un trajet à l'autre.

## 2. Architecture

Un seul service fait le travail. L'écran, la bulle et le widget ne font qu'afficher son état et lui envoyer des appuis.

```
GPS ──> SpeedSource ──> SpeedFilter ──> LimitMonitor ──> AlertPlayer (bips)
                                             │
Réglages (SettingsStore) ────────────────────┤
                                             v
                                        DriveState
                                   ┌─────────┼─────────┐
                                 écran     bulle     widget
```

| Paquet | Contenu |
|---|---|
| `speed/` | `SpeedSource` (GPS natif, 1 mesure/s), `SpeedFilter` (arrêt, perte de signal, correction) |
| `alert/` | `LimitMonitor` (seuils), `AlertPlayer` (sons et baisse de la musique) |
| `data/` | `SettingsStore` : réglages dans `SharedPreferences`, exposés en `StateFlow` |
| `service/` | `SpeedService` (premier plan, type `location`), `DriveState`, notification, `BootReceiver`, `ActionReceiver` (appuis du widget et de la notification), état des permissions |
| `overlay/` | `BubbleController` (fenêtre, déplacement), `BubbleView` (dessin natif) |
| `widget/` | `LimitsWidget` (`RemoteViews`) |
| `ui/` | Écrans Compose : conduite, limites, réglages, premier lancement |

Pas de Google Play Services, pas d'internet, pas de base de données, pas d'injection de dépendances : le projet est trop petit pour en tirer profit.

## 3. Rester en vie

Le widget ne protège pas l'app. Ce qui la protège, dans l'ordre :

1. Service de premier plan avec notification permanente (vitesse absente de la notification, pour ne pas la redessiner chaque seconde).
2. Exemption d'optimisation de batterie, demandée au premier lancement.
3. `START_STICKY` : Android relance le service s'il a dû le fermer.
4. Démarrage automatique après l'allumage (`BOOT_COMPLETED`).
5. Le widget relance la surveillance d'un appui.

Règles Android vérifiées dans la documentation officielle :

- Lancer un service de position **depuis l'arrière-plan** exige la position « Toujours autoriser » (`ACCESS_BACKGROUND_LOCATION`). Sans elle, le démarrage automatique est impossible, mais l'app et le widget fonctionnent.
- Depuis Android 11, ce choix se fait dans une page de réglages, pas dans une fenêtre. Le premier lancement doit y conduire.
- Un appui sur le widget a le droit de lancer le service de position.
- Le type `location` ne fait pas partie des services interdits au démarrage par Android 15.

**Limite connue :** beaucoup d'autoradios se mettent en veille au lieu de s'éteindre, donc sans `BOOT_COMPLETED` au réveil, et certains ferment les apps à ce moment-là. Cela se vérifie seulement sur ton appareil, d'où l'essai en voiture dès l'étape 1.

## 4. Permissions

| Permission | Pourquoi | Si refusée |
|---|---|---|
| Position précise | Mesurer la vitesse | L'app ne peut pas fonctionner |
| Position « Toujours » | Démarrer avec la voiture | Lancement à la main |
| Superposition | Bulle | Pas de bulle |
| Batterie sans restriction | Éviter la fermeture | Risque de fermeture |
| Notifications (Android 13+) | Voir la notification du service | La surveillance marche, notification masquée |

## 5. Étapes

Le code des étapes 0 à 5 est écrit. Leurs critères « Terminé quand » demandent un essai en voiture et restent à valider.

### Étape 0 : finir le design
- Limites, Réglages, Premier lancement et GPS perdu en style Halo.
- **Terminé quand** tu valides ces écrans.

### Étape 1 : le moteur
- `SpeedSource`, `SpeedFilter`, `SettingsStore`, `SpeedService`, `AlertPlayer`.
- Écran provisoire : vitesse, deux boutons, marche/arrêt, demande de position.
- Écran affiché : il reste allumé tant que l'app est visible.
- Tests : filtre de vitesse, perte de signal, correction, réglages, enchaînement vitesse > alerte.
- **Terminé quand** un trajet réel donne la bonne vitesse et les bons bips, app en arrière-plan comprise.

### Étape 2 : écran de conduite Halo
- Cadran dessiné sur `Canvas`, cartes Ville et Route, état d'alerte, marge restante, GPS perdu.
- Halo fait de traits translucides superposés plutôt que d'un flou, coûteux et mal géré avant Android 9.
- Dimensions proportionnelles à l'écran, car les autoradios déclarent souvent une densité fausse. Vérifié en 1280×720, 1024×600 et 1920×720.
- Police Outfit embarquée (licence libre).
- **Terminé quand** l'écran correspond à la maquette sur les trois tailles.

### Étape 3 : la bulle
- Vitesse et deux boutons au-dessus des autres apps, déplaçable, position mémorisée, tailles compacte et complète.
- Appui sur la vitesse : ouvre l'app. La bulle disparaît quand l'app est à l'écran.
- **Terminé quand** elle tient tout un trajet au-dessus de la navigation.

### Étape 4 : widget et démarrage automatique
- Widget : Ville, Route, marche/arrêt. Mis à jour seulement quand un état change.
- `BootReceiver`, avec option pour le désactiver.
- **Terminé quand** la surveillance reprend seule après avoir coupé puis remis le contact.

### Étape 5 : limites, réglages, premier lancement
- Limites : − / + et valeurs rapides.
- Réglages : volume, baisse de la musique, correction de vitesse, marge avant alerte, bulle, taille, démarrage automatique.
- Premier lancement : permissions une par une, chacune avec son explication, et retour sur ce qui manque.
- **Terminé quand** une installation neuve se configure sans aide.

### Étape 6 : optimisation et version 1.0
- Mesures sur l'autoradio, corrections, essai de deux heures.
- Test de lancement automatique sur émulateur dans la CI (Android 8 et version récente).
- Release signée `v1.0.0`.

## 6. Consommation

| Mesure (app en arrière-plan, bulle visible) | Objectif |
|---|---|
| Processeur | moins de 2 % en moyenne |
| Mémoire | moins de 80 Mo |
| APK de release | moins de 3 Mo |

Ce sont des objectifs, à mesurer à l'étape 6. Pour les tenir : une mesure GPS par seconde, redessin seulement si le chiffre affiché change, aucune animation en continu, écran Compose inactif hors de l'app.

## 7. Risques

| Risque | Réponse |
|---|---|
| L'autoradio ferme l'app en veille | Essai dès l'étape 1, liste blanche de l'appareil, relance par le widget |
| Superposition bloquée par le fabricant | Widget en secours |
| GPS lent ou imprécis | État « GPS perdu », correction réglable |
| Bips mal mélangés avec la radio ou le Bluetooth | Volume réglable, essai avec chaque source sonore |

## 8. Vérifications

- **Automatiques, à chaque push :** tests unitaires, captures des écrans, lint, compilation debug et release, puis trajet simulé sur émulateur (Android 8 et 15).
- **En voiture, par toi :** vitesse réelle, son, bulle, veille et redémarrage. Un émulateur ne reproduit ni le vrai GPS, ni les haut-parleurs, ni la veille de l'autoradio.

## 9. Hors de la version 1.0

Thème clair (Halo est pensé en sombre), limites automatiques selon la route, statistiques de trajet, miles, Android Auto, publication sur le Play Store.
