package IFFPO_Web_Platform.service;

import IFFPO_Web_Platform.candidature.domain.Candidature;
import IFFPO_Web_Platform.candidature.domain.SessionCandidature;
import IFFPO_Web_Platform.candidature.domain.StatutSession;
import IFFPO_Web_Platform.candidature.repository.CandidatureRepository;
import IFFPO_Web_Platform.candidature.repository.SessionRepository;
import IFFPO_Web_Platform.candidature.service.CandidatureServiceImpl;
import IFFPO_Web_Platform.candidature.service.ReferenceGeneratorCandidature;
import IFFPO_Web_Platform.document.domain.Document;
import IFFPO_Web_Platform.document.domain.TypeDocument;
import IFFPO_Web_Platform.entity.*;
import IFFPO_Web_Platform.formation.domain.Specialite;
import IFFPO_Web_Platform.inscription.domain.FicheInscription;
import IFFPO_Web_Platform.inscription.repository.FicheInscriptionRepository;
import IFFPO_Web_Platform.stockage.service.FileStorageService;
import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.utilisateur.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
public class CandidaterTest {

    @Mock
    UtilisateurRepository utilisateurRepository;

    @Mock
    FicheInscriptionRepository ficheInscriptionRepository;

    @Mock
    CandidatureRepository candidatureRepository;

    @Mock
    FileStorageService fileStorageService;

    @Mock
    SessionRepository sessionRepository;

    @Mock
    ReferenceGeneratorCandidature referenceGeneratorCandidature;

    @InjectMocks
    CandidatureServiceImpl candidatureService;

    @Test
    void doitLeverExceptionSiUtilisateurIntrouvableLorsDepotCandidature() {

        //Arrange
        String email = "Arafat@gmail.com";

        when(utilisateurRepository.findByEmail(email))
                .thenReturn(Optional.empty());


        //ACT + ASSERT

      RuntimeException test = assertThrows(RuntimeException.class, ()->
                candidatureService.deposerCandidature(email,
                        null, null,
                        null)
                );

     verify(utilisateurRepository, times(1))
             .findByEmail(email);

     verify(candidatureRepository,never())
             .countByUtilisateur(any(Utilisateur.class));

    }

