package IFFPO_Web_Platform.candidature.service;

import IFFPO_Web_Platform.utilisateur.domain.Utilisateur;
import IFFPO_Web_Platform.candidature.repository.CandidatRepository;
import IFFPO_Web_Platform.candidature.service.CandidatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CandidatServiceImpl implements CandidatService {


    @Autowired
    private CandidatRepository candidatRepository;

    @Override
    public List<Utilisateur> findAll() {
        return candidatRepository.findAll();
    }

    @Override
    public Utilisateur findByEmail(String email) {
        return candidatRepository.findByEmail(email);
    }
}
