# Module Audit

## Responsabilité
Centralise la traçabilité des opérations sensibles : identité de l'acteur, action, cible et horodatage.

## Structure
- `domain` : événement d'audit persistant.
- `repository` : recherche paginée, statistiques et purge.
- `service` : enregistrement, consultation et conservation.
- `resources/templates/audit/admin` : écran d'administration du journal.

## Conservation
Les événements sont consultables pendant sept jours. Une tâche planifiée purge les événements expirés chaque heure (fuseau Africa/Douala).

## Intégrations
Les autres modules peuvent enregistrer une opération via `AuditService`. Les références intermodules, contrôleurs d'administration et routes seront réalignés lors de la phase globale de correction, après l'isolation de tous les modules.
