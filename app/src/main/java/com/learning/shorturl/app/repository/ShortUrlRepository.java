package com.learning.shorturl.app.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.learning.shorturl.app.model.entity.ShortUrl;

@Repository
public interface ShortUrlRepository extends JpaRepository<ShortUrl, Long> {
	Optional<ShortUrl> findByShortCode(String shortCode);
	boolean existsByShortCode(String shortCode);

	@Modifying(clearAutomatically = true)
	@Query("Update ShortUrl s SET s.clickCount = s.clickCount + 1 where s.shortCode=:shortCode")
	int incrementClickCount(String shortCode);
}
