package IFFPO_Web_Platform.common.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String CACHE_FILIERES    = "filieres";
    public static final String CACHE_FORMATEURS  = "formateurs";
    public static final String CACHE_ACTUALITES  = "actualites";
    public static final String CACHE_ARCHIVES    = "archives";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager mgr = new CaffeineCacheManager();

        // Cache par défaut (fallback, ne devrait pas être utilisé)
        mgr.setCaffeine(Caffeine.newBuilder()
                .maximumSize(200)
                .expireAfterWrite(Duration.ofMinutes(15))
                .recordStats());

        // Caches nommés — à déclarer AVANT utilisation
        mgr.registerCustomCache(CACHE_FILIERES,
                Caffeine.newBuilder()
                        .maximumSize(100)
                        .expireAfterWrite(Duration.ofHours(1))
                        .recordStats()
                        .build());

        mgr.registerCustomCache(CACHE_FORMATEURS,
                Caffeine.newBuilder()
                        .maximumSize(200)
                        .expireAfterWrite(Duration.ofMinutes(30))
                        .recordStats()
                        .build());

        mgr.registerCustomCache(CACHE_ACTUALITES,
                Caffeine.newBuilder()
                        .maximumSize(500)
                        // Les actualités changent automatiquement de catégorie à leur date d'expiration.
                        // Un TTL court limite le temps pendant lequel une page peut être mal classée.
                        .expireAfterWrite(Duration.ofMinutes(1))
                        .recordStats()
                        .build());

        mgr.registerCustomCache(CACHE_ARCHIVES,
                Caffeine.newBuilder()
                        .maximumSize(500)
                        .expireAfterWrite(Duration.ofMinutes(1))
                        .recordStats()
                        .build());

        return mgr;
    }
}