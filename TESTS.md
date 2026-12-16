# Vérifications de JobStarter

Vérifications initiales effectuées le 2 décembre 2026. Les essais utilisent exclusivement des profils, offres et documents fictifs.

## Après la simplification du 16 décembre 2026

Le transfert du CV, les rappels, la recherche et le mode démonstration ont été simplifiés. Résultats sur l'émulateur Medium_Phone (API 37), avec le serveur Python lancé :

| Contrôle | Résultat |
|---|---|
| `assembleDebug` et compilation des tests Android | Réussis |
| Tests unitaires JVM | 8 réussis (API Jooble, filtres, octets et progression du transfert, erreur serveur) |
| Tests Android | 7 réussis, 1 ignoré volontairement (persistance après arrêt du processus) : stockage Room et SQLite, filtres, parcours complet, rappel réel, vrai Service avec serveur Python puis serveur indisponible |
| Parcours complet | Exécuté sans clé Jooble (offres fictives), la clé ayant été désactivée seulement pendant le test |
| Appel réel à Jooble | La clé configurée localement est refusée par Jooble (HTTP 403) ; l'application affiche alors un message d'erreur |

Les lignes ci-dessous décrivent les vérifications initiales ; celles concernant les alarmes exactes, la reprogrammation après redémarrage et la confirmation de taille par le serveur ne s'appliquent plus.


## Résultats constatés

| Contrôle | Résultat |
|---|---|
| Compilation `assembleDebug` | Réussie |
| Reconstruction depuis GitHub | Clone neuf de `main`, uniquement `sdk.dir` en configuration locale, puis `assembleDebug assembleRelease` réussis ; aucune clé API nécessaire |
| Tests unitaires JVM | 8 tests réussis : exemple initial, contrat REST Jooble, données absentes, erreurs 403/429, réseau indisponible, filtres, octets et progression du transfert, confirmation de réception |
| Android Lint | Réussi, aucune erreur ; avertissements non bloquants conservés, notamment suggestions de versions, de style et ressources générées inutilisées |
| Serveur Python | 2 tests réussis : réception des octets et rejet d'entrées invalides |
| Room | Création et modification du profil, versions de CV, dédoublonnage et classement des favoris, associations, statut, entretien, suppression en cascade et réouverture de la base vérifiés |
| SQLiteOpenHelper | Insertion, limite à 20, dédoublonnage, ordre, suppression et réouverture vérifiés |
| Parcours UI Android 15 | Profil, vrai sélecteur PDF, autorisation persistante, recherche de démonstration, Fragment, favoris, candidature, statut, entretien, calendrier, statistiques et rotations réussis |
| Filtres combinés | Mot-clé, ville, domaine et contrat vérifiés dans le ViewModel de recherche, avec résultat unique, résultat vide et historique SQLite |
| Rappel réel | Une alarme Android a déclenché une notification ; vérification réussie sur émulateur |
| Notifications refusées | Permission réellement révoquée entre deux processus ; entretien conservé, pas de notification et pas de plantage |
| Arrêt du processus | Profil, CV, candidature et entretien conservés ; le PDF est toujours lisible avec son autorisation persistante |
| Vrai Service Android | PDF transmis à Python depuis le Service, confirmation de réception enregistrée et statut métier conservé ; serveur indisponible correctement signalé |
| Intégrité du PDF reçu | PDF valide d'une page, lu avec un outil PDF ; empreinte SHA-256 identique au fichier envoyé |

Empreinte du PDF fictif vérifié : `f9c95ea9bb679f68de049a3e6ea3f440dbd1a374700961db887bb8f9fe1646a2`. Le même document est fourni dans `exemples/CV_fictif.pdf`.

Le parcours UI a permis de corriger le retour des onglets à leur écran principal et de rendre les messages de confirmation explicitement fermables.

