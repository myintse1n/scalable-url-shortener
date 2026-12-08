package com.learning.shorturl.app.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.learning.shorturl.app.model.dto.response.ShortUrlResponse;
import com.learning.shorturl.app.model.dto.response.ShortUrlStatsResponse;
import com.learning.shorturl.app.model.dto.response.ShortUrlWithQrResponse;
import com.learning.shorturl.app.service.ShortUrlService;
import com.learning.shorturl.app.utils.exceptions.AlreadyShortUrlException;
import com.learning.shorturl.app.utils.exceptions.ShortCodeGenerationException;
import com.learning.shorturl.app.utils.exceptions.ShortUrlExpiredException;
import com.learning.shorturl.app.utils.exceptions.ShortUrlNotFoundException;

@WebMvcTest({ ShortUrlController.class, RedirectController.class })
class ShortUrlWebLayerTest {

    @Autowired
    private MockMvc mockMvc;              // sends fake HTTP requests

    @MockitoBean
    private ShortUrlService shortUrlService;   // fake service inside Spring

    // =====================================================================
    @Nested
    class CreateShortUrl {   // POST /api/urls

        @Test
        void validUrl_returns201WithLocationAndBody() throws Exception {
            ShortUrlResponse response = new ShortUrlResponse(
                    "abc123",
                    "http://localhost:8080/abc123",
                    "https://spring.io",
                    null,
                    LocalDateTime.of(2026, 12, 4, 10, 0));
            when(shortUrlService.createShortUrl(any())).thenReturn(response);

            mockMvc.perform(post("/api/urls")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "originalUrl": "https://spring.io" }
                                    """))
                    .andExpect(status().isCreated())                                        // 201
                    .andExpect(header().string("Location", "http://localhost:8080/abc123"))
                    .andExpect(jsonPath("$.shortCode").value("abc123"))
                    .andExpect(jsonPath("$.shortUrl").value("http://localhost:8080/abc123"))
                    .andExpect(jsonPath("$.originalUrl").value("https://spring.io"));
        }

        @Test
        void emptyUrl_returns400_andServiceIsNotCalled() throws Exception {
            mockMvc.perform(post("/api/urls")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "originalUrl": "" }
                                    """))
                    .andExpect(status().isBadRequest());                                    // 400

