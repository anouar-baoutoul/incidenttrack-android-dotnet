# Incident Reporting Android App

## Description

Application mobile Android permettant de signaler, gérer et suivre les incidents au sein d’un établissement : pannes matérielles, problèmes réseau, problèmes de propreté, etc.

L’application mobile est développée avec **Java et XML sous Android Studio**. Elle communique avec un **backend .NET**, qui gère les données stockées dans **MongoDB**.

## Objectifs

- Faciliter le signalement des incidents.
- Permettre l’ajout de photos et d’une localisation.
- Affecter les incidents à des techniciens.
- Suivre leur état : déclaré, en cours, résolu.
- Notifier les utilisateurs des changements de statut.
- Consulter les statistiques des incidents.

## Technologies

| Composant | Technologie |
|-----------|-------------|
| Application mobile | Android |
| Langage mobile | Java |
| Interface utilisateur | XML |
| Environnement de développement mobile | Android Studio |
| Backend | .NET |
| Base de données | MongoDB |

## Architecture

L’application repose sur trois composants :

- **Application Android :** interfaces et interactions avec les utilisateurs.
- **Backend .NET :** traitement des demandes et gestion des incidents.
- **MongoDB :** stockage des données.

Les échanges suivent cette organisation :

Application Android (Java / XML) ↔ Backend .NET ↔ MongoDB

L’application Android accède aux données par l’intermédiaire du backend.

## Rôles des utilisateurs

### Utilisateur

- Déclarer un incident.
- Ajouter une photo et une localisation.
- Consulter ses incidents et suivre leur état.
- Recevoir les notifications de changement de statut.

### Technicien

- Consulter les incidents qui lui sont affectés.
- Mettre à jour l’avancement des interventions.
- Marquer les incidents comme résolus.

### Administrateur

- Gérer les incidents.
- Affecter les incidents aux techniciens.
- Consulter le tableau de bord et les statistiques.

## Cycle de vie d’un incident

1. **Déclaré :** l’utilisateur soumet un incident.
2. **En cours :** un technicien prend en charge l’incident.
3. **Résolu :** l’intervention est terminée.

## Prérequis de développement

- Android Studio et le SDK Android.
- Un JDK compatible avec la configuration du projet Android.
- Le SDK .NET correspondant à la version du backend.
- Une instance MongoDB accessible au backend.
- Un appareil Android ou un émulateur pour les tests.

## Configuration

1. Ouvrir le projet mobile dans Android Studio.
2. Configurer la connexion à MongoDB dans les paramètres du backend.
3. Démarrer le backend .NET.
4. Configurer l’adresse du backend dans l’application Android.
5. Exécuter l’application sur un émulateur ou un appareil Android.

Les versions requises, les commandes de lancement et les paramètres exacts seront précisés selon la configuration finale du projet.

## État du projet

Projet en phase de conception et de développement. Les fonctionnalités décrites représentent le périmètre prévu ; leur disponibilité dépend de l’avancement.

## Étapes de développement

- [ ] Initialisation du projet Android
- [ ] Mise en place du backend .NET
- [ ] Configuration de MongoDB
- [ ] Connexion de l’application Android au backend
- [ ] Création des interfaces XML
- [ ] Authentification et gestion des rôles
- [ ] Déclaration des incidents
- [ ] Ajout de photos et localisation
- [ ] Affectation des incidents aux techniciens
- [ ] Gestion des statuts
- [ ] Notifications
- [ ] Tableau de bord et statistiques
- [ ] Tests et validation
