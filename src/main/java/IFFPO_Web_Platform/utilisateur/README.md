# Module Utilisateur

Responsable de l'identité des comptes, de leur cycle de vie, des rôles et des permissions applicatives.

## Organisation

- `domain` : utilisateur, rôle, permissions et statut de compte.
- `repository` : accès aux données des comptes, rôles et permissions.
- `service` : inscription, gestion des profils, administration des comptes et rôles, nettoyage des comptes éligibles.
- `controller` : endpoints d'authentification/inscription et administration des utilisateurs et rôles.
- `dto` : contrats d'entrée/sortie propres aux comptes et rôles.
- `specification` : critères de recherche des utilisateurs.

La protection technique des routes et le contrôle des sessions restent dans le module `security`. Les imports intermodules seront réalignés pendant la phase globale de correction.
