# Module Statistiques

## Responsabilités
- Calcul des indicateurs globaux de candidatures, candidats, filières et spécialités.
- Agrégation des données pour les graphiques et évolution temporelle.
- Exposition de la page d'administration et de son endpoint de données graphiques.

## Organisation
- `controller` : page et endpoint JSON des statistiques.
- `dto` : indicateurs et séries de données.
- `service` : contrat et calculs métier.
- `templates/admin` : interface d'administration des statistiques.

## Dépendances intermodules
Les calculs agrègent les données issues des modules candidature, formation, utilisateur et session de candidature. Les imports intermodules seront réalignés pendant la phase globale d'intégration.

## Routes
- `GET /dashboard/statistiques` : page des statistiques.
- `GET /dashboard/statistiques/data?periode=...` : données des graphiques.

Les routes et le comportement métier sont conservés pendant cette isolation.
