# JobStarter

Projet académique Android de recherche de stages et d'emplois, destiné aux étudiants et jeunes diplômés. L'application est en français, fonctionne avec un profil local unique et donne la priorité aux offres au Maroc.

Le code suit une architecture MVVM courte, sans authentification, Firebase, Hilt ni backend métier. Les données personnelles restent sur l'appareil. Le CV est transféré vers un serveur local de démonstration lorsqu'une candidature est enregistrée.

## Fonctionnalités et exigences du sujet

| Fonctionnalité | Réalisation | Exigence associée |
|---|---|---|
| F1 Profil | Consultation et modification des coordonnées, compétences, diplômes et formations | Profil local dans Room |
| F2 CV | Import PDF, ouverture externe, plusieurs versions et choix du CV d'une candidature | Storage Access Framework, autorisation persistante et métadonnées dans Room |
| F3 Offres | Recherche au Maroc, ville, domaine, type, pagination et historique | Retrofit, API REST Jooble et SQLiteOpenHelper |
| F4 Favoris | Ajout sans doublon, suppression et classement par domaine | Persistance Room |
| F5 Candidatures | Association offre/CV, date déclarée, commentaire et cinq statuts | Room et ViewModel de suivi |
| F6 Entretiens | Programmation, modification, notes, chronologie et rappels Android | AlarmManager, BroadcastReceiver et notifications |
| F7 Tableau de bord | Favoris, total des candidatures, répartition par statut et prochains entretiens | Compteurs calculés à partir de Room |
| Détails d'une offre | Véritable `OffreDetailFragment` hébergé dans Compose | Fragment Android obligatoire |
| Transfert du CV | Véritable `TransfertCVService`, lancé à l'enregistrement d'une candidature, avec progression | Service Android de type `dataSync` |

Les quatre onglets **Accueil**, **Offres**, **Candidatures** et **Profil** donnent accès aux neuf écrans demandés. Les favoris se trouvent dans Offres, les CV dans Profil et le calendrier dans Candidatures ou Accueil.

## Prérequis et ouverture du projet

- Android Studio compatible avec Android Gradle Plugin 9.2.1.
- JDK 21 pour Gradle, fourni par Android Studio ou installé séparément.
- Android SDK Platform 37 et Build Tools 37.0.0 dans le SDK Manager.
- Un émulateur ou téléphone Android API 26 minimum. Android 15 / API 35 convient pour les tests.
- Accès à Internet pour la première synchronisation Gradle.
- Python 3 uniquement pour le serveur local de démonstration ; aucun paquet Python supplémentaire n'est nécessaire.

```bash
git clone https://github.com/Houssam-Achhoumate/JobStarter.git
cd JobStarter
```

Dans Android Studio, choisir **Open**, sélectionner le dossier cloné et attendre la synchronisation. Dans les paramètres Gradle, sélectionner un **Gradle JDK 21**. Le fichier `local.properties`, créé localement par Android Studio, indique l'emplacement du SDK et reste exclu de Git.

Configuration conservée : Gradle 9.4.1, AGP 9.2.1 avec Kotlin intégré 2.2.10, plugin Compose 2.2.10, Compose BOM 2026.02.01, `compileSdk = 37`, `targetSdk = 36` et `minSdk = 26`. Le JDK exécutant Gradle est distinct de la cible de bytecode Java, conservée à 11.

Sous Windows :

```powershell
.\gradlew.bat assembleDebug
```

Sur macOS ou Linux, utiliser `./gradlew assembleDebug`. Pour lancer l'application, démarrer un appareil dans Device Manager, sélectionner le module **app**, puis cliquer sur **Run**. L'APK de développement se trouve dans `app/build/outputs/apk/debug/app-debug.apk`.

## Configuration des offres réelles au Maroc

L'API choisie est [Jooble Maroc](https://ma.jooble.org/api/about). Une clé est nécessaire et doit concerner le domaine marocain ; une clé obtenue pour un autre pays ne donne pas automatiquement accès au Maroc. Consulter la [documentation REST officielle](https://help.jooble.org/en/support/solutions/articles/60001448238) pour l'accès et les quotas.

Ajouter dans le fichier **local.properties existant**, sans supprimer sa ligne `sdk.dir` :

```properties
JOOBLE_API_KEY=votre_cle_marocaine
```

Synchroniser et reconstruire l'application. Le client appelle `POST https://ma.jooble.org/api/{cle}` avec des paramètres JSON. La clé n'est pas journalisée et ne doit jamais être ajoutée dans un fichier versionné.

Sans clé, l'application utilise automatiquement six offres fictives marocaines (entreprises marquées « fictif ») et l'écran Offres l'indique. Avec une clé, seules les offres Jooble sont affichées ; en cas d'erreur (réseau, clé refusée), un message s'affiche, sans basculer vers les offres fictives. Pour revenir aux offres fictives, retirer la ligne `JOOBLE_API_KEY` puis reconstruire.

