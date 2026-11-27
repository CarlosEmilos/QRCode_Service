# QRCode Service

A Spring Boot REST API, with a tiny frontend, that generates scannable QR codes
from text using ZXing.

<img width="1260" height="726" alt="billede" src="https://github.com/user-attachments/assets/a420efaa-043f-4fa2-a6c5-c3ea7fdb54c8" />


## Quick demo

Start the server using the command below, then open the
[sample QR code](http://localhost:8080/api/qrcode?contents=Hello%20world) in your
browser. Scan the image to read `Hello world`.

## Build and test

Run the commands from the repository root. The Gradle wrapper is included. The
project has been tested with OpenJDK 26.0.2. Set `JAVA_HOME` to your JDK directory
if Java is unavailable on your terminal's PATH.

```powershell
.\gradlew.bat build
```

To run only the JUnit tests, use `.\gradlew.bat test`. The
[test report](QRCode%20Service/task/build/reports/tests/test/index.html) is
generated after the tests run. On macOS or Linux, use `./gradlew` in place of
`.\gradlew.bat`.

The JUnit 5 suite uses Spring MockMvc to check API responses and decodes the
generated images to verify their contents and error correction levels.

## Run locally

```powershell
.\gradlew.bat :QRCode_Service-task:bootRun
```

In IntelliJ IDEA, import the repository as a Gradle project and select
**Run QRCode Service** from the run configuration dropdown. The server listens
on port 8080. Press **Ctrl+C** to stop it from the terminal.

## API

- [GET /api/health](http://localhost:8080/api/health) returns `200 OK` with the body `OK`.
- [GET /api/qrcode?contents=Hello%20world](http://localhost:8080/api/qrcode?contents=Hello%20world) returns a QR code image.

| Query parameter | Accepted values | Default |
| --- | --- | --- |
| `contents` | Non-blank text. URL-encode it when constructing the URL. | Required |
| `size` | Integer from 150 through 350, in pixels | `250` |
| `type` | `png`, `jpeg`, or `gif` | `png` |
| `correction` | `L`, `M`, `Q`, or `H` | `L` |

Missing, blank, and oversized contents return HTTP `400` with an `error` field
in the JSON response. QR capacity depends on the contents and correction level.

Save a JPEG from the running service with PowerShell:

```powershell
curl.exe "http://localhost:8080/api/qrcode?contents=Hello%20world&size=300&type=jpeg&correction=M" -o qrcode.jpeg
```
