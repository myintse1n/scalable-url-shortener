package com.learning.shorturl.app.model.dto.response;

import java.time.LocalDateTime;

import com.learning.shorturl.app.model.entity.ShortUrl;

public record ShortUrlStatsResponse(
		String shortCode,
		String originalUrl,
		long clickCount,
		LocalDateTime expireAt,
		LocalDateTime createdAt
		) {
	
	public static ShortUrlStatsResponse to(ShortUrl shortUrl,String baseUrl) {
		return new ShortUrlStatsResponse(
				shortUrl.getShortCode(),
				shortUrl.getOriginalUrl(),
				shortUrl.getClickCount(),
				shortUrl.getExpireAt(),
				shortUrl.getCreatedAt()
				);
	}


}
