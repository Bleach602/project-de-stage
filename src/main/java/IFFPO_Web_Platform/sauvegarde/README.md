# Module Sauvegarde

Responsable des sauvegardes PostgreSQL, de leur planification, de leur historique et de leur téléchargement.

## Composants
- `domain` : métadonnées des sauvegardes et planification.
- `repository` : persistance de l'historique et de la configuration.
- `service` : export PostgreSQL via `pg_dump`, transfert vers le stockage B2 et exécution planifiée.
- `controller` : routes d'administration conservant les URL historiques sous `/dashboard/parametres`.

## Dépendances
Le module utilise le fournisseur de stockage du module `stockage` et la journalisation du module `audit`. Les sauvegardes système exigent une configuration B2 et la disponibilité de `pg_dump` sur le serveur.

Les ajustements globaux des imports, de la sécurité et des références de vues seront effectués lors de la phase finale d'intégration.
