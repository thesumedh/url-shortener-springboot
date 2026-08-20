package com.sumedh.urlshortener.service;

import com.sumedh.urlshortener.dto.ShortenRequest;
import com.sumedh.urlshortener.dto.ShortenResponse;
import com.sumedh.urlshortener.exception.DuplicateAliasException;
import com.sumedh.urlshortener.exception.UrlNotFoundException;
import com.sumedh.urlshortener.model.UrlMapping;
import com.sumedh.urlshortener.repository.UrlMappingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * UrlShortenerServiceTest — Unit Tests for the Service Layer
 *
 * Concept — Unit Testing:
 *   Unit tests test ONE unit of code in isolation.
 *   "Isolation" means we replace real dependencies with "mocks".
 *
 * Concept — Mocking (Mockito):
 *   Our service depends on UrlMappingRepository.
 *   In tests, we don't want to talk to a real database (slow, setup required).
 *   Instead, we create a MOCK repository — a fake that behaves how WE tell it to.
 *
 *   when(repository.findByShortCode("abc")).thenReturn(Optional.of(mapping));
 *   This tells the mock: "When findByShortCode is called with 'abc', return this mapping"
 *
 * @ExtendWith(MockitoExtension.class):
 *   Enables Mockito annotations (@Mock, @InjectMocks) for this test class.
 *
 * @Mock: Creates a mock (fake) object
 * @InjectMocks: Creates the real object and injects mocks into it
 *
 * Annotations:
 *   @Test        → JUnit marks this method as a test case
 *   @BeforeEach  → runs before each @Test (setup)
 *   @DisplayName → human-readable test name shown in reports
 *
 * Testing structure — AAA (Arrange, Act, Assert):
 *   Arrange: Set up the test data and mock behavior
 *   Act:     Call the method being tested
 *   Assert:  Verify the result is what we expected
 */
@ExtendWith(MockitoExtension.class)
class UrlShortenerServiceTest {

    @Mock
    private UrlMappingRepository repository;  // Fake repository — no real DB

    @InjectMocks
    private UrlShortenerService service;      // Real service, with mock injected

    private UrlMapping sampleMapping;

