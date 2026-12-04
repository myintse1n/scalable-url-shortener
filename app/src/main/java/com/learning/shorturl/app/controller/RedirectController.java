package com.learning.shorturl.app.controller;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.learning.shorturl.app.service.ShortUrlService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class RedirectController {

	private final ShortUrlService shortUrlService;
	
	@GetMapping("/{shortCode:[0-9a-zA-Z]{1,8}}")
	public ResponseEntity<Void> redirect(@PathVariable String shortCode){
		String originalurl = shortUrlService.getOriginalUrl(shortCode);
		return ResponseEntity
				.status(HttpStatus.FOUND)
				.location(URI.create(originalurl))
				.build();	
		
	}
}
