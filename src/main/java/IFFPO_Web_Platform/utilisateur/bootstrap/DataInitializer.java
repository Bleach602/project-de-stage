package IFFPO_Web_Platform.utilisateur.bootstrap;

import IFFPO_Web_Platform.utilisateur.domain.Permissions;
import IFFPO_Web_Platform.utilisateur.domain.Role;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.utilisateur.domain.StatutCompte;
import IFFPO_Web_Platform.utilisateur.repository.PermissionRepository;
import IFFPO_Web_Platform.utilisateur.repository.RoleRepository;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final String ROLE_CANDIDAT = "ROLE_CANDIDAT";
    private static final String ROLE_ADMIN = "ROLE_ADMIN";
    private static final String ROLE_GESTIONNAIRE_SYSTEME = "ROLE_GESTIONNAIRE_SYSTEME";

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.system-admin.email:arounambombo2006@icloud.com}")
    private String systemAdminEmail;

    @Value("${app.bootstrap.system-admin.password:}")
    private String systemAdminPassword;

    @Value("${app.bootstrap.system-admin.nom:Administrateur}")
    private String systemAdminNom;

    @Value("${app.bootstrap.system-admin.prenom:Systeme}")
    private String systemAdminPrenom;

    @Value("${app.bootstrap.system-admin.telephone:000000000}")
    private String systemAdminTelephone;

    public DataInitializer(PermissionRepository permissionRepository,
                           RoleRepository roleRepository,
                           UtilisateurRepository utilisateurRepository,
                           PasswordEncoder passwordEncoder) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        initPermissions();
        initRoleCandidat();
        initRoleAdmin();
        initCompteAdmin();
        initRoleGestionnaireSysteme();
        initRoleFonctionnel("ROLE_RESPONSABLE_ADMISSIONS",
                "PERM_GESTION_CANDIDATURE", "PERM_GESTION_SESSIONS",
                "PERM_VOIR_STATISTIQUES");
        initRoleFonctionnel("ROLE_RESPONSABLE_FORMATIONS",
                "PERM_GESTION_FILIERE", "PERM_GESTION_SPECIALITE",
                "PERM_VOIR_STATISTIQUES");
        initRoleFonctionnel("ROLE_RESPONSABLE_COMMUNICATION",
                "PERM_GESTION_CONTENU", "PERM_GESTION_ACTUALITE");
        initRoleFonctionnel("ROLE_GESTIONNAIRE_UTILISATEURS",
                "PERM_GESTION_UTILISATEURS");
        attribuerPermissionProfilAuxRolesAdministratifs();
        provisionnerCompteGestionnaireSysteme();
    }

    private void initPermissions() {
        for (String nom : new String[]{
                "PERM_GESTION_UTILISATEURS", "PERM_GESTION_CONTENU",
                "PERM_GESTION_CANDIDATURE", "PERM_GESTION_SESSIONS",
                "PERM_GESTION_FILIERE", "PERM_VOIR_STATISTIQUES",
                "PERM_GESTION_ROLES", "PERM_GESTION_SPECIALITE",
                "PERM_GESTION_ACTUALITE", "PERM_MODIFIER_PROFIL",
                "PERM_CONSULTER_AUDIT", "PERM_GERER_CONFIGURATION"
        }) {
            if (permissionRepository.findByNom(nom).isEmpty()) {
                Permissions permission = new Permissions();
                permission.setNom(nom);
                permissionRepository.save(permission);
            }
        }
    }

    private Role obtenirOuCreerRole(String intitule) {
        return roleRepository.findByIntitule(intitule).orElseGet(() -> {
            Role role = new Role();
            role.setIntitule(intitule);
            return roleRepository.save(role);
        });
    }

    private void initRoleCandidat() {
        obtenirOuCreerRole(ROLE_CANDIDAT);
    }

    /**
     * Le rôle administrateur conserve tous les droits fonctionnels.
     * La configuration et les sauvegardes restent exclusivement réservées
     * au gestionnaire système.
     */
    private void initRoleAdmin() {
        Role admin = obtenirOuCreerRole(ROLE_ADMIN);
        Set<Permissions> permissionsFonctionnelles =
                new HashSet<>(permissionRepository.findAll());
        permissionsFonctionnelles.removeIf(p ->
                "PERM_GERER_CONFIGURATION".equals(p.getNom()));

        admin.getPermissions().addAll(permissionsFonctionnelles);
        admin.getPermissions().removeIf(p ->
                "PERM_GERER_CONFIGURATION".equals(p.getNom()));
        roleRepository.save(admin);
    }

    /**
     * Le gestionnaire système est volontairement cloisonné :
     * profil + configuration/sauvegardes, sans droits métier ou audit.
     */
    private void initRoleGestionnaireSysteme() {
        Role gestionnaire = obtenirOuCreerRole(ROLE_GESTIONNAIRE_SYSTEME);
        gestionnaire.getPermissions().clear();
        gestionnaire.getPermissions().add(permission("PERM_MODIFIER_PROFIL"));
        gestionnaire.getPermissions().add(permission("PERM_GERER_CONFIGURATION"));
        roleRepository.save(gestionnaire);
    }

    /**
     * Les permissions par défaut ne sont ajoutées qu'à la création du rôle.
     * Les ajustements ultérieurs réalisés depuis l'interface sont ainsi conservés.
     */
    private void initRoleFonctionnel(String intitule, String... permissionsParDefaut) {
        boolean nouveauRole = roleRepository.findByIntitule(intitule).isEmpty();
        Role role = obtenirOuCreerRole(intitule);

        if (nouveauRole) {
            Arrays.stream(permissionsParDefaut)
                    .map(this::permission)
                    .forEach(role.getPermissions()::add);
            role.getPermissions().add(permission("PERM_MODIFIER_PROFIL"));
            roleRepository.save(role);
        }
    }

    private void attribuerPermissionProfilAuxRolesAdministratifs() {
        Permissions profil = permission("PERM_MODIFIER_PROFIL");
        roleRepository.findAll().stream()
                .filter(role -> !ROLE_CANDIDAT.equals(role.getIntitule()))
                .filter(role -> !ROLE_GESTIONNAIRE_SYSTEME.equals(role.getIntitule()))
                .forEach(role -> {
                    role.getPermissions().add(profil);
                    roleRepository.save(role);
                });
    }

    private Permissions permission(String nom) {
        return permissionRepository.findByNom(nom)
                .orElseThrow(() -> new IllegalStateException(
                        "Permission absente après initialisation : " + nom));
    }

    /**
     * Crée le compte système s'il n'existe pas. S'il existe déjà,
     * seul son rôle est garanti : son mot de passe et ses données personnelles
     * ne sont jamais réinitialisés au redémarrage.
     */
    private void provisionnerCompteGestionnaireSysteme() {
        Role roleSysteme = roleRepository.findByIntitule(ROLE_GESTIONNAIRE_SYSTEME)
                .orElseThrow(() -> new IllegalStateException(
                        "Le rôle gestionnaire système n'a pas été initialisé."));

        Utilisateur compte = utilisateurRepository.findByEmail(systemAdminEmail)
                .orElse(null);

        if (compte == null) {
            if (systemAdminPassword == null || systemAdminPassword.isBlank()) {
                throw new IllegalStateException(
                        "Le compte système n'existe pas. Définissez ADMIN_SYSTEM_PASSWORD "
                                + "avant le premier démarrage pour le créer.");
            }

            compte = new Utilisateur();
            compte.setNom(systemAdminNom);
            compte.setPrenom(systemAdminPrenom);
            compte.setEmail(systemAdminEmail);
            compte.setTelephone(systemAdminTelephone);
            compte.setMotDePasse(passwordEncoder.encode(systemAdminPassword));
            compte.setStatutCompte(StatutCompte.ACTIF);
        }

        if (compte.getRole() == null
                || !ROLE_GESTIONNAIRE_SYSTEME.equals(compte.getRole().getIntitule())) {
            compte.setRole(roleSysteme);
        }

        utilisateurRepository.save(compte);
    }



    private void initCompteAdmin(){
        if (utilisateurRepository.findByEmail("ad@gmail.com").isEmpty()){
            Utilisateur admin = new Utilisateur();
            admin.setNom("Admin");
            admin.setPrenom("IFFPO");
            admin.setEmail("ad@gmail.com");
            admin.setTelephone("OOOOO");
            admin.setMotDePasse(passwordEncoder.encode("ad123"));
            admin.setStatutCompte(StatutCompte.ACTIF);
            admin.setRole(roleRepository.findByIntitule("ROLE_ADMIN").get());

            utilisateurRepository.save(admin);
        }
    }
}
