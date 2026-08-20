package com.sumedh.urlshortener.controller;

import com.sumedh.urlshortener.service.UrlShortenerService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/**
 * RedirectController — Handles the actual URL redirection
 *
 * This is the "magic" that makes URL shorteners work!
 * When someone visits http://localhost:8080/abc12xyz:
 *   1. This controller receives the request
 *   2. Looks up "abc12xyz" in the database
 *   3. Sends back HTTP 302 redirect to the original URL
 *   4. Browser automatically follows the redirect
 *
 * Concept — HTTP Redirects:
 *   301 Moved Permanently → Browser caches the redirect forever.
 *                           Fast, but if you delete the short URL,
 *                           browsers still use the cached redirect.
 *                           Bad for URL shorteners where URLs change.
 *
 *   302 Found (Temporary) → Browser does NOT cache it.
 *                           Every click goes through our server.
 *                           We CAN count clicks and update analytics.
 *                           Used by bit.ly, tinyurl, etc.
 *
 *   We use 302 because we WANT every click to go through our server
 *   so we can count clicks for analytics!
 *
 * Note: This controller is at the root path "/" not "/api"
 * because short URLs look like: http://localhost:8080/{shortCode}
 * not http://localhost:8080/api/{shortCode}
 */
@RestController
public class RedirectController {

    private final UrlShortenerService urlShortenerService;

    public RedirectController(UrlShortenerService urlShortenerService) {
        this.urlShortenerService = urlShortenerService;
    }

    /**
     * Redirect a short URL to the original long URL.
     *
     * HTTP Method: GET (clicking a link is a GET request)
     * URL: http://localhost:8080/{shortCode}
     *
     * Example:
     *   User visits: http://localhost:8080/abc12xyz
     *   We respond:  302 Found → Location: https://google.com/very/long/url
     *   Browser:     "Oh! 302 redirect, let me go to that Location header URL"
     *
     * Why HttpServletResponse instead of ResponseEntity?
     *   response.sendRedirect() is the standard Java Servlet way to do redirects.
     *   It sets the 302 status code and Location header automatically.
     *
     * @param shortCode the code from the URL path (e.g., "abc12xyz")
     * @param response  the HTTP response object we use to send the redirect
     * @throws IOException if the redirect fails (very rare)
     */
    @GetMapping("/{shortCode}")
    public void redirect(
            @PathVariable String shortCode,
            HttpServletResponse response) throws IOException {

        // Ask service to resolve the short code to original URL
        // This also increments the click count for analytics
        String originalUrl = urlShortenerService.resolveUrl(shortCode);

        // Send HTTP 302 redirect — browser will immediately follow this
        response.sendRedirect(originalUrl);
    }
}