Jooble renvoie notamment un titre, une entreprise, une localisation, un extrait de description, un type d'emploi et un lien. Il ne fournit pas de catégorie structurée dans cette réponse : le domaine complète donc les mots-clés de recherche. Le type filtre les résultats reçus. Seule la première page de résultats (20 offres) est chargée. Les annonces sans type renseigné ne sont pas présentées comme des CDI ou des CDD.

Le domaine des favoris est un classement local modifiable par l'utilisateur. Le lien de l'annonce permet d'accéder à sa description complète. Les offres peuvent conserver la langue d'origine de leur éditeur.

## Parcours conseillé pour une démonstration

1. Enregistrer le profil dans **Profil**.
2. Ouvrir **Gérer mes CV**, puis importer un PDF fictif depuis le sélecteur Android.
3. Dans **Offres**, lancer une recherche (offres fictives si aucune clé n'est configurée).
4. Démarrer le serveur ci-dessous, ouvrir une offre dans son Fragment, l'ajouter aux favoris et enregistrer une candidature avec un CV : le transfert du CV démarre automatiquement.
5. Modifier le statut, programmer un entretien et consulter sa chronologie.
6. Autoriser les notifications pour recevoir le rappel.
7. Consulter les compteurs mis à jour dans **Accueil**.

Un [PDF entièrement fictif d'une page](exemples/CV_fictif.pdf) est fourni pour les essais. Le copier dans les téléchargements de l'émulateur avant de le sélectionner dans l'application.

Un nouvel import de CV ajoute une version et conserve les anciennes associations. Room enregistre uniquement le nom, l'URI et la date du document. Le PDF reste chez le fournisseur choisi : s'il est supprimé ou déplacé hors de ce fournisseur, il peut devenir inaccessible. Une application compatible PDF est nécessaire pour l'ouverture externe.

## Serveur de démonstration et Service Android

Dans un terminal à la racine du projet :

```powershell
python server_demo/serveur_cv.py
```

Le serveur écoute uniquement sur `127.0.0.1:8080`. Son unique endpoint est `POST /cv`, avec un corps `application/pdf` et une taille maximale de 20 Mo. Il conserve les fichiers reçus dans `server_demo/receptions/`, un dossier exclu de Git.

L'émulateur accède au PC avec `http://10.0.2.2:8080/cv`. Cette adresse est déjà configurée pour la version **debug**. Si le port 8080 est occupé :

```powershell
python server_demo/serveur_cv.py --port 8081
```

Puis ajouter localement et reconstruire :

```properties
CV_UPLOAD_URL=http://10.0.2.2:8081/cv
```

Le HTTP sans chiffrement est autorisé seulement vers les adresses locales déclarées dans la configuration **debug**. Le transfert n'est pas configuré dans la version release. L'adresse `10.0.2.2` est propre à l'émulateur et ne désigne pas le PC depuis un téléphone physique.

L'enregistrement d'une candidature démarre un véritable Service de premier plan. Il lit le PDF à partir de son URI, l'envoie au serveur et indique la progression dans une notification et dans l'écran de la candidature. Le résultat (« CV reçu » ou « Échec ») est affiché ; le bouton **Renvoyer le CV au serveur** permet de réessayer, par exemple si le serveur n'était pas lancé.

L'état du transfert est gardé en mémoire et reste séparé du statut de candidature. **Le serveur local n'est pas une entreprise : aucun dépôt de candidature auprès d'un recruteur n'est réalisé.** Utiliser des documents fictifs pour les essais. Le serveur n'a ni compte utilisateur, ni base de données, ni autre API métier. L'arrêter avec `Ctrl+C`.

## Architecture et classes principales

Le principe MVVM utilisé est simple : l'écran affiche un état et appelle une fonction du ViewModel ; le ViewModel effectue le traitement et utilise la base ou l'API ; les changements de données actualisent l'écran.

| Package ou classe | Rôle |
|---|---|
| `MainActivity` | Démarrage, Factory des ViewModels et interface Compose |
| `model` | Profil, CV, offre, favori, candidature, entretien, recherche et statuts |
| `database/JobStarterDatabase` | Base Room, singleton et DAO annoté |
| `database/DatabaseHelper` | Création et gestion classique de l'historique SQLite |
| `api` | Requêtes Jooble, conversion des données et client HTTP du transfert |
| `ProfilViewModel` | Profil et import des versions de CV |
| `repository` | Accès aux données pour chaque ViewModel ; choix entre offres Jooble et offres fictives |
| `OffresViewModel` | Critères, résultats et recherches récentes |
| `FavorisViewModel` | Conservation et classement des offres |
| `CandidaturesViewModel` | Candidatures, entretiens et lancement automatique du transfert |
| `ui` | Écrans Compose, navigation et composants communs |
| `fragment/OffreDetailFragment` | Vrai Fragment Android, avec `onCreateView()` retournant une `ComposeView` |
| `receiver` | Alarme et notification de rappel d'entretien |
| `service/TransfertCVService` | Transfert en premier plan, `onStartCommand()`, `onBind()` et `onDestroy()` |
| `server_demo` | Récepteur Python minimal et ses tests |

Les accès réseau, l'import de documents et SQLiteOpenHelper s'exécutent hors du thread principal. Room utilise des méthodes suspendues pour les écritures et des `Flow` pour observer les données. Les champs des formulaires utilisent notamment `rememberSaveable`.

### Les deux bases locales

- **Room :** cinq entités, avec clés étrangères CV → candidature et candidature → entretien. Les offres sont copiées seulement lorsqu'elles sont ajoutées aux favoris ou associées à une candidature. Aucun téléchargement complet du catalogue distant n'est stocké.
- **SQLiteOpenHelper :** table `RechercheRecente`, requête `CREATE TABLE`, `ContentValues`, parcours de `Cursor`, insertion, consultation et suppression. Les vingt dernières combinaisons distinctes sont conservées.

Les schémas Room exportés sont versionnés dans `app/schemas`. Les bases sont en version 1. Le schéma a été simplifié pendant le développement sans changer de version : si une ancienne version de l'application est installée, la désinstaller avant d'installer la nouvelle.

Git ignore les bases locales, les archives, les PDF et les fichiers de configuration privés. Seul `exemples/CV_fictif.pdf`, vérifié sans information personnelle, est explicitement conservé pour les essais.

### Fragment et rappels

`MainActivity` hérite de `FragmentActivity`. Une destination Compose héberge `OffreDetailFragment` au moyen d'`AndroidFragment`. Ses arguments et la navigation sont conservés lors d'une rotation. Le reste de l'application reste en Compose.

Les rappels sont programmés avec `AlarmManager` une heure avant l'entretien, ou immédiatement si celui-ci commence dans moins d'une heure. Le titre et le lieu sont transmis dans l'`Intent`, puis `RappelReceiver` affiche la notification. Android 13 et plus nécessitent l'autorisation de notification. La modification et la suppression d'un entretien remplacent ou annulent son alarme. L'alarme n'est pas exacte (Android peut la décaler un peu) et elle est perdue si le téléphone redémarre.

### Dépendances ajoutées

| Dépendance | Utilité |
|---|---|
| Room 2.8.5 et KSP 2.3.4 | Entités, DAO et génération de la base Kotlin compatible avec AGP 9 |
| Lifecycle ViewModel/Compose 2.11.0 | États des écrans et observation liée au cycle de vie |
| Navigation Compose 2.10.2 | Navigation entre les écrans |
| Fragment Compose/ktx 1.9.1 | Intégration du Fragment obligatoire |
| Retrofit/Gson 3.0.0 | REST et conversion JSON ; OkHttp fourni avec Retrofit sert aussi au transfert |
| MockWebServer et UI Automator | Tests HTTP et interaction avec le sélecteur de documents, uniquement dans les tests |

## Tests

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
python -m unittest discover -s server_demo -v
```

Avec un émulateur lancé, le serveur Python démarré et exclusivement des données fictives :

```powershell
.\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.serveurCVDisponible=true'
```

Les tests de parcours nettoient les données de l'application : les exécuter sur un émulateur de test. Le contrôle particulier de persistance se lance séparément après un parcours conservant ses données et un arrêt du processus. Le [bilan des vérifications et les commandes détaillées](TESTS.md) distinguent les scénarios exécutés et les limites.

## Références pédagogiques et limites

Les sept supports fournis ont été consultés, y compris leurs captures de code. L'approche reprend les bases Kotlin et POO, les états Compose, les Intent, le cycle de vie du Fragment et du Service, ainsi que le style `DatabaseHelper` du cours SQLite. Les supports du professeur ne sont pas publiés dans ce dépôt.

Room, Retrofit, Storage Access Framework et l'intégration MVVM sont des compléments imposés par le sujet, sans les attribuer à tort aux exemples du cours. Références officielles utiles : [Room 2](https://developer.android.com/jetpack/androidx/releases/room), [ViewModel](https://developer.android.com/topic/libraries/architecture/viewmodel), [documents et SAF](https://developer.android.com/training/data-storage/shared/documents-files), [Fragment dans Compose](https://developer.android.com/develop/ui/compose/migrate/interoperability-apis/views-in-compose#fragments-in-compose), [alarmes](https://developer.android.com/develop/background-work/services/alarms), [Service de premier plan](https://developer.android.com/develop/background-work/services/fgs/service-types).

- Les appels réels à Jooble Maroc restent à valider avec une clé marocaine ; les échanges REST ont été testés avec un serveur HTTP de test.
- La description distante peut être abrégée et certaines informations peuvent être absentes.
- Le transfert est réel vers le serveur local de démonstration, sans envoi à un recruteur.
- Les données et autorisations d'URI sont locales à chaque installation ; GitHub partage le code, pas les profils ou CV.
- Les notifications dépendent des autorisations et des règles d'économie d'énergie Android ; les rappels ne sont pas reprogrammés après un redémarrage du téléphone.
