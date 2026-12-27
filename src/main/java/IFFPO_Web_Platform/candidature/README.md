# Module candidature

Ce module regroupe le parcours de candidature, depuis l'espace candidat jusqu'au traitement administratif des dossiers.

## Contenu
- `controller` : espace candidat, dépôt et suivi, traitement administratif.
- `domain` : candidature, session de candidature et statuts.
- `dto` : objets d'échange propres au parcours.
- `repository` : accès aux candidats et aux candidatures.
- `service` : règles métier, dépôt, suivi et références.
- `specification` : filtres de recherche.

## Frontières
La fiche d'inscription et son calendrier restent dans `inscription`. Les comptes et profils restent dans `utilisateur`. Les documents, notifications, reçus et PDF restent dans leurs modules respectifs.

Les dépendances croisées seront réalignées lors de la phase globale de correction des imports, routes et configurations, après consolidation des modules.
