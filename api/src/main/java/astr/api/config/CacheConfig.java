package astr.api.config;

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

    public static final String ASTEROIDS_CACHE = "asteroids";

    @Bean
    public CacheManager cacheManager() {
        // Cache em memória com TTL de 6 horas e máximo de 500 entradas
        CaffeineCacheManager cacheManager = new CaffeineCacheManager(ASTEROIDS_CACHE);
        cacheManager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofHours(6))
                .maximumSize(500));
        return cacheManager;
    }
}
