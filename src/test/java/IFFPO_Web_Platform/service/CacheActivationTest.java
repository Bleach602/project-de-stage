package IFFPO_Web_Platform.service;

import IFFPO_Web_Platform.config.CacheConfig;
import IFFPO_Web_Platform.dto.FiliereDTO;
import IFFPO_Web_Platform.entity.Filiere;
import IFFPO_Web_Platform.repository.FiliereRepository;
import IFFPO_Web_Platform.service.FiliereService;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.cache.annotation.AnnotationCacheOperationSource;
import org.springframework.cache.interceptor.CacheInterceptor;
import IFFPO_Web_Platform.service.implementation.ActualiteServiceImpl;
import IFFPO_Web_Platform.service.implementation.FiliereServiceImpl;
import IFFPO_Web_Platform.service.implementation.FormateurServiceImpl;
import IFFPO_Web_Platform.service.implementation.SpecialiteServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CacheActivationTest {

    @Test
    void lesQuatreCachesSontDisponibles() {
        CacheManager cacheManager = new CacheConfig().cacheManager();

        assertNotNull(cacheManager.getCache(CacheConfig.CACHE_FILIERES));
        assertNotNull(cacheManager.getCache(CacheConfig.CACHE_FORMATEURS));
        assertNotNull(cacheManager.getCache(CacheConfig.CACHE_ACTUALITES));
        assertNotNull(cacheManager.getCache(CacheConfig.CACHE_ARCHIVES));
    }

    @Test
    void uneLectureRepeteEstServieDuCachePuisUneCreationInvalideLaListe() {
        FiliereRepository repository = mock(FiliereRepository.class);
        when(repository.findAllWithSpecialites()).thenReturn(java.util.List.of());
        when(repository.existsByNom("Nouvelle filière")).thenReturn(false);
        when(repository.existsBySigle("NF")).thenReturn(false);
        when(repository.save(any(Filiere.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CacheInterceptor interceptor = new CacheInterceptor();
        interceptor.setCacheManager(new CacheConfig().cacheManager());
        interceptor.setCacheOperationSources(new AnnotationCacheOperationSource());

        ProxyFactory proxyFactory = new ProxyFactory(new FiliereServiceImpl(repository));
        proxyFactory.setInterfaces(FiliereService.class);
        proxyFactory.addAdvice(interceptor);
        FiliereService service = (FiliereService) proxyFactory.getProxy();

        service.toutesFilieres();
        service.toutesFilieres();
        verify(repository, times(1)).findAllWithSpecialites();

        FiliereDTO nouvelleFiliere = new FiliereDTO();
        nouvelleFiliere.setNom("Nouvelle filière");
        nouvelleFiliere.setSigle("NF");
        nouvelleFiliere.setLimitePlaces(30);
        service.creerFiliere(nouvelleFiliere);

        service.toutesFilieres();
        verify(repository, times(2)).findAllWithSpecialites();
    }

    @Test
    void lesLecturesDeVitrineSontMisesEnCache() throws NoSuchMethodException {
        assertCacheable(FiliereServiceImpl.class, "toutesFilieres", CacheConfig.CACHE_FILIERES);
        assertCacheable(FormateurServiceImpl.class, "getFormateurs", CacheConfig.CACHE_FORMATEURS);
        assertCacheable(ActualiteServiceImpl.class, "trouverActualites", CacheConfig.CACHE_ACTUALITES);
        assertCacheable(ActualiteServiceImpl.class, "trouverArchives", CacheConfig.CACHE_ARCHIVES);
    }

    @Test
    void lesMutationsInvalidesLesCachesCorrespondants() throws NoSuchMethodException {
        assertEvicts(FiliereServiceImpl.class, "creerFiliere", CacheConfig.CACHE_FILIERES);
        assertEvicts(FiliereServiceImpl.class, "modifierFiliere", CacheConfig.CACHE_FILIERES);
        assertEvicts(FiliereServiceImpl.class, "changerStatut", CacheConfig.CACHE_FILIERES);
        assertEvicts(FiliereServiceImpl.class, "supprimer", CacheConfig.CACHE_FILIERES);

        assertEvicts(FormateurServiceImpl.class, "createFormateur", CacheConfig.CACHE_FORMATEURS);
        assertEvicts(FormateurServiceImpl.class, "updateFormateur", CacheConfig.CACHE_FORMATEURS);
        assertEvicts(FormateurServiceImpl.class, "deleteFormateur", CacheConfig.CACHE_FORMATEURS);

        assertEvicts(ActualiteServiceImpl.class, "createActualite",
                CacheConfig.CACHE_ACTUALITES, CacheConfig.CACHE_ARCHIVES);
        assertEvicts(ActualiteServiceImpl.class, "updateActualite",
                CacheConfig.CACHE_ACTUALITES, CacheConfig.CACHE_ARCHIVES);
        assertEvicts(ActualiteServiceImpl.class, "deleteActualite",
                CacheConfig.CACHE_ACTUALITES, CacheConfig.CACHE_ARCHIVES);

        // Les spécialités sont intégrées aux DTO de filière : leurs mutations
        // doivent donc aussi invalider le cache des filières.
        assertEvicts(SpecialiteServiceImpl.class, "creerSpecialite", CacheConfig.CACHE_FILIERES);
        assertEvicts(SpecialiteServiceImpl.class, "modifierSpecialite", CacheConfig.CACHE_FILIERES);
        assertEvicts(SpecialiteServiceImpl.class, "supprimer", CacheConfig.CACHE_FILIERES);
    }

    private void assertCacheable(Class<?> type, String methodName, String expectedCache)
            throws NoSuchMethodException {
        Cacheable annotation = findMethod(type, methodName).getAnnotation(Cacheable.class);
        assertNotNull(annotation, type.getSimpleName() + "." + methodName + " doit être cacheable");
        assertArrayEquals(new String[]{expectedCache}, annotation.cacheNames());
    }

    private void assertEvicts(Class<?> type, String methodName, String... expectedCaches)
            throws NoSuchMethodException {
        CacheEvict annotation = findMethod(type, methodName).getAnnotation(CacheEvict.class);
        assertNotNull(annotation, type.getSimpleName() + "." + methodName + " doit invalider le cache");
        assertTrue(annotation.allEntries(), "Toute la liste doit être invalidée après une mutation");
        assertArrayEquals(expectedCaches, annotation.cacheNames());
    }

    private java.lang.reflect.Method findMethod(Class<?> type, String methodName)
            throws NoSuchMethodException {
        return java.util.Arrays.stream(type.getDeclaredMethods())
                .filter(method -> method.getName().equals(methodName))
                .findFirst()
                .orElseThrow(() -> new NoSuchMethodException(type.getName() + "." + methodName));
    }
}
