package qrcodeapi;

import java.awt.image.BufferedImage;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
public class Controller {

    @GetMapping(value = "/api/health")
    public ResponseEntity<String> getHealth(){
        return ResponseEntity
                .status(HttpStatus.OK)
                .body("OK");
    }

    @GetMapping(value = "/api/qrcode")
    public ResponseEntity<BufferedImage> getImage(@RequestParam(defaultValue = "250") int size, @RequestParam(defaultValue = "png") String type, @RequestParam String contents, @RequestParam(defaultValue = "L") String correction) {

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

        //Just give the correct parameters and create a new bufferedImage QR code, like
        //BufferedImage qrcode = new QRcode(contents, size, correction)

        BufferedImage qrcode = QRCodeCreator.createQRCode(contents, size, correction);

        return ResponseEntity
                .status(HttpStatus.OK)
                .contentType(MediaType.parseMediaType("image/" + type.toLowerCase()))
                .body(qrcode);
    }

    @ExceptionHandler(InvalidImageTypeException.class)
    public ResponseEntity<Map<String, String>> handleInvalidImageType() {
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("error", "Only png, jpeg and gif image types are supported"));
    }

    @ExceptionHandler(InvalidSizeException.class)
    public ResponseEntity<Map<String, String>> handleInvalidSize(){
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("error", "Image size must be between 150 and 350 pixels"));

    }
    @ExceptionHandler(InvalidContentException.class)
    public ResponseEntity<Map<String, String>> handleInvalidContent(){
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("error", "Contents cannot be null or blank"));

    }
    @ExceptionHandler(InvalidCorrectionException.class)
    public ResponseEntity<Map<String, String>> handleInvalidCorrection(){
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("error", "Permitted error correction levels are L, M, Q, H"));

    }
}
