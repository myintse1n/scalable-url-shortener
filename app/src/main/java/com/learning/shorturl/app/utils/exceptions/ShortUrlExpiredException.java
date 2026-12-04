package com.learning.shorturl.app.utils.exceptions;

public class ShortUrlExpiredException extends ShortUrlException {
	private static final long serialVersionUID = 1L;

	public ShortUrlExpiredException(String shortCode) {
		super("Short URL has expired: "+ shortCode);
	}
}
