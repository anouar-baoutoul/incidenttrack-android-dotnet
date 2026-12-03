# Publier les contributions IncidentTrack

## Situation vérifiée

Android (`app/`, Gradle à la racine) et le serveur ASP.NET Core (`serveur-dotnet/`) sont dans **un seul dépôt Git**. SQLite est utilisé dans les deux modes ; le nom historique `IncidentsMongo.slnx` ne signifie pas que le serveur utilise MongoDB.

Le contrôle GitHub effectué le 3 décembre 2026 montre une seule branche distante : **`anouar-coding`**. La branche locale courante est `anouar`. `main`, `adam` et `yassine` n'existent pas encore sur le dépôt distant. Les commandes ci-dessous utilisent donc `anouar-coding` comme branche d'intégration.

Le dépôt contient actuellement uniquement `.gitignore` et `README.md` dans ses commits. Les sources Android et .NET sont encore non suivies. Ne pas cliquer sur « Commit 61 files » dans le dossier original : cela réunirait les trois contributions dans un seul commit.

## Répartition

Les noms ci-dessous sont relatifs à `app/src/main/java/com/example/incidents/` pour Java et à `app/src/main/res/layout/` pour les layouts.

| Membre | Java, selon les en-têtes | Layouts correspondants, déduits des écrans | Serveur .NET |
|---|---|---|---|
| Anouar | `MainActivity.java`, `SignalementActivity.java`, `CarteIncidentsActivity.java`, `IncidentApi.java` | `activity_main.xml`, `activity_signalement.xml`, `activity_carte_incidents.xml` | Base de `Program.cs` |
| Adam | `ConnexionActivity.java`, `ListeActivity.java`, `DetailIncidentActivity.java`, `Demo.java` | `activity_connexion.xml`, `activity_detail_incident.xml`, `item_incident.xml` | Base de `IncidentRepository.cs` |
| Yassine | `AdministrationActivity.java`, `InterventionsActivity.java`, `NotificationsActivity.java`, `StatistiquesActivity.java`, `Ecran.java` | `activity_administration.xml`, `activity_interventions.xml`, `activity_notifications.xml`, `activity_statistiques.xml` | `IncidentEtatEndpoints.cs` + deux ajouts dans les fichiers partagés |

Autres attributions explicites : les manifests principal/debug et `development_network.xml` sont à Anouar ; `values/strings.xml` est à Adam ; `menu/navigation.xml` est à Yassine.

Les layouts ne portent pas d'en-tête responsable. Leur répartition ci-dessus est une proposition fondée sur les activités correspondantes. Les fichiers communs sans responsable (configuration Gradle/.NET, couleurs, styles, drawable, documentation) sont regroupés avec le premier lot d'Anouar pour initialiser le projet. Ce regroupement ne prétend pas attribuer leur écriture à Anouar.

Les captures de Yassine montrent aussi deux contributions dans des fichiers partagés :

- l'appel `incidents.MapIncidentEtatEndpoints();` et son commentaire dans `Program.cs` ;
- la méthode `ChangerEtatAsync` dans `IncidentRepository.cs`.

L'export retire ces deux blocs **uniquement des copies exportées** d'Anouar et d'Adam, et les conserve dans `yassine-serveur.patch`. Le dossier de travail original conserve tout son code.

## Préparer les archives

Les archives ont été produites dans `output/publication-git-final/`. Pour refaire un export après une modification, depuis le dossier original :

```powershell
Set-Location 'C:\Users\anoir\Desktop\GitHub\incidenttrack-android-dotnet'
.\scripts\Exporter-Contributions.ps1 -Destination .\output\publication-git-v2
```

Le script refuse d'écraser un export existant et signale les fichiers manquants ou non répartis. Il ne modifie ni les sources, ni l'index Git, ni les branches ; il ne fait aucun commit/push.

Fichiers à transmettre :

- Anouar : `anouar.zip` et `anouar-fichiers.txt`.
- Adam : `adam.zip` et `adam-fichiers.txt`.
- Yassine : `yassine.zip`, `yassine-fichiers.txt` et `yassine-serveur.patch`.

Chacun place ses fichiers dans un dossier de son PC et adapte la variable `$lots` dans les commandes. **Garder le patch et les listes en dehors du clone.** Chacun utilise son propre compte GitHub, avec un accès en écriture au dépôt, et vérifie `git config --get user.name` / `git config --get user.email`. Si ces valeurs sont absentes ou incorrectes, configurer son vrai nom et son adresse GitHub dans son clone avant de committer.

## 1. Anouar : publier Android + routes .NET + socle commun

Exécuter les commandes une par une. En cas d'erreur, s'arrêter avant le commit ou le push. Le chemin de clone doit désigner un **nouveau dossier** ; le dossier original reste disponible.

