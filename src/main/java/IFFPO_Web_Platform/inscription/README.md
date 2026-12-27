# Module inscription

Ce module regroupe le processus administratif d'inscription initiale :

- fiche d'inscription du candidat ;
- calendrier et règles d'ouverture/fermeture des inscriptions ;
- DTO, persistance, services et contrôleur de la fiche.

La gestion des candidatures et de leurs sessions/statuts constitue un domaine distinct et sera consolidée dans le module `candidature`.

## Organisation

- `domain` : entités métier ;
- `dto` : objets d'échange ;
- `repository` : accès aux données ;
- `service` : règles métier ;
- `controller` : routes HTTP liées à la fiche d'inscription.

Les références entre modules seront réalignées pendant la phase globale de correction après les déplacements.
