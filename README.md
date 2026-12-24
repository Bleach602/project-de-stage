Plateforme de Promotion & Gestion Électronique des Candidatures (IFP)

Une solution web complète et moderne conçue pour digitaliser l'écosystème d'admission d'un Institut de Formation Professionnelle. La plateforme simplifie l'expérience des candidats lors de leur inscription en ligne tout en automatisant la gestion administrative et le traitement des dossiers pour l'institution.
Key Features (Fonctionnalités Clés)
Portail de Promotion Institutionnelle

    Vitrine Dynamique : Présentation attrayante des filières, programmes de formation et diplômes.
    Orientation Candidat : Interface intuitive permettant de consulter les spécialités et les débouchés.

Gestion Intelligente des Candidatures

    Inscription en Ligne Simplifiée : Formulaire dynamique multi-étapes pour la saisie des informations et le choix des spécialités.
    Génération Automatisée de Fiches : Génération asynchrone de la fiche d'inscription administrative au format PDF avec OpenPDF, en arrière-plan après confirmation.
    Stockage Sécurisé Cloud : Archivage des documents sur Backblaze B2 (API compatible S3), avec stockage local configurable pour le développement.
    Suivi de Dossier : Consultation en temps réel du statut de la candidature.

Administration & Traitement (Back-Office)

    Tableau de Bord Administrateur : Validation, gestion et filtrage des dossiers de candidature.
    Sécurité & Gestion des Accès : Contrôle des accès basé sur les rôles (Candidat, Administrateur).

Tech Stack (Technologies Utilisées)

    Backend : Java, Spring Boot (Spring MVC, Spring Data JPA, Spring Security)
    Frontend : HTML5, CSS3, JavaScript, Thymeleaf
    Base de données : PostgreSQL
    Documents : OpenPDF pour la génération asynchrone ; stockage configurable local ou Backblaze B2 via API S3 (AWS SDK).
    Build & Outillage : Maven, Git/GitHub
    Déploiement cible : Railway


## Configuration du stockage

La plateforme utilise un fournisseur de stockage unique, sélectionné par configuration :

- `STORAGE_PROVIDER=LOCAL` : fichiers sur la machine qui exécute l'application. Par défaut, le répertoire est `${user.home}/.iffpo/storage`. Les clés enregistrées en base restent relatives.
- `STORAGE_PROVIDER=B2` : stockage Backblaze B2 via son API compatible S3. Renseigner `B2_ENDPOINT`, `B2_REGION`, `B2_BUCKET`, `B2_KEY_ID` et `B2_APPLICATION_KEY`.

Pour changer l'emplacement du stockage local, définir `STORAGE_LOCAL_PATH`. Il n'est pas nécessaire de modifier les chemins enregistrés en base lors d'un déplacement du répertoire racine.

Les nouveaux documents utilisent le fournisseur configuré ; les références locales existantes restent distinctes. Les documents privés sont accessibles via les parcours protégés de l'application (avec redirection signée B2 pour le téléchargement PDF). Seules les photos d'actualités et de formateurs sont exposées par la route publique des fichiers.
