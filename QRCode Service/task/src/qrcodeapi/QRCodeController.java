package qrcodeapi;

import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import qrcodeapi.exceptions.*;


@RestController
public class QRCodeController {

    @GetMapping(value = "/api/health")
    public ResponseEntity<String> getHealth(){
        return ResponseEntity
                .status(HttpStatus.OK)
                .body("OK");
    }

    @GetMapping(value = "/api/qrcode")
    public ResponseEntity<BufferedImage> getImage(
            @RequestParam(defaultValue = "250") int size,
            @RequestParam(defaultValue = "png") String type,
            @RequestParam(required = false) String contents,
            @RequestParam(defaultValue = "L") String correction,
            Locale locale) {

        if (contents == null || contents.isBlank()){
            throw new InvalidContentException();
        }

        if (size < 150 || size > 350){
            throw new InvalidSizeException();
        }

        if (!"L".equalsIgnoreCase(correction) && !"M".equalsIgnoreCase(correction) && !"Q".equalsIgnoreCase(correction) && !"H".equalsIgnoreCase(correction)){
            throw new InvalidCorrectionException();
        }

        if (!"GIF".equalsIgnoreCase(type) && !"PNG".equalsIgnoreCase(type) && !"JPEG".equalsIgnoreCase(type)){
            throw new InvalidImageTypeException();
        }

        BufferedImage qrcode = QRCodeCreator.createQRCode(contents, size, correction);

        return ResponseEntity
                .status(HttpStatus.OK)
                .contentType(MediaType.parseMediaType("image/" + type.toLowerCase(locale)))
                .body(qrcode);
    }

    @ExceptionHandler(InvalidImageTypeException.class)
    public ResponseEntity<Map<String, String>> handleInvalidImageType() {
        return badRequest("Only png, jpeg and gif image types are supported");
    }

    @ExceptionHandler(InvalidSizeException.class)
    public ResponseEntity<Map<String, String>> handleInvalidSize() {
        return badRequest("Image size must be between 150 and 350 pixels");
    }

    @ExceptionHandler(InvalidContentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidContent() {
        return badRequest("Contents cannot be null or blank");
    }

    @ExceptionHandler(InvalidCorrectionException.class)
    public ResponseEntity<Map<String, String>> handleInvalidCorrection() {
        return badRequest("Permitted error correction levels are L, M, Q, H");
    }

    @ExceptionHandler(QRCodeCapacityException.class)
    public ResponseEntity<Map<String, String>> handleCapacity(QRCodeCapacityException e) {
        return badRequest(e.getMessage());
    }

    private ResponseEntity<Map<String, String>> badRequest(String message) {
        return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("error", message));
    }
}