```powershell
$lots = 'C:\Users\anoir\Desktop\GitHub\incidenttrack-android-dotnet\output\publication-git-final'
$travail = Join-Path $env:USERPROFILE 'incidenttrack-publication-anouar'
git clone --branch anouar-coding --single-branch https://github.com/anouar-baoutoul/incidenttrack-android-dotnet.git $travail
Set-Location $travail
git switch -c anouar
Expand-Archive -LiteralPath "$lots\anouar.zip" -DestinationPath . -Force
git add --pathspec-from-file="$lots\anouar-fichiers.txt"
git diff --cached --stat
git commit -m "Ajout du socle commun et de la contribution Anouar Android et API .NET"
git push -u origin anouar
```

Sur GitHub, [ouvrir la pull request Anouar](https://github.com/anouar-baoutoul/incidenttrack-android-dotnet/compare/anouar-coding...anouar?expand=1), avec **base `anouar-coding`**, puis la fusionner. Adam commence seulement après cette fusion.

## 2. Adam : publier Android + stockage SQLite .NET

Adam utilise son propre PC/compte. Remplacer le chemin de `$lots` par le dossier qui contient les deux fichiers reçus.

```powershell
$lots = 'C:\chemin\vers\les-lots'
$travail = Join-Path $env:USERPROFILE 'incidenttrack-publication-adam'
git clone --branch anouar-coding --single-branch https://github.com/anouar-baoutoul/incidenttrack-android-dotnet.git $travail
Set-Location $travail
git switch -c adam
Expand-Archive -LiteralPath "$lots\adam.zip" -DestinationPath . -Force
git add --pathspec-from-file="$lots\adam-fichiers.txt"
git diff --cached --stat
git commit -m "Ajout de la contribution Adam Android et stockage SQLite .NET"
git push -u origin adam
```

Sur GitHub, [ouvrir la pull request Adam](https://github.com/anouar-baoutoul/incidenttrack-android-dotnet/compare/anouar-coding...adam?expand=1), avec **base `anouar-coding`**, puis la fusionner. Yassine commence seulement après cette fusion.

## 3. Yassine : publier Android + changement d'état .NET

Yassine utilise son propre PC/compte. Son dossier `$lots` doit contenir l'archive, la liste et le patch. Celui-ci ajoute ses deux blocs au code déjà fusionné d'Anouar et d'Adam.

```powershell
$lots = 'C:\chemin\vers\les-lots'
$travail = Join-Path $env:USERPROFILE 'incidenttrack-publication-yassine'
git clone --branch anouar-coding --single-branch https://github.com/anouar-baoutoul/incidenttrack-android-dotnet.git $travail
Set-Location $travail
git switch -c yassine
git apply --check --ignore-space-change "$lots\yassine-serveur.patch"
git apply --ignore-space-change "$lots\yassine-serveur.patch"
Expand-Archive -LiteralPath "$lots\yassine.zip" -DestinationPath . -Force
git add --pathspec-from-file="$lots\yassine-fichiers.txt"
git diff --cached --stat
git commit -m "Ajout de la contribution Yassine Android et changement d'etat .NET"
git push -u origin yassine
```

Si `git apply --check` échoue, ne pas continuer : vérifier d'abord que les deux premières PR sont fusionnées et que les fichiers partagés n'ont pas changé depuis l'export.

Sur GitHub, [ouvrir la pull request Yassine](https://github.com/anouar-baoutoul/incidenttrack-android-dotnet/compare/anouar-coding...yassine?expand=1), avec **base `anouar-coding`**, puis la fusionner.

Les lots contiennent des dépendances entre membres. L'assemblage complet se trouve sur la branche d'intégration après les trois fusions ; les lots d'Anouar et d'Adam seuls ne forment pas encore une application Android complète. Si des contrôles obligatoires exigent une application complète pour chaque PR, il faudra adapter ce découpage avant de fusionner.

## Vérifier le projet assemblé

Dans un clone propre, après les trois fusions :

```powershell
git switch anouar-coding
git pull --ff-only origin anouar-coding
dotnet build .\serveur-dotnet\Incidents.Api.csproj
.\gradlew.bat assembleDebug
dotnet run --project .\serveur-dotnet -- --urls http://localhost:5081
```

Android Studio doit ouvrir la **racine du dépôt**, contenant `settings.gradle`. Il n'y a pas de sous-dossier `mobile-android` dans cette copie. L'APK attendu est `app/build/outputs/apk/debug/app-debug.apk`.

La compilation et le parcours complet Android → API → SQLite n'ont pas été rejoués dans cette préparation Git. Le client Android actuel expose GET/POST ; il n'appelle pas encore la nouvelle route PUT de changement d'état. Cette route serveur et le parcours local SQLite sont donc à tester séparément.

## Si vous souhaitez ensuite appeler la branche principale `main`

Après les trois fusions, depuis un clone propre et à jour :

```powershell
git switch anouar-coding
git pull --ff-only origin anouar-coding
git switch -c main
git push -u origin main
```

Le propriétaire peut ensuite sélectionner `main` dans les paramètres GitHub comme branche par défaut. Cette étape est facultative ; conserver `anouar-coding` comme branche d'intégration fonctionne aussi.
