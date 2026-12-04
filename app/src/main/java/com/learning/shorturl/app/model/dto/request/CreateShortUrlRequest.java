package com.learning.shorturl.app.model.dto.request;

import java.time.LocalDateTime;

import org.hibernate.validator.constraints.URL;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;

public record CreateShortUrlRequest(
		@NotBlank(message = "URL must not be empty.")
		@URL(message = "URL format is invalid.")
		String originalUrl,		
		@Future
		LocalDateTime expireAt
		) {

}
