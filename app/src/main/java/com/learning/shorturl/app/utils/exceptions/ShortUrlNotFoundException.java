package com.learning.shorturl.app.utils.exceptions;

public class ShortUrlNotFoundException extends ShortUrlException {
	private static final long serialVersionUID = 1L;

	public ShortUrlNotFoundException(String shortCode) {
		super("Short URL not found: "+ shortCode);
	}
}
