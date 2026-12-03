# Exporte les contributions sans modifier les sources, l'index ou les branches Git.
[CmdletBinding()]
param(
    [string]$Destination
)

$ErrorActionPreference = 'Stop'
$racine = Split-Path -Parent $PSScriptRoot
if (-not $Destination) {
    $Destination = Join-Path $racine 'output/publication-git-final'
}
$Destination = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Destination)
if (Test-Path -LiteralPath $Destination) {
    throw "Le dossier existe deja : $Destination. Choisir une autre -Destination pour conserver les exports precedents."
}

$commun = @(
    '.gitignore', 'README.md', 'DESIGN-REFONTE.md', 'IncidentsMongo.slnx',
    'settings.gradle', 'app/build.gradle', 'gradlew', 'gradlew.bat',
    'gradle/gradle-daemon-jvm.properties',
    'gradle/wrapper/gradle-wrapper.jar', 'gradle/wrapper/gradle-wrapper.properties',
    'serveur-dotnet/Incidents.Api.csproj', 'serveur-dotnet/Properties/launchSettings.json',
    'app/src/main/res/values/colors.xml', 'app/src/main/res/values/styles.xml',
    'app/src/main/res/drawable/bg_button_primary.xml',
    'app/src/main/res/drawable/bg_button_secondary.xml',
    'app/src/main/res/drawable/bg_card.xml', 'app/src/main/res/drawable/bg_chip.xml',
    'app/src/main/res/drawable/bg_hero.xml', 'app/src/main/res/drawable/bg_input.xml',
    'app/src/main/res/drawable/panneau.xml',
    'docs/architecture/01-contexte.svg', 'docs/architecture/02-architecture.svg',
    'docs/architecture/03-serveur.svg', 'docs/architecture/04-affectation.svg',
    'docs/architecture/05-etats.svg', 'docs/architecture/06-deploiement.svg',
    'docs/architecture/README.md', 'docs/architecture/vues.puml',
    'docs/PUBLICATION-GIT.md', 'scripts/Exporter-Contributions.ps1'
)
$java = 'app/src/main/java/com/example/incidents'
$layout = 'app/src/main/res/layout'
$lots = [ordered]@{
    anouar = @($commun) + @(
        "$java/MainActivity.java", "$java/SignalementActivity.java",
        "$java/CarteIncidentsActivity.java", "$java/IncidentApi.java",
        'app/src/main/AndroidManifest.xml', 'app/src/debug/AndroidManifest.xml',
        'app/src/debug/res/xml/development_network.xml',
        "$layout/activity_main.xml", "$layout/activity_signalement.xml",
        "$layout/activity_carte_incidents.xml", 'serveur-dotnet/Program.cs'
    )
    adam = @(
        "$java/ConnexionActivity.java", "$java/ListeActivity.java",
        "$java/DetailIncidentActivity.java", "$java/Demo.java",
        'app/src/main/res/values/strings.xml',
        "$layout/activity_connexion.xml", "$layout/activity_detail_incident.xml",
        "$layout/item_incident.xml", 'serveur-dotnet/IncidentRepository.cs'
    )
    yassine = @(
        "$java/AdministrationActivity.java", "$java/InterventionsActivity.java",
        "$java/NotificationsActivity.java", "$java/StatistiquesActivity.java",
        "$java/Ecran.java", 'app/src/main/res/menu/navigation.xml',
        "$layout/activity_administration.xml", "$layout/activity_interventions.xml",
        "$layout/activity_notifications.xml", "$layout/activity_statistiques.xml",
        'serveur-dotnet/IncidentEtatEndpoints.cs'
    )
}

# Les ajouts dans ces fichiers appartiennent a Yassine selon les captures fournies.
# La methode est extraite avec un comptage des accolades, jamais avec des numeros de ligne.
$utf8 = New-Object Text.UTF8Encoding($false)
function Lire-Texte([string]$Chemin) {
    return [IO.File]::ReadAllText((Join-Path $racine $Chemin)).Replace("`r`n", "`n")
}
function Ecrire-Texte([string]$Chemin, [string]$Texte) {
    [IO.File]::WriteAllText($Chemin, $Texte, $utf8)
}
$program = Lire-Texte 'serveur-dotnet/Program.cs'
$routes = [regex]::Matches($program, '(?m)^// Active la route[^\n]*\nincidents\.MapIncidentEtatEndpoints\(\);\n\n')
if ($routes.Count -ne 1) {
    throw 'Le bloc de route de Yassine a change. Revoir la separation avant de publier.'
}
$blocRoute = $routes[0].Value
$programBase = $program.Replace($blocRoute, '')
$repository = Lire-Texte 'serveur-dotnet/IncidentRepository.cs'
$signature = '    public async Task<bool> ChangerEtatAsync('
$debut = $repository.IndexOf($signature, [StringComparison]::Ordinal)
if ($debut -lt 0 -or $repository.IndexOf($signature, $debut + 1, [StringComparison]::Ordinal) -ge 0) {
    throw 'La methode ChangerEtatAsync doit etre presente exactement une fois.'
}
$accolade = $repository.IndexOf('{', $debut)
if ($accolade -lt 0) { throw 'Methode ChangerEtatAsync incomplete.' }
$profondeur = 0
$fin = -1
for ($position = $accolade; $position -lt $repository.Length; $position++) {
    if ($repository[$position] -eq '{') { $profondeur++ }
    if ($repository[$position] -eq '}') {
        $profondeur--
        if ($profondeur -eq 0) { $fin = $position + 1; break }
    }
}
if ($fin -lt 0) { throw 'Accolades de ChangerEtatAsync incompletes.' }
if ($fin -lt $repository.Length -and $repository[$fin] -eq "`n") { $fin++ }
$repositoryBase = $repository.Remove($debut, $fin - $debut)

