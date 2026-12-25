# IncidentTrack V3.0

![Version](https://img.shields.io/badge/Version-3.0.0-blue)
![Android](https://img.shields.io/badge/Android-Java%2FXML-green)
![Backend](https://img.shields.io/badge/ASP.NET_Core-10-purple)
![Database](https://img.shields.io/badge/Database-SQLite-blue)
![Authentication](https://img.shields.io/badge/Authentication-JWT-orange)
![Status](https://img.shields.io/badge/Status-Academic_Project-success)

**Application Android de signalement et de suivi des incidents urbains, avec serveur ASP.NET Core centralisé.**

Projet académique — EMSI Marrakech, 4IIR, encadré par **Dr. Mohamed EL GHAZOUANI**.

---

## 1. Présentation du projet

**IncidentTrack** permet de gérer le cycle complet d'un incident urbain :

- le **citoyen** signale un problème, avec photo et localisation ;
- l'**administrateur** valide, affecte un technicien et contrôle les preuves ;
- le **technicien** intervient, envoie la photo avant, la photo après et un commentaire ;
- l'administrateur valide définitivement : l'incident devient **Résolu**.

Architecture client-serveur centralisée : l'application Android ne touche jamais la base directement, elle passe par l'API REST du serveur .NET, qui seul accède à la base SQLite.

## 2. Télécharger l'application

[Télécharger IncidentTrack V3 — GitHub Releases](https://github.com/anouar-baoutoul/incidenttrack-android-dotnet/releases)

Le fichier `app-debug.apk` permet d'installer la version de démonstration sur un environnement Android.

**Important :** le serveur .NET doit être démarré pour permettre à l'application de fonctionner.

## 3. Technologies utilisées

| Technologie | Utilisation |
|---|---|
| Java | Développement Android |
| XML | Interfaces graphiques Android |
| Android Studio | Environnement de développement |
| ASP.NET Core 10 | Serveur backend |
| C# | Logique métier du serveur |
| SQLite | Base de données centralisée côté serveur |
| JWT | Authentification et autorisation |
| REST API | Communication client-serveur |
| JSON | Échange de données |
| Swagger | Documentation et test des API |
| Gradle | Compilation Android |
| Git et GitHub | Gestion des versions |

## 4. Fonctionnalités

### Espace citoyen

- Inscription et authentification.
- Création de signalements avec photo.
- Localisation GPS.
- Classification par catégorie et urgence.
- Consultation et suivi de ses signalements.
- Historique et notifications internes.
- Recherche et filtrage.
- Carte des incidents géolocalisés.
- Export PDF de la liste filtrée.

### Espace administrateur

- Authentification sécurisée par rôle.
- Consultation de tous les signalements.
- Validation ou refus des incidents.
- Création des comptes techniciens.
- Affectation nominative des interventions.
- Activation et désactivation des comptes techniciens.
- Réinitialisation des mots de passe.
- Vérification des photos avant et après réparation.
- Validation définitive des interventions.
- Tableau de bord statistique : taux de résolution, répartition par statut, catégorie, urgence et technicien.
- Recherche et export PDF.

### Espace technicien

- Authentification.
- Consultation des interventions affectées.
- Enregistrement de la photo avant réparation.
- Démarrage de l'intervention.
- Enregistrement de la photo après réparation et commentaire.
- Envoi des preuves pour validation.
- Consultation de l'historique et notifications internes.
- Carte GPS et export PDF.

## 5. Comptes de démonstration

Les comptes se créent **localement**, aucun mot de passe n'est fourni dans ce dépôt :

1. **Administrateur** : créé au premier démarrage du serveur, avec l'email et le mot de passe choisis par l'utilisateur (voir étape 3 de l'installation).
2. **Technicien** : créé depuis l'espace administrateur.
3. **Citoyen** : créé depuis le formulaire d'inscription de l'application.

Règle commune : mot de passe de **12 à 128 caractères**, choisi par l'utilisateur, jamais publié ni poussé sur GitHub.

## 6. Architecture générale

```mermaid
flowchart TD
    A[Citoyen] --> D[Application Android Java/XML]
    B[Administrateur] --> D
    C[Technicien] --> D
    D <-->|REST API - JSON - JWT| E[ASP.NET Core 10]
    E --> F[Authentification JWT]
    E --> G[Gestion des incidents]
    E --> H[Gestion des interventions]
    E --> I[Gestion des utilisateurs]
    F --> J[(SQLite centralisée)]
    G --> J
    H --> J
    I --> J
```

### Séquence simplifiée d'un incident

```mermaid
sequenceDiagram
    participant Ci as Citoyen
    participant An as Android
    participant Api as API .NET
    participant Db as SQLite
    participant Ad as Administrateur
    participant Te as Technicien
    Ci->>An: Signalement + photo
    An->>Api: POST /api/incidents (JWT)
    Api->>Db: Enregistrement (Signalé)
    Ad->>Api: Validation + affectation
    Api->>Db: État Assigné
    Te->>Api: Photo avant, En cours
    Te->>Api: Photo après + commentaire
    Api->>Db: État À valider
    Ad->>Api: Validation finale
    Api->>Db: État Résolu
```

## 7. Cycle de vie d'un incident

```mermaid
flowchart TD
    A[Signalement citoyen] --> B[Signalé]
    B --> C{Validation administrateur}
    C -->|Refus| D[Refusé]
    C -->|Acceptation| E[Validé]
    E --> F[Assigné à un technicien]
    F --> G[Photo avant réparation]
    G --> H[En cours]
    H --> I[Photo après et commentaire]
    I --> J[À valider]
    J --> K{Vérification administrateur}
    K -->|Acceptation| L[Résolu]
    K -->|Retour au technicien| H
```

## 8. Installation du projet

### Prérequis

- Git.
- Android Studio et SDK Android compatible avec le projet Gradle.
- JDK compatible avec Gradle.
- SDK .NET 10.
- Émulateur Android.

### Étape 1 — Cloner le dépôt

```powershell
git clone -b anouar-coding https://github.com/anouar-baoutoul/incidenttrack-android-dotnet.git
cd incidenttrack-android-dotnet
```

### Étape 2 — Compiler le serveur .NET

```powershell
dotnet restore .\serveur-dotnet\Incidents.Api.csproj
dotnet build .\serveur-dotnet\Incidents.Api.csproj
```

### Étape 3 — Créer le compte administrateur

Lors du premier lancement uniquement, choisir son propre email et mot de passe (12 caractères minimum), sans les écrire dans le code :

```powershell
$env:IT_ADMIN_EMAIL = "admin@incidenttrack.local"
$secret = Read-Host "Mot de passe administrateur" -AsSecureString
$env:IT_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
```

### Étape 4 — Démarrer le serveur

```powershell
try {
    dotnet run --project .\serveur-dotnet -- --urls http://localhost:5081
} finally {
    Remove-Item Env:IT_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    Remove-Variable secret -ErrorAction SilentlyContinue
}
```

- Serveur : http://localhost:5081
- Documentation Swagger : http://localhost:5081/swagger

Un seul serveur à la fois sur le port 5081 : arrêter l'ancien avec `Ctrl+C` avant de relancer.

### Étape 5 — Compiler Android

Dans un deuxième terminal, à la racine du projet :

```powershell
.\gradlew.bat assembleDebug
```

### Étape 6 — Lancer l'application

1. Ouvrir le projet dans Android Studio.
2. Démarrer un émulateur Android.
3. Cliquer sur **Run**.
4. L'application joint le serveur de l'ordinateur via l'adresse de l'émulateur :

```
http://10.0.2.2:5081
```

5. Créer le compte citoyen, puis se connecter dans l'espace voulu.

## 9. Génération du fichier APK

```powershell
.\gradlew.bat assembleDebug
```

APK généré : `app/build/outputs/apk/debug/app-debug.apk`

Ouvrir son dossier sous Windows :

```powershell
explorer .\app\build\outputs\apk\debug
```

## 10. Structure du projet

```
incidenttrack-android-dotnet/
|
|-- app/
|   |-- src/main/
|   |   |-- java/com/example/incidents/
|   |   |-- res/
|   |   |   |-- layout/
|   |   |   |-- drawable/
|   |   |   |-- values/
|   |   |-- AndroidManifest.xml
|   |-- build.gradle
|
|-- serveur-dotnet/
|   |-- Program.cs
|   |-- AuthEndpoints.cs
|   |-- AuthStore.cs
|   |-- AuthStore.Gestion.cs
|   |-- FinalisationEndpoints.cs
|   |-- IncidentRepository.cs
|   |-- IncidentRepository.Acces.cs
|   |-- IncidentRepository.Statistiques.cs
|   |-- IncidentEtatEndpoints.cs
|   |-- InterventionEndpoints.cs
|   |-- Incidents.Api.csproj
|   |-- App_Data/ (généré localement, base SQLite)
|
|-- gradlew.bat
|-- GUIDE_AUTHENTIFICATION.md
|-- GUIDE_FINALISATION.md
|-- README.md
```

## 11. Principales routes REST API

| Méthode | Endpoint | Description | Accès |
|---|---|---|---|
| GET | `/health` | Vérifier le serveur | Public |
| POST | `/api/auth/register` | Inscription citoyen | Public |
| POST | `/api/auth/login` | Authentification JWT | Public |
| GET | `/api/auth/techniciens` | Liste des techniciens | Admin |
| POST | `/api/auth/techniciens` | Créer un technicien | Admin |
| GET | `/api/gestion/techniciens` | Gestion des techniciens | Admin |
| GET | `/api/statistiques` | Statistiques des incidents | Admin |
| GET | `/api/incidents` | Liste des incidents autorisés | Connecté |
| POST | `/api/incidents` | Créer un signalement | Citoyen |
| GET | `/api/incidents/{id}` | Consulter un incident | Connecté |
| PUT | `/api/incidents/{id}/etat` | Modifier l'état | Selon rôle |
| PUT | `/api/incidents/{id}/affectation` | Affecter un technicien | Admin |
| PUT | `/api/incidents/{id}/avant` | Enregistrer la photo avant | Technicien |
| PUT | `/api/incidents/{id}/intervention` | Soumettre la réparation | Technicien |
| PUT | `/api/incidents/{id}/validation` | Valider la réparation | Admin |
| GET | `/api/incidents/{id}/preuves` | Consulter les preuves | Selon rôle |
| GET | `/api/incidents/{id}/historique` | Consulter l'historique | Selon rôle |
| GET | `/api/notifications` | Consulter les notifications | Connecté |

La liste complète des routes est disponible dans Swagger.

## 12. Base de données SQLite

Base créée automatiquement au démarrage du serveur :

```
serveur-dotnet/App_Data/incidents.db
```

Six tables :

| Table | Rôle |
|---|---|
| `utilisateurs` | Comptes, rôles, mots de passe hachés, version de session |
| `incidents` | Signalements et leur état |
| `interventions` | Interventions des techniciens |
| `incident_photos` | Photos avant et après réparation |
| `incident_acces` | Droits d'accès par incident et par rôle |
| `incident_historique` | Historique des changements d'état |

La base SQLite et ses données ne sont pas distribuées dans le dépôt GitHub.

## 13. Sécurité

- Authentification par jetons JWT signés **HmacSha256**, valables **2 heures**.
- Claims du jeton : identité, rôle, email et version du compte.
- Hachage des mots de passe **PBKDF2 SHA-256**, sel aléatoire, **600 000 itérations**, jamais en clair.
- Mot de passe de 12 à 128 caractères.
- Contrôle des autorisations côté serveur, par rôle : citoyen, technicien, administrateur.
- Création des comptes techniciens réservée à l'administrateur.
- Limitation des tentatives d'authentification.
- Filtrage des incidents selon l'utilisateur connecté.
- Contrôle des transitions d'état du cycle de vie.
- Validation obligatoire des preuves photographiques avant résolution.
- Invalidation des anciennes sessions lors d'un changement de mot de passe ou d'une désactivation de compte.

## 14. Scénario de démonstration

Exemple réalisé : **lampadaire en panne à Guéliz, Marrakech**.

1. Créer le compte citoyen depuis l'application.
2. Créer le compte technicien depuis l'espace administrateur.
3. Se connecter comme citoyen et signaler le lampadaire, catégorie Éclairage public, avec photo.
4. Se connecter comme administrateur, valider le signalement et l'affecter au technicien.
5. Se connecter comme technicien, enregistrer la photo avant, passer l'incident **En cours**.
6. Ajouter la photo après réparation et le commentaire, envoyer en **À valider**.
7. Se reconnecter comme administrateur, vérifier les preuves et valider.
8. Vérifier l'état **Résolu** et le bilan dans les statistiques.

## 15. Limites et perspectives

- Démonstration locale : serveur et base sur la même machine, HTTP local.
- Notifications internes, sans notifications push.
- Carte GPS schématique locale, avec ouverture facultative d'OpenStreetMap après confirmation.
- Export PDF sans les photos.
- Liste et recherche limitées aux derniers incidents accessibles.
- Pour un déploiement public : HTTPS, hébergement du serveur, base distante et audit de sécurité nécessaires.

## 16. Équipe et répartition du travail

Projet académique réalisé en équipe, encadré par **Dr. Mohamed EL GHAZOUANI**.

### Côté Android

| Étudiant | Partie | Fichiers principaux |
|---|---|---|
| Adam Talibi | Incidents et carte | `Demo`, `ListeActivity`, `DetailIncidentActivity`, `ConnexionActivity`, `CarteIncidentsActivity` |
| Yassine Mguadda | Gestion et interventions | `Ecran`, `AdministrationActivity`, `InterventionsActivity`, `NotificationsActivity`, `GestionTechniciens` |
| Anouar Baoutoul | Socle, API et fonctions avancées | `MainActivity`, `SignalementActivity`, `IncidentApi`, `PhotoIncident`, `StatistiquesActivity`, `ExportIncidentsPdf` |

### Côté serveur .NET

| Étudiant | Partie | Fichiers |
|---|---|---|
| Adam Talibi | Base de données SQLite | `IncidentRepository.cs`, `IncidentRepository.Acces.cs`, `IncidentRepository.Statistiques.cs` |
| Yassine Mguadda | États et interventions | `IncidentEtatEndpoints.cs`, `InterventionEndpoints.cs`, `FinalisationEndpoints.cs` |
| Anouar Baoutoul | Socle et authentification | `Program.cs`, `AuthEndpoints.cs`, `AuthStore.cs`, `AuthStore.Gestion.cs`, `Incidents.Api.csproj` |

## 17. Documentation complémentaire

- [Guide d'authentification](GUIDE_AUTHENTIFICATION.md)
- [Guide de finalisation](GUIDE_FINALISATION.md)
- [Versions et téléchargement APK](https://github.com/anouar-baoutoul/incidenttrack-android-dotnet/releases)

---

**IncidentTrack V3.0 — Projet académique**

Android Java/XML · ASP.NET Core 10 · SQLite · JWT

Application destinée à la démonstration académique et aux tests locaux, non prête pour une exploitation en production.
