package com.learning.shorturl.app.utils.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
	
	@ExceptionHandler(ShortUrlNotFoundException.class)
	public ProblemDetail handleNotFound(ShortUrlNotFoundException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
	}
	
	@ExceptionHandler(ShortUrlExpiredException.class)
	public ProblemDetail handleExpired(ShortUrlExpiredException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.GONE, ex.getMessage());
	}
	
	@ExceptionHandler(ShortCodeGenerationException.class)
	public ProblemDetail handleGenerationFailure(ShortCodeGenerationException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
	}
	
	@ExceptionHandler(AlreadyShortUrlException.class)
	public ProblemDetail handleAlreadyShortUrl(AlreadyShortUrlException ex) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
	}
	
	

}
