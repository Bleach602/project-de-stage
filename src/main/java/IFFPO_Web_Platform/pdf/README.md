# Module PDF

## Responsabilités
- Générer le PDF officiel des fiches d'inscription.
- Piloter l'exécution asynchrone avec un exécuteur dédié et une file bornée.
- Persister et faire évoluer les états de génération.
- Diffuser les changements d'état au navigateur par SSE.
- Traiter les générations interrompues après un redémarrage et permettre une relance contrôlée.

## Organisation
- `config/` : exécuteur asynchrone PDF.
- `domain/` : états de génération PDF.
- `generation/` : contrat de génération et rendu du document.
- `generation/impl/` : implémentation du rendu PDF.
- `queue/` : worker asynchrone, état et récupération.
- `events/` : gestion des connexions et événements SSE.

## Frontières
Les fiches et leurs données métier restent dans `inscription`; les routes HTTP de dépôt, de téléchargement, de relance et de suivi restent dans leurs contrôleurs métier respectifs. Le stockage physique des PDF relève de `stockage`. Les reçus de paiement et leur générateur relèvent de `paiement`, pas de ce module.

## Tests et charge
Les tests unitaires du worker, des états et des événements SSE se trouvent dans `src/test/java/IFFPO_Web_Platform/pdf`. Le protocole de test PostgreSQL et le scénario k6 sont documentés dans `docs/pdf/tests-pdf.md` et `tests/charge/pdf/pdf-status.js`.

Les imports entre modules seront réalignés dans la phase globale après la consolidation des modules.
