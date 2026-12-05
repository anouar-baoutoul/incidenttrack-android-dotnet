# IncidentTrack V3.0

![Version](https://img.shields.io/badge/Version-3.0.0-blue)
![Android](https://img.shields.io/badge/Android-Java-green)
![Backend](https://img.shields.io/badge/ASP.NET_Core-10-purple)
![Database](https://img.shields.io/badge/Database-SQLite-blue)
![Authentication](https://img.shields.io/badge/Authentication-JWT-orange)
![Status](https://img.shields.io/badge/Status-Academic_Project-success)

## 1. Présentation du projet

**IncidentTrack** est une application mobile de gestion, de signalement et de suivi des incidents urbains.

Elle permet aux citoyens de signaler des problèmes, aux administrateurs de coordonner leur traitement et aux techniciens de réaliser les interventions avec des preuves photographiques.

Le projet repose sur une architecture client-serveur centralisée utilisant Android, ASP.NET Core et SQLite.

## 2. Télécharger l'application

[Télécharger IncidentTrack V3 — GitHub Releases](https://github.com/anouar-baoutoul/incidenttrack-android-dotnet/releases)

Le fichier `app-debug.apk` permet d'installer la version de démonstration sur un environnement Android.

**Important :** le serveur .NET doit être démarré pour permettre à l'application de fonctionner.

## 3. Technologies utilisées

| Technologie | Utilisation |
|---|---|
| Java | Développement Android |
| XML | Interfaces graphiques |
| Android Studio | Environnement de développement |
| ASP.NET Core 10 | Serveur backend |
| C# | Logique métier |
| SQLite | Base de données centralisée |
| JWT | Authentification et autorisation |
| REST API | Communication client-serveur |
| JSON | Échange de données |
| Swagger | Documentation et test des API |
| Gradle | Compilation Android |
| Git et GitHub | Gestion des versions |

## 4. Fonctionnalités

### Espace citoyen

- Inscription et authentification.
- Création de signalements.
- Ajout de photos.
- Localisation GPS.
- Classification par catégorie et urgence.
- Consultation de ses signalements.
- Suivi de l'état des incidents.
- Historique et notifications internes.
- Recherche et filtrage.
- Carte des incidents géolocalisés.
- Export PDF.

### Espace administrateur

- Authentification sécurisée par rôle.
- Consultation de tous les signalements.
- Validation ou refus des incidents.
- Création des comptes techniciens.
- Affectation nominative des interventions.
- Activation et désactivation des comptes.
- Réinitialisation des mots de passe.
- Vérification des photos avant et après réparation.
- Validation définitive des interventions.
- Tableau de bord statistique.
- Diagrammes circulaires et histogrammes.
- Recherche et export PDF.

### Espace technicien

- Authentification.
- Consultation des interventions affectées.
- Enregistrement de la photo avant réparation.
- Démarrage de l'intervention.
- Enregistrement de la photo après réparation.
- Rédaction d'un commentaire.
- Envoi des preuves pour validation.
- Consultation de l'historique.
- Notifications internes.
- Carte GPS et export PDF.

## 5. Identifiants de démonstration

Les identifiants suivants sont des exemples destinés exclusivement aux tests locaux et à la présentation académique.

| Profil | Adresse e-mail | Mot de passe de démonstration |
|---|---|---|
| Administrateur | admin@incidenttrack.test | Incident@2026 |
| Technicien | tech01@incidenttrack.test | Technicien@2026 |
| Citoyen | citoyen@incidenttrack.test | Citoyen@2026 |

**Attention :** ces comptes ne sont pas automatiquement fournis avec le dépôt. Ils doivent être créés lors de l'installation.

- Le compte administrateur est créé au premier démarrage du serveur.
- Le compte technicien est créé depuis l'espace administrateur.
- Le compte citoyen est créé depuis le formulaire d'inscription.

Ne jamais utiliser ces mots de passe publics dans un environnement réel.

## 6. Architecture générale

```mermaid
flowchart TD
    A[Citoyen] --> D[Application Android]
    B[Administrateur] --> D
    C[Technicien] --> D
    D <-->|REST API - JSON - JWT| E[ASP.NET Core 10]
    E --> F[Authentification et autorisation]
    E --> G[Gestion des incidents]
    E --> H[Gestion des interventions]
    E --> I[Gestion des utilisateurs]
    F --> J[(SQLite)]
    G --> J
    H --> J
    I --> J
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
- Android Studio.
- SDK Android compatible avec le projet Gradle.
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

Lors du premier lancement uniquement :

```powershell
$env:IT_ADMIN_EMAIL = "admin@incidenttrack.test"

$secret = Read-Host "Mot de passe administrateur" -AsSecureString

$env:IT_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
```

Pour reproduire la démonstration locale, saisir le mot de passe administrateur indiqué dans la section 5.

Le mot de passe doit contenir au minimum 12 caractères.

### Étape 4 — Démarrer le serveur

```powershell
try {
    dotnet run --project .\serveur-dotnet -- --urls http://localhost:5081
} finally {
    Remove-Item Env:IT_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    Remove-Variable secret -ErrorAction SilentlyContinue
}
```

Le serveur sera accessible à l'adresse :

http://localhost:5081

La documentation Swagger est accessible à l'adresse :

http://localhost:5081/swagger/index.html

### Étape 5 — Compiler Android

Dans un deuxième terminal, à la racine du projet :

```powershell
.\gradlew.bat assembleDebug
```

### Étape 6 — Lancer l'application

1. Ouvrir le projet dans Android Studio.
2. Démarrer un émulateur Android.
3. Cliquer sur Run.
4. Ouvrir les paramètres du serveur dans IncidentTrack.
5. Configurer l'adresse suivante :

```
http://10.0.2.2:5081
```

6. Tester la connexion.
7. Sélectionner un espace et se connecter.

## 9. Génération du fichier APK

```powershell
.\gradlew.bat assembleDebug
```

Le fichier APK généré se trouve dans :

```
app/build/outputs/apk/debug/app-debug.apk
```

Pour ouvrir son dossier sous Windows :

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
|   |-- IncidentRepository.cs
|   |-- IncidentRepository.Acces.cs
|   |-- IncidentEtatEndpoints.cs
|   |-- InterventionEndpoints.cs
|   |-- Incidents.Api.csproj
|   |-- App_Data/ (généré localement)
|
|-- gradlew.bat
|-- GUIDE_AUTHENTIFICATION.md
|-- GUIDE_FINALISATION.md
|-- README.md
```

## 11. Principales routes REST API

| Méthode | Endpoint | Description |
|---|---|---|
| GET | /health | Vérifier le serveur |
| POST | /api/auth/register | Inscription citoyen |
| POST | /api/auth/login | Authentification JWT |
| GET | /api/auth/techniciens | Liste des techniciens |
| POST | /api/auth/techniciens | Créer un technicien |
| GET | /api/incidents | Liste des incidents autorisés |
| POST | /api/incidents | Créer un signalement |
| GET | /api/incidents/{id} | Consulter un incident |
| PUT | /api/incidents/{id}/etat | Modifier l'état |
| PUT | /api/incidents/{id}/affectation | Affecter un technicien |
| PUT | /api/incidents/{id}/avant | Enregistrer la photo avant |
| PUT | /api/incidents/{id}/intervention | Soumettre la réparation |
| PUT | /api/incidents/{id}/validation | Valider la réparation |
| GET | /api/incidents/{id}/preuves | Consulter les preuves |
| GET | /api/incidents/{id}/historique | Consulter l'historique |
| GET | /api/notifications | Consulter les notifications |

La liste complète des routes est disponible dans Swagger.

## 12. Base de données SQLite

La base est créée automatiquement au démarrage du serveur.

```
serveur-dotnet/App_Data/incidents.db
```

Elle permet de stocker :

- Les utilisateurs.
- Les incidents.
- Les affectations.
- Les interventions.
- Les photos.
- L'historique des changements d'état.

La base SQLite et ses données personnelles ne sont pas distribuées dans le dépôt GitHub.

## 13. Sécurité

IncidentTrack intègre les mécanismes suivants :

- Authentification par jetons JWT.
- Signature HS256.
- Expiration des jetons.
- Hachage des mots de passe avec PBKDF2 et SHA-256.
- Sel aléatoire et 600 000 itérations.
- Contrôle des autorisations côté serveur.
- Protection des endpoints selon les rôles.
- Limitation des tentatives d'authentification.
- Filtrage des incidents par utilisateur.
- Contrôle des transitions d'état.
- Validation obligatoire des preuves de réparation.
- Invalidation des sessions lors des changements de sécurité du compte.

## 14. Scénario de démonstration

1. Créer un compte citoyen.
2. Créer un compte technicien depuis l'administration.
3. Se connecter comme citoyen.
4. Signaler un lampadaire en panne avec une photo.
5. Se connecter comme administrateur.
6. Valider et affecter le signalement au technicien.
7. Se connecter comme technicien.
8. Ajouter la photo avant réparation.
9. Démarrer l'intervention.
10. Ajouter la photo après réparation et un commentaire.
11. Envoyer les preuves pour validation.
12. Se connecter comme administrateur.
13. Vérifier et accepter la réparation.
14. Vérifier que l'incident est affiché comme Résolu.

## 15. Limites et perspectives

- Notifications internes, sans notifications push.
- Carte GPS locale avec ouverture facultative d'OpenStreetMap.
- Export PDF sans photos.
- Liste et recherche limitées aux derniers incidents accessibles.
- HTTPS et audit de sécurité nécessaires pour un déploiement public.
- Possibilité d'évolution vers une base de données distante et un hébergement cloud.

## 16. Équipe de développement

Projet académique réalisé en équipe.

| Étudiant | Contribution principale |
|---|---|
| Anouar Baoutoul | Android, API .NET, intégration et finalisation |
| Adam Talibi | Gestion des incidents, interfaces et stockage SQLite |
| Yassine Mguadda | Administration, interventions et statistiques |

## 17. Documentation complémentaire

- [Guide d'authentification](GUIDE_AUTHENTIFICATION.md)
- [Guide de finalisation](GUIDE_FINALISATION.md)
- [Versions et téléchargement APK](https://github.com/anouar-baoutoul/incidenttrack-android-dotnet/releases)

---

**IncidentTrack V3.0 — Projet académique**

Android Java/XML · ASP.NET Core · SQLite · JWT

Développé dans le cadre d'un projet d'ingénierie informatique.

Application destinée à la démonstration académique et aux tests locaux, non prête pour une exploitation en production.