# Verifie que chaque fichier publiable figure exactement dans un lot.
$tous = @($lots.Values | ForEach-Object { $_ })
$doublons = @($tous | Group-Object | Where-Object Count -gt 1)
if ($doublons.Count) { throw "Fichiers en double : $($doublons.Name -join ', ')" }
foreach ($chemin in $tous) {
    if (-not (Test-Path -LiteralPath (Join-Path $racine $chemin) -PathType Leaf)) {
        throw "Fichier manquant : $chemin"
    }
}
$publiables = @(git -C $racine ls-files --cached --others --exclude-standard)
if ($LASTEXITCODE -ne 0) { throw 'Impossible de lire la liste Git.' }
$nonRepartis = @($publiables | Where-Object { $_ -notin $tous })
if ($nonRepartis.Count) { throw "Fichiers sans lot : $($nonRepartis -join ', '). Revoir la repartition." }

[IO.Directory]::CreateDirectory($Destination) | Out-Null
foreach ($responsable in $lots.Keys) {
    $dossierLot = Join-Path $Destination $responsable
    foreach ($chemin in $lots[$responsable]) {
        $cible = Join-Path $dossierLot $chemin
        [IO.Directory]::CreateDirectory((Split-Path -Parent $cible)) | Out-Null
        Copy-Item -LiteralPath (Join-Path $racine $chemin) -Destination $cible
    }
    Ecrire-Texte (Join-Path $Destination "$responsable-fichiers.txt") (($lots[$responsable] -join "`n") + "`n")
}
Ecrire-Texte (Join-Path $Destination 'anouar/serveur-dotnet/Program.cs') $programBase
Ecrire-Texte (Join-Path $Destination 'adam/serveur-dotnet/IncidentRepository.cs') $repositoryBase

# Construit un patch qui ajoute uniquement les deux blocs de Yassine.
function Creer-Ajout([string]$Chemin, [string]$Base, [string]$Final) {
    $lignesBase = $Base.Split([char]10)
    $lignesFinal = $Final.Split([char]10)
    $prefixe = 0
    while ($prefixe -lt $lignesBase.Length -and $prefixe -lt $lignesFinal.Length -and
           $lignesBase[$prefixe] -ceq $lignesFinal[$prefixe]) { $prefixe++ }
    $suffixe = 0
    while ($suffixe -lt ($lignesBase.Length - $prefixe) -and
           $suffixe -lt ($lignesFinal.Length - $prefixe) -and
           $lignesBase[$lignesBase.Length - 1 - $suffixe] -ceq $lignesFinal[$lignesFinal.Length - 1 - $suffixe]) { $suffixe++ }
    if ($lignesBase.Length - $prefixe - $suffixe -ne 0) { throw "Le patch doit etre un ajout pur : $Chemin" }
    $nombreAjouts = $lignesFinal.Length - $prefixe - $suffixe
    $contexteAvant = [Math]::Min(3, $prefixe)
    $contexteApres = [Math]::Min(3, $suffixe)
    $debutContexte = $prefixe - $contexteAvant
    $numero = $debutContexte + 1
    $ancienCompte = $contexteAvant + $contexteApres
    $nouveauCompte = $ancienCompte + $nombreAjouts
    $patch = [Collections.Generic.List[string]]::new()
    $patch.Add("diff --git a/$Chemin b/$Chemin")
    $patch.Add("--- a/$Chemin")
    $patch.Add("+++ b/$Chemin")
    $patch.Add("@@ -$numero,$ancienCompte +$numero,$nouveauCompte @@")
    for ($i = $debutContexte; $i -lt $prefixe; $i++) { $patch.Add(' ' + $lignesBase[$i]) }
    for ($i = $prefixe; $i -lt ($prefixe + $nombreAjouts); $i++) { $patch.Add('+' + $lignesFinal[$i]) }
    for ($i = $prefixe; $i -lt ($prefixe + $contexteApres); $i++) { $patch.Add(' ' + $lignesBase[$i]) }
    return ($patch -join "`n") + "`n"
}
$patch = (Creer-Ajout 'serveur-dotnet/Program.cs' $programBase $program) +
         (Creer-Ajout 'serveur-dotnet/IncidentRepository.cs' $repositoryBase $repository)
Ecrire-Texte (Join-Path $Destination 'yassine-serveur.patch') $patch
$fichiersYassine = @($lots.yassine) + @('serveur-dotnet/Program.cs', 'serveur-dotnet/IncidentRepository.cs')
Ecrire-Texte (Join-Path $Destination 'yassine-fichiers.txt') (($fichiersYassine -join "`n") + "`n")

Add-Type -AssemblyName System.IO.Compression.FileSystem
foreach ($responsable in $lots.Keys) {
    [IO.Compression.ZipFile]::CreateFromDirectory(
        (Join-Path $Destination $responsable),
        (Join-Path $Destination "$responsable.zip"))
    Write-Output "$responsable : $($lots[$responsable].Count) fichiers dans $responsable.zip"
}
Write-Output "Yassine : patch supplementaire sur Program.cs et IncidentRepository.cs."
Write-Output "Exports : $Destination"
Write-Output 'Aucun commit, push ou changement des sources realise.'
