# Module Stockage

## Responsabilités
- Fournir le contrat commun de stockage des fichiers.
- Implémenter les fournisseurs locaux et Backblaze B2.
- Centraliser la configuration du fournisseur, les propriétés et l'accès aux objets locaux historiques.
- Gérer le dépôt des fichiers, leur validation, l'optimisation des images et les routes de diffusion publique.

## Organisation
- `config/` : activation et configuration Spring.
- `config/properties/` : propriétés `storage.*` et `b2.*`.
- `provider/` : contrat `StorageService` et implémentations LOCAL/B2.
- `service/` : façade de dépôt des fichiers.
- `service/impl/` : implémentation du dépôt et optimisation des images.
- `controller/` : diffusion des fichiers publics.

## Configuration
Le fournisseur est sélectionné avec `storage.provider` (`LOCAL` ou `B2`). Le stockage local utilise `storage.local-path`; si cette valeur est vide, le répertoire `~/.iffpo/storage` est utilisé.

Pour B2, les propriétés attendues sont `b2.endpoint`, `b2.region`, `b2.bucket`, `b2.key-id`, `b2.application-key` et, pour les objets publics, `b2.public-base-url`. Les noms des variables d'environnement doivent être mappés explicitement dans la configuration Spring.

## Frontières
Les métadonnées et l'entité `Document` restent dans le module `document`. Le module stockage associe ces métadonnées à une clé relative et à un fournisseur physique. Les imports intermodules seront alignés lors de la phase globale prévue après la consolidation des modules.
