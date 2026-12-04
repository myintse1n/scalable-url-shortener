package com.learning.shorturl.app.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import com.learning.shorturl.app.model.entity.ShortUrl;

@DataJpaTest
class ShortUrlRepositoryTest {

    @Autowired
    private ShortUrlRepository repo;

    // ---------- helper ----------
    private ShortUrl newUrl(String code, LocalDateTime expireAt) {
        ShortUrl s = new ShortUrl();
        s.setOriginalUrl("https://example.com");
        s.setShortCode(code);
        s.setExpireAt(expireAt);
        return s;
    }

    // ---------- save ----------

    @Test
    void save_generatesIdAndCreatedAt() {
        ShortUrl saved = repo.saveAndFlush(newUrl("abc123", null));

        assertNotNull(saved.getId());          // DB generated the id (IDENTITY)
        assertNotNull(saved.getCreatedAt());   // @CreationTimestamp filled it
    }

    @Test
    void save_withoutExpireAt_isAllowed() {
        // null = never expires → the column must accept null
        ShortUrl saved = repo.saveAndFlush(newUrl("abc123", null));

        assertNull(saved.getExpireAt());
    }

    @Test
    void save_duplicateShortCode_fails() {
        repo.saveAndFlush(newUrl("dup001", null));

        // unique = true on shortCode must be enforced by the DB
        assertThrows(DataIntegrityViolationException.class,
                () -> repo.saveAndFlush(newUrl("dup001", null)));
    }

    @Test
    void save_withoutShortCode_fails() {
        // shortCode is nullable = false
        assertThrows(DataIntegrityViolationException.class,
                () -> repo.saveAndFlush(newUrl(null, null)));
    }

    // ---------- findByShortCode ----------

    @Test
    void findByShortCode_existing_returnsEntity() {
        repo.saveAndFlush(newUrl("abc123", null));

        Optional<ShortUrl> found = repo.findByShortCode("abc123");

        assertTrue(found.isPresent());
        assertEquals("https://example.com", found.get().getOriginalUrl());
    }

    @Test
    void findByShortCode_unknown_returnsEmpty() {
        assertTrue(repo.findByShortCode("nope00").isEmpty());
    }

    @Test
    void findByShortCode_isCaseSensitive() {
        repo.saveAndFlush(newUrl("AbC123", null));

        // Base62 uses both cases: "abc123" is a DIFFERENT code
        assertTrue(repo.findByShortCode("abc123").isEmpty());
    }

    // ---------- existsByShortCode ----------

    @Test
    void existsByShortCode_existing_returnsTrue() {
        repo.saveAndFlush(newUrl("abc123", null));

        assertTrue(repo.existsByShortCode("abc123"));
    }

    @Test
    void existsByShortCode_unknown_returnsFalse() {
        assertFalse(repo.existsByShortCode("nope00"));
    }
}