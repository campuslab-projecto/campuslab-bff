package cl.duoc.campuslab.controller;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
public class KafkaStreamProxyController {

    private final String kafkaAdminUrl;
    private final HttpClient httpClient;

    public KafkaStreamProxyController(
            @Value("${services.kafka-admin.url}") String kafkaAdminUrl
    ) {
        this.kafkaAdminUrl = kafkaAdminUrl.replaceAll("/+$", "");

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @GetMapping(
            value = "/api/kafka/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public ResponseEntity<StreamingResponseBody> stream() {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(kafkaAdminUrl + "/api/kafka/stream"))
                .header("Accept", MediaType.TEXT_EVENT_STREAM_VALUE)
                .GET()
                .build();

        final HttpResponse<InputStream> upstream;

        try {
            upstream = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofInputStream()
            );
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return errorGateway();
        } catch (IOException | IllegalArgumentException ex) {
            return errorGateway();
        }

        String contentType = upstream.headers()
                .firstValue("content-type")
                .orElse("");

        if (upstream.statusCode() != 200 ||
                !contentType.toLowerCase().contains("text/event-stream")) {

            try {
                upstream.body().close();
            } catch (IOException ignored) {
                // Liberar recursos si el servicio responde con error.
            }

            return errorGateway();
        }

        StreamingResponseBody body = outputStream -> {
            try (InputStream inputStream = upstream.body()) {
                byte[] buffer = new byte[4096];
                int bytesRead;

                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                    outputStream.flush();
                }
            }
        };

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .cacheControl(CacheControl.noCache())
                .body(body);
    }

    private ResponseEntity<StreamingResponseBody> errorGateway() {
        return ResponseEntity
                .status(HttpStatus.BAD_GATEWAY)
                .<StreamingResponseBody>build();
    }
}