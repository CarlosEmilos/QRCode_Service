import com.google.zxing.BinaryBitmap;
import com.google.zxing.ResultMetadataType;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import qrcodeapi.Application;

import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.util.Locale;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = Application.class)
@AutoConfigureMockMvc
class QRCodeApiTest {
    private static final String QR_ENDPOINT = "/api/qrcode";
    private static final String BAD_SIZE = "Image size must be between 150 and 350 pixels";
    private static final String BAD_TYPE = "Only png, jpeg and gif image types are supported";
    private static final String BAD_CORRECTION = "Permitted error correction levels are L, M, Q, H";
    private static final String BAD_CONTENTS = "Contents cannot be null or blank";

    @Autowired
    private MockMvc mvc;

    @Test
    void returnsServiceHealth() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("OK"));
    }

    @Test
    void usesDefaultSizeAndFormat() throws Exception {
        String contents = "mailto:name@company.com";
        byte[] response = mvc.perform(get(QR_ENDPOINT).param("contents", contents))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andReturn().getResponse().getContentAsByteArray();

        assertQrImage(response, "png", 250, contents, "L");
    }

    @ParameterizedTest
    @MethodSource("imageRequests")
    void returnsScannableImage(String contents, int size, String type, String correction,
                               String expectedFormat) throws Exception {
        byte[] response = mvc.perform(get(QR_ENDPOINT)
                        .param("contents", contents)
                        .param("size", Integer.toString(size))
                        .param("type", type)
                        .param("correction", correction))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/" + expectedFormat))
                .andReturn().getResponse().getContentAsByteArray();

        assertQrImage(response, expectedFormat, size, contents, correction.toUpperCase(Locale.ROOT));
    }

    static Stream<Arguments> imageRequests() {
        return Stream.of(
                Arguments.of("geo:-27.07,109.21", 150, "gif", "L", "gif"),
                Arguments.of("tel:1234567890", 350, "jpeg", "M", "jpeg"),
                Arguments.of("https://example.com/?a=1&b=2", 200, "PNG", "q", "png"),
                Arguments.of("smsto:1234567890:texting!", 200, "png", "H", "png"),
                Arguments.of("BEGIN:VCARD\nVERSION:3.0\nFN:Jane Doe\nEND:VCARD", 250, "png", "M", "png"),
                Arguments.of("  hello world  ", 250, "png", "L", "png")
        );
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void returnsValidationError(String contents, int size, String type, String correction,
                                String message) throws Exception {
        mvc.perform(get(QR_ENDPOINT)
                        .param("contents", contents)
                        .param("size", Integer.toString(size))
                        .param("type", type)
                        .param("correction", correction))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.error").value(message));
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("", 250, "png", "L", BAD_CONTENTS),
                Arguments.of("   ", 500, "webp", "S", BAD_CONTENTS),
                Arguments.of("hello", 149, "png", "L", BAD_SIZE),
                Arguments.of("hello", 351, "png", "L", BAD_SIZE),
                Arguments.of("hello", 500, "webp", "S", BAD_SIZE),
                Arguments.of("hello", 250, "png", "S", BAD_CORRECTION),
                Arguments.of("hello", 250, "webp", "S", BAD_CORRECTION),
                Arguments.of("hello", 250, "webp", "L", BAD_TYPE)
        );
    }

    @Test
    void rejectsMissingContents() throws Exception {
        mvc.perform(get(QR_ENDPOINT))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.error").value(BAD_CONTENTS));
    }

    @Test
    void rejectsContentsThatExceedQrCapacity() throws Exception {
        mvc.perform(get(QR_ENDPOINT).param("contents", "x".repeat(3_000)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType("application/json"))
                .andExpect(jsonPath("$.error").value("Contents are too large for the selected correction level"));
    }

    @Test
    void rejectsNonNumericSize() throws Exception {
        mvc.perform(get(QR_ENDPOINT).param("contents", "hello").param("size", "large"))
                .andExpect(status().isBadRequest());
    }

    private static void assertQrImage(byte[] bytes, String format, int size, String contents,
                                      String correction) throws Exception {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var readers = ImageIO.getImageReaders(input);
            assertTrue(readers.hasNext(), "Response should contain a readable image");
            var reader = readers.next();
            try {
                reader.setInput(input);
                assertTrue(format.equalsIgnoreCase(reader.getFormatName()), "Unexpected image format");
                var image = reader.read(0);
                assertEquals(size, image.getWidth());
                assertEquals(size, image.getHeight());

                var bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
                var decoded = new QRCodeReader().decode(bitmap);
                assertEquals(contents, decoded.getText());
                assertEquals(correction, decoded.getResultMetadata().get(ResultMetadataType.ERROR_CORRECTION_LEVEL));
            } finally {
                reader.dispose();
            }
        }
    }
}
