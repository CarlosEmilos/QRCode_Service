package qrcodeapi.exceptions;

public class QRCodeCapacityException extends RuntimeException {
    public QRCodeCapacityException(Throwable cause) {
        super("Contents are too large for the selected correction level", cause);
    }
}
