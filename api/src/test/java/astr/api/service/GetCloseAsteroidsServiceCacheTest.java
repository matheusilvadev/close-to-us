package astr.api.service;

import astr.api.clientconfig.exception.NasaApiException;
import astr.api.clientconfig.nasaclient.NasaFeedResponse;
import astr.api.clientconfig.nasaclient.NeoWsClient;
import astr.api.config.CacheConfig;
import astr.api.core.Asteroid;
import astr.api.mapper.AsteroidMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@SpringBootTest
class GetCloseAsteroidsServiceCacheTest {

    @Autowired
    private GetCloseAsteroidsService service;

    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private NeoWsClient client;

    @MockitoBean
    private AsteroidMapper mapper;

    @BeforeEach
    void clearCache() {
        Cache cache = cacheManager.getCache(CacheConfig.ASTEROIDS_CACHE);
        if (cache != null) {
            cache.clear();
        }
    }

    @Test
    void shouldUseCaffeineCacheManager() {
        assertThat(cacheManager).isInstanceOf(CaffeineCacheManager.class);
        assertThat(cacheManager.getCache(CacheConfig.ASTEROIDS_CACHE)).isNotNull();
    }

    @Test
    void shouldCacheAsteroidsByStartAndEndDate() {
        LocalDate start = LocalDate.of(2025, 9, 7);
        LocalDate end = LocalDate.of(2025, 9, 8);
        NasaFeedResponse response = mock(NasaFeedResponse.class);
        List<Asteroid> expected = List.of(mock(Asteroid.class));

        when(client.fetchNeoWsFeed(start, end)).thenReturn(response);
        when(mapper.toDomainList(response)).thenReturn(expected);

        List<Asteroid> firstCall = service.execute(start, end);
        List<Asteroid> secondCall = service.execute(start, end);

        assertThat(firstCall).isEqualTo(expected);
        assertThat(secondCall).isEqualTo(expected);
        verify(client, times(1)).fetchNeoWsFeed(start, end);
        verify(mapper, times(1)).toDomainList(response);

        Cache cache = cacheManager.getCache(CacheConfig.ASTEROIDS_CACHE);
        assertThat(cache).isNotNull();
        assertThat(cache.get("2025-09-07_2025-09-08")).isNotNull();
    }

    @Test
    void shouldNotCacheWhenExceptionIsThrown() {
        LocalDate start = LocalDate.of(2025, 9, 9);
        LocalDate end = LocalDate.of(2025, 9, 10);
        NasaFeedResponse response = mock(NasaFeedResponse.class);
        List<Asteroid> expected = List.of(mock(Asteroid.class));

        when(client.fetchNeoWsFeed(start, end))
                .thenThrow(new NasaApiException("NASA unavailable"))
                .thenReturn(response);
        when(mapper.toDomainList(response)).thenReturn(expected);

        assertThatThrownBy(() -> service.execute(start, end))
                .isInstanceOf(NasaApiException.class);

        List<Asteroid> retryCall = service.execute(start, end);
        assertThat(retryCall).isEqualTo(expected);
        verify(client, times(2)).fetchNeoWsFeed(start, end);
    }
}
