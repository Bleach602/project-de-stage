# Module document

Ce module porte le cycle de vie métier des documents associés aux candidatures, aux formateurs et aux actualités.

## Contenu
- `controller` : accès administratif aux documents.
- `domain` : entité Document et typologie des documents.
- `dto` : représentation des documents exposée aux vues et services.
- `repository` : persistance des métadonnées documentaires.
- `service` : consultation, remplacement et règles métier liées aux documents.

## Frontières
Le stockage physique et ses fournisseurs LOCAL/B2 relèvent du module `stockage`. La génération PDF relève de `pdf`. Les reçus de paiement et leur génération restent dans le périmètre `paiement`.

Les dépendances croisées seront réalignées pendant la phase globale, après consolidation de tous les modules.
