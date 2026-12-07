package com.learning.shorturl.app.model.dto.response;

import java.time.LocalDateTime;

public record ShortUrlWithQrResponse(
        String shortCode,
        String shortUrl,
        String originalUrl,
        LocalDateTime expireAt,
        LocalDateTime createdAt,
        String qrCode) {   

    /** Adds the QR code to an existing short link response. */
    public static ShortUrlWithQrResponse of(ShortUrlResponse response, String qrCode) {
        return new ShortUrlWithQrResponse(
                response.shortCode(),
                response.shortUrl(),
                response.originalUrl(),
                response.expireAt(),
                response.createdAt(),
                qrCode);
    }
}