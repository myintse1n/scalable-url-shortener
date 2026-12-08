package com.learning.shorturl.app.service;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.learning.shorturl.app.model.dto.request.CreateShortUrlRequest;
import com.learning.shorturl.app.model.dto.response.ShortUrlResponse;
import com.learning.shorturl.app.model.dto.response.ShortUrlStatsResponse;
import com.learning.shorturl.app.model.dto.response.ShortUrlWithQrResponse;
import com.learning.shorturl.app.model.entity.ShortUrl;
import com.learning.shorturl.app.repository.ShortUrlRepository;
import com.learning.shorturl.app.utils.exceptions.ShortCodeGenerationException;
import com.learning.shorturl.app.utils.exceptions.AlreadyShortUrlException;
import com.learning.shorturl.app.utils.exceptions.ShortUrlExpiredException;
import com.learning.shorturl.app.utils.exceptions.ShortUrlNotFoundException;
import com.learning.shorturl.app.utils.generator.QrCodeGenerator;
import com.learning.shorturl.app.utils.generator.RandomCodeGenerator;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShortUrlService {

	private static final int MAX_ATTEMPTS = 5;
	private static final int QR_SIZE = 300;
	private static final String PNG_DATA_URL_PREFIX = "data:image/png;base64,";

	private final ShortUrlRepository shortUrlRepo;
	private final RandomCodeGenerator generator;
	private final QrCodeGenerator qrCodeGenerator;

	@Value("${app.base-url}")
	private String baseUrl;

	// ---------- create ----------
	public ShortUrlResponse createShortUrl(CreateShortUrlRequest shortUrlReq) {

		if (isOwnShortLink(shortUrlReq.originalUrl())) {
			throw new AlreadyShortUrlException();
		}
		for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
			var shortCode = generator.generate();
			if (shortUrlRepo.existsByShortCode(shortCode)) {
				continue;
			}

			ShortUrl shortUrl = new ShortUrl();
			shortUrl.setOriginalUrl(shortUrlReq.originalUrl());
			shortUrl.setExpireAt(shortUrlReq.expireAt());
			shortUrl.setShortCode(shortCode);

			try {
				return ShortUrlResponse.to(shortUrlRepo.save(shortUrl), baseUrl);
			} catch (DataIntegrityViolationException e) {
				// Race Condition: another request saved the same code
				// between the exists-check and save -> try a new code
			}
		}
		throw new ShortCodeGenerationException(MAX_ATTEMPTS);
	}

	// ---------- create with QR ----------
	public ShortUrlWithQrResponse createShortUrlWithQr(CreateShortUrlRequest shortUrlReq) {
		ShortUrlResponse response = createShortUrl(shortUrlReq);

		byte[] png = qrCodeGenerator.generatePng(response.shortUrl(), QR_SIZE);

		String qrCode = PNG_DATA_URL_PREFIX + Base64.getEncoder().encodeToString(png);

		return ShortUrlWithQrResponse.of(response, qrCode);
	}

	// ---------- redirect ----------
	@Transactional
	public String getOriginalUrl(String shortCode) {
		ShortUrl shortUrl = findOrThrow(shortCode);
		if (isExpired(shortUrl)) {
			throw new ShortUrlExpiredException(shortCode);
		}
		shortUrlRepo.incrementClickCount(shortCode);
		return shortUrl.getOriginalUrl();
	}

	// ---------- stats ----------
	@Transactional(readOnly = true)
	public ShortUrlStatsResponse getStats(String shortCode) {
		ShortUrl shortUrl = findOrThrow(shortCode);
		return ShortUrlStatsResponse.to(shortUrl, baseUrl);
	}

	// ---------- helpers ----------
	private ShortUrl findOrThrow(String shortCode) {
		return shortUrlRepo.findByShortCode(shortCode)
				.orElseThrow(() -> new ShortUrlNotFoundException(shortCode));
	}

	private boolean isExpired(ShortUrl shortUrl) {
		LocalDateTime expireAt = shortUrl.getExpireAt();
		return expireAt != null && expireAt.isBefore(LocalDateTime.now());
	}

	private boolean isOwnShortLink(String url) {
		try {
			URI target = URI.create(url);
			URI own = URI.create(baseUrl);
			return target.getHost() != null && target.getHost().equalsIgnoreCase(own.getHost())
					&& effectivePort(target) == effectivePort(own);
		} catch (IllegalArgumentException e) {
			return false;
		}
	}

	private static int effectivePort(URI uri) {
		if (uri.getPort() != -1) {
			return uri.getPort();
		}
		return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
	}

}