    @Test
    void doitLeverExceptionSiUtilisateurPossedeDejaDeuxCandidatures() {

        //ARRANGE
        Utilisateur user = new Utilisateur();
        user.setEmail("arafat@gmail.com");

        when(utilisateurRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(candidatureRepository.countByUtilisateur(user))
                .thenReturn(2L);

        //ACT + ASSERT

       assertThrows(RuntimeException.class,()->

                candidatureService.deposerCandidature(user.getEmail(),
                        null,null,null)

                );

       //verify

        verify(utilisateurRepository, times(1))
                .findByEmail(user.getEmail());

        verify(candidatureRepository, times(1))
                .countByUtilisateur(user);

        verify(ficheInscriptionRepository, never())
                .findByUtilisateur(any(Utilisateur.class));

    }

    @Test
    void doitLeverExceptionSiFicheInscriptionIntrouvable() {

        //ARRANGE
        Utilisateur user = new Utilisateur();
        user.setEmail("arafat@gmail.com");

        when(utilisateurRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(candidatureRepository.countByUtilisateur(user))
                .thenReturn(0L);

        when(ficheInscriptionRepository.findByUtilisateur(user))
                .thenReturn(Optional.empty());

        //ACT + ASSERT

        assertThrows(RuntimeException.class, () ->
                candidatureService.deposerCandidature(user.getEmail(),null,null,null)
                );

        // VERIFY
        verify(utilisateurRepository, times(1))
                .findByEmail(user.getEmail());

        verify(candidatureRepository, times(1))
                .countByUtilisateur(user);

        verify(ficheInscriptionRepository, times(1))
                .findByUtilisateur(user);

    }

    @Test
    void doitLeverExceptionSiFicheSansSpecialite() {
        //ARRANGE
        Utilisateur user = new Utilisateur();
        user.setEmail("arafat@gmail.com");

        FicheInscription fiche = new FicheInscription();
        fiche.setSpecialite(null);


        when(utilisateurRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(candidatureRepository.countByUtilisateur(user))
                .thenReturn(0L);

        when(ficheInscriptionRepository.findByUtilisateur(user))
                .thenReturn(Optional.of(fiche));

        //ACT + ASSERT

        assertThrows(RuntimeException.class, () ->
                candidatureService.deposerCandidature(
                        user.getEmail(),
                        null,
                        null,
                        null
                )
        );


        // VERIFY
        verify(utilisateurRepository, times(1))
                .findByEmail(user.getEmail());

        verify(candidatureRepository, times(1))
                .countByUtilisateur(user);

        verify(ficheInscriptionRepository, times(1))
                .findByUtilisateur(user);

        verify(candidatureRepository, never())
                .existsByUtilisateurAndSpecialite(any(), any());

        verify(candidatureRepository, never())
                .save(any(Candidature.class));

    }

    @Test
    void doitLeverExceptionSiCandidatureDejaExistantePourLaMemeSpecialite(){

        //ARRANGE
        Utilisateur user = new Utilisateur();
        user.setEmail("arafat@gmail.com");

        FicheInscription fiche = new FicheInscription();

        Specialite specialite = new Specialite();
        fiche.setSpecialite(specialite);

        when(utilisateurRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(candidatureRepository.countByUtilisateur(user))
                .thenReturn(0L);

        when(ficheInscriptionRepository.findByUtilisateur(user))
                .thenReturn(Optional.of(fiche));

        when(candidatureRepository.existsByUtilisateurAndSpecialite(user,specialite))
                .thenReturn(true);

        //ACT + ASSERT
        assertThrows(RuntimeException.class, () -> candidatureService.deposerCandidature(
                user.getEmail(), null, null, null ) );

        //verify
        verify(utilisateurRepository, times(1)) .findByEmail(user.getEmail());
        verify(candidatureRepository, times(1)) .countByUtilisateur(user);
        verify(ficheInscriptionRepository, times(1)) .findByUtilisateur(user);
        verify(candidatureRepository, times(1)) .existsByUtilisateurAndSpecialite( user, specialite);
        verify(sessionRepository, never()) .findByStatutSession(any());
        verify(candidatureRepository, never()) .save(any(Candidature.class));

    }


    @Test
    void doitLeverExceptionSiAucuneSessionDeCandidatureNestOuverte() {

        //ARRANGE
        Utilisateur user = new Utilisateur();
        user.setEmail("arafat@gmail.com");

        FicheInscription fiche = new FicheInscription();

        Specialite specialite = new Specialite();
        fiche.setSpecialite(specialite);



        when(utilisateurRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        when(candidatureRepository.countByUtilisateur(user))
                .thenReturn(0L);

        when(ficheInscriptionRepository.findByUtilisateur(user))
                .thenReturn(Optional.of(fiche));

        when(sessionRepository.findByStatutSession(StatutSession.OUVERTE))
                .thenReturn(Optional.empty());

        //ACT + ASSERT

        assertThrows(RuntimeException.class, () -> candidatureService.deposerCandidature(
                user.getEmail(), null, null, null ) );

        //verify
        verify(utilisateurRepository, times(1)) .findByEmail(user.getEmail());
        verify(candidatureRepository, times(1)) .countByUtilisateur(user);
        verify(ficheInscriptionRepository, times(1)) .findByUtilisateur(user);
        verify(sessionRepository, times(1)) .findByStatutSession(StatutSession.OUVERTE);
        verify(candidatureRepository, never()) .save(any(Candidature.class));

    }

    @Test
    void doitDeposerCandidatureAvecSucces() throws Exception {
        Utilisateur user = new Utilisateur();
        Specialite specialite = new Specialite();
        FicheInscription fiche = new FicheInscription();
        SessionCandidature session = new SessionCandidature();
        user.setEmail("candidat@example.com");
        fiche.setSpecialite(specialite);
        session.setStatutSession(StatutSession.OUVERTE);

        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MultipartFile cni = new org.springframework.mock.web.MockMultipartFile("cni", "cni.png", "image/png", png);
        MultipartFile diplome = new org.springframework.mock.web.MockMultipartFile("diplome", "diplome.png", "image/png", png);
        MultipartFile acte = new org.springframework.mock.web.MockMultipartFile("acte", "acte.png", "image/png", png);
        List<Document> documents = List.of(new Document(), new Document(), new Document());

        when(utilisateurRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(candidatureRepository.countByUtilisateur(user)).thenReturn(0L);
        when(ficheInscriptionRepository.findByUtilisateur(user)).thenReturn(Optional.of(fiche));
        when(candidatureRepository.existsByUtilisateurAndSpecialite(user, specialite)).thenReturn(false);
        when(sessionRepository.findByStatutSession(StatutSession.OUVERTE)).thenReturn(Optional.of(session));
        when(fileStorageService.saveDocuments(anyList(), anyList(), anyList())).thenReturn(documents);
        when(referenceGeneratorCandidature.generateReference(eq(specialite), any(LocalDate.class)))
                .thenReturn("CAND-2026_SPECIALITE_0001");

        assertDoesNotThrow(() -> candidatureService.deposerCandidature(user.getEmail(), cni, diplome, acte));

        verify(fileStorageService).saveDocuments(
                eq(List.of(cni, diplome, acte)),
                eq(List.of(TypeDocument.CNI, TypeDocument.DIPLOME, TypeDocument.ACTE_NAISSANCE)),
                eq(List.of("cni", "diplome", "acte_naissance"))
        );
        verify(candidatureRepository).save(argThat(candidature ->
                "CAND-2026_SPECIALITE_0001".equals(candidature.getReference())));
    }
}
