# Architecture cible — Perle d’Or

## Objectif

Faire évoluer Perle d’Or vers un monolithe modulaire organisé par domaines métier, sans multiplier les applications, les processus ou les bases de données.

L'application reste :
- une application Spring Boot ;
- un seul projet Maven ;
- une seule JVM ;
- une base PostgreSQL ;
- un déploiement applicatif unique.

Cette réorganisation est structurelle : elle ne doit pas modifier les règles métier, les contrats HTTP, les noms des tables ni les données existantes.

## Modules métier

| Module | Responsabilités |
|---|---|
| `common` | Composants réellement transversaux, utilitaires et exceptions partagés |
| `security` | Configuration Spring Security, authentification, autorisations et limitation des tentatives |
| `utilisateur` | Comptes, rôles, permissions et gestion des utilisateurs |
| `formation` | Filières, spécialités et formateurs |
| `inscription` | Fiches d'inscription, calendrier et règles d'inscription |
| `candidature` | Candidatures et sessions de candidature |
| `document` | Métadonnées et opérations métier sur les documents |
| `stockage` | Abstraction et implémentations de stockage LOCAL et B2 |
| `pdf` | Génération PDF, exécution asynchrone, état et événements SSE |
| `notification` | Notifications, lecture et expiration |
| `paiement` | Paiements, reçus et intégration du prestataire |
| `actualite` | Actualités et publication |
| `vitrine` | Pages publiques et contenus de présentation |
| `administration` | Opérations d'administration qui ne relèvent pas d'un domaine métier dédié |
| `statistique` | Indicateurs et tableaux de bord |
| `sauvegarde` | Planification et suivi des sauvegardes |

## Organisation interne d'un module

Les composants sont regroupés par responsabilité uniquement lorsqu'ils existent :

```text
<module>/
├── controller/
├── dto/
├── entity/
├── repository/
├── service/
└── README.md
```

Les contrôleurs, DTO ou repositories ne sont pas créés artificiellement dans les modules qui n'en ont pas besoin. Les classes de configuration et les composants transversaux restent dans `common` ou `security` selon leur responsabilité.

## Règles de conception

1. Un service concret suffit lorsqu'il n'existe qu'une seule implémentation et qu'aucun contrat indépendant n'apporte de valeur.
2. Les interfaces sont conservées lorsqu'elles représentent une frontière utile ou plusieurs stratégies, notamment `StorageService` avec les fournisseurs LOCAL et B2.
3. Les dépendances entre modules doivent rester explicites et orientées vers des contrats stables ; éviter les accès croisés aux détails internes.
4. Les entités JPA et leurs mappings existants sont déplacés sans changement fonctionnel ni migration de schéma dans le cadre de cette étape.
5. Les traitements asynchrones PDF, SSE, le cache et les protections de sécurité sont conservés.
6. Les routes HTTP et les noms des vues/templates restent inchangés.
7. Aucun ajout de microservice, Redis, RabbitMQ ou autre infrastructure distribuée pour cette réorganisation.

## Ordre de migration

1. Définir les frontières et inventorier les dépendances existantes.
2. Déplacer les domaines les moins transversaux, en conservant les packages publics nécessaires pendant la transition.
3. Déplacer les domaines transversaux et adapter les dépendances Spring.
4. Supprimer les interfaces de services redondantes après vérification de tous leurs usages.
5. Compiler et exécuter les tests disponibles après chaque lot cohérent.
6. Ajouter un README concis à chaque module finalisé.

## Hors périmètre

- Modification des règles métier ou des parcours utilisateurs.
- Modification du schéma PostgreSQL.
- Refonte de l'asynchronisme PDF ou introduction d'une file persistante.
- Mise en place de microservices ou d'un système distribué.
- Création ou modification du Dockerfile et de Docker Compose : ces décisions feront l'objet d'une étape séparée validée explicitement.
