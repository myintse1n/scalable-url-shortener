package com.learning.shorturl.app.utils.exceptions;

public class AlreadyShortUrlException extends ShortUrlException {
	
	private static final long serialVersionUID = 1L;

	public AlreadyShortUrlException() {
		super("This is already a short link from this service. Use it directly.");
	}
}
