package astr.api.controller.exceptionhandler;

import astr.api.clientconfig.exception.NasaApiException;
import astr.api.service.GetCloseAsteroidsService;
import astr.api.service.exception.InvalidDateRangeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class GlobalExceptionHandlerTest {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private GetCloseAsteroidsService useCase;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void shouldReturn400WithoutInternalDetailsWhenParameterIsMissing() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/asteroids")
                        .param("startDate", "2025-09-07"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Invalid request"))
                .andExpect(jsonPath("$.message").value("Missing required request parameter"))
                .andExpect(jsonPath("$.path").value("/api/v1/asteroids"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("MissingServletRequestParameterException", "LocalDate", "endDate");
    }

    @Test
    void shouldReturn400WithoutInternalDetailsWhenDateIsMalformed() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/asteroids")
                        .param("startDate", "invalid-date")
                        .param("endDate", "2025-09-08"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Invalid request"))
                .andExpect(jsonPath("$.message").value("Invalid parameter format"))
                .andExpect(jsonPath("$.path").value("/api/v1/asteroids"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("MethodArgumentTypeMismatchException", "LocalDate", "DateTimeParseException");
    }

    @Test
    void shouldReturn404WithoutInternalDetailsWhenRouteDoesNotExist() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/nonexistent"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not found"))
                .andExpect(jsonPath("$.message").value("Resource not found"))
                .andExpect(jsonPath("$.path").value("/api/v1/nonexistent"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("NoResourceFoundException", "No static resource");
    }

    @Test
    void shouldReturn405WithoutInternalDetailsWhenMethodIsNotSupported() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/asteroids"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Method not allowed"))
                .andExpect(jsonPath("$.message").value("HTTP method not allowed for this endpoint"))
                .andExpect(jsonPath("$.path").value("/api/v1/asteroids"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("HttpRequestMethodNotSupportedException", "Supported methods");
    }

    @Test
    void shouldReturn500WithGenericMessageOnUnexpectedException() throws Exception {
        when(useCase.execute(any(), any()))
                .thenThrow(new RuntimeException("Database connection failed at 10.0.0.1"));

        MvcResult result = mockMvc.perform(get("/api/v1/asteroids")
                        .param("startDate", "2025-09-07")
                        .param("endDate", "2025-09-08"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal server error"))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.path").value("/api/v1/asteroids"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("Database connection failed", "10.0.0.1", "RuntimeException");
    }

    @Test
    void shouldPreserveInvalidDateRangeHandler() throws Exception {
        when(useCase.execute(any(), any()))
                .thenThrow(new InvalidDateRangeException("Invalid date range"));

        mockMvc.perform(get("/api/v1/asteroids")
                        .param("startDate", "2025-09-08")
                        .param("endDate", "2025-09-07"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Invalid request"))
                .andExpect(jsonPath("$.message").value("Invalid date range"));
    }

    @Test
    void shouldPreserveNasaApiHandler() throws Exception {
        when(useCase.execute(any(), any()))
                .thenThrow(new NasaApiException("NASA upstream error"));

        mockMvc.perform(get("/api/v1/asteroids")
                        .param("startDate", "2025-09-07")
                        .param("endDate", "2025-09-08"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("NASA API unavailable"))
                .andExpect(jsonPath("$.message").value("NASA upstream error"));
    }
}