    /**
     * @BeforeEach — runs before EVERY test method.
     * Use it for setup code that's needed by all tests.
     */
    @BeforeEach
    void setUp() {
        // Inject @Value fields that Spring would normally set from application.properties
        // In unit tests, Spring context isn't loaded, so we set them manually
        ReflectionTestUtils.setField(service, "baseUrl", "http://localhost:8080");
        ReflectionTestUtils.setField(service, "shortCodeLength", 8);

        // Create a sample UrlMapping to reuse across tests
        sampleMapping = UrlMapping.builder()
                .id(1L)
                .shortCode("abc12xyz")
                .originalUrl("https://www.google.com/long/url")
                .clickCount(5L)
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ==========================================
    // Tests for shortenUrl()
    // ==========================================

    /**
     * Happy path test: Shorten a URL successfully.
     *
     * AAA Pattern:
     *   Arrange: Mock repository to say "short code doesn't exist" and save works
     *   Act:     Call shortenUrl()
     *   Assert:  Response contains the correct short URL
     */
    @Test
    @DisplayName("Should shorten URL and return short URL response")
    void shouldShortenUrlSuccessfully() {
        // ARRANGE
        ShortenRequest request = new ShortenRequest("https://www.google.com/long/url", null);

        // Mock: this URL hasn't been shortened before
        when(repository.findByOriginalUrl(anyString())).thenReturn(Optional.empty());
        // Mock: the generated code doesn't already exist
        when(repository.existsByShortCode(anyString())).thenReturn(false);
        // Mock: save() returns our sample mapping
        when(repository.save(any(UrlMapping.class))).thenReturn(sampleMapping);

        // ACT
        ShortenResponse response = service.shortenUrl(request);

        // ASSERT
        assertNotNull(response);
        assertTrue(response.getShortUrl().startsWith("http://localhost:8080/"));
        assertEquals("https://www.google.com/long/url", response.getOriginalUrl());
        assertEquals(5L, response.getClickCount());

        // Verify that repository.save() was called exactly once
        verify(repository, times(1)).save(any(UrlMapping.class));
    }

    /**
     * Test: If same URL is submitted twice, return existing entry (deduplication).
     */
    @Test
    @DisplayName("Should return existing mapping when same URL is submitted twice")
    void shouldReturnExistingMappingForDuplicateUrl() {
        // ARRANGE
        ShortenRequest request = new ShortenRequest("https://www.google.com/long/url", null);

        // Mock: this URL WAS already shortened
        when(repository.findByOriginalUrl(anyString())).thenReturn(Optional.of(sampleMapping));

        // ACT
        ShortenResponse response = service.shortenUrl(request);

        // ASSERT
        assertNotNull(response);
        assertEquals("abc12xyz", response.getShortCode());

        // Since we returned existing, save() should NOT have been called
        verify(repository, never()).save(any());
    }

    /**
     * Test: Custom alias works correctly.
     */
    @Test
    @DisplayName("Should use custom alias when provided")
    void shouldUseCustomAliasWhenProvided() {
        // ARRANGE
        ShortenRequest request = new ShortenRequest("https://www.google.com", "my-google");

        // Mock: alias is available
        when(repository.existsByCustomAlias("my-google")).thenReturn(false);

        UrlMapping savedMapping = UrlMapping.builder()
                .id(2L)
                .shortCode("my-google")
                .customAlias("my-google")
                .originalUrl("https://www.google.com")
                .clickCount(0L)
                .createdAt(LocalDateTime.now())
                .build();
        when(repository.save(any(UrlMapping.class))).thenReturn(savedMapping);

        // ACT
        ShortenResponse response = service.shortenUrl(request);

        // ASSERT
        assertTrue(response.getShortUrl().contains("my-google"));
    }

    /**
     * Test: Custom alias that's already taken throws DuplicateAliasException.
     */
    @Test
    @DisplayName("Should throw DuplicateAliasException when alias is already taken")
    void shouldThrowExceptionForDuplicateAlias() {
        // ARRANGE
        ShortenRequest request = new ShortenRequest("https://www.google.com", "taken-alias");

        // Mock: alias IS already taken
        when(repository.existsByCustomAlias("taken-alias")).thenReturn(true);

        // ACT & ASSERT — assertThrows verifies that an exception is thrown
        assertThrows(
            DuplicateAliasException.class,     // expected exception type
            () -> service.shortenUrl(request)  // lambda that should throw
        );
    }

    // ==========================================
    // Tests for resolveUrl()
    // ==========================================

    /**
     * Test: Resolving a valid short code returns the original URL.
     */
    @Test
    @DisplayName("Should resolve short code to original URL")
    void shouldResolveShortCodeToOriginalUrl() {
        // ARRANGE
        when(repository.findByShortCode("abc12xyz")).thenReturn(Optional.of(sampleMapping));
        // doNothing for the incrementClickCount (void method)
        doNothing().when(repository).incrementClickCount(anyString());

        // ACT
        String resolvedUrl = service.resolveUrl("abc12xyz");

        // ASSERT
        assertEquals("https://www.google.com/long/url", resolvedUrl);
        // Verify click count was incremented
        verify(repository, times(1)).incrementClickCount("abc12xyz");
    }

    /**
     * Test: Resolving a non-existent code throws UrlNotFoundException.
     */
    @Test
    @DisplayName("Should throw UrlNotFoundException for unknown short code")
    void shouldThrowNotFoundExceptionForUnknownCode() {
        // ARRANGE
        when(repository.findByShortCode("unknown")).thenReturn(Optional.empty());
        when(repository.findByCustomAlias("unknown")).thenReturn(Optional.empty());

        // ACT & ASSERT
        UrlNotFoundException exception = assertThrows(
            UrlNotFoundException.class,
            () -> service.resolveUrl("unknown")
        );

        // Also verify the exception message contains the code
        assertTrue(exception.getMessage().contains("unknown"));
    }

    // ==========================================
    // Tests for deleteUrl()
    // ==========================================

    /**
     * Test: Deleting a URL that exists should succeed.
     */
    @Test
    @DisplayName("Should delete URL successfully")
    void shouldDeleteUrlSuccessfully() {
        // ARRANGE
        when(repository.findByShortCode("abc12xyz")).thenReturn(Optional.of(sampleMapping));
        doNothing().when(repository).deleteById(1L);

        // ACT — should not throw
        assertDoesNotThrow(() -> service.deleteUrl("abc12xyz"));

        // ASSERT — verify deleteById was called with correct id
        verify(repository, times(1)).deleteById(1L);
    }

    /**
     * Test: Deleting a URL that doesn't exist throws UrlNotFoundException.
     */
    @Test
    @DisplayName("Should throw UrlNotFoundException when deleting non-existent URL")
    void shouldThrowWhenDeletingNonExistentUrl() {
        // ARRANGE
        when(repository.findByShortCode("ghost")).thenReturn(Optional.empty());

        // ACT & ASSERT
        assertThrows(UrlNotFoundException.class, () -> service.deleteUrl("ghost"));
        // Verify deleteById was NEVER called (we failed before reaching it)
        verify(repository, never()).deleteById(any());
    }
}
