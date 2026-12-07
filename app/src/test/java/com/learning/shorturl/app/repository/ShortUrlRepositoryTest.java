package com.learning.shorturl.app.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import com.learning.shorturl.app.model.entity.ShortUrl;

@DataJpaTest
class ShortUrlRepositoryTest {

    @Autowired
    private ShortUrlRepository repo;

    // ---------- helper (shared by all nested classes) ----------
    private ShortUrl newUrl(String code, LocalDateTime expireAt) {
        ShortUrl s = new ShortUrl();
        s.setOriginalUrl("https://example.com");
        s.setShortCode(code);
        s.setExpireAt(expireAt);
        return s;
    }

    // =====================================================================
    @Nested
    class Save {

        @Test
        void generatesIdAndCreatedAt() {
            ShortUrl saved = repo.saveAndFlush(newUrl("abc123", null));

            assertNotNull(saved.getId());          // DB generated the id (IDENTITY)
            assertNotNull(saved.getCreatedAt());   // @CreationTimestamp filled it
        }

        @Test
        void withoutExpireAt_isAllowed() {
            // null = never expires → the column must accept null
            ShortUrl saved = repo.saveAndFlush(newUrl("abc123", null));

            assertNull(saved.getExpireAt());
        }

        @Test
        void duplicateShortCode_fails() {
            repo.saveAndFlush(newUrl("dup001", null));

            // unique = true on shortCode must be enforced by the DB
            assertThrows(DataIntegrityViolationException.class,
                    () -> repo.saveAndFlush(newUrl("dup001", null)));
        }

        @Test
        void withoutShortCode_fails() {
            // shortCode is nullable = false
            assertThrows(DataIntegrityViolationException.class,
                    () -> repo.saveAndFlush(newUrl(null, null)));
        }
    }

    // =====================================================================
    @Nested
    class FindByShortCode {

        @Test
        void existing_returnsEntity() {
            repo.saveAndFlush(newUrl("abc123", null));

            Optional<ShortUrl> found = repo.findByShortCode("abc123");

            assertTrue(found.isPresent());
            assertEquals("https://example.com", found.get().getOriginalUrl());
        }

        @Test
        void unknown_returnsEmpty() {
            assertTrue(repo.findByShortCode("nope00").isEmpty());
        }

        @Test
        void isCaseSensitive() {
            repo.saveAndFlush(newUrl("AbC123", null));

            // Base62 uses both cases: "abc123" is a DIFFERENT code
            assertTrue(repo.findByShortCode("abc123").isEmpty());
        }
    }

    // =====================================================================
    @Nested
    class ExistsByShortCode {

        @Test
        void existing_returnsTrue() {
            repo.saveAndFlush(newUrl("abc123", null));

            assertTrue(repo.existsByShortCode("abc123"));
        }

        @Test
        void unknown_returnsFalse() {
            assertFalse(repo.existsByShortCode("nope00"));
        }
    }

    // =====================================================================
    @Nested
    class IncrementClickCount {

        @Test
        void newUrl_startsAtZero() {
            ShortUrl saved = repo.saveAndFlush(newUrl("abc123", null));

            assertEquals(0, saved.getClickCount());
        }

        @Test
        void twice_countIsTwo() {
            repo.saveAndFlush(newUrl("abc123", null));

            repo.incrementClickCount("abc123");
            repo.incrementClickCount("abc123");

            // clearAutomatically = true → this reads the NEW value from the DB
            ShortUrl found = repo.findByShortCode("abc123").orElseThrow();
            assertEquals(2, found.getClickCount());
        }

        @Test
        void returnsUpdatedRowCount() {
            repo.saveAndFlush(newUrl("abc123", null));

            assertEquals(1, repo.incrementClickCount("abc123"));   // 1 row updated
            assertEquals(0, repo.incrementClickCount("nope00"));   // unknown code: 0 rows
        }

        @Test
        void onlyAffectsThatCode() {
            repo.saveAndFlush(newUrl("abc123", null));
            repo.saveAndFlush(newUrl("xyz789", null));

            repo.incrementClickCount("abc123");

            assertEquals(1, repo.findByShortCode("abc123").orElseThrow().getClickCount());
            assertEquals(0, repo.findByShortCode("xyz789").orElseThrow().getClickCount());
        }
    }
}