package com.learning.shorturl.app.model.dto.response;

import java.time.LocalDateTime;

public record ShortUrlResponse(
		String shortCode,
		String shortUrl,
		String originalUrl,
		LocalDateTime expireAt,
		LocalDateTime createdAt) {

}
