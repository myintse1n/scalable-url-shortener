package com.learning.shorturl.app.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import com.learning.shorturl.app.model.dto.request.CreateShortUrlRequest;
import com.learning.shorturl.app.model.dto.response.ShortUrlResponse;
import com.learning.shorturl.app.model.dto.response.ShortUrlStatsResponse;
import com.learning.shorturl.app.model.dto.response.ShortUrlWithQrResponse;
import com.learning.shorturl.app.model.entity.ShortUrl;
import com.learning.shorturl.app.repository.ShortUrlRepository;
import com.learning.shorturl.app.utils.exceptions.AlreadyShortUrlException;
import com.learning.shorturl.app.utils.exceptions.ShortCodeGenerationException;
import com.learning.shorturl.app.utils.exceptions.ShortUrlExpiredException;
import com.learning.shorturl.app.utils.exceptions.ShortUrlNotFoundException;
import com.learning.shorturl.app.utils.generator.QrCodeGenerator;
import com.learning.shorturl.app.utils.generator.RandomCodeGenerator;

@ExtendWith(MockitoExtension.class)
class ShortUrlServiceTest {

    private static final String BASE_URL = "http://localhost:8080";
    private static final String ORIGINAL_URL = "https://example.com/very/long/path";

    @Mock
    private ShortUrlRepository shortUrlRepo;

    @Mock
    private RandomCodeGenerator codeGenerator;
    
    @Mock
    private QrCodeGenerator qrCodeGenerator;

    @InjectMocks
    private ShortUrlService shortUrlService;

    @BeforeEach
    void setUp() {
        // @Value is not applied without Spring, so set the field manually
        ReflectionTestUtils.setField(shortUrlService, "baseUrl", BASE_URL);
    }

    // ---------- helpers ----------

    private ShortUrl entity(String code, LocalDateTime expireAt) {
        ShortUrl s = new ShortUrl();
        s.setId(1L);
        s.setOriginalUrl(ORIGINAL_URL);
        s.setShortCode(code);
        s.setExpireAt(expireAt);
        return s;
    }

