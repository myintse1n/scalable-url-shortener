package com.learning.shorturl.app.service;

import java.time.LocalDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.learning.shorturl.app.model.dto.request.CreateShortUrlRequest;
import com.learning.shorturl.app.model.dto.response.ShortUrlResponse;
import com.learning.shorturl.app.model.entity.ShortUrl;
import com.learning.shorturl.app.repository.ShortUrlRepository;
import com.learning.shorturl.app.utils.encoder.RandomCodeGenerator;
import com.learning.shorturl.app.utils.exceptions.ShortCodeGenerationException;
import com.learning.shorturl.app.utils.exceptions.ShortUrlExpiredException;
import com.learning.shorturl.app.utils.exceptions.ShortUrlNotFoundException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShortUrlService {

	private static final int MAX_ATTEMPTS = 5;
	private final ShortUrlRepository shortUrlRepo;
	private final RandomCodeGenerator generator;
	
	@Value("${app.base-url}")
	private String baseUrl;
	
	public ShortUrlResponse createShortUrl(CreateShortUrlRequest shortUrlReq) {
		
		for(int attempt = 1 ; attempt <= MAX_ATTEMPTS; attempt ++) {
			var shortCode = generator.generate();
			if(shortUrlRepo.existsByShortCode(shortCode)) {
				continue;
			}

			ShortUrl shortUrl = new ShortUrl();
			shortUrl.setOriginalUrl(shortUrlReq.originalUrl());
			shortUrl.setExpireAt(shortUrlReq.expireAt());	
			shortUrl.setShortCode(shortCode);
			
			try {
				return toResponse(shortUrlRepo.save(shortUrl));
			}catch(DataIntegrityViolationException e) {
				//Race Condition: another request saved the same code
				//between the exists-check and save -> try a new code
			}
		}
		throw new ShortCodeGenerationException(MAX_ATTEMPTS);		
	}
	
	@Transactional(readOnly = true)
	public String getOriginalUrl(String shortCode) {
		ShortUrl shortUrl = shortUrlRepo.findByShortCode(shortCode)
				.orElseThrow(()-> new ShortUrlNotFoundException(shortCode));
		if(isExpired(shortUrl)) {
			throw new ShortUrlExpiredException(shortCode);
		}
		return shortUrl.getOriginalUrl();
	}
	
	private boolean isExpired(ShortUrl shortUrl) {
		LocalDateTime expireAt = shortUrl.getExpireAt();
		return expireAt != null && expireAt.isBefore(LocalDateTime.now());
	}
	
	private ShortUrlResponse toResponse(ShortUrl url) {
		return new ShortUrlResponse(
				url.getShortCode(),
				baseUrl + "/" + url.getShortCode(),
				url.getOriginalUrl(),
				url.getExpireAt(),
				url.getCreatedAt()
				);
	}

}
