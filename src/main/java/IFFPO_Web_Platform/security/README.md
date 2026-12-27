# Module Security

Responsable de l'authentification et de la protection des accès à l'application.

## Organisation

- `config` : chaîne Spring Security, gestionnaires d'authentification et intégration UserDetails.
- `filter` : filtrage des soumissions de connexion et application des temporisations.
- `service` : suivi des échecs, temporisations progressives et blocage compte/IP.
- `domain` : modèle de persistance des tentatives de connexion.

Les utilisateurs, rôles et permissions métier restent dans leur module dédié. Les imports entre modules seront réalignés lors de la phase globale de correction.
