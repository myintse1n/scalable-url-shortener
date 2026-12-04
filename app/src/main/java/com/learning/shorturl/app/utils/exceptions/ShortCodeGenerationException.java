package com.learning.shorturl.app.utils.exceptions;

public class ShortCodeGenerationException extends ShortUrlException {
	
	private static final long serialVersionUID = 1L;

	public ShortCodeGenerationException(int attempts) {
		super("Could not generate a unique short code after " + attempts + " attempts.");
	}
}
