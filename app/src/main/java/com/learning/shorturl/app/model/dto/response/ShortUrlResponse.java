package com.learning.shorturl.app.model.dto.response;

import java.time.LocalDateTime;

import com.learning.shorturl.app.model.entity.ShortUrl;

public record ShortUrlResponse(
		String shortCode,
		String shortUrl,
		String originalUrl,
		LocalDateTime expireAt,
		LocalDateTime createdAt) {
	
	public static ShortUrlResponse to(ShortUrl url,String baseUrl) {
		return new ShortUrlResponse(
				url.getShortCode(),
				baseUrl + "/" + url.getShortCode(),
				url.getOriginalUrl(),
				url.getExpireAt(),
				url.getCreatedAt()
				);
	}

}
