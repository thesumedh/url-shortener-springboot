package com.sumedh.urlshortener.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sumedh.urlshortener.dto.ShortenRequest;
import com.sumedh.urlshortener.dto.ShortenResponse;
import com.sumedh.urlshortener.exception.UrlNotFoundException;
import com.sumedh.urlshortener.service.UrlShortenerService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * UrlShortenerControllerTest — Integration Test for the Controller Layer
 *
 * Concept — @WebMvcTest:
 *   This loads ONLY the web layer (controllers, filters, etc.)
 *   NOT the full Spring context (no database, no services, no repositories).
 *   Much faster than @SpringBootTest.
 *
 *   We mock the service with @MockBean (Mockito + Spring integration).
 *
 * Concept — MockMvc:
 *   Lets us simulate HTTP requests without starting a real server.
 *   mockMvc.perform(post("/api/shorten")...) simulates a browser/client request.
 *
 * Concept — Integration Test vs Unit Test:
 *   Unit Test → tests ONE class in isolation (mock everything else)
 *   Integration Test → tests how multiple layers work together
 *   This test is a "slice test" — tests the controller + Spring MVC pipeline
 *   but mocks the service.
 */
@WebMvcTest(UrlShortenerController.class)
class UrlShortenerControllerTest {

    @Autowired
    private MockMvc mockMvc;  // Simulates HTTP requests

    @Autowired
    private ObjectMapper objectMapper;  // Jackson: converts Java objects to/from JSON

    @MockBean  // Creates a Mockito mock AND registers it as a Spring bean
    private UrlShortenerService urlShortenerService;

    /**
     * Test: POST /api/shorten with valid body returns 201 Created.
     *
     * We test the HTTP layer:
     * - Correct status code (201 Created)
     * - Correct JSON response structure
     * - JSON field values
     */
    @Test
    @DisplayName("POST /api/shorten should return 201 with short URL")
    void shouldReturn201WhenShorteningUrl() throws Exception {
        // ARRANGE
        ShortenRequest request = new ShortenRequest("https://www.google.com/long/url", null);

        ShortenResponse mockResponse = ShortenResponse.builder()
                .shortUrl("http://localhost:8080/abc12xyz")
                .shortCode("abc12xyz")
                .originalUrl("https://www.google.com/long/url")
                .clickCount(0L)
                .createdAt(LocalDateTime.now())
                .build();

        when(urlShortenerService.shortenUrl(any(ShortenRequest.class))).thenReturn(mockResponse);

        // ACT + ASSERT
        mockMvc.perform(
                post("/api/shorten")
                    .contentType(MediaType.APPLICATION_JSON)  // "Content-Type: application/json"
                    .content(objectMapper.writeValueAsString(request))  // serialize to JSON
            )
            .andExpect(status().isCreated())                        // HTTP 201
            .andExpect(jsonPath("$.shortUrl").value("http://localhost:8080/abc12xyz"))
            .andExpect(jsonPath("$.shortCode").value("abc12xyz"))
            .andExpect(jsonPath("$.originalUrl").value("https://www.google.com/long/url"))
            .andExpect(jsonPath("$.clickCount").value(0));
        // $.shortUrl → jsonPath expression. $ = root, .shortUrl = field named "shortUrl"
    }

    /**
     * Test: POST /api/shorten with empty URL returns 400 Bad Request.
     * This validates that Bean Validation (@NotBlank) is working.
     */
    @Test
    @DisplayName("POST /api/shorten should return 400 when URL is blank")
    void shouldReturn400WhenUrlIsBlank() throws Exception {
        // ARRANGE — invalid request (blank URL)
        ShortenRequest request = new ShortenRequest("", null);

        // ACT + ASSERT
        mockMvc.perform(
                post("/api/shorten")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request))
            )
            .andExpect(status().isBadRequest()); // 400 Bad Request from validation
    }

    /**
     * Test: GET /api/urls/{shortCode} returns URL stats.
     */
    @Test
    @DisplayName("GET /api/urls/{code} should return URL stats")
    void shouldReturnUrlStats() throws Exception {
        // ARRANGE
        ShortenResponse mockResponse = ShortenResponse.builder()
                .shortUrl("http://localhost:8080/abc12xyz")
                .shortCode("abc12xyz")
                .originalUrl("https://www.google.com")
                .clickCount(42L)
                .createdAt(LocalDateTime.now())
                .build();

        when(urlShortenerService.getUrlStats("abc12xyz")).thenReturn(mockResponse);

        // ACT + ASSERT
        mockMvc.perform(get("/api/urls/abc12xyz"))
            .andExpect(status().isOk())  // HTTP 200
            .andExpect(jsonPath("$.clickCount").value(42));
    }

    /**
     * Test: GET /api/urls/{shortCode} for unknown code returns 404.
     */
    @Test
    @DisplayName("GET /api/urls/{code} should return 404 for unknown code")
    void shouldReturn404ForUnknownCode() throws Exception {
        // ARRANGE — service throws UrlNotFoundException
        when(urlShortenerService.getUrlStats("unknown"))
                .thenThrow(new UrlNotFoundException("unknown"));

        // ACT + ASSERT
        mockMvc.perform(get("/api/urls/unknown"))
            .andExpect(status().isNotFound());  // Our GlobalExceptionHandler returns 404
    }

    /**
     * Test: DELETE /api/urls/{shortCode} returns 204 No Content.
     */
    @Test
    @DisplayName("DELETE /api/urls/{code} should return 204 No Content")
    void shouldReturn204WhenDeletingUrl() throws Exception {
        // ARRANGE — deleteUrl() is void, no mock needed (does nothing by default)

        // ACT + ASSERT
        mockMvc.perform(delete("/api/urls/abc12xyz"))
            .andExpect(status().isNoContent());  // HTTP 204
    }
}
