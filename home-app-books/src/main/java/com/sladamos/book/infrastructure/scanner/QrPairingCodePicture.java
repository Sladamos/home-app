package com.sladamos.book.infrastructure.scanner;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.sladamos.book.application.scanner.PairingCodePicture;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;

@Component
public class QrPairingCodePicture implements PairingCodePicture {

    private static final int SIZE = 360;

    private static final int QUIET_ZONE = 2;

    private static final int BLACK = 0x000000;

    private static final int WHITE = 0xFFFFFF;

    private final QRCodeWriter qrCodeWriter = new QRCodeWriter();

    @Override
    public byte[] pngOf(String pairingCode) {
        BitMatrix bitMatrix = matrixOf(pairingCode);
        BufferedImage image =
                new BufferedImage(bitMatrix.getWidth(), bitMatrix.getHeight(), BufferedImage.TYPE_BYTE_BINARY);
        for (int x = 0; x < bitMatrix.getWidth(); x++) {
            for (int y = 0; y < bitMatrix.getHeight(); y++) {
                image.setRGB(x, y, bitMatrix.get(x, y) ? BLACK : WHITE);
            }
        }
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", png);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not draw the pairing code", exception);
        }
        return png.toByteArray();
    }

    private BitMatrix matrixOf(String pairingCode) {
        Map<EncodeHintType, Object> hints =
                Map.of(EncodeHintType.MARGIN, QUIET_ZONE, EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        try {
            return qrCodeWriter.encode(pairingCode, BarcodeFormat.QR_CODE, SIZE, SIZE, hints);
        } catch (WriterException exception) {
            throw new IllegalStateException("Could not encode the pairing code", exception);
        }
    }
}
