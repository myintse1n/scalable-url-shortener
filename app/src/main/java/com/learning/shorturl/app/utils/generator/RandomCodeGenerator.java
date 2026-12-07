package com.learning.shorturl.app.utils.generator;

import java.security.SecureRandom;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

@Component
public class RandomCodeGenerator {
	
	private static final String ALPHABET=
			"0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
	
	private final SecureRandom random = new SecureRandom();
	@Value("${app.url.code-length:6}")
	private  int length;
	
	@PostConstruct
	public void validate() {
		if(length < 1 || length > 8 ) {
			throw new IllegalArgumentException("Code length must be 1-8 but was "+ length);
		}
	}
	
	public String generate() {
		StringBuilder sb = new StringBuilder(length);
		for(int i=0; i<length; i++) {
			int index = random.nextInt(ALPHABET.length());
			sb.append(ALPHABET.charAt(index));
		}
		
		return sb.toString();
	}

}
