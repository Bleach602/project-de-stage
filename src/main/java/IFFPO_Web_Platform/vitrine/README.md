# Module Vitrine

Responsable des pages publiques de présentation de l'IFP-PO, des offres, de l'orientation, des informations de contact et du sitemap public.

## Composants
- `controller` : pages publiques, point d'entrée du formulaire WhatsApp et sitemap.
- `contact` : préparation des messages et des liens WhatsApp destinés aux administrateurs.
- `dto` : contrats d'entrée et de réponse du formulaire de contact.
- `templates` : pages publiques et fragments de la vitrine.
- `static/css/home` et `static/js/home` : ressources frontales de la vitrine.

## Dépendances
La page d'accueil agrège des données provenant des modules formation, actualite et inscription. Le contact consulte les utilisateurs autorisés du module utilisateur.

Les imports inter-modules et les références de vues seront harmonisés pendant la phase finale d'intégration. Les URL publiques historiques sont conservées.
