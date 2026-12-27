package IFFPO_Web_Platform.utilisateur.service;

import IFFPO_Web_Platform.utilisateur.dto.UserCreateDTO;
import IFFPO_Web_Platform.utilisateur.dto.UserUpdateDTO;
import IFFPO_Web_Platform.utilisateur.domain.Role;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.utilisateur.domain.StatutCompte;
import IFFPO_Web_Platform.utilisateur.repository.RoleRepository;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;
import IFFPO_Web_Platform.utilisateur.service.UtilisateurService;
import IFFPO_Web_Platform.utilisateur.specification.UtilisateurSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UtilisateurServiceImpl implements UtilisateurService {

    private static final String ROLE_CANDIDAT = "ROLE_CANDIDAT";
    private static final String ROLE_GESTIONNAIRE_SYSTEME = "ROLE_GESTIONNAIRE_SYSTEME";

    private final UtilisateurRepository utilisateurRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurServiceImpl(
            UtilisateurRepository utilisateurRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.utilisateurRepository = utilisateurRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Page<Utilisateur> listeAvecFiltre(
            String categorie, Long roleId, StatutCompte statutCompte,
            String recherche, Pageable pageable
    ) {
        return utilisateurRepository.findAll(
                UtilisateurSpecification.avecFiltres(categorie, roleId, statutCompte, recherche),
                pageable
        );
    }

    @Override
    public Utilisateur trouverParId(Long id) {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User non trouvé."));
    }

    @Override
    public Utilisateur creerUserAdministratif(UserCreateDTO dto) {
        Role role = roleRepository.findById(dto.getRoleId())
                .orElseThrow(() -> new RuntimeException("Role non trouvé."));

        if (ROLE_GESTIONNAIRE_SYSTEME.equals(role.getIntitule())) throw new IllegalStateException("Le rôle gestionnaire système est réservé.");
        if (ROLE_CANDIDAT.equals(role.getIntitule())) {
            throw new IllegalStateException(
                    "Impossible d'attribuer ROLE_CANDIDAT depuis ce formulaire."
            );
        }

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setNom(dto.getNom());
        utilisateur.setPrenom(dto.getPrenom());
        utilisateur.setTelephone(dto.getTelephone());
        utilisateur.setEmail(dto.getEmail());
        utilisateur.setMotDePasse(passwordEncoder.encode(dto.getMotDePasse()));
        utilisateur.setStatutCompte(StatutCompte.ACTIF);
        utilisateur.setRole(role);

        return utilisateurRepository.save(utilisateur);
    }

    @Override
    public Utilisateur modifier(Long id, UserUpdateDTO dto) {
        Utilisateur utilisateur = trouverParId(id);
        Role newRole = roleRepository.findById(dto.getRoleId())
                .orElseThrow(() -> new RuntimeException("User non trouvé."));

        if (ROLE_GESTIONNAIRE_SYSTEME.equals(newRole.getIntitule())) throw new IllegalStateException("Le rôle gestionnaire système est réservé.");
        boolean ancienEstCandidat = ROLE_CANDIDAT.equals(utilisateur.getRole().getIntitule());
        boolean nouveauEstCandidat = ROLE_CANDIDAT.equals(newRole.getIntitule());

        if (ancienEstCandidat != nouveauEstCandidat) {
            throw new IllegalStateException(
                    "Impossible de changer la catégorie de rôle d'un utilisateur."
            );
        }

        utilisateur.setNom(dto.getNom());
        utilisateur.setPrenom(dto.getPrenom());
        utilisateur.setTelephone(dto.getTelephone());
        utilisateur.setEmail(dto.getEmail());
        utilisateur.setRole(newRole);
        utilisateur.setStatutCompte(dto.getStatutCompte());

        return utilisateurRepository.save(utilisateur);
    }

    @Override
    public void changerStatut(Long id, StatutCompte nouveauStatut) {
        Utilisateur utilisateur = trouverParId(id);
        utilisateur.setStatutCompte(nouveauStatut);

        utilisateurRepository.save(utilisateur);
    }

    @Override
    public List<Utilisateur> trouverPermisions_Gest_cont_LimitDEUX() {
        return utilisateurRepository.findUtilisateursAvecPermission(
                "PERM_GESTION_CONTENU", PageRequest.of(0, 3));
    }

    @Override
    public List<Utilisateur> trouverPermisions_Gest_Candidat_LimitDEUX() {
        return utilisateurRepository.findUtilisateursAvecPermission(
                "PERM_GESTION_CANDIDATURE", PageRequest.of(0, 1));
    }

    @Override
    public long compterUtilisateurs() {
        return utilisateurRepository.count();
    }
}