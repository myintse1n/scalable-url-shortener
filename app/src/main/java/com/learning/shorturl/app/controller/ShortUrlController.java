package com.learning.shorturl.app.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.learning.shorturl.app.model.dto.request.CreateShortUrlRequest;
import com.learning.shorturl.app.model.dto.response.ShortUrlResponse;
import com.learning.shorturl.app.model.dto.response.ShortUrlStatsResponse;
import com.learning.shorturl.app.model.dto.response.ShortUrlWithQrResponse;
import com.learning.shorturl.app.service.ShortUrlService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/urls")
@RequiredArgsConstructor
public class ShortUrlController {
	
	private final ShortUrlService shortUrlService;
	
	@PostMapping
	public ResponseEntity<ShortUrlResponse> createShortUrl(@Valid @RequestBody CreateShortUrlRequest request){
		ShortUrlResponse response = shortUrlService.createShortUrl(request);
		return ResponseEntity
			.created(URI.create(response.shortUrl()))
			.body(response);
	}
	
	@PostMapping("/qr")
	public ResponseEntity<ShortUrlWithQrResponse> createShortUrlWithQr(
			@Valid @RequestBody CreateShortUrlRequest request) {
		ShortUrlWithQrResponse response = shortUrlService.createShortUrlWithQr(request);
		return ResponseEntity
			.created(URI.create(response.shortUrl()))
			.body(response);
	}
	
	@GetMapping("/{shortCode}/stats")
	public ResponseEntity<ShortUrlStatsResponse> getStats(@PathVariable String shortCode) {
		ShortUrlStatsResponse stats = shortUrlService.getStats(shortCode);
		return ResponseEntity.ok(stats);
	}

}