    /** Fake DB: save() returns the same object it received. */
    private void mockSaveReturnsArgument() {
        when(shortUrlRepo.save(any(ShortUrl.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private CreateShortUrlRequest request(LocalDateTime expireAt) {
        return new CreateShortUrlRequest(ORIGINAL_URL, expireAt);
    }

    // =====================================================================
    @Nested
    class GetOriginalUrl {

        @Test
        void validCode_notExpired_returnsOriginalUrl() {
            when(shortUrlRepo.findByShortCode("abc123"))
                    .thenReturn(Optional.of(entity("abc123", LocalDateTime.now().plusDays(1))));

            assertEquals(ORIGINAL_URL, shortUrlService.getOriginalUrl("abc123"));
        }

        @Test
        void validCode_noExpiry_returnsOriginalUrl() {
            when(shortUrlRepo.findByShortCode("abc123"))
                    .thenReturn(Optional.of(entity("abc123", null)));   // null = never expires

            assertEquals(ORIGINAL_URL, shortUrlService.getOriginalUrl("abc123"));
        }

        @Test
        void unknownCode_throwsNotFound() {
            when(shortUrlRepo.findByShortCode("nope00")).thenReturn(Optional.empty());

            ShortUrlNotFoundException ex = assertThrows(ShortUrlNotFoundException.class,
                    () -> shortUrlService.getOriginalUrl("nope00"));
            assertTrue(ex.getMessage().contains("nope00"));
        }

        @Test
        void expiredCode_throwsExpired() {
            when(shortUrlRepo.findByShortCode("abc123"))
                    .thenReturn(Optional.of(entity("abc123", LocalDateTime.now().minusMinutes(1))));

            assertThrows(ShortUrlExpiredException.class,
                    () -> shortUrlService.getOriginalUrl("abc123"));
        }

        // ---------- click counting ----------

        @Test
        void validCode_incrementsClickCountOnce() {
            when(shortUrlRepo.findByShortCode("abc123"))
                    .thenReturn(Optional.of(entity("abc123", null)));

            shortUrlService.getOriginalUrl("abc123");

            verify(shortUrlRepo, times(1)).incrementClickCount("abc123");
        }

        @Test
        void unknownCode_doesNotIncrementClickCount() {
            when(shortUrlRepo.findByShortCode("nope00")).thenReturn(Optional.empty());

            assertThrows(ShortUrlNotFoundException.class,
                    () -> shortUrlService.getOriginalUrl("nope00"));

            verify(shortUrlRepo, never()).incrementClickCount(any());
        }

        @Test
        void expiredCode_doesNotIncrementClickCount() {
            when(shortUrlRepo.findByShortCode("abc123"))
                    .thenReturn(Optional.of(entity("abc123", LocalDateTime.now().minusMinutes(1))));

            assertThrows(ShortUrlExpiredException.class,
                    () -> shortUrlService.getOriginalUrl("abc123"));

            verify(shortUrlRepo, never()).incrementClickCount(any());
        }
    }

    // =====================================================================
    @Nested
    class GetStats {

        @Test
        void validCode_returnsStatsWithClickCount() {
            ShortUrl s = entity("abc123", null);
            s.setClickCount(5);
            when(shortUrlRepo.findByShortCode("abc123")).thenReturn(Optional.of(s));

            ShortUrlStatsResponse stats = shortUrlService.getStats("abc123");

            assertEquals("abc123", stats.shortCode());
            assertEquals(ORIGINAL_URL, stats.originalUrl());
            assertEquals(5, stats.clickCount());
            assertNull(stats.expireAt());
        }

        @Test
        void viewingStats_doesNotIncrementClickCount() {
            when(shortUrlRepo.findByShortCode("abc123"))
                    .thenReturn(Optional.of(entity("abc123", null)));

            shortUrlService.getStats("abc123");

            verify(shortUrlRepo, never()).incrementClickCount(any());
        }

        @Test
        void expiredCode_stillReturnsStats() {
            when(shortUrlRepo.findByShortCode("abc123"))
                    .thenReturn(Optional.of(entity("abc123", LocalDateTime.now().minusDays(1))));

            // The owner can still see stats of an expired link (no 410 here)
            assertDoesNotThrow(() -> shortUrlService.getStats("abc123"));
        }

        @Test
        void unknownCode_throwsNotFound() {
            when(shortUrlRepo.findByShortCode("nope00")).thenReturn(Optional.empty());

            assertThrows(ShortUrlNotFoundException.class,
                    () -> shortUrlService.getStats("nope00"));
        }
    }

    // =====================================================================
    @Nested
    class CreateShortUrl {

        @Test
        void returnsResponseWithGeneratedCodeAndFullShortUrl() {
            when(codeGenerator.generate()).thenReturn("abc123");
            mockSaveReturnsArgument();

            ShortUrlResponse res = shortUrlService.createShortUrl(request(null));

            assertEquals("abc123", res.shortCode());
            assertEquals(BASE_URL + "/abc123", res.shortUrl());
            assertEquals(ORIGINAL_URL, res.originalUrl());
        }

        @Test
        void savesEntityWithCorrectValues() {
            LocalDateTime expiry = LocalDateTime.now().plusDays(7);
            when(codeGenerator.generate()).thenReturn("abc123");
            mockSaveReturnsArgument();

            shortUrlService.createShortUrl(request(expiry));

            ArgumentCaptor<ShortUrl> captor = ArgumentCaptor.forClass(ShortUrl.class);
            verify(shortUrlRepo).save(captor.capture());
            ShortUrl saved = captor.getValue();

            assertEquals(ORIGINAL_URL, saved.getOriginalUrl());
            assertEquals("abc123", saved.getShortCode());
            assertEquals(expiry, saved.getExpireAt());
            assertEquals(0, saved.getClickCount());   // new links start at 0 clicks
        }

        @Test
        void withoutExpireAt_neverExpires() {
            when(codeGenerator.generate()).thenReturn("abc123");
            mockSaveReturnsArgument();

            ShortUrlResponse res = shortUrlService.createShortUrl(request(null));

            assertNull(res.expireAt());
        }

        @Test
        void withExpireAt_usesUserValue() {
            LocalDateTime expiry = LocalDateTime.now().plusDays(7);
            when(codeGenerator.generate()).thenReturn("abc123");
            mockSaveReturnsArgument();

            ShortUrlResponse res = shortUrlService.createShortUrl(request(expiry));

            assertEquals(expiry, res.expireAt());
        }

        @Test
        void codeAlreadyExists_retriesWithNewCode() {
            when(codeGenerator.generate()).thenReturn("taken1", "free01");
            when(shortUrlRepo.existsByShortCode("taken1")).thenReturn(true);
            when(shortUrlRepo.existsByShortCode("free01")).thenReturn(false);
            mockSaveReturnsArgument();

            ShortUrlResponse res = shortUrlService.createShortUrl(request(null));

            assertEquals("free01", res.shortCode());
            verify(shortUrlRepo, times(1)).save(any(ShortUrl.class));
        }

        @Test
        void raceConditionOnSave_retriesWithNewCode() {
            when(codeGenerator.generate()).thenReturn("race01", "free01");
            when(shortUrlRepo.save(any(ShortUrl.class)))
                    .thenThrow(new DataIntegrityViolationException("duplicate"))
                    .thenAnswer(invocation -> invocation.getArgument(0));

            ShortUrlResponse res = shortUrlService.createShortUrl(request(null));

            assertEquals("free01", res.shortCode());
            verify(shortUrlRepo, times(2)).save(any(ShortUrl.class));
        }

        @Test
        void allAttemptsFail_throwsGenerationException() {
            when(codeGenerator.generate()).thenReturn("taken1");
            when(shortUrlRepo.existsByShortCode("taken1")).thenReturn(true);

            assertThrows(ShortCodeGenerationException.class,
                    () -> shortUrlService.createShortUrl(request(null)));

            verify(codeGenerator, times(5)).generate();
            verify(shortUrlRepo, never()).save(any());
        }

        @Test
        void creatingLink_doesNotIncrementClickCount() {
            when(codeGenerator.generate()).thenReturn("abc123");
            mockSaveReturnsArgument();

            shortUrlService.createShortUrl(request(null));

            verify(shortUrlRepo, never()).incrementClickCount(any());
        }
        

        
        @ParameterizedTest
        @ValueSource(strings = {
            "http://localhost:8080/aB3xK9",
            "https://localhost:8080/aB3xK9",     
            "HTTP://LOCALHOST:8080/aB3xK9"      
        })
        void ownShortLink_isRejected(String url) {
            assertThrows(AlreadyShortUrlException.class,
                    () -> shortUrlService.createShortUrl(new CreateShortUrlRequest(url, null)));

            verify(codeGenerator, never()).generate();
            verify(shortUrlRepo, never()).save(any());
        }
    }
    
    // =====================================================================
    @Nested
    class CreateShortUrlWithQr {

        @Test
        void qrIsGeneratedFromShortUrl_notOriginalUrl() {
            when(codeGenerator.generate()).thenReturn("abc123");
            mockSaveReturnsArgument();
            when(qrCodeGenerator.generatePng(anyString(), anyInt())).thenReturn(new byte[] { 1, 2, 3 });

            shortUrlService.createShortUrlWithQr(request(null));

            // Option A: the QR must contain the SHORT link, so scans are counted
            verify(qrCodeGenerator).generatePng("http://localhost:8080/abc123", 300);
        }

        @Test
        void responseContainsShortLinkAndQrAsDataUrl() {
            when(codeGenerator.generate()).thenReturn("abc123");
            mockSaveReturnsArgument();
            when(qrCodeGenerator.generatePng(anyString(), anyInt())).thenReturn(new byte[] { 1, 2, 3 });

            ShortUrlWithQrResponse res = shortUrlService.createShortUrlWithQr(request(null));

            assertEquals("abc123", res.shortCode());
            assertEquals(BASE_URL + "/abc123", res.shortUrl());
            assertEquals(ORIGINAL_URL, res.originalUrl());
            // bytes {1, 2, 3} in Base64 = "AQID"
            assertEquals("data:image/png;base64,AQID", res.qrCode());
        }

        @Test
        void savesTheLinkLikeANormalShortUrl() {
            when(codeGenerator.generate()).thenReturn("abc123");
            mockSaveReturnsArgument();
            when(qrCodeGenerator.generatePng(anyString(), anyInt())).thenReturn(new byte[] { 1 });

            shortUrlService.createShortUrlWithQr(request(null));

            verify(shortUrlRepo, times(1)).save(any(ShortUrl.class));
        }

        @Test
        void codeGenerationFails_noQrIsGenerated() {
            when(codeGenerator.generate()).thenReturn("taken1");
            when(shortUrlRepo.existsByShortCode("taken1")).thenReturn(true);

            assertThrows(ShortCodeGenerationException.class,
                    () -> shortUrlService.createShortUrlWithQr(request(null)));

            verify(qrCodeGenerator, never()).generatePng(anyString(), anyInt());
        }
    }
}