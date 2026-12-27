# Tests PDF et communications

## Automatisés
Prérequis : Java 21, Maven, PostgreSQL configuré selon l'environnement de test.
Exécuter depuis la racine :
```bash
mvn test
```
Les tests unitaires couvrent publication après commit, refus de relance, transitions du worker et capacité SSE. Ils utilisent des mocks : ils ne démontrent pas l'atomicité SQL ni la concurrence réelle. Ne pas utiliser de données de production.

## Test de concurrence PostgreSQL (staging isolé)
1. Créer un candidat et une fiche de test, sans document PDF, statut ECHEC.
2. Connecter ce candidat, récupérer la session et le jeton CSRF depuis le navigateur. Ne jamais les publier.
3. Envoyer 10 POST concurrents sur /candidat/fiche/{id}/relancer avec la même session et un jeton CSRF valide. Répéter sur 5 comptes distincts, puis 10.
4. Attendu : au plus un HTTP 202 par fiche, les autres 409 ; en saturation 503 possible. Vérifier un seul PDF, statut final cohérent, pas de fiche bloquée.
5. Répéter avec deux candidats et tenter l'accès croisé aux événements et relances : attendu 403.
6. Couper le serveur pendant une génération et vérifier le comportement de reprise. L'implémentation actuelle utilise une file en mémoire ; ne pas conclure à la durabilité.
7. Vérifier les en-têtes SSE (no-store, no-transform, X-Accel-Buffering: no), l'absence de polling permanent et la fermeture des flux.

## Charge de lecture (k6)
Installer k6 sur le poste de test. Sur un environnement isolé, avec un compte jetable :
```bash
export BASE_URL='http://localhost:8080'
export SESSION_COOKIE='JSESSIONID=...'
k6 run -e BASE_URL -e SESSION_COOKIE -e VUS=5 -e DURATION=30s tests/charge/pdf/pdf-status.js
```
Ne pas commiter les cookies. Monter progressivement 5, 10 puis 20 VUs seulement si le palier précédent est stable. Ce script ne teste que la lecture de l'état PDF ; il n'envoie ni documents ni SSE. Les seuils p95 < 1 s et erreur < 1 % sont des objectifs initiaux, pas des garanties. Observer CPU, RAM, connexions DB, latence et logs ; arrêter en cas de saturation. Ne jamais lancer de charge sur la production sans autorisation explicite.

## Limites et critères
Les tests unitaires ne remplacent pas un test PostgreSQL concurrent ni un test HTTP de sécurité. Noter la version, les ressources, le nombre de comptes, les réponses 202/409/503, les percentiles et les erreurs. La validation exige absence de doublons, accès croisé refusé, états cohérents et absence de blocage durable. Les objectifs de charge doivent être adaptés aux ressources Railway et aux mesures réelles.
