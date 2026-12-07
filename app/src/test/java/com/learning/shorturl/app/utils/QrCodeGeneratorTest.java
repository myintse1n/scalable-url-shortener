package com.learning.shorturl.app.utils;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.learning.shorturl.app.utils.generator.QrCodeGenerator;

class QrCodeGeneratorTest {

    private final QrCodeGenerator generator = new QrCodeGenerator();

    @Test
    void generatePng_decodesBackToSameText() throws Exception {
        byte[] png = generator.generatePng("http://localhost:8080/abc123", 300);

        // Read the QR back with ZXing's reader, like a phone camera would
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
        Result result = new QRCodeReader().decode(bitmap);

        assertEquals("http://localhost:8080/abc123", result.getText());
    }

    @Test
    void generatePng_hasRequestedSize() throws Exception {
        byte[] png = generator.generatePng("http://localhost:8080/abc123", 250);

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));

        assertEquals(250, image.getWidth());
        assertEquals(250, image.getHeight());
    }

    @Test
    void generatePng_returnsPngFile() {
        byte[] png = generator.generatePng("http://localhost:8080/abc123", 300);

        // Every PNG file starts with these bytes: 0x89 'P' 'N' 'G'
        assertEquals((byte) 0x89, png[0]);
        assertEquals('P', png[1]);
        assertEquals('N', png[2]);
        assertEquals('G', png[3]);
    }
}
