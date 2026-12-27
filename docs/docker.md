# Environnement Docker — Perle d'Or

## Objectif

Docker Compose fournit un environnement local reproductible : l'application Spring Boot et PostgreSQL. Il ne représente pas la configuration d'un hébergeur particulier. OVH et Railway pourront recevoir l'image applicative et leurs propres variables d'environnement.

## Prérequis

- Docker avec Docker Compose v2 et BuildKit.
- Un fichier `.env` créé à partir de `.env.example`.
- Les identifiants B2 si `STORAGE_PROVIDER=B2`.

Ne jamais placer de secrets dans le Dockerfile ni dans l'image.

## Démarrer

```bash
cp .env.example .env
# Modifier .env, notamment DB_PASSWORD, LOGIN_SECURITY_HMAC_SECRET et les accès B2.
docker compose up --build -d
docker compose logs -f app
```

L'application est disponible sur `http://localhost:8080`. PostgreSQL est publié uniquement sur l'interface locale (`127.0.0.1`) pour les outils de développement. Le volume nommé `postgres_data` conserve les données entre les redémarrages.

Le profil `dev` est volontairement utilisé ici. En production, activer `prod` et fournir une base PostgreSQL externe, HTTPS/proxy et les variables de secrets de l'environnement d'hébergement.

## Stockage

Le fournisseur par défaut est B2. Les clés B2 sont injectées à l'exécution depuis `.env`, jamais intégrées à l'image.

Pour tester le stockage local, définir `STORAGE_PROVIDER=LOCAL`. Le répertoire `./storage` est alors monté dans le conteneur. Le répertoire `./uploads` conserve les éventuels fichiers temporaires gérés par l'application ; il ne remplace pas le stockage objet.

## Sauvegardes PostgreSQL

Le module d'administration Sauvegarde existant lance `pg_dump` au format custom, puis transfère le fichier vers le stockage B2 sous `backups/postgresql/`. L'image runtime installe donc le client PostgreSQL, sans ajouter un deuxième mécanisme de sauvegarde concurrent.

Les sauvegardes applicatives ne remplacent pas une politique indépendante de sauvegarde des objets B2. Protéger également le bucket et ses clés d'accès.

## Reconstruction

Le Dockerfile utilise BuildKit et un cache Maven persistant pour réutiliser les dépendances entre les builds. Les sources sont copiées après le téléchargement des dépendances afin qu'une modification Java ne force pas systématiquement leur téléchargement.

```bash
docker compose build app
docker compose up -d app
```

## Arrêt

```bash
docker compose down
```

Pour supprimer également les données PostgreSQL locales, utiliser explicitement `docker compose down -v`. Cette opération est destructive.
