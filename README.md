# IncidentTrack

Application académique de gestion des incidents urbains. Android Java/XML, API REST ASP.NET Core 10, SQLite. Trois espaces : citoyen, administrateur et technicien.

## Parcours
Citoyen : signalement et photo facultative → administrateur : validation et affectation → technicien : photo avant, intervention, photo après et commentaire → administrateur : vérification et résolution → citoyen : suivi.

## Installation
Prérequis : SDK .NET 10, Android Studio et SDK Android compatible avec app/build.gradle, JDK compatible avec Gradle. À la racine :

```powershell
dotnet build .\serveur-dotnet\Incidents.Api.csproj
```

Au premier lancement uniquement, configurer `IT_ADMIN_EMAIL` et `IT_ADMIN_PASSWORD` (voir GUIDE_AUTHENTIFICATION.md). Démarrer `dotnet run --project .\serveur-dotnet -- --urls http://localhost:5081`. Dans un autre terminal : ` .\gradlew.bat assembleDebug `. Lancer l’application dans Android Studio. Adresse émulateur `http://10.0.2.2:5081`. Swagger : `http://localhost:5081/swagger/index.html`.

## Architecture
```mermaid
flowchart TD
    A[Citoyen] --> D[Android Java/XML]
    B[Administrateur] --> D
    C[Technicien] --> D
    D -->|REST + JWT| E[ASP.NET Core]
    E --> F[(SQLite)]
```

## Fonctionnalités
Authentification par rôle, inscription citoyen, gestion des techniciens, photos et validation, affectation nominative, historique et notifications consultables, carte de coordonnées GPS, statistiques graphiques, recherche et PDF.

## Données et sécurité
Les droits sont vérifiés sur le serveur. Les mots de passe sont hachés avec PBKDF2. Les jetons JWT sont invalidés au redémarrage et lors d’un changement de mot de passe ou d’état du compte. Voir les guides d’authentification et de finalisation pour les limites et les tests. HTTP local uniquement avec données fictives. Pas de données, photos ni secrets réels dans le dépôt. Ce prototype n’est pas prêt pour une exploitation publique sans HTTPS, audit et tests.
