# IncidentTrack — Authentification et suivi

Mise à jour de la version 0231c81 (PR #5). Conserve les écrans, incidents et preuves. Aucune base ni aucun mot de passe inclus.

## Installation

Arrêter le serveur (Ctrl+C). Sauvegarder le dossier serveur-dotnet/App_Data hors du dépôt. Créer la branche feature/authentification-jwt depuis anouar-coding. Extraire le ZIP à la racine du projet. Compiler :

```powershell
dotnet build .\serveur-dotnet\Incidents.Api.csproj
```

Premier lancement :

```powershell
$env:IT_ADMIN_EMAIL = Read-Host "Email administrateur de test"
$secret = Read-Host "Mot de passe de test (12 caracteres minimum)" -AsSecureString
$env:IT_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
try { dotnet run --project .\serveur-dotnet -- --urls http://localhost:5081 } finally { Remove-Item Env:IT_ADMIN_PASSWORD -ErrorAction SilentlyContinue; Remove-Variable secret -ErrorAction SilentlyContinue }
```

Les démarrages suivants ne nécessitent plus ces variables. Dans un deuxième terminal : ` .\gradlew.bat assembleDebug ` puis Run dans Android Studio. Adresse émulateur : http://10.0.2.2:5081. HTTP réservé aux tests locaux avec comptes et photos fictifs.

## Parcours de validation

- Admin : connexion, menu ⋮ > Créer un technicien.
- Citoyen : inscription, connexion, signalement avec photo.
- Admin : validation, affectation nominative.
- Technicien affecté : photo avant, démarrage, photo après, commentaire, soumission.
- Admin : consulter les preuves, accepter ou retourner la réparation.
- Citoyen : consulter le statut et l'historique. Menu ⋮ > Notifications.
- Tester avec deux citoyens et deux techniciens : chacun ne voit que ses incidents. Vérifier 401 sans jeton, 403 mauvais rôle, 404 incident d'autrui, 409 transition invalide. Tester déconnexion et redémarrage.

## Architecture

Android Java/XML → ASP.NET Core JWT → SQLite. PBKDF2 SHA256 600 000 itérations avec sel, jeton HS256 de deux heures, limitation des tentatives de connexion. Inscription publique limitée aux citoyens. Le serveur décide des autorisations et du périmètre des incidents.

| Route | Rôle |
|---|---|
| POST /api/auth/register | Public, citoyen uniquement |
| POST /api/auth/login | Public |
| GET/POST /api/auth/techniciens | Admin |
| GET /api/incidents | Périmètre du compte |
| POST /api/incidents | Citoyen |
| PUT /api/incidents/{id}/etat | Admin ou technicien affecté selon transition |
| PUT /api/incidents/{id}/affectation | Admin |
| PUT /api/incidents/{id}/avant et /intervention | Technicien affecté |
| PUT /api/incidents/{id}/validation | Admin |
| GET /api/incidents/{id}/preuves et /historique | Périmètre du compte |
| GET /api/notifications | Périmètre du compte |

## Limites

Les anciennes données sans propriétaire restent visibles de l'admin ; les anciens incidents actifs non affectés peuvent être affectés. Pas de réaffectation dans cette version. Historique à partir de l'installation, sans identité de l'acteur ; notifications consultables, pas de push. Les statistiques restent limitées aux 100 derniers incidents accessibles. Sessions en mémoire, invalidées au redémarrage. Pas de récupération du mot de passe, MFA, vérification email ou révocation individuelle. Swagger disponible en développement, mais son bouton Authorize n'est pas configuré. Mettre à jour les dépendances et effectuer un audit avant tout déploiement réel.

## Git

Après tests, sélectionner uniquement les sources et ce guide, jamais App_Data, secrets ou photos. Commit, push de feature/authentification-jwt et PR vers anouar-coding.
