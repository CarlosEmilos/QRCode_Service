package qrcodeapi;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import qrcodeapi.exceptions.QRCodeCapacityException;

import java.awt.image.BufferedImage;
import java.util.Map;


public class QRCodeCreator {

    public static BufferedImage createQRCode(String contents, int size, String correction) {

        QRCodeWriter writer = new QRCodeWriter();
        Map<EncodeHintType, ?> hints = Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.valueOf(correction.toUpperCase()));
        try {
            BitMatrix bitMatrix = writer.encode(contents, BarcodeFormat.QR_CODE, size, size, hints);

            return MatrixToImageWriter.toBufferedImage(bitMatrix);
        } catch (WriterException e) {
            if ("Data too big".equalsIgnoreCase(e.getMessage())){
                throw new QRCodeCapacityException(e);
            }
            throw new IllegalStateException("Could not encode QR code", e);
        }
    }
}
