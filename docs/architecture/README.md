# Gestion des incidents · Architecture SQLite

## 1. Qui intervient sur un incident ?

![Qui intervient sur un incident ?](01-contexte.svg)

Les trois profils de démonstration partagent les incidents enregistrés sur le même appareil.

## 2. Où sont enregistrés les signalements ?

![Où sont enregistrés les signalements ?](02-architecture.svg)

Le mode choisi détermine où le signalement est conservé. Les bases du mobile et du serveur sont indépendantes.

## 3. Comment le serveur traite-t-il une demande ?

![Comment le serveur traite-t-il une demande ?](03-serveur.svg)

L’API permet de créer un incident, de consulter les 100 derniers signalements et d’ouvrir un détail par identifiant. Le serveur initialise l’état à `declare`.

## 4. Comment affecter un incident validé ?

![Comment affecter un incident validé ?](04-affectation.svg)

L’administrateur confirme l’affectation dans la fiche. Le statut « Assigné » rend l’incident visible dans les interventions du profil Technicien.

## 5. Quel parcours suit un signalement local ?

![Quel parcours suit un signalement local ?](05-etats.svg)

Le refus clôt le signalement dès son examen. Après validation, le technicien peut démarrer l’intervention puis enregistrer sa résolution.

## 6. Où tourne chaque partie pendant la démonstration ?

![Où tourne chaque partie pendant la démonstration ?](06-deploiement.svg)

En classe, le mode local fonctionne sur le téléphone ou l’émulateur. Pour tester le mode serveur sur émulateur, démarrer également l’API sur le PC.

## Sources du projet

- Profils, stockage et affectation sur Android — [Demo.java](../../mobile-android/app/src/main/java/com/example/incidents/Demo.java), [DetailIncidentActivity.java](../../mobile-android/app/src/main/java/com/example/incidents/DetailIncidentActivity.java) et [InterventionsActivity.java](../../mobile-android/app/src/main/java/com/example/incidents/InterventionsActivity.java).
- Communication HTTP et stockage serveur — [IncidentApi.java](../../mobile-android/app/src/main/java/com/example/incidents/IncidentApi.java), [Program.cs](../../serveur-dotnet/Program.cs) et [IncidentRepository.cs](../../serveur-dotnet/IncidentRepository.cs).
- [Source modifiable des six diagrammes](vues.puml) et [instructions de lancement](../../README.md).