## Commandes habituelles

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
python -m unittest discover -s server_demo -v
```

Lancer `python server_demo/serveur_cv.py` dans un autre terminal pour les tests avec un vrai transfert, puis :

```powershell
.\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.serveurCVDisponible=true' '-Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true'
```

La suite générale exécute les tests de stockage, de parcours, de rappel et de Service. Le test particulier de persistance est volontairement ignoré dans cette suite : il nécessite des données conservées par une exécution précédente et a été exécuté séparément avec succès. Sans `serveurCVDisponible=true`, le test du Service externe est également ignoré.

Les rapports Gradle sont générés dans `app/build/reports` et `app/build/outputs/androidTest-results`. Les captures du parcours et l'empreinte du transfert sont copiées dans `app/build/outputs/connected_android_test_additional_output` lorsque l'émulateur le permet. Ces dossiers ne sont pas versionnés.

## Vérification après arrêt du processus

Ajouter le dossier `platform-tools` du SDK au PATH pour disposer d'`adb`. Sur un appareil de test :

```powershell
.\gradlew.bat connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=com.example.jobstarter.ParcoursTest' '-Pandroid.testInstrumentationRunnerArguments.conserverDonnees=true' '-Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true'
adb shell am force-stop com.example.jobstarter
adb shell am instrument -w -e class com.example.jobstarter.PersistanceProcessusTest -e verifierPersistance true com.example.jobstarter.test/androidx.test.runner.AndroidJUnitRunner
```

Le second test contrôle les données et lit le PDF après la création d'un nouveau processus, puis nettoie les données fictives.

## Vérification du refus des notifications

Après installation des deux APK de test, sur Android 13 ou plus :

```powershell
adb shell pm revoke com.example.jobstarter android.permission.POST_NOTIFICATIONS
adb shell am instrument -w -e class com.example.jobstarter.RappelTest -e notificationsRefusees true com.example.jobstarter.test/androidx.test.runner.AndroidJUnitRunner
adb shell pm grant com.example.jobstarter android.permission.POST_NOTIFICATIONS
```

La révocation est faite hors du processus de test, car Android peut arrêter l'application lors d'un changement de permission.

## Environnement et limites

- Compilation avec Java 21 et Android SDK 37.
- Parcours complet validé sur un émulateur Android 15 / API 35 distinct de l'appareil initial.
- L'image Android 17 initiale présentait des blocages de son interface système, notamment dans le sélecteur de documents. Elle n'est pas utilisée comme preuve d'un parcours UI complet réussi.
- Les tests Room, SQLite et une notification réelle ont également réussi sur l'appareil Android 17 avant le passage à Android 15.
- Aucun appel authentifié réel à Jooble Maroc n'a été exécuté : aucune clé marocaine n'était configurée. Le client REST est testé avec un véritable serveur HTTP de test, et non avec des offres fictives présentées comme des résultats distants.
- Le redémarrage complet de l'appareil, les différentes politiques d'économie d'énergie et l'exécution sur API 26 n'ont pas été vérifiés en conditions réelles. La compatibilité minimale bénéficie des contrôles de compilation et de Lint.
- L'ouverture du PDF avec toutes les applications tierces n'a pas été testée. Le sélecteur, l'import, la lecture du document et la conservation de son accès ont été vérifiés.

## Reconstruction depuis un clone

Vérification réellement effectuée depuis un clone neuf de GitHub, avec un fichier `local.properties` contenant uniquement `sdk.dir`, sans clé Jooble ni configuration de transfert personnalisée :

```powershell
.\gradlew.bat assembleDebug assembleRelease
```

Résultat : `BUILD SUCCESSFUL`, 89 tâches exécutées en 3 min 26 s. Les APK debug et release ont été produits. La variante release n'est pas signée pour une distribution publique.

Un collègue peut donc cloner le dépôt, renseigner son propre SDK dans `local.properties` ou ouvrir le dossier dans Android Studio, puis exécuter `gradlew.bat assembleDebug`. La clé Jooble et le serveur Python restent facultatifs pour compiler et utiliser le mode Démonstration.
