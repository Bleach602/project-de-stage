# Module Actualités

## Responsabilités
- Gestion des actualités publiées et de leurs archives.
- Création, modification, suppression et consultation paginée.
- Gestion de la photo associée à une actualité.
- Présentation publique des actualités et page d'administration des contenus.

## Organisation
- `controller` : endpoints d'administration des actualités.
- `domain`, `dto`, `repository`, `service` : modèle et logique métier.
- `templates/public` : galerie publique et fragment d'actualités.
- `templates/admin` : gestion des actualités et archives.

## Dépendances intermodules
- `document` : entité Document, type de document et remplacement des photos.
- `stockage` : sauvegarde, suppression et URL publique des images.
- `common/config` ou configuration transversale : cache des listes d'actualités.
- Services transversaux d'audit et de validation de fichiers.

## Routes et intégration
Les routes historiques sont conservées dans les contrôleurs concernés. Les contrôleurs transversaux qui exposent encore les pages publiques, ainsi que les références Thymeleaf vers les vues déplacées, seront réalignés lors de la phase globale d'intégration des modules.

## Règles
Les données d'actualité restent persistées dans la table `actualite`. Les fichiers sont référencés via le module `document` et servis par le module `stockage`. Les durées de publication et le comportement des archives ne sont pas modifiés par cette réorganisation.