            verify(shortUrlService, never()).createShortUrl(any());
        }

        @Test
        void missingUrl_returns400() throws Exception {
            mockMvc.perform(post("/api/urls")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());

            verify(shortUrlService, never()).createShortUrl(any());
        }

        @Test
        void invalidUrlFormat_returns400() throws Exception {
            mockMvc.perform(post("/api/urls")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "originalUrl": "hello" }
                                    """))
                    .andExpect(status().isBadRequest());

            verify(shortUrlService, never()).createShortUrl(any());
        }

        @Test
        void expireAtInPast_returns400() throws Exception {
            mockMvc.perform(post("/api/urls")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "originalUrl": "https://spring.io",
                                      "expireAt": "2020-01-01T00:00:00" }
                                    """))
                    .andExpect(status().isBadRequest());

            verify(shortUrlService, never()).createShortUrl(any());
        }
        
        @Test
        void codeGenerationFails_returns503() throws Exception {
            when(shortUrlService.createShortUrl(any()))
                    .thenThrow(new ShortCodeGenerationException(5));

            mockMvc.perform(post("/api/urls")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "originalUrl": "https://spring.io" }
                                    """))
                    .andExpect(status().isServiceUnavailable())                                   // 503
                    .andExpect(jsonPath("$.detail")
                            .value("Could not generate a unique short code after 5 attempts."));
        }
        
        @Test
        void alreadyShortUrl_returns400WithMessage() throws Exception {
            when(shortUrlService.createShortUrl(any())).thenThrow(new AlreadyShortUrlException());

            mockMvc.perform(post("/api/urls")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "originalUrl": "http://localhost:8080/aB3xK9" }
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").exists());
        }
    }

    // =====================================================================
    @Nested
    class Redirect {   // GET /{shortCode}

        @Test
        void validCode_returns302WithLocation() throws Exception {
            when(shortUrlService.getOriginalUrl("abc123")).thenReturn("https://spring.io");

            mockMvc.perform(get("/abc123"))
                    .andExpect(status().isFound())                                   // 302
                    .andExpect(header().string("Location", "https://spring.io"));
        }

        @Test
        void unknownCode_returns404WithProblemDetail() throws Exception {
            when(shortUrlService.getOriginalUrl("nope00"))
                    .thenThrow(new ShortUrlNotFoundException("nope00"));

            mockMvc.perform(get("/nope00"))
                    .andExpect(status().isNotFound())                                // 404
                    .andExpect(jsonPath("$.detail").value("Short URL not found: nope00"));
        }

        @Test
        void expiredCode_returns410() throws Exception {
            when(shortUrlService.getOriginalUrl("old123"))
                    .thenThrow(new ShortUrlExpiredException("old123"));

            mockMvc.perform(get("/old123"))
                    .andExpect(status().isGone())                                    // 410
                    .andExpect(jsonPath("$.detail").value("Short URL has expired: old123"));
        }

        @Test
        void pathWithDot_doesNotReachController() throws Exception {
            mockMvc.perform(get("/favicon.ico"))
                    .andExpect(status().isNotFound());

            // The regex {shortCode:[0-9a-zA-Z]{1,8}} must block it
            verifyNoInteractions(shortUrlService);
        }

        @Test
        void codeLongerThan8_doesNotReachController() throws Exception {
            mockMvc.perform(get("/abcdefghi"))   // 9 characters
                    .andExpect(status().isNotFound());

            verifyNoInteractions(shortUrlService);
        }
        
        @Test
        void validCode_callsServiceExactlyOnce() throws Exception {
            when(shortUrlService.getOriginalUrl("abc123")).thenReturn("https://spring.io");

            mockMvc.perform(get("/abc123"))
                    .andExpect(status().isFound());

            // One request = one service call = one click counted
            verify(shortUrlService, times(1)).getOriginalUrl("abc123");
        }
    }
    
    // =====================================================================
    @Nested
    class Stats {   // GET /api/urls/{shortCode}/stats

        @Test
        void validCode_returns200WithClickCount() throws Exception {
            when(shortUrlService.getStats("abc123")).thenReturn(new ShortUrlStatsResponse(
                    "abc123",
                    "https://spring.io",
                    3,
                    null,
                    LocalDateTime.of(2026, 12, 7, 10, 0)));

            mockMvc.perform(get("/api/urls/abc123/stats"))
                    .andExpect(status().isOk())                                   // 200
                    .andExpect(jsonPath("$.shortCode").value("abc123"))
                    .andExpect(jsonPath("$.originalUrl").value("https://spring.io"))
                    .andExpect(jsonPath("$.clickCount").value(3));
        }

        @Test
        void unknownCode_returns404() throws Exception {
            when(shortUrlService.getStats("nope00"))
                    .thenThrow(new ShortUrlNotFoundException("nope00"));

            mockMvc.perform(get("/api/urls/nope00/stats"))
                    .andExpect(status().isNotFound())                             // 404
                    .andExpect(jsonPath("$.detail").value("Short URL not found: nope00"));
        }

        @Test
        void statsRequest_doesNotTriggerRedirect() throws Exception {
            when(shortUrlService.getStats("abc123")).thenReturn(new ShortUrlStatsResponse(
                    "abc123", "https://spring.io", 0, null, LocalDateTime.now()));

            mockMvc.perform(get("/api/urls/abc123/stats"))
                    .andExpect(status().isOk());

            // /api/urls/... must reach the stats endpoint, never the redirect
            verify(shortUrlService, never()).getOriginalUrl(any());
        }
    }
    
    // =====================================================================
    @Nested
    class CreateShortUrlWithQr {   // POST /api/urls/qr

        @Test
        void validUrl_returns201WithQrCode() throws Exception {
            when(shortUrlService.createShortUrlWithQr(any())).thenReturn(new ShortUrlWithQrResponse(
                    "abc123",
                    "http://localhost:8080/abc123",
                    "https://spring.io",
                    null,
                    LocalDateTime.of(2026, 12, 7, 16, 0),
                    "data:image/png;base64,AQID"));

            mockMvc.perform(post("/api/urls/qr")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "originalUrl": "https://spring.io" }
                                    """))
                    .andExpect(status().isCreated())                                        // 201
                    .andExpect(header().string("Location", "http://localhost:8080/abc123"))
                    .andExpect(jsonPath("$.shortCode").value("abc123"))
                    .andExpect(jsonPath("$.qrCode").value("data:image/png;base64,AQID"));
        }

        @Test
        void invalidUrl_returns400_andServiceIsNotCalled() throws Exception {
            mockMvc.perform(post("/api/urls/qr")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "originalUrl": "hello" }
                                    """))
                    .andExpect(status().isBadRequest());

            verify(shortUrlService, never()).createShortUrlWithQr(any());
        }

        @Test
        void missingUrl_returns400() throws Exception {
            mockMvc.perform(post("/api/urls/qr")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());

            verify(shortUrlService, never()).createShortUrlWithQr(any());
        }

        @Test
        void codeGenerationFails_returns503() throws Exception {
            when(shortUrlService.createShortUrlWithQr(any()))
                    .thenThrow(new ShortCodeGenerationException(5));

            mockMvc.perform(post("/api/urls/qr")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "originalUrl": "https://spring.io" }
                                    """))
                    .andExpect(status().isServiceUnavailable());                            // 503
        }
    }
}