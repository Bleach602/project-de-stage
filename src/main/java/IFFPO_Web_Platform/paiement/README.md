# Module paiement

## Responsabilités
- Initialisation et suivi des paiements Mobile Money.
- Intégration avec la passerelle CamPay (authentification, collecte et statut).
- Réception des webhooks de paiement.
- Persistance des paiements et reçus.
- Génération et téléchargement des reçus PDF.
- Notifications liées aux changements d'état d'un paiement.

## Organisation
- `domain` : paiements, reçus et états/modes de paiement.
- `dto` : contrats d'entrée et de sortie HTTP et CamPay.
- `repository` : accès aux paiements et reçus.
- `service` : orchestration métier et génération des reçus.
- `gateway/campay` : client et modèles propres à CamPay.
- `controller` : routes de paiement et webhook.
- `exception` : erreurs propres au paiement.
- `util` : génération de références de paiement.

## Dépendances
Le paiement est lié à une candidature et à son utilisateur. Il utilise le module `notification` pour informer les candidats et les gestionnaires, `document` pour enregistrer les métadonnées du reçu PDF et `stockage` pour ses octets. Ces modules restent propriétaires de leurs responsabilités respectives.

## Ressources d'interface
Le fragment de paiement est regroupé dans `src/main/resources/templates/paiement/fragments/`. Les références Thymeleaf, imports transversaux et routes seront vérifiés dans la phase globale d'intégration après consolidation des modules.

## Configuration
L'activation du paiement en ligne est contrôlée par `app.payment.enabled`. Les paramètres de connexion CamPay restent configurés via les propriétés dédiées de `CampayProperties`. Ne jamais versionner de secret ou jeton CamPay.

## Limite de cette étape
Réorganisation structurelle uniquement. Les tests d'intégration avec CamPay, la sécurité du webhook et la cohérence transactionnelle du cycle de paiement feront l'objet d'une vérification dédiée pendant l'intégration globale. Aucun appel réel à CamPay n'a été effectué.
