package com.learning.shorturl.app.utils.exceptions;

public abstract class ShortUrlException extends RuntimeException{
	private static final long serialVersionUID = 1L;

	public ShortUrlException(String message) {
		super(message);
	}
}
