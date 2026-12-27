# Module formation

Ce module regroupe le domaine pédagogique de l'établissement :

- filières et spécialités ;
- formateurs ;
- états et règles métier associés ;
- contrôleurs, DTO, dépôts et services correspondants.

## Organisation

- `domain` : entités et énumérations métier ;
- `dto` : objets d'échange ;
- `repository` : accès aux données ;
- `service` : contrats et implémentations métier ;
- `controller` : points d'entrée HTTP.

Les références entre modules seront réalignées lors de la phase globale de correction des imports, routes et dépendances, après la consolidation de tous les modules.
