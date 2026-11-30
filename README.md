# Gestion des incidents — Groupe G4

Application Android de signalement et de suivi des incidents. Un utilisateur décrit un problème, indique le lieu et le niveau d’urgence, puis consulte l’avancement de sa réparation.

**EMSI · Développement Mobile · 2026–2027**  
Enseignante : Salma Oussahi  
Équipe : Anouar Baoutoul, Adam Talibi et Yassine Mguadda

## Fonctionnement

L’application est développée en **Java**, avec des interfaces **XML**. L’écran d’accueil propose deux modes qui utilisent des bases SQLite distinctes.

| Mode | Stockage | Fonctionnalités |
|---|---|---|
| Démonstration locale | Base privée Android `incidents-demo.db` | Trois profils sur le même appareil, photos, localisation, affectation, historique des états et statistiques. Quelques incidents fictifs permettent de commencer la démonstration. |
| Serveur .NET | Fichier SQLite `serveur-dotnet/App_Data/incidents.db` sur le PC | L’application envoie les signalements à une API ASP.NET Core et récupère la liste ou le détail d’un incident au format JSON. |

Les profils locaux partagent les données du téléphone. Pour enregistrer un signalement sur le PC, choisir **Serveur .NET** avant de le créer.

## Démonstration en classe

1. Choisir **Citoyen** et déclarer « Lampe en panne », en salle B12. Sélectionner une catégorie et une urgence, ajouter une photo si nécessaire, puis confirmer l’envoi.
2. Ouvrir **Filtrer par urgence** dans le menu de la barre supérieure. Toucher le signalement pour consulter sa fiche.
3. Utiliser **Changer d’espace** et choisir **Administrateur**. Valider le signalement, puis l’affecter au technicien.
4. Depuis **Technicien**, ouvrir l’intervention, la démarrer puis la marquer comme résolue.
5. Revenir dans **Citoyen** pour consulter l’historique et évaluer la réparation. Le tableau de bord administrateur permet de consulter les statistiques.

Le parcours local suit les états **Signalé → Validé → Assigné → En cours → Résolu**. L’administrateur peut aussi refuser un signalement. Les changements sont consultables dans l’application.

## Lancer l’application

### Android et SQLite local

Ouvrir le dossier [mobile-android](mobile-android/) dans Android Studio, installer le **SDK Android 37** et laisser Gradle synchroniser le projet. Sélectionner un émulateur ou un appareil sous **Android 7.0 (API 24)** ou version ultérieure, puis cliquer sur **Run ▶**. La première ouverture d’un profil local initialise sa base SQLite.

Pour produire l’APK depuis PowerShell, à la racine du dépôt :

```powershell
cd mobile-android
.\gradlew.bat assembleDebug
```

L’APK généré se trouve dans `mobile-android/app/build/outputs/apk/debug/app-debug.apk`.

### Android avec le serveur ASP.NET Core

Installer le **SDK .NET 10**. Depuis la racine du dépôt, lancer :

```powershell
dotnet restore ./serveur-dotnet
dotnet run --project ./serveur-dotnet -- --urls http://localhost:5081
```

Le pilote `Microsoft.Data.Sqlite` est restauré via NuGet. L’API crée le fichier SQLite au démarrage. Dans Visual Studio Community, on peut aussi ouvrir [IncidentsMongo.slnx](IncidentsMongo.slnx) et lancer le profil **Incidents.Api**.

Sur le PC, ouvrir [la liste des incidents](http://localhost:5081/api/incidents). Une réponse `[]` indique que la liste est vide. Dans l’émulateur Android Studio, choisir **Serveur .NET** et envoyer un signalement. Actualiser la page sur le PC pour vérifier sa présence. Le client de développement utilise `http://10.0.2.2:5081` pour joindre le PC depuis l’émulateur.

| Méthode | Route | Action |
|---|---|---|
| GET | `/api/incidents` | Lister les incidents |
| GET | `/api/incidents/{id}` | Consulter un incident |
| POST | `/api/incidents` | Enregistrer un signalement |

## Notions Android mises en pratique

- **ListView et ArrayAdapter** : afficher les incidents sur deux lignes, filtrer par urgence et actualiser la liste après une modification.
- **Intent et extras** : transmettre l’identifiant de l’élément sélectionné à l’activité de détail.
- **Menus et dialogues** : accéder aux actions depuis l’ActionBar ou un PopupMenu et confirmer un signalement avec un AlertDialog.
- **Cycle de vie** : observer les appels de MainActivity dans Logcat avec le filtre `IncidentsCycle`. Pour tester la rotation, sélectionner une urgence, pivoter l’émulateur et vérifier que le filtre reste sélectionné.

## Équipe et contributions

Chaque fichier Java ou XML porte un en-tête indiquant son rôle et son responsable.

| Étudiant | Responsabilités | Fichiers Android | Branche prévue |
|---|---|---:|---|
| Anouar Baoutoul | Accueil, signalement, carte et client HTTP. Routes de l’API côté .NET. | 10 | `anouar` |
| Adam Talibi | Choix du profil, liste, détail et stockage SQLite sur Android et côté serveur. | 10 | `adam` |
| Yassine Mguadda | Administration, interventions, notifications, statistiques et navigation commune. | 10 | `yassine` |

Chaque membre publie sa contribution depuis son compte GitHub sur sa branche, puis ouvre une pull request vers `main`.

## État des vérifications

L’APK de développement a été compilé et sa signature vérifiée. La création et la relecture persistante d’un incident côté serveur ont été testées sur une base SQLite temporaire avec le pilote disponible localement. La restauration NuGet sur le poste de présentation, la rotation sur émulateur et le parcours complet Android → API .NET → SQLite restent à valider.

## Références

- [Android Developers — Stocker des données avec SQLite](https://developer.android.com/training/data-storage/sqlite)
- [Android Developers — Réseau de l’émulateur](https://developer.android.com/studio/run/emulator-networking)
- [Microsoft Learn — Microsoft.Data.Sqlite](https://learn.microsoft.com/dotnet/standard/data/sqlite/)
