package astr.api.config;

import astr.api.service.GetCloseAsteroidsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class RateLimitInterceptorTest {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private GetCloseAsteroidsService useCase;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        when(useCase.execute(any(), any())).thenReturn(List.of());
    }

    @Test
    void shouldAllowUpTo30RequestsPerMinuteAndBlock31stWith429() throws Exception {
        String ip = "192.0.2.10";

        for (int i = 0; i < 30; i++) {
            mockMvc.perform(get("/api/v1/asteroids")
                            .param("startDate", "2025-09-07")
                            .param("endDate", "2025-09-08")
                            .with(request -> {
                                request.setRemoteAddr(ip);
                                return request;
                            }))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/api/v1/asteroids")
                        .param("startDate", "2025-09-07")
                        .param("endDate", "2025-09-08")
                        .with(request -> {
                            request.setRemoteAddr(ip);
                            return request;
                        }))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.error").value("Too many requests"))
                .andExpect(jsonPath("$.message").value("Rate limit exceeded. Try again later."))
                .andExpect(jsonPath("$.path").value("/api/v1/asteroids"));
    }

    @Test
    void shouldIgnoreXForwardedForAndIsolateBucketsByRemoteAddr() throws Exception {
        String blockedIp = "192.0.2.11";
        String otherIp = "192.0.2.12";

        for (int i = 0; i < 30; i++) {
            mockMvc.perform(get("/api/v1/asteroids")
                            .param("startDate", "2025-09-07")
                            .param("endDate", "2025-09-08")
                            .with(request -> {
                                request.setRemoteAddr(blockedIp);
                                return request;
                            }))
                    .andExpect(status().isOk());
        }

        // Cabeçalho X-Forwarded-For não deve contornar o limite do IP real da conexão
        mockMvc.perform(get("/api/v1/asteroids")
                        .param("startDate", "2025-09-07")
                        .param("endDate", "2025-09-08")
                        .header("X-Forwarded-For", "198.51.100.99")
                        .with(request -> {
                            request.setRemoteAddr(blockedIp);
                            return request;
                        }))
                .andExpect(status().isTooManyRequests());

        // Outro IP mantém sua própria cota intacta
        mockMvc.perform(get("/api/v1/asteroids")
                        .param("startDate", "2025-09-07")
                        .param("endDate", "2025-09-08")
                        .with(request -> {
                            request.setRemoteAddr(otherIp);
                            return request;
                        }))
                .andExpect(status().isOk());
    }
}
