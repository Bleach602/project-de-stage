# Module notification

## Responsabilités
- Persistance et consultation des notifications utilisateur.
- Filtrage selon les permissions, lecture individuelle ou globale, suppression et pagination.
- Création ciblée par utilisateur ou permission.
- Expiration automatique des notifications après cinq jours et purge planifiée chaque heure.
- Contrôleurs HTTP pour les API et les pages de notifications.

## Organisation
- `domain` : entité et type de notification.
- `dto` : représentation exposée aux vues et API.
- `repository` : requêtes, pagination et opérations en masse.
- `service` : règles métier et purge planifiée.
- `controller` : routes `/notifications` et `/dashboard/notifications`.

## Ressources d'interface
Les vues dédiées sont regroupées sous `src/main/resources/templates/notification/`. Le fragment de cloche partagé avec le tableau de bord est également regroupé dans ce répertoire. Les références Thymeleaf et les imports entre modules seront réalignés pendant la phase globale de correction, après consolidation de tous les modules.

## Dépendances métier
Le module associe chaque notification à un compte du module `utilisateur`. Il expose son service aux modules qui doivent notifier un utilisateur ou les détenteurs d'une permission. Il ne possède ni les comptes ni les permissions.

## Limite de cette étape
Cette opération est une réorganisation structurelle. Les imports transversaux, les références de vues et les routes seront vérifiés et corrigés dans la phase d'intégration globale. Les anciens tests historiques qui ne correspondent plus au service persistant actuel sont conservés à part pour audit, sans être présentés comme des tests valides.
