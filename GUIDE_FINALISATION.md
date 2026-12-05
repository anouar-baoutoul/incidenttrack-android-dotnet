# IncidentTrack V3 — finalisation

Mise à jour de la branche anouar-coding, commit d’authentification 5652861. Les sources de connexion et preuves restent compatibles. Aucune base ni secret inclus. Arrêter le serveur, sauvegarder App_Data, créer feature/finalisation-ui, extraire le ZIP à la racine du dépôt, compiler .NET puis Android. Les utilisateurs existants conservent leur mot de passe. Le serveur ajoute les colonnes actif et version au démarrage. Reconnexion nécessaire.

## Fonctions
- Menu ⋮ : carte GPS (projection locale des coordonnées, sans fond de rues ; ouverture facultative d’OpenStreetMap dans le navigateur), recherche par texte et statut, filtre urgence, export PDF de la liste affichée (sans photos).
- Administration : graphiques par état, catégorie et urgence ; nombre d’affectations par technicien. Les agrégats portent sur l’intégralité de la base. La liste, la carte et l’export restent limités aux 100 derniers incidents accessibles.
- Menu ⋮ > Gérer les techniciens : liste, désactivation, réactivation, réinitialisation du mot de passe. Pas de désactivation si intervention active. Un changement de mot de passe ou d’état révoque les jetons précédents. L’admin ne peut pas modifier les comptes citoyens via ces routes.
- Swagger : Authorize avec JWT (login puis copier token sans le préfixe Bearer). L'indication de sécurité Swagger est globale, même si les routes de connexion/inscription restent publiques côté serveur.
- Icône de lancement.

## Tests à effectuer sur Windows
1. dotnet build puis dotnet run. Vérifier /health et Swagger.
2. Gradle assembleDebug et Run. Tester les comptes existants et un nouveau signalement avec coordonnées et photo.
3. Administrateur : affecter, consulter statistiques, export PDF, recherche.
4. Technicien : photos avant/après et validation de bout en bout.
5. Créer un technicien de test sans intervention, désactiver/réactiver, réinitialiser le mot de passe et vérifier le rejet de son ancien jeton. Tester aussi le blocage si intervention active.
6. Vérifier les rôles et l’isolation des comptes (401,403,404,409), redémarrage et persistance.

## Limites
Prototype académique, HTTP seulement pour émulateur local. Pas de fond de carte réel intégré, pas de géocodage des adresses, pas de réaffectation, de notification push ou de récupération autonome du mot de passe. Pas de configuration HTTPS de production fournie. Ne jamais publier la base, les photos ou les secrets. Avant déploiement public : audit, tests, HTTPS, sauvegardes, politiques de confidentialité et gestion des données. Les tests de compilation .NET et Android doivent être effectués sur le PC.
