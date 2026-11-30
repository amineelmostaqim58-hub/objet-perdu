# Objets Perdus – Application Android (Java/XML)

Gestion des objets perdus : déclaration, recherche, photos et notifications.

## Ouvrir et lancer
1. Android Studio → **File > Open** → choisir le dossier `ObjetsPerdus`.
2. Laisser la synchronisation Gradle se terminer (Android Studio télécharge Gradle 8.9 et les dépendances).
   Si Android Studio propose de « mettre à jour le Gradle wrapper » ou l'AGP, acceptez.
3. Lancer sur un émulateur (API 24 minimum, idéalement API 34/35) ou un téléphone.
4. APK : **Build > Build App Bundle(s) / APK(s) > Build APK(s)** → `app/build/outputs/apk/debug/app-debug.apk`.

## Structure
```
app/src/main/java/com/example/objetsperdus/
├── data/        ObjetPerdu (modèle), DatabaseHelper (SQLite), ObjetDao (CRUD)
├── ui/          MainActivity, AjoutObjetActivity, DetailObjetActivity, AProposActivity,
│                ObjetAdapter (ArrayAdapter personnalisé), BadgeUtils
├── network/     NominatimClient (API REST + JSON)
├── receiver/    NetworkReceiver (BroadcastReceiver connectivité)
└── utils/       AppExecutors (threads), ValidationUtils, CorrespondanceUtils,
                 ImageUtils (photos), NotificationHelper
app/src/test/    ValidationUtilsTest (JUnit)
```

## Correspondance avec le cahier des charges
| Exigence | Où |
|---|---|
| ≥ 2 ViewGroups | LinearLayout, RelativeLayout (`item_objet.xml`), FrameLayout, ScrollView |
| ListView + adaptateur | `MainActivity` + `ObjetAdapter` |
| Plusieurs Activity + Intents explicites | `EXTRA_OBJET_ID` transmis Main → Détail → Formulaire |
| Menu + dialogue de confirmation | `menu_main`, `menu_detail`, menu contextuel, `AlertDialog` de suppression |
| Persistance | SQLite (`DatabaseHelper`) |
| CRUD | `ObjetDao` : inserer / rechercher / modifier / supprimer |
| Multithreading + ProgressBar | `AppExecutors` : chargement liste, enregistrement, appel REST, copie photo |
| API native | Caméra, géolocalisation (`LocationManager`), notifications |
| Intent implicite | IMAGE_CAPTURE, GET_CONTENT, DIAL, VIEW geo:, SEND, paramètres de localisation |
| BroadcastReceiver | `NetworkReceiver` (bandeau « Hors connexion ») |
| REST + JSON + erreurs | `NominatimClient` (timeout, pas de réseau, code HTTP, JSON invalide) |
| Validation / permissions / tests | `ValidationUtils`, permissions à l'exécution, `ValidationUtilsTest` |

## Scénario de démonstration
1. Déclarer un objet **perdu** « Clés de voiture », catégorie *Clés*, avec photo (Caméra).
2. Bouton **Ma position** → ProgressBar → l'adresse s'affiche (sur l'émulateur : `...` > *Location* → définir une position puis *Set location*).
3. Déclarer un objet **trouvé** « Trousseau de clés », catégorie *Clés* → notification **« Correspondance possible ! »** → la toucher ouvre le détail.
4. Rechercher « clés », filtrer *Perdus / Trouvés*.
5. Détail → **Appeler**, **Carte**, menu **Partager**, **Modifier** (cocher « Restitué »), **Supprimer** (confirmation).
6. Couper le Wi-Fi/données → bandeau rouge « Hors connexion » (BroadcastReceiver).
7. Fermer puis rouvrir l'application → les données sont toujours là (SQLite).

## Tests
Clic droit sur `app/src/test/.../ValidationUtilsTest` → **Run**.
